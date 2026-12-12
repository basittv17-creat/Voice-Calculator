package com.awasigogera.voicecalculator.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.awasigogera.voicecalculator.domain.Language
import java.io.File
import java.util.Locale
import java.util.UUID

internal enum class GuideAudioState { LOADING, READY, PLAYING, FOCUS_BUSY, UNAVAILABLE }

internal fun guideAudioResource(language: Language) = when (language) {
    Language.URDU -> "guide_ur_pk"
    Language.HINDI -> "guide_hi_in"
}

/** Fixed tutorial text only. Never pass bills, transcripts or user data to TTS. */
internal fun guideNarration(language: Language) = language.pick(
    "السلام علیکم! وائس کیلکولیٹر میں خوش آمدید۔ بل بنانے کے لیے مائیک کا بٹن دبائیں، اور اس طرح بولیں۔ ٹماٹر ایک کلو، کل قیمت چار سو روپے۔ چینی ایک کلو، کل قیمت دو سو روپے۔ اب اسکرین پر لکھے گئے الفاظ، مقدار اور قیمت چیک کریں۔ دونوں چیزوں کی کل قیمت چھ سو روپے ہے۔ اگر غلطی ہو تو متن درست کریں، یا دوبارہ بولیں۔ حساب درست ہونے کے بعد ہی بل میں شامل کریں۔",
    "नमस्कार! वॉइस कैलकुलेटर में आपका स्वागत है। बिल बनाने के लिए माइक का बटन दबाएँ और इस तरह बोलें। टमाटर एक किलो, कुल कीमत चार सौ रुपये। चीनी एक किलो, कुल कीमत दो सौ रुपये। अब स्क्रीन पर लिखे शब्द, मात्रा और कीमत जाँचें। दोनों चीज़ों की कुल कीमत छह सौ रुपये है। गलती हो तो पाठ सुधारें या फिर से बोलें। हिसाब सही होने के बाद ही बिल में जोड़ें।"
)

