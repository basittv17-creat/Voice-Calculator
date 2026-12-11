package com.awasigogera.voicecalculator.ui

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awasigogera.voicecalculator.data.BillConflict
import com.awasigogera.voicecalculator.data.BillingRepository
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.export.BillDocument
import com.awasigogera.voicecalculator.export.ExportFormat
import com.awasigogera.voicecalculator.voice.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.UUID

enum class Screen { HOME, BILL_EDIT, ITEM, CHECKOUT, HISTORY, SAVED, SETTINGS, VOICE }
enum class Notice { SAVED, DELETED, EXPORTED, IO_ERROR, CONFLICT }

data class ItemEditor(val item: Item? = null, val candidate: Candidate? = null)
data class PendingExport(val document: BillDocument, val format: ExportFormat)

class BillViewModel(private val repository: BillingRepository, val speech: SpeechRecognitionRepository) : ViewModel() {
    var settings by mutableStateOf(Settings())
        private set
    var preferencesLoaded by mutableStateOf(false)
        private set
    var history by mutableStateOf<List<Bill>>(emptyList())
        private set
    var historyLoaded by mutableStateOf(false)
        private set
    var historyFailed by mutableStateOf(false)
        private set
    var draft by mutableStateOf(Draft())
        private set
    var screen by mutableStateOf(Screen.HOME)
        private set
    var selected by mutableStateOf<Bill?>(null)
        private set
    var editor by mutableStateOf(ItemEditor())
        private set
    var voiceState by mutableStateOf<VoiceInputState>(VoiceInputState.Idle)
        private set
    var transcript by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var exportBusy by mutableStateOf(false)
    var pendingExport by mutableStateOf<PendingExport?>(null)
    var notice by mutableStateOf<Notice?>(null)
    private var voiceJob: Job? = null
    private var editorParent = Screen.HOME
    private var savedParent = Screen.HISTORY
    private var checkoutParent = Screen.HOME
    private var lastSavedDraft: Draft? = null
    private var draftStartedAt = System.currentTimeMillis()

    val calculation by derivedStateOf { runCatching { totals(draft) } }
    val subtotal by derivedStateOf { com.awasigogera.voicecalculator.domain.subtotal(draft) }
    val canSave get() = draft.items.isNotEmpty() && calculation.isSuccess && !busy
    val canExport get() = !busy && !exportBusy && pendingExport == null &&
        if (screen == Screen.SAVED) selected != null else canSave
    val draftNumber get() = history.firstOrNull { it.id == draft.savedId }?.number
    val draftDate get() = billDate(draftStartedAt)

    val hasUnsavedDraft get() = draft != lastSavedDraft && (
        draft.items.isNotEmpty() || draft.customer.isNotBlank() || draft.notes.isNotBlank() ||
            draft.discount.isNotBlank() || draft.received.isNotBlank()
        )

    init {
        viewModelScope.launch {
            repository.history.catch {
                historyFailed = true
                notice = Notice.IO_ERROR
            }.collect {
                history = it
                historyLoaded = true
            }
        }
        viewModelScope.launch {
            repository.settings.catch {
                notice = Notice.IO_ERROR
                preferencesLoaded = true
            }.collect {
                settings = withModel(it)
                preferencesLoaded = true
                if (draft.savedId == null && !hasUnsavedDraft) draft = draft.copy(currency = it.currency)
            }
        }
    }

    fun open(destination: Screen) {
        if (busy) return
        if (screen == Screen.VOICE) cancelVoice()
        screen = destination
    }

    fun back() {
        open(when (screen) {
            Screen.ITEM -> editorParent
            Screen.SAVED -> savedParent
            Screen.CHECKOUT -> checkoutParent
            else -> Screen.HOME
        })
    }

    fun checkout() {
        checkoutParent = screen
        open(Screen.CHECKOUT)
    }

    fun showSaved(bill: Bill) {
        selected = bill
        savedParent = Screen.HISTORY
        open(Screen.SAVED)
    }

    fun editBill(bill: Bill) {
        lastSavedDraft = bill.draft
        draft = bill.draft
        draftStartedAt = bill.createdAt
        open(Screen.BILL_EDIT)
    }

    fun duplicateBill(bill: Bill) {
        lastSavedDraft = null
        draft = bill.draft.copy(savedId = null, expectedRevision = null,
            items = bill.draft.items.map { it.copy(id = UUID.randomUUID().toString()) })
        draftStartedAt = System.currentTimeMillis()
        open(Screen.BILL_EDIT)
    }

    fun newBill() {
        resetDraft()
        open(Screen.BILL_EDIT)
    }

    private fun resetDraft() {
        lastSavedDraft = null
        draft = Draft(currency = settings.currency)
        draftStartedAt = System.currentTimeMillis()
        updateTranscript("")
    }

    fun updateDraft(value: Draft) {
        if (!busy) draft = value
    }

    fun editItem(item: Item? = null, candidate: Candidate? = null) {
        editorParent = screen
        editor = ItemEditor(item, candidate)
        open(Screen.ITEM)
    }

