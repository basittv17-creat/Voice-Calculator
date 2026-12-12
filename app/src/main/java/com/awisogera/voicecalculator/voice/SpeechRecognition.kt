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
    data class Listening(val provisional: String? = null) : VoiceInputState
    data object Processing : VoiceInputState
    data object ModelUnavailable : VoiceInputState
    data object Error : VoiceInputState
    data class Recognized(val result: TranscriptionResult) : VoiceInputState
    data class NeedsCorrection(val result: TranscriptionResult) : VoiceInputState
}

internal fun VoiceInputState.withProvisional(text: String): VoiceInputState =
    if (this is VoiceInputState.Listening && text.isNotBlank() && text.length <= 1500) copy(provisional = text)
    else this

interface SpeechRecognitionEngine {
    val activity: StateFlow<Boolean> get() = MutableStateFlow(false)
    var compareLanguages: Boolean
        get() = false
        set(value) {}
    val modelStates: StateFlow<Map<Language, SpeechModelStatus>>
    fun finish() = Unit
    suspend fun transcribe(
        language: Language,
        onListening: () -> Unit,
        onPartial: (String) -> Unit,
        onProcessing: () -> Unit
    ): TranscriptionResult
}

object UnavailableSpeechEngine : SpeechRecognitionEngine {
    override val modelStates = MutableStateFlow<Map<Language, SpeechModelStatus>>(emptyMap())
    override suspend fun transcribe(
        language: Language,
        onListening: () -> Unit,
        onPartial: (String) -> Unit,
        onProcessing: () -> Unit
    ): TranscriptionResult =
        error("No device-validated model is configured")
}

class SpeechRecognitionRepository(private val engine: SpeechRecognitionEngine) {
    val activity = engine.activity
    fun compare(enabled: Boolean) { engine.compareLanguages = enabled }
    fun finish() = engine.finish()

    val modelStates get() = engine.modelStates

    fun status(language: Language) = modelStates.value[language] ?: SpeechModelStatus.UNAVAILABLE

    fun canRecord(language: Language) = status(language) != SpeechModelStatus.UNAVAILABLE

    suspend fun transcribe(
        language: Language,
        onListening: () -> Unit,
        onPartial: (String) -> Unit,
        onProcessing: () -> Unit
    ) =
        engine.transcribe(language, onListening, onPartial, onProcessing)
}
