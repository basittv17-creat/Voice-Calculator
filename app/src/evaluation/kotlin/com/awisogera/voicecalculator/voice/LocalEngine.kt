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
private const val MAX_FRAMES = 15 * 50

private class LocalEngine(context: Context) : SpeechRecognitionEngine {
    private val assets = context.assets
    private val activityManager = context.getSystemService(ActivityManager::class.java)
    @Volatile private var finishRequested = false
    override fun finish() { finishRequested = true }
    private val session = Mutex()
    private val folders = mapOf(Language.URDU to "models/ur", Language.HINDI to "models/hi")
    private val supported = folders.filterValues { dir ->
        val names = runCatching { assets.list(dir)?.toSet() }.getOrNull().orEmpty()
        "arm64-v8a" in Build.SUPPORTED_ABIS && android.os.Process.is64Bit() &&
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
                val text = withRecognizer(language) { recognizer ->
                    coroutineScope {
                        // One preview at a time, at most two passes over bounded prefixes.
                        val previewScope = this
                        var preview: Job? = null
                        var previewsStarted = 0
                        withContext(Dispatchers.IO) {
                            captured = capture(onStarted = {
                                withContext(Dispatchers.Main.immediate) { onListening() }
                            }, onVoicedFrame = { samples, count ->
                                val due = previewsStarted < 2 && count >= RATE * (2 + previewsStarted * 3)
                                if (due && count <= RATE * 8 && preview?.isCompleted != false && !finishRequested) {
                                    previewsStarted++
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
                val alternative = if (other in supported) {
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
            openRecognizer(supported.getValue(language))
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
        val channel = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minimum = AudioRecord.getMinBufferSize(RATE, channel, encoding)
        require(minimum > 0)
        val samples = ShortArray(FRAME * MAX_FRAMES)
        val recorder = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, channel,
            encoding, maxOf(minimum, FRAME * 16))
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED)
            currentCoroutineContext().ensureActive()
            recorder.startRecording()
            check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            onStarted()
            var offset = 0
            var speechFrames = 0
            var quietFrames = 0
            withTimeoutOrNull(17000L) {
                while (offset < samples.size) {
                    ensureActive()
                    if (finishRequested) break
                    val count = recorder.read(samples, offset, FRAME - offset % FRAME, AudioRecord.READ_NON_BLOCKING)
                    check(count >= 0)
                    if (count == 0) {
                        delay(8)
                        continue
                    }
                    offset += count
                    if (offset % FRAME != 0) continue
                    var energy = 0
                    for (i in offset - FRAME until offset) energy += abs(samples[i].toInt())
                    if (energy > 220 * FRAME) {
                        speechFrames++
                        quietFrames = 0
                        if (speechFrames >= 8) onVoicedFrame(samples, offset)
                    } else quietFrames++
                    if (speechFrames >= 8 && quietFrames >= 60) break
                    if (speechFrames < 8 && offset >= RATE * 6) break
                }
                true
            } ?: error("Audio input stalled")
            check(speechFrames >= 8)
            return FloatArray(offset) { samples[it] / 32768f }
        } finally {
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
            } finally {
                recorder.release()
                samples.fill(0)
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
            recognizer.decode(stream)
            currentCoroutineContext().ensureActive()
            return recognizer.getResult(stream).text.trim()
                .also { check(it.isNotEmpty() && it.length <= 1500) }
        } finally {
            stream.release()
        }
    }
}