/** All public operations run on the main thread; callbacks are marshalled there. */
internal class VoiceGuideNarration(
    context: Context,
    private val lifecycle: Lifecycle,
    private val language: Language,
    private val autoPlay: Boolean,
    private val onState: (GuideAudioState) -> Unit
) {
    private val main = Handler(Looper.getMainLooper())
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change < 0) main.post { if (hasFocus && !disposed) stop() }
    }
    private val focusRequest = if (Build.VERSION.SDK_INT >= 26) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener(focusListener, main)
            .build()
    } else null
    private var hasFocus = false
    private var recording: MediaPlayer? = null
    private var engine: TextToSpeech? = null
    private val savedGuide = File(appContext.noBackupFilesDir, "fixed-v1-${language.tag}.wav")
    private var synthesis: Pair<String, File>? = null
    private var disposed = false
    private var ready = false
    private var pendingAuto = autoPlay
    private var utterance: String? = null

    private val observer = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_RESUME -> maybeAutoPlay()
            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                pendingAuto = false
                stop()
            }
            Lifecycle.Event.ON_DESTROY -> close()
            else -> Unit
        }
    }

    init {
        lifecycle.addObserver(observer)
        if (!disposed && !openBundledRecording()) openLocalTts()
    }

    /** Approved fixed recordings, when packaged, take priority over installed voices.
     * Missing resources are expected in the source-only milestone. No download is attempted.
     */
    private fun openBundledRecording(): Boolean {
        val name = guideAudioResource(language)
        val resource = appContext.resources.getIdentifier(name, "raw", appContext.packageName)
        val bundled = if (resource == 0) null else runCatching {
            MediaPlayer.create(appContext, resource, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
        }.getOrNull()
        val player = bundled ?: cachedPlayer() ?: return false
        recording = player
        player.setOnCompletionListener { completed ->
            if (!disposed && recording === completed && utterance != null) {
                utterance = null
                releaseFocus()
                onState(GuideAudioState.READY)
            }
        }
        player.setOnErrorListener { failed, _, _ ->
            if (!disposed && recording === failed) {
                useLocalTtsAfterRecordingFailure()
            }
            true
        }
        ready = true
        onState(GuideAudioState.READY)
        maybeAutoPlay()
        return true
    }

    private fun cachedPlayer(): MediaPlayer? {
        if (!savedGuide.isFile) return null
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(attributes)
            player.setDataSource(savedGuide.absolutePath)
            player.prepare()
            check(player.duration > 0)
            player
        } catch (_: Exception) {
            player.release()
            savedGuide.delete()
            null
        }
    }

    // Cache only the fixed lesson. A failed or interrupted synthesis never replaces a usable file.
    private fun cacheLesson(tts: TextToSpeech) {
        if (disposed || synthesis != null || savedGuide.exists() ||
            !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        val id = UUID.randomUUID().toString()
        val file = File(appContext.noBackupFilesDir, "lesson-$id.tmp")
        synthesis = id to file
        val result = runCatching {
            tts.synthesizeToFile(guideNarration(language), android.os.Bundle(), file, id)
        }.getOrNull()
        if (result != TextToSpeech.SUCCESS) discardSynthesis()
    }

    private fun discardSynthesis() {
        synthesis?.second?.delete()
        synthesis = null
    }

    private fun useLocalTtsAfterRecordingFailure() {
        val failed = recording
        recording = null
        utterance = null
        ready = false
        pendingAuto = false
        runCatching { failed?.release() }
        releaseFocus()
        onState(GuideAudioState.LOADING)
        openLocalTts()
    }

    private fun openLocalTts() {
        if (disposed || engine != null) return
        try {
            engine = TextToSpeech(appContext) { status ->
                main.post { initialize(status) }
            }
        } catch (_: Exception) {
            onState(GuideAudioState.UNAVAILABLE)
        }
    }

    private fun initialize(status: Int) {
        if (disposed) return
        val tts = engine
        if (status != TextToSpeech.SUCCESS || tts == null) {
            onState(GuideAudioState.UNAVAILABLE)
            return
        }
        try {
            val locale = Locale.forLanguageTag(language.tag)
            val chosen = tts.voices.orEmpty().filter {
                it.locale.language == locale.language &&
                    !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
            }.sortedWith(compareByDescending<android.speech.tts.Voice> { it.locale.country == locale.country }
                .thenByDescending { it.quality }.thenBy { it.latency }).firstOrNull()
            if (chosen == null || tts.setVoice(chosen) != TextToSpeech.SUCCESS) {
                onState(GuideAudioState.UNAVAILABLE)
                return
            }
            tts.setAudioAttributes(attributes)
            tts.setSpeechRate(0.90f)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) { finished(utteranceId, false) }
                @Deprecated("Platform callback")
                override fun onError(utteranceId: String?) { finished(utteranceId, true) }
                override fun onError(utteranceId: String?, errorCode: Int) { finished(utteranceId, true) }
                override fun onStop(utteranceId: String?, interrupted: Boolean) { finished(utteranceId, false, stopped = true) }
            })
            ready = true
            onState(GuideAudioState.READY)
            maybeAutoPlay()
        } catch (_: Exception) {
            ready = false
            onState(GuideAudioState.UNAVAILABLE)
        }
    }

    private fun maybeAutoPlay() {
        if (ready && pendingAuto && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            pendingAuto = false
            play()
        }
    }

    @Suppress("DEPRECATION")
    private fun acquireFocus(): Boolean {
        if (hasFocus) return true
        val manager = audioManager ?: return false
        hasFocus = runCatching {
            val result = if (Build.VERSION.SDK_INT >= 26 && focusRequest != null) {
                manager.requestAudioFocus(focusRequest)
            } else {
                manager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
            result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }.getOrDefault(false)
        return hasFocus
    }

    @Suppress("DEPRECATION")
    private fun releaseFocus() {
        if (!hasFocus) return
        hasFocus = false
        runCatching {
            if (Build.VERSION.SDK_INT >= 26 && focusRequest != null) {
                audioManager?.abandonAudioFocusRequest(focusRequest)
            } else {
                audioManager?.abandonAudioFocus(focusListener)
            }
        }
    }

    fun play() {
        if (disposed || !ready || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        pendingAuto = false
        if (!acquireFocus()) {
            onState(GuideAudioState.FOCUS_BUSY)
            return
        }
        val id = UUID.randomUUID().toString()
        val player = recording
        if (player != null) {
            utterance = id
            onState(GuideAudioState.PLAYING)
            try {
                player.seekTo(0)
                player.start()
            } catch (_: Exception) {
                useLocalTtsAfterRecordingFailure()
            }
            return
        }
        val tts = engine ?: run { releaseFocus(); return }
        discardSynthesis()
        utterance = id
        onState(GuideAudioState.PLAYING)
        try {
            if (tts.speak(guideNarration(language), TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
                finished(id, true)
            }
        } catch (_: Exception) {
            finished(id, true)
        }
    }

    private fun finished(id: String?, failed: Boolean, stopped: Boolean = false) {
        main.post {
            val pending = synthesis
            if (pending != null && pending.first == id) {
                val file = pending.second
                if (!failed && !stopped && !disposed && file.length() in 45L..8_388_608L) file.renameTo(savedGuide)
                discardSynthesis()
                return@post
            }
            if (!disposed && id != null && utterance == id) {
                utterance = null
                releaseFocus()
                onState(if (failed) GuideAudioState.UNAVAILABLE else GuideAudioState.READY)
                if (failed) ready = false
                else if (!stopped && recording == null) engine?.let(::cacheLesson)
            }
        }
    }

    fun stop() {
        pendingAuto = false
        val wasPlaying = utterance != null
        utterance = null
        runCatching { engine?.stop() }
        discardSynthesis()
        recording?.let { player ->
            runCatching { if (player.isPlaying) player.pause(); player.seekTo(0) }
        }
        releaseFocus()
        if (!disposed && ready && wasPlaying) onState(GuideAudioState.READY)
    }

    fun close() {
        if (disposed) return
        disposed = true
        pendingAuto = false
        utterance = null
        lifecycle.removeObserver(observer)
        val player = recording
        recording = null
        runCatching { player?.release() }
        runCatching { engine?.stop() }
        discardSynthesis()
        runCatching { engine?.shutdown() }
        engine = null
        releaseFocus()
    }
}
