package com.awasigogera.voicecalculator.voice

import com.awasigogera.voicecalculator.domain.Language
import com.awasigogera.voicecalculator.domain.SpeechModelStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class TranscriptionResult(val text: String, val language: Language, val alternativeText: String? = null)

sealed interface VoiceInputState {
    data object Idle : VoiceInputState
    data object RequestingPermission : VoiceInputState
    data object PermissionDenied : VoiceInputState
    data object Preparing : VoiceInputState
    data object Listening : VoiceInputState
    data object Processing : VoiceInputState
    data object ModelUnavailable : VoiceInputState
    data object Error : VoiceInputState
    data class Recognized(val result: TranscriptionResult) : VoiceInputState
    data class NeedsCorrection(val result: TranscriptionResult) : VoiceInputState
}

interface SpeechRecognitionEngine {
    val modelStates: StateFlow<Map<Language, SpeechModelStatus>>
    fun finish() = Unit
    suspend fun transcribe(language: Language, onListening: () -> Unit, onProcessing: () -> Unit): TranscriptionResult
}

object UnavailableSpeechEngine : SpeechRecognitionEngine {
    override val modelStates = MutableStateFlow<Map<Language, SpeechModelStatus>>(emptyMap())
    override suspend fun transcribe(language: Language, onListening: () -> Unit, onProcessing: () -> Unit): TranscriptionResult =
        error("No device-validated model is configured")
}

class SpeechRecognitionRepository(private val engine: SpeechRecognitionEngine) {
    fun finish() = engine.finish()

    val modelStates get() = engine.modelStates

    fun status(language: Language) = modelStates.value[language] ?: SpeechModelStatus.UNAVAILABLE

    fun canRecord(language: Language) = status(language) != SpeechModelStatus.UNAVAILABLE

    suspend fun transcribe(language: Language, onListening: () -> Unit, onProcessing: () -> Unit) =
        engine.transcribe(language, onListening, onProcessing)
}
