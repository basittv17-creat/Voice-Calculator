@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.awasigogera.voicecalculator.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.awasigogera.voicecalculator.BuildConfig
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.export.ExportFormat
import com.awasigogera.voicecalculator.voice.VoiceInputState

@Composable
fun CalculatorUi(
    model: BillViewModel,
    onMicrophone: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onShare: (ExportFormat) -> Unit,
    onPrint: () -> Unit
) {
    val settings = model.settings
    val language = settings.language
    val direction = if (language == Language.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbar = remember { SnackbarHostState() }
    var showVoiceGuide by rememberSaveable { mutableStateOf(false) }
    val notice = model.notice
    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(language.notice(notice))
            if (model.notice == notice) model.notice = null
        }
    }
    BackHandler(enabled = model.screen != Screen.HOME || model.busy) { model.back() }
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(colorScheme = calculatorColors) {
            if (!model.preferencesLoaded) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    if (model.recoveryFailed) ErrorText(language.notice(Notice.IO_ERROR)) else CircularProgressIndicator()
                }
                return@MaterialTheme
            }
            val voiceState = model.voiceState
            if (voiceState !is VoiceInputState.Listening && voiceState != VoiceInputState.Preparing &&
                voiceState != VoiceInputState.Processing && voiceState != VoiceInputState.RequestingPermission) {
                VoiceGuide(language, { model.writeSettings(settings.copy(language = it)) }, showVoiceGuide,
                    onPractice = model::beginPractice) { showVoiceGuide = false }
            }
            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = { if (model.screen == Screen.HOME) VoiceBar(model) { showVoiceGuide = true } else CalculatorTopBar(model, onShare) },
                bottomBar = {
                    if (model.screen == Screen.HOME) VoiceControls(model, onMicrophone)
                    else if (model.screen in listOf(Screen.HISTORY, Screen.SETTINGS)) {
                        CalculatorNavigation(model.screen, language, model::open)
                    }
                }
            ) { insets ->
                Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding()) {
                    when (model.screen) {
                        Screen.HOME -> TranscriptSheet(model)
                        Screen.BILL_EDIT -> BillEditor(model)
                        Screen.ITEM -> key(model.editor) { EditItem(model) }
                        Screen.CHECKOUT -> Checkout(model, onExport, onShare, onPrint)
                        Screen.HISTORY -> History(model)
                        Screen.SAVED -> model.selected?.let { SavedBill(model, it, onExport, onShare, onPrint) }
                        Screen.SETTINGS -> Preferences(model) { showVoiceGuide = true }
                        Screen.VOICE -> VoiceScreen(model, onMicrophone) { showVoiceGuide = true }
                    }
                }
            }
        }
    }
}

internal fun screenTitle(screen: Screen, language: Language) = when (screen) {
    Screen.HOME -> "Voice Calculator — " + language.text(Label.APP_SUBTITLE)
    Screen.BILL_EDIT -> language.text(Label.NEW_BILL)
    Screen.ITEM -> language.text(Label.ITEM_DETAILS)
    Screen.CHECKOUT -> language.text(Label.BILL_SUMMARY)
    Screen.HISTORY -> language.text(Label.BILL_HISTORY)
    Screen.SAVED -> language.text(Label.SAVED_BILL)
    Screen.SETTINGS -> language.text(Label.SETTINGS)
    Screen.VOICE -> language.text(Label.VOICE)
}

