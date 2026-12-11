package com.awasigogera.voicecalculator.voice

import com.awasigogera.voicecalculator.domain.Language
import com.awasigogera.voicecalculator.domain.SpeechModelStatus

data class TranscriptionResult(val text: String, val language: Language, val alternativeText: String? = null)

sealed interface VoiceInputState {
    data object Idle : VoiceInputState
    data object RequestingPermission : VoiceInputState
    data object PermissionDenied : VoiceInputState
    data object Listening : VoiceInputState
    data object Processing : VoiceInputState
    data object ModelUnavailable : VoiceInputState
    data object Error : VoiceInputState
    data class Recognized(val result: TranscriptionResult) : VoiceInputState
    data class NeedsCorrection(val result: TranscriptionResult) : VoiceInputState
}

interface SpeechRecognitionEngine {
    fun isReady(language: Language): Boolean
    /** A future local engine must release its microphone on coroutine cancellation. */
    suspend fun transcribe(language: Language, onProcessing: () -> Unit): TranscriptionResult
}

object UnavailableSpeechEngine : SpeechRecognitionEngine {
    override fun isReady(language: Language) = false
    override suspend fun transcribe(language: Language, onProcessing: () -> Unit): TranscriptionResult =
        error("No device-validated model is configured")
}

class SpeechRecognitionRepository(private val engine: SpeechRecognitionEngine) {
    fun status(language: Language): SpeechModelStatus =
        if (isReady(language)) SpeechModelStatus.EVALUATION else SpeechModelStatus.UNAVAILABLE

    fun isReady(language: Language) = engine.isReady(language)

    suspend fun transcribe(language: Language, onProcessing: () -> Unit) =
        engine.transcribe(language, onProcessing)
}