    fun applyItem(item: Item) {
        updateDraft(draft.copy(items = if (draft.items.any { it.id == item.id }) {
            draft.items.map { if (it.id == item.id) item else it }
        } else draft.items + item))
        val phrase = editor.candidate?.phrase
        if (phrase != null) {
            val remaining = transcript.lines().toMutableList()
            val index = remaining.indexOfFirst { it.trim() == phrase }
            if (index >= 0) remaining.removeAt(index)
            updateTranscript(remaining.joinToString("\n"))
            cancelVoice()
        }
        open(when {
            phrase == null -> editorParent
            transcript.isNotBlank() -> Screen.VOICE
            else -> Screen.HOME
        })
    }

    fun removeItem(item: Item) = updateDraft(draft.copy(items = draft.items.filterNot { it.id == item.id }))

    fun duplicateItem(item: Item) = updateDraft(draft.copy(items = draft.items.toMutableList().apply {
        add(indexOfFirst { it.id == item.id } + 1, item.copy(id = UUID.randomUUID().toString()))
    }))

    fun save() {
        if (!canSave) return
        val snapshot = draft
        write { saveSnapshot(snapshot) }
    }

    private suspend fun saveSnapshot(snapshot: Draft) {
        val bill = repository.save(snapshot)
        selected = bill
        savedParent = Screen.HISTORY
        resetDraft()
        screen = Screen.SAVED
        notice = Notice.SAVED
    }

    fun delete(bill: Bill) = write {
        repository.delete(bill)
        selected = null
        if (draft.savedId == bill.id) {
            if (!hasUnsavedDraft) resetDraft()
            else {
                draft = draft.copy(savedId = null, expectedRevision = null,
                    items = draft.items.map { it.copy(id = UUID.randomUUID().toString()) })
                draftStartedAt = System.currentTimeMillis()
                lastSavedDraft = null
            }
        }
        screen = Screen.HISTORY
        notice = Notice.DELETED
    }

    private fun withModel(value: Settings) = value.copy(
        speechModel = if (speech.isReady(value.language)) "Shruti · ${value.language.tag} · 77a3b4cd" else null,
        speechStatus = speech.status(value.language)
    )

    fun writeSettings(value: Settings) = write {
        repository.writeSettings(withModel(value))
        if (settings.language != value.language) cancelVoice()
        settings = withModel(value)
    }

    fun document(): BillDocument? {
        val language = settings.language
        if (screen == Screen.SAVED) return selected?.let {
            BillDocument(it.draft, it.totals, language, it.number, it.createdAt)
        }
        val summary = calculation.getOrNull() ?: return null
        if (draft.items.isEmpty() || screen != Screen.CHECKOUT) return null
        val original = history.firstOrNull { it.id == draft.savedId }
        return BillDocument(draft, summary, language,
            original?.number ?: language.text(Label.DRAFT),
            original?.createdAt ?: draftStartedAt)
    }

    fun voiceAction(permissionGranted: Boolean, requestPermission: () -> Unit) {
        if (screen != Screen.VOICE || voiceJob?.isActive == true || voiceState == VoiceInputState.RequestingPermission) return
        when {
            !speech.isReady(settings.language) -> voiceState = VoiceInputState.ModelUnavailable
            permissionGranted -> startVoice()
            else -> {
                voiceState = VoiceInputState.RequestingPermission
                requestPermission()
            }
        }
    }

    fun microphoneResult(granted: Boolean) {
        if (screen != Screen.VOICE || voiceState != VoiceInputState.RequestingPermission) return
        if (granted) startVoice() else voiceState = VoiceInputState.PermissionDenied
    }

    fun updateTranscript(value: String) {
        transcript = value.take(1500)
    }

    fun reviewText(): List<Candidate> = transcript.lineSequence().map(String::trim)
        .filter(String::isNotEmpty).map(BillParser::parse).toList()

    fun cancelVoice() {
        voiceJob?.cancel()
        voiceJob = null
        voiceState = VoiceInputState.Idle
    }

    fun stopMicrophone() {
        if (voiceState == VoiceInputState.Listening || voiceState == VoiceInputState.Processing) cancelVoice()
    }

    private fun startVoice() {
        val language = settings.language
        if (!speech.isReady(language)) {
            voiceState = VoiceInputState.ModelUnavailable
            return
        }
        voiceState = VoiceInputState.Listening
        voiceJob = viewModelScope.launch {
            try {
                val result = speech.transcribe(language) { voiceState = VoiceInputState.Processing }
                if (result.language != language || result.text.length > 1500) error("Invalid transcript")
                updateTranscript(result.text)
                val candidates = reviewText()
                voiceState = if (candidates.isEmpty() || candidates.any {
                    it.name.isBlank() || it.quantity == null || it.unit == null || it.mode == null || it.price == null
                }) VoiceInputState.NeedsCorrection(result) else VoiceInputState.Recognized(result)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                voiceState = VoiceInputState.Error
            }
        }
    }

    private fun write(operation: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                operation()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: BillConflict) {
                notice = Notice.CONFLICT
            } catch (_: Exception) {
                notice = Notice.IO_ERROR
            } finally {
                busy = false
            }
        }
    }
}