@Composable
private fun Home(model: BillViewModel, onMicrophone: () -> Unit) {
    val settings = model.settings
    val language = settings.language
    val draft = model.draft
    var remove by remember { mutableStateOf<Item?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { VoiceInputButton(model, onMicrophone) }
        item { Suggestions(model) }
        if (model.canUndo) item { UndoButton(model) }
        if (model.pending.isNotEmpty()) item {
            OutlinedButton(onClick = { model.open(Screen.VOICE) }) {
                Text(language.pick("زیر جائزہ آئٹمز", "लंबित सामान") + " " + model.pending.size)
            }
        }
        billItemsTable(draft, settings, editable = true, edit = { model.editItem(it) },
            duplicate = model::duplicateItem, remove = { remove = it })
        item {
            Actions {
                OutlinedButton(onClick = { model.editItem() }) { Text(language.text(Label.ADD_ITEM)) }
                OutlinedButton(onClick = { model.open(Screen.BILL_EDIT) }) {
                    Text(if (draft.savedId == null && draft.items.isEmpty()) screenTitle(Screen.BILL_EDIT, language)
                        else language.text(Label.EDIT_BILL))
                }
            }
        }
        item {
            SummaryLine(language.text(Label.SUBTOTAL), settings.amount(model.subtotal, draft.currency))
            Spacer(Modifier.height(8.dp))
            GrandTotalCard(language.text(Label.TOTAL_AMOUNT),
                model.calculation.getOrNull()?.grandTotal, settings, draft.currency)
            Spacer(Modifier.height(8.dp))
            Button(onClick = model::checkout, enabled = draft.items.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text(screenTitle(Screen.CHECKOUT, language))
            }
        }
        if (draft.items.isNotEmpty()) item { QuantitySummary(draft, settings) }
    }
    RemoveItemDialog(remove, model) { remove = null }
}

@Composable
private fun BillEditor(model: BillViewModel) {
    val draft = model.draft
    val settings = model.settings
    val language = settings.language
    var confirmNew by rememberSaveable { mutableStateOf(false) }
    var remove by remember { mutableStateOf<Item?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        model.draftNumber?.let { number -> item { Text(number) } }
        item { Suggestions(model) }
        billItemsTable(draft, settings, editable = true, edit = { model.editItem(it) },
            duplicate = model::duplicateItem, remove = { remove = it })
        item {
            OutlinedButton(onClick = { model.editItem() }, modifier = Modifier.fillMaxWidth()) {
                Text(language.text(Label.ADD_ITEM))
            }
        }
        item {
            Panel {
                SummaryLine(language.text(Label.SUBTOTAL), settings.amount(model.subtotal, draft.currency))
                DiscountMode(model)
                Field(draft.discount, { model.updateDraft(draft.copy(discount = it)) },
                    language.text(Label.DISCOUNT), moneyInput = true, limit = 16, enabled = !model.busy)
                val problem = model.calculation.exceptionOrNull() as? InvalidBill
                if (problem != null) ErrorText(language.billProblem(problem.problem))
            }
        }
        item {
            GrandTotalCard(language.text(Label.FINAL_AMOUNT), model.calculation.getOrNull()?.grandTotal,
                settings, draft.currency)
        }
        if (draft.items.isNotEmpty()) item { QuantitySummary(draft, settings) }
        item {
            Button(onClick = model::checkout, enabled = draft.items.isNotEmpty() && !model.busy,
                modifier = Modifier.fillMaxWidth()) {
                Text(screenTitle(Screen.CHECKOUT, language))
            }
            if (draft.items.isNotEmpty() || model.hasUnsavedDraft || draft.savedId != null) {
                TextButton(onClick = { if (model.hasUnsavedDraft) confirmNew = true else model.newBill() }) {
                    Text(language.text(Label.START_SEPARATE_BILL))
                }
            }
        }
    }
    if (confirmNew) Confirm(language, language.text(Label.CONFIRM_NEW_BILL),
        { confirmNew = false }) {
        confirmNew = false
        model.newBill()
    }
    RemoveItemDialog(remove, model) { remove = null }
}

@Composable
private fun RemoveItemDialog(item: Item?, model: BillViewModel, dismiss: () -> Unit) {
    val language = model.settings.language
    if (item != null) {
        Confirm(language, language.text(Label.CONFIRM_REMOVE_ITEM), dismiss) {
            model.removeItem(item)
            dismiss()
        }
    }
}

