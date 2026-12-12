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
import com.awasigogera.voicecalculator.data.Workspace
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.compose.runtime.snapshotFlow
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
    var recoveryFailed by mutableStateOf(false)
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
    var pending by mutableStateOf<List<ReviewRow>>(emptyList())
        private set
    private var editingRow: String? = null
    private var undo by mutableStateOf<Pair<Draft, List<ReviewRow>>?>(null)
    val canUndo get() = undo != null
    private var generation = 0
    var transcript by mutableStateOf("")
        private set
    var practicing by mutableStateOf(false)
        private set
    var practiceTranscript by mutableStateOf("")
        private set
    val activeTranscript get() = if (practicing) practiceTranscript else transcript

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
    private var draftStartedAt by mutableStateOf(System.currentTimeMillis())
    var favorites by mutableStateOf<List<Item>>(emptyList())
        private set
    var shop by mutableStateOf("")
        private set
    private val storage = Mutex()
    var importPreview by mutableStateOf<com.awasigogera.voicecalculator.data.HistoryBackup?>(null)
        private set
    suspend fun backupHistory() = repository.backup()
    fun previewBackup(backup: com.awasigogera.voicecalculator.data.HistoryBackup?) { importPreview = backup }
    fun restoreHistory(replace: Boolean) = write {
        val preview = importPreview ?: return@write
        if (draft.savedId != null) throw IllegalStateException("Finish editing the saved bill first")
        repository.restore(preview, replace)
        importPreview = null
        selected = null
        screen = Screen.HISTORY
    }
    private fun workspace() = Workspace(draft, pending, transcript, draftStartedAt, favorites, shop, calculationIds, calculatedText)
    fun updateShop(name: String) {
        shop = name
        if (draft.savedId == null) draft = draft.copy(shop = name)
    }
    fun favorite(item: Item) {
        favorites = if (favorites.any { it.name == item.name }) favorites.filterNot { it.name == item.name }
            else favorites + item
    }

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

    private var calculationIds by mutableStateOf(emptySet<String>())
    private var calculatedText by mutableStateOf("")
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
            try {
                repository.recover()?.let {
                    draft = it.draft
                    pending = it.pending
                    calculationIds = it.calculationIds
                    calculatedText = it.calculatedText
                    transcript = it.input
                    draftStartedAt = it.started
                    favorites = it.favorites
                    shop = it.shop
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notice = Notice.IO_ERROR
                recoveryFailed = true
            }
            if (!recoveryFailed) {
                viewModelScope.launch {
                    snapshotFlow { workspace() }.collect {
                        try { storage.withLock { repository.checkpoint(workspace()) } }
                        catch (_: java.io.IOException) { notice = Notice.IO_ERROR }
                        catch (_: android.database.SQLException) { notice = Notice.IO_ERROR }
                    }
                }
            }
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

    fun beginPractice() {
        if (busy) return
        cancelVoice()
        practicing = true
        screen = Screen.VOICE
    }

    fun endPractice() {
        cancelVoice()
        practicing = false
        screen = Screen.HOME
    }

    fun open(destination: Screen) {
        if (busy) return
        if (screen == Screen.VOICE || screen == Screen.HOME) cancelVoice()
        if (destination != Screen.VOICE) practicing = false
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
        undo = null
        lastSavedDraft = bill.draft
        draft = bill.draft
        draftStartedAt = bill.createdAt
        open(Screen.BILL_EDIT)
    }

    fun duplicateBill(bill: Bill) {
        lastSavedDraft = null
        undo = null
        draft = bill.draft.copy(savedId = null, expectedRevision = null,
            items = bill.draft.items.map { it.copy(id = UUID.randomUUID().toString()) })
        draftStartedAt = System.currentTimeMillis()
        open(Screen.BILL_EDIT)
    }

    fun newBill() {
        resetDraft()
        open(Screen.BILL_EDIT)
    }

    private fun resetDraft(next: Draft = Draft(currency = settings.currency, shop = shop),
                           started: Long = System.currentTimeMillis()) {
        lastSavedDraft = null
        draft = next
        draftStartedAt = started
        undo = null
    }

    fun updateDraft(value: Draft) {
        if (!busy) {
            undo = null
            draft = value
        }
    }

    fun editItem(item: Item? = null, candidate: Candidate? = null) {
        if (practicing) return
        editingRow = null
        editorParent = screen
        editor = ItemEditor(item, candidate)
        open(Screen.ITEM)
    }

    fun reviewRow(row: ReviewRow) {
        editItem(row.correction, row.candidate.copy(mode = row.candidate.mode ?: row.choice))
        editingRow = row.id
    }

    fun revise(row: ReviewRow, replacements: List<ReviewRow>, count: Int = 1) {
        val index = pending.indexOfFirst { it.id == row.id }
        if (index < 0 || index + count > pending.size) return
        undo = null
        if (row.id in calculationIds) {
            calculationIds = calculationIds - pending.drop(index).take(count).map { it.id }.toSet() + replacements.map { it.id }
            if (calculationIds.isEmpty()) calculatedText = ""
        }
        pending = pending.take(index) + replacements + pending.drop(index + count)
    }

    fun chooseAll(mode: PriceMode) {
        undo = null
        pending = pending.map { it.decide(mode) }
    }

    fun confirmRows() {
        if (staleCalculation) return
        val (next, remaining) = Batch.apply(draft, pending)
        if (next == draft) return
        undo = draft to pending
        draft = next
        if (next.items.any { it.id in calculationIds }) {
            if (transcript == calculatedText) updateTranscript("")
            calculationIds = emptySet()
            calculatedText = ""
        }
        pending = remaining
    }

    fun undoAddition() {
        val before = undo ?: return
        draft = before.first
        pending = before.second
        undo = null
    }

    fun applyItem(item: Item) {
        if (busy || practicing || screen != Screen.ITEM) return
        val id = editingRow
        if (id != null) {
            val row = pending.firstOrNull { it.id == id } ?: return
            revise(row, listOf(row.copy(correction = item.copy(id = id, originalPhrase = row.raw), selected = true)))
            open(editorParent)
            return
        }
        val before = draft

        updateDraft(draft.copy(items = if (draft.items.any { it.id == item.id }) {
            draft.items.map { if (it.id == item.id) item else it }
        } else draft.items + item))
        if (before.items.size < draft.items.size) undo = before to pending
        open(editorParent)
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
        storage.withLock {
            val after = workspace().copy(draft = Draft(currency = settings.currency, shop = shop),
                started = System.currentTimeMillis())
            val bill = repository.save(snapshot, after.takeUnless { recoveryFailed })
            selected = bill
            savedParent = Screen.HISTORY
            resetDraft(after.draft, after.started)
            screen = Screen.SAVED
            notice = Notice.SAVED
        }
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
        speechModel = if (speech.canRecord(value.language)) "Shruti · ${value.language.tag} · 77a3b4cd" else null,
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
        if (busy || screen !in listOf(Screen.VOICE, Screen.HOME) || voiceJob?.isActive == true || voiceState == VoiceInputState.RequestingPermission) return
        when {
            !speech.canRecord(settings.language) -> voiceState = VoiceInputState.ModelUnavailable
            permissionGranted -> startVoice()
            else -> {
                voiceState = VoiceInputState.RequestingPermission
                requestPermission()
            }
        }
    }

    fun microphoneResult(granted: Boolean) {
        if (screen !in listOf(Screen.VOICE, Screen.HOME) || voiceState != VoiceInputState.RequestingPermission) return
        if (granted) startVoice() else voiceState = VoiceInputState.PermissionDenied
    }

    fun updateTranscript(value: String) {
        transcript = value.take(1500)
    }

    fun updateActiveTranscript(value: String) {
        if (practicing) practiceTranscript = value.take(1500) else updateTranscript(value)
    }

    fun acceptSpeech(result: TranscriptionResult, text: String, replace: Boolean) {
        val current = when (val state = voiceState) {
            is VoiceInputState.Recognized -> state.result
            is VoiceInputState.NeedsCorrection -> state.result
            else -> return
        }
        if (current !== result || (text != result.text && text != result.alternativeText)) return
        val combined = if (replace || activeTranscript.isBlank()) text else activeTranscript + "\n" + text
        if (combined.length > 1500) {
            notice = Notice.IO_ERROR
            return
        }
        updateActiveTranscript(combined)
        cancelVoice()
    }

    fun reviewText() {
        if (practicing) return
        if (transcript.isBlank()) return
        if (calculationIds.isNotEmpty()) {
            calculateSpeech()
            return
        }
        appendSession(transcript)
        updateTranscript("")
    }

    private fun appendSession(text: String) {
        undo = null
        pending = pending + Batch.parse(text)
    }

    var previewText by mutableStateOf("")
        private set
    var problem by mutableStateOf("")
        private set
    val staleCalculation get() = calculationIds.isNotEmpty() && transcript != calculatedText
    fun calculateSpeech() {
        if (transcript.isBlank() || transcript == calculatedText && calculationIds.isNotEmpty()) return
        val rows = Batch.parse(transcript)
        val previous = calculationIds
        calculationIds = rows.map { it.id }.toSet()
        calculatedText = transcript
        pending = pending.filterNot { it.id in previous } + rows.map { it.copy(selected = it.item(draft.currency) != null) }
        undo = null
    }

    fun finishVoice() {
        if (voiceState == VoiceInputState.Preparing) return cancelVoice()
        if (voiceState !is VoiceInputState.Listening) return
        voiceState = VoiceInputState.Processing
        speech.finish()
    }

    fun cancelVoice() {
        previewText = ""
        generation++
        voiceJob?.cancel()
        voiceJob = null
        voiceState = VoiceInputState.Idle
    }

    fun stopMicrophone() {
        if (voiceState == VoiceInputState.Preparing || voiceState is VoiceInputState.Listening ||
            voiceState == VoiceInputState.Processing) cancelVoice()
    }

    private fun startVoice() {
        val language = settings.language
        if (!speech.canRecord(language)) {
            voiceState = VoiceInputState.ModelUnavailable
            return
        }
        val practice = practicing
        problem = ""
        previewText = ""
        speech.compare(screen == Screen.VOICE)
        voiceState = VoiceInputState.Preparing
        val request = ++generation
        voiceJob = viewModelScope.launch {
            try {
                val result = speech.transcribe(language, onListening = {
                    if (request == generation) voiceState = VoiceInputState.Listening()
                }, onPartial = { text ->
                    if (request == generation && voiceState is VoiceInputState.Listening) {
                        voiceState = voiceState.withProvisional(text)
                        previewText = (voiceState as? VoiceInputState.Listening)?.provisional.orEmpty()
                    }
                }, onProcessing = {
                    if (request == generation) voiceState = VoiceInputState.Processing
                })
                if (result.language != language || result.text.length > 1500) error("Invalid transcript")
                if (request != generation || screen !in listOf(Screen.VOICE, Screen.HOME) || practice != practicing) return@launch
                if (screen == Screen.HOME) {
                    val combined = listOf(transcript, result.text).filter { it.isNotBlank() }.joinToString("\n")
                    check(combined.length <= 1500) { "limit" }
                    updateTranscript(combined)
                    previewText = ""
                    voiceState = VoiceInputState.Idle
                    return@launch
                }
                val candidates = Batch.parse(result.text).map { it.candidate }
                voiceState = if (candidates.isEmpty() || candidates.any {
                    it.name.isBlank() || it.quantity == null || it.unit == null || it.mode == null || it.price == null
                }) VoiceInputState.NeedsCorrection(result) else VoiceInputState.Recognized(result)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (e: Exception) {
                if (request == generation) {
                    problem = when {
                        e is SecurityException -> "muted"
                        e.message?.contains("memory") == true -> "memory"
                        else -> e.message.orEmpty()
                    }
                    if (screen == Screen.HOME && previewText.isNotBlank() && problem != "limit") {
                        val recovery = listOf(transcript, previewText).filter { it.isNotBlank() }.joinToString("\n")
                        if (recovery.length <= 1500) {
                            problem = "partial"
                            updateTranscript(recovery)
                        }
                    }
                    previewText = ""
                    voiceState = VoiceInputState.Error
                }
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
