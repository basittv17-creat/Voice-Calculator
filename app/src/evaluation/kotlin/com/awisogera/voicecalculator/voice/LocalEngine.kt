package com.awasigogera.voicecalculator.voice

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import com.awasigogera.voicecalculator.BuildConfig
import com.awasigogera.voicecalculator.domain.Language
import com.awasigogera.voicecalculator.domain.SpeechModelStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs

fun localEngine(context: Context): SpeechRecognitionEngine =
    if (BuildConfig.BUNDLED_SPEECH || BuildConfig.DEBUG) LocalEngine(context.applicationContext)
    else UnavailableSpeechEngine

private const val RATE = 16000
private const val FRAME = RATE / 50
private const val MAX_FRAMES = 25 * 50

internal interface PcmSource {
    suspend fun read(samples: ShortArray, offset: Int, size: Int): Int
    fun fallback(): Boolean
    fun close()
}

internal class LocalEngine(private val context: Context, private val sourceFactory: (() -> PcmSource)? = null) : SpeechRecognitionEngine {
    override val activity = MutableStateFlow(false)
    @Volatile override var compareLanguages = false
    private val assets = context.assets
    private val activityManager = context.getSystemService(ActivityManager::class.java)
    @Volatile private var finishRequested = false
    override fun finish() { finishRequested = true }
    private val session = Mutex()
    private val folders = mapOf(Language.URDU to "models/ur", Language.HINDI to "models/hi")
    private val supported = folders.filterValues { dir ->
        val names = runCatching { assets.list(dir)?.toSet() }.getOrNull().orEmpty()
        Build.SUPPORTED_64_BIT_ABIS.any { it == "arm64-v8a" || it == "x86_64" } && android.os.Process.is64Bit() &&
            names.containsAll(listOf("preprocess.onnx", "encode.onnx", "uncached_decode.onnx",
                "cached_decode.onnx", "tokens.txt"))
    }

    override val modelStates = MutableStateFlow(supported.mapValues {
        if (BuildConfig.BUNDLED_SPEECH) SpeechModelStatus.BUNDLED else SpeechModelStatus.EVALUATION
    })