@Composable
private fun Checkout(
    model: BillViewModel, onExport: (ExportFormat) -> Unit, onShare: (ExportFormat) -> Unit, onPrint: () -> Unit
) {
    val draft = model.draft
    val settings = model.settings
    val language = settings.language
    val summary = model.calculation.getOrNull()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            ReceiptHeading(language, model.draftNumber ?: language.text(Label.DRAFT), model.draftDate)
        }
        billItemsTable(draft, settings)
        item {
            Panel {
                DiscountMode(model)
                Field(draft.discount, { model.updateDraft(draft.copy(discount = it)) },
                    language.text(Label.DISCOUNT), moneyInput = true, limit = 16, enabled = !model.busy)
                Field(draft.received, { model.updateDraft(draft.copy(received = it)) },
                    language.text(Label.RECEIVED), moneyInput = true, limit = 16, enabled = !model.busy)
                val problem = model.calculation.exceptionOrNull() as? InvalidBill
                if (problem != null) ErrorText(language.billProblem(problem.problem))
                Field(draft.customer, { model.updateDraft(draft.copy(customer = it)) },
                    language.text(Label.OPTIONAL_CUSTOMER), limit = 100, enabled = !model.busy)
                Field(draft.notes, { model.updateDraft(draft.copy(notes = it)) },
                    language.text(Label.OPTIONAL_NOTES), limit = 600, lines = 4, enabled = !model.busy)
            }
        }
        if (summary != null) item { TotalsPanel(summary, settings, draft.currency) }
        item {
            Actions {
                Button(onClick = { model.save() }, enabled = model.canSave) {
                    Text(language.text(Label.SAVE))
                }
                Button(onClick = { onExport(ExportFormat.PDF) }, enabled = model.canExport) { Text("PDF") }
                Button(onClick = { onShare(ExportFormat.PDF) }, enabled = model.canExport) {
                    Text(language.text(Label.SHARE))
                }
            }
            ExportActions(language, model.canExport, onExport, onShare, onPrint, primaryActionsShown = true)
        }
    }
}

@Composable
private fun ReceiptHeading(language: Language, number: String, date: String) {
    Panel {
        Section(language.text(Label.RECEIPT))
        SummaryLine(language.text(Label.BILL_NUMBER), number)
        SummaryLine(language.text(Label.DATE), date)
    }
}

@Composable
private fun History(model: BillViewModel) {
    val settings = model.settings
    val language = settings.language
    var search by rememberSaveable { mutableStateOf("") }
    val matches = remember(model.history, search) {
        val terms = normalizeDigits(search.trim()).split(Regex("\\s+")).filter(String::isNotEmpty)
        model.history.filter { bill ->
            val values = listOf(bill.number, bill.draft.customer, billDate(bill.createdAt)) + bill.draft.items.map(Item::name)
            terms.all { term -> values.any { normalizeDigits(it).contains(term, ignoreCase = true) } }
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Field(search, { search = it }, language.text(Label.HISTORY_SEARCH))
            Text(language.text(Label.SEARCH_DATE_FORMAT))
        }
        item { DailyTotals(model) }
        if (model.historyFailed) item { ErrorText(language.notice(Notice.IO_ERROR)) }
        if (!model.historyLoaded && !model.historyFailed) item { CircularProgressIndicator() }
        if (model.historyLoaded && matches.isEmpty()) item {
            Text(language.text(Label.NO_BILLS))
        }
        items(matches, key = { it.id }) { bill ->
            Card(onClick = { model.showSaved(bill) }, modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = mint)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(bill.number, style = MaterialTheme.typography.titleSmall)
                    Text(billDate(bill.createdAt))
                    if (bill.draft.customer.isNotBlank()) Text(bill.draft.customer)
                    Text(settings.amount(bill.totals.grandTotal, bill.draft.currency),
                        style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun SavedBill(
    model: BillViewModel, bill: Bill, onExport: (ExportFormat) -> Unit,
    onShare: (ExportFormat) -> Unit, onPrint: () -> Unit
) {
    val settings = model.settings
    val language = settings.language
    var confirm by rememberSaveable(bill.id) { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ReceiptHeading(language, bill.number, billDate(bill.createdAt))
            if (bill.updatedAt != bill.createdAt || bill.draft.customer.isNotBlank() || bill.draft.notes.isNotBlank()) Panel {
                if (bill.updatedAt != bill.createdAt) {
                    Text(language.text(Label.LAST_UPDATED) + "  " + billDate(bill.updatedAt))
                }
                if (bill.draft.customer.isNotBlank()) Text(bill.draft.customer)
                if (bill.draft.notes.isNotBlank()) Text(bill.draft.notes)
            }
        }
        billItemsTable(bill.draft, settings)
        item { TotalsPanel(bill.totals, settings, bill.draft.currency) }
        item { QuantitySummary(bill.draft, settings) }
        item {
            Actions {
                OutlinedButton(enabled = !model.busy, onClick = {
                    if (model.hasUnsavedDraft) confirm = "edit" else model.editBill(bill)
                }) { Text(language.text(Label.EDIT_BILL)) }
                OutlinedButton(enabled = !model.busy, onClick = {
                    if (model.hasUnsavedDraft) confirm = "duplicate" else model.duplicateBill(bill)
                }) { Text(language.text(Label.DUPLICATE_BILL)) }
                TextButton(enabled = !model.busy, onClick = { confirm = "delete" }) {
                    Text(language.text(Label.DELETE_BILL))
                }
            }
            ExportActions(language, model.canExport, onExport, onShare, onPrint)
        }
    }
    if (confirm.isNotEmpty()) {
        val prompt = if (confirm == "delete") language.text(Label.CONFIRM_DELETE_BILL)
            else language.text(Label.CONFIRM_DISCARD_DRAFT)
        Confirm(language, prompt, { confirm = "" }) {
            when (confirm) {
                "edit" -> model.editBill(bill)
                "duplicate" -> model.duplicateBill(bill)
                "delete" -> model.delete(bill)
            }
            confirm = ""
        }
    }
}

@Composable
private fun Preferences(model: BillViewModel, onGuide: () -> Unit) {
    val settings = model.settings
    val language = settings.language
    Form {
        Field(model.shop, model::updateShop, language.pick("دکان کا نام، رابطہ اور پتہ", "दुकान का नाम, संपर्क और पता"), limit = 300, lines = 3)
        BackupControls(model)
        Section(language.text(Label.LANGUAGE))
        Languages(settings, !model.busy) { model.writeSettings(settings.copy(language = it)) }
        Section(language.text(Label.DEFAULT_CURRENCY))
        Actions {
            Currency.entries.forEach { currency ->
                FilterChip(selected = settings.currency == currency, enabled = !model.busy,
                    onClick = { model.writeSettings(settings.copy(currency = currency)) }, label = { Text(currency.name) })
            }
        }
        Section(language.text(Label.DIGIT_STYLE))
        Actions {
            FilterChip(settings.digits == Digits.LATIN, { model.writeSettings(settings.copy(digits = Digits.LATIN)) },
                { Text("0123") }, enabled = !model.busy)
            FilterChip(settings.digits == Digits.NATIVE, { model.writeSettings(settings.copy(digits = Digits.NATIVE)) },
                { Text(language.text(Label.NATIVE_DIGITS)) }, enabled = !model.busy)
        }
        Section(language.text(Label.SPEECH_MODEL))
        val speechStates by model.speech.modelStates.collectAsState()
        Language.entries.forEach { option ->
            val status = speechStates[option] ?: SpeechModelStatus.UNAVAILABLE
            val name = option.pick("اردو", "हिन्दी")
            Text("$name · " + option.modelStatus(status))
        }
        OutlinedButton(onClick = { model.open(Screen.VOICE) }) {
            Text(language.text(Label.VOICE_TEST))
        }
        OutlinedButton(onClick = onGuide, enabled = !model.busy) {
            Text(language.pick("صوتی رہنمائی اور پریکٹس", "आवाज़ के निर्देश और अभ्यास"))
        }
        Section(language.text(Label.PRIVACY))
        Text(language.text(Label.PRIVACY_STORAGE))
        Text(language.text(Label.PRIVACY_VOICE))
        Text(language.text(Label.VERSION) + " " + BuildConfig.VERSION_NAME)
    }
}

@Composable
private fun Languages(settings: Settings, enabled: Boolean, select: (Language) -> Unit) {
    Actions {
        FilterChip(settings.language == Language.URDU, { select(Language.URDU) }, { Text("اردو") }, enabled = enabled)
        FilterChip(settings.language == Language.HINDI, { select(Language.HINDI) }, { Text("हिन्दी") }, enabled = enabled)
    }
}

@Composable
private fun QuantitySummary(draft: Draft, settings: Settings) {
    val language = settings.language
    Panel {
        Section(language.text(Label.UNIT_SUMMARY))
        quantitySummaries(draft.items).forEach { (unit, quantity) ->
            Text(settings.number(quantity, trim = true) + " " +
                if (unit.first == UnitType.OTHER) unit.second else unit.first.label(language))
        }
    }
}

@Composable
private fun TotalsPanel(totals: Totals, settings: Settings, currency: Currency) {
    val language = settings.language
    Panel {
        SummaryLine(language.text(Label.SUBTOTAL), settings.amount(totals.subtotal, currency))
        SummaryLine(language.text(Label.DISCOUNT), settings.amount(totals.discount, currency))
        GrandTotalCard(language.text(Label.GRAND_TOTAL), totals.grandTotal, settings, currency)
        SummaryLine(language.text(Label.RECEIVED), settings.amount(totals.received, currency))
        SummaryLine(language.balance(totals.direction), settings.amount(totals.balance, currency))
    }
    ReceiptEdge()
}

@Composable
private fun ExportActions(
    language: Language, enabled: Boolean, onExport: (ExportFormat) -> Unit,
    onShare: (ExportFormat) -> Unit, onPrint: () -> Unit, primaryActionsShown: Boolean = false
) {
    var shareMenu by remember { mutableStateOf(false) }
    Section(language.text(Label.EXPORT_TITLE))
    Actions {
        ExportFormat.entries.filter { !primaryActionsShown || it != ExportFormat.PDF }.forEach { format ->
            OutlinedButton(onClick = { onExport(format) }, enabled = enabled) {
                Text(language.text(Label.SAVE) + " " + format.name)
            }
        }
        OutlinedButton(onClick = onPrint, enabled = enabled) { Text(language.text(Label.PRINT)) }
        Box {
            OutlinedButton(onClick = { shareMenu = true }, enabled = enabled) { Text(if (primaryActionsShown) language.text(Label.SHARE_OTHER)
                    else language.text(Label.SHARE))
            }
            DropdownMenu(expanded = shareMenu, onDismissRequest = { shareMenu = false }) {
                ExportFormat.entries.filter { !primaryActionsShown || it != ExportFormat.PDF }.forEach { format ->
                    DropdownMenuItem(text = { Text(format.name) }, onClick = {
                        shareMenu = false
                        onShare(format)
                    })
                }
            }
        }
    }
}

@Composable
internal fun Form(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
internal fun Panel(color: Color = Color.White, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = color)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun Actions(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content)
}

@Composable
internal fun Section(title: String) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun Field(
    value: String, change: (String) -> Unit, label: String,
    moneyInput: Boolean = false, limit: Int = 150, lines: Int = 1, enabled: Boolean = true,
    error: Boolean = false
) {
    OutlinedTextField(value = value, onValueChange = { change(it.take(limit)) },
        label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = lines == 1, maxLines = lines,
        enabled = enabled, isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = if (moneyInput) KeyboardType.Decimal else KeyboardType.Text))
}

@Composable
internal fun ErrorText(message: String) {
    Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun Confirm(language: Language, title: String, dismiss: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) },
        confirmButton = { TextButton(onClick = accept) { Text(language.text(Label.CONFIRM)) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(language.text(Label.CANCEL)) } })
}