    override suspend fun transcribe(
        language: Language,
        onListening: () -> Unit,
        onPartial: (String) -> Unit,
        onProcessing: () -> Unit
    ) = session.withLock {
        finishRequested = false
        withContext(Dispatchers.Default) {
            var captured: FloatArray? = null
            try {
                val compare = compareLanguages
                val text = withRecognizer(language) { recognizer ->
                    coroutineScope {
                        // One preview at a time, bounded rolling schedule.
                        val previewScope = this
                        var preview: Job? = null
                        var previewsStarted = 0
                        withContext(Dispatchers.IO) {
                            captured = capture(onStarted = {
                                withContext(Dispatchers.Main.immediate) { onListening() }
                            }, onVoicedFrame = { samples, count ->
                                val due = count >= RATE * (1 + previewsStarted * 2)
                                if (due && preview?.isCompleted != false && !finishRequested) {
                                    previewsStarted = count / RATE / 2 + 1
                                    val prefix = FloatArray(count) { samples[it] / 32768f }
                                    preview = previewScope.launch(Dispatchers.Default) {
                                        val partial = try {
                                            decode(recognizer, prefix)
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            return@launch // Final inference still runs on the complete recording.
                                        }
                                        withContext(Dispatchers.Main.immediate) {
                                            if (!finishRequested) onPartial(partial)
                                        }
                                    }.also { job -> job.invokeOnCompletion { prefix.fill(0f) } }
                                }
                            })
                        }
                        withContext(Dispatchers.Main.immediate) { onProcessing() }
                        // Native decode may finish before cancellation takes effect. Join before
                        // final decode so the recognizer never runs two streams concurrently.
                        preview?.cancelAndJoin()
                    }
                    decode(recognizer, requireNotNull(captured))
                }
                val other = if (language == Language.URDU) Language.HINDI else Language.URDU
                val alternative = if (compare && other in supported) {
                    try {
                        withRecognizer(other) { decode(it, requireNotNull(captured)) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null // The primary transcription stays reviewable.
                    }
                } else null
                TranscriptionResult(text, language, alternative)
            } finally {
                activity.value = false
                captured?.fill(0f)
            }
        }
    }

    private suspend fun <T> withRecognizer(
        language: Language,
        action: suspend (OfflineRecognizer) -> T
    ): T {
        currentCoroutineContext().ensureActive()
        val recognizer = try {
            val memory = ActivityManager.MemoryInfo()
            activityManager?.getMemoryInfo(memory)
            check(!memory.lowMemory) { "Android reports low memory" }
            val start = android.os.SystemClock.elapsedRealtime()
            openRecognizer(supported.getValue(language)).also {
                android.util.Log.i("VoicePCM", "ready ${language.tag} abi=${Build.SUPPORTED_ABIS.firstOrNull()} ms=${android.os.SystemClock.elapsedRealtime()-start}")
            }
        } catch (failure: Exception) {
            mark(language, SpeechModelStatus.ENGINE_ERROR)
            throw failure
        } catch (failure: LinkageError) {
            mark(language, SpeechModelStatus.ENGINE_ERROR)
            throw IllegalStateException("Speech runtime unavailable", failure)
        } catch (failure: OutOfMemoryError) {
            mark(language, SpeechModelStatus.ENGINE_ERROR)
            throw IllegalStateException("Insufficient memory for local speech", failure)
        }
        try {
            mark(language, SpeechModelStatus.INITIALIZED)
            currentCoroutineContext().ensureActive()
            return action(recognizer)
        } catch (failure: LinkageError) {
            mark(language, SpeechModelStatus.ENGINE_ERROR)
            throw IllegalStateException("Speech runtime unavailable", failure)
        } catch (failure: OutOfMemoryError) {
            mark(language, SpeechModelStatus.ENGINE_ERROR)
            throw IllegalStateException("Insufficient memory for local speech", failure)
        } finally {
            recognizer.release()
        }
    }

    private fun mark(language: Language, status: SpeechModelStatus) {
        modelStates.update { it + (language to status) }
    }

    // One short shop phrase. Non-blocking reads let lifecycle cancellation release the mic.
    @SuppressLint("MissingPermission")
    private suspend fun capture(
        onStarted: suspend () -> Unit,
        onVoicedFrame: (ShortArray, Int) -> Unit
    ): FloatArray {
        val samples = ShortArray(FRAME * MAX_FRAMES)
        val source = sourceFactory?.invoke() ?: microphone()
        val gate = ActivityGate()
        var offset = 0
        var speechFrames = 0
        var since = android.os.SystemClock.elapsedRealtime()
        try {
            onStarted()
            var quietFrames = 0
            withTimeoutOrNull(30000L) {
                while (offset < samples.size) {
                    ensureActive()
                    if (finishRequested) break
                    val count = source.read(samples, offset, FRAME - offset % FRAME)
                    val stalled = android.os.SystemClock.elapsedRealtime()-since > 1600 && offset == 0
                    if ((count < 0 && offset == 0 || stalled || offset == RATE && gate.peak == 0) &&
                        source.fallback()) {
                        offset = 0
                        since = android.os.SystemClock.elapsedRealtime()
                        continue
                    }
                    if (count < 0 || stalled) {
                        android.util.Log.w("VoicePCM", "read=$count")
                        error("frames")
                    }
                    if (count == 0) {
                        delay(8)
                        continue
                    }
                    offset += count
                    if (offset % FRAME != 0) continue
                    val hit = gate.feed(samples, offset)
                    activity.value = gate.active
                    if (hit) {
                        speechFrames++
                        quietFrames = 0
                        if (speechFrames >= 5) onVoicedFrame(samples, offset)
                    } else quietFrames++
                    if (speechFrames >= 5 && quietFrames >= 150) break
                    if (speechFrames < 5 && offset >= RATE * 12) break
                }
                true
            } ?: error("Audio input stalled")
            if (offset == 0) error("frames")
            if (gate.peak == 0) error("muted")
            if (speechFrames < 5) error("quiet")
            return FloatArray(offset) { samples[it] / 32768f }
        } finally {
            activity.value = false
            android.util.Log.i("VoicePCM", "frames=${offset/FRAME} voiced=$speechFrames peak=${gate.peak} rms=${gate.rms.toInt()} floor=${gate.floor.toInt()}")
            try { source.close() } finally { samples.fill(0) }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun microphone(): PcmSource {
        val permission = androidx.core.content.PermissionChecker.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
        if (permission != androidx.core.content.PermissionChecker.PERMISSION_GRANTED) error("muted")
        val channel = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minimum = AudioRecord.getMinBufferSize(RATE, channel, encoding)
        require(minimum > 0)
        if (context.getSystemService(android.media.AudioManager::class.java)?.isMicrophoneMute == true) error("muted")
        fun start(source: Int): AudioRecord {
            val rec = AudioRecord(source, RATE, channel, encoding, maxOf(minimum, FRAME * 32))
            try {
                check(rec.state == AudioRecord.STATE_INITIALIZED)
                rec.startRecording()
                check(rec.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                return rec
            } catch (e: Exception) {
                rec.release()
                throw e
            }
        }
        currentCoroutineContext().ensureActive()
        var recorder = try { start(MediaRecorder.AudioSource.VOICE_RECOGNITION) }
            catch (e: SecurityException) { throw e }
            catch (_: Exception) { start(MediaRecorder.AudioSource.MIC) }
        return object : PcmSource {
            private var closed = false
            override suspend fun read(samples: ShortArray, offset: Int, size: Int): Int {
                if (Build.VERSION.SDK_INT >= 29 && recorder.activeRecordingConfiguration?.isClientSilenced == true)
                    error("muted")
                return recorder.read(samples, offset, size, AudioRecord.READ_NON_BLOCKING)
            }

            override fun fallback(): Boolean {
                if (recorder.audioSource == MediaRecorder.AudioSource.MIC) return false
                close()
                recorder = start(MediaRecorder.AudioSource.MIC)
                closed = false
                return true
            }

            override fun close() {
                if (closed) return
                closed = true
                try {
                    if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
                } finally { recorder.release() }
            }
        }
    }

    private fun openRecognizer(folder: String): OfflineRecognizer {
        val model = OfflineModelConfig(
            moonshine = OfflineMoonshineModelConfig(
                preprocessor = "$folder/preprocess.onnx",
                encoder = "$folder/encode.onnx",
                uncachedDecoder = "$folder/uncached_decode.onnx",
                cachedDecoder = "$folder/cached_decode.onnx"
            ),
            tokens = "$folder/tokens.txt",
            numThreads = 2
        )
        return OfflineRecognizer(assetManager = assets, config = OfflineRecognizerConfig(modelConfig = model))
    }

    private suspend fun decode(recognizer: OfflineRecognizer, samples: FloatArray): String {
        currentCoroutineContext().ensureActive()
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(samples, RATE)
            val start = android.os.SystemClock.elapsedRealtime()
            recognizer.decode(stream)
            android.util.Log.i("VoicePCM", "audioMs=${samples.size/16} decodeMs=${android.os.SystemClock.elapsedRealtime()-start}")
            currentCoroutineContext().ensureActive()
            return recognizer.getResult(stream).text.trim()
                .also { check(it.isNotEmpty() && it.length <= 1500) { "empty" } }
        } finally {
            stream.release()
        }
    }
}
