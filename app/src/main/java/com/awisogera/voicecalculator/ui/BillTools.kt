@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.awasigogera.voicecalculator.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.awasigogera.voicecalculator.data.HistoryBackup
import com.awasigogera.voicecalculator.domain.*
import kotlinx.coroutines.*
import java.util.UUID

@Composable
internal fun DiscountMode(model: BillViewModel) {
    val d = model.draft
    val lang = model.settings.language
    Actions {
        listOf(false, true).forEach { percent ->
            FilterChip(d.percent == percent, onClick = {
                if (d.percent != percent) model.updateDraft(d.copy(percent = percent, discount = ""))
            }, label = { Text(if (percent) "%" else lang.text(Label.DISCOUNT) + " " + d.currency.name) })
        }
    }
}

@Composable
internal fun Suggestions(model: BillViewModel) {
    val lang = model.settings.language
    var expanded by remember { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }) {
        Text(lang.pick("حالیہ اور پسندیدہ آئٹمز", "हाल के और पसंदीदा सामान"))
    }
    if (!expanded) return
    var query by remember { mutableStateOf("") }
    Field(query, { query = it }, lang.text(Label.ITEM_NAME))
    val recent = model.history.filter { it.draft.currency == model.draft.currency }.flatMap { it.draft.items }
    val options = (model.favorites.filter { fav -> recent.any { it.id == fav.id } } + recent)
        .distinctBy { it.name }.filter { it.name.contains(query, ignoreCase = true) }.take(12)
    options.forEach { item ->
        Text(item.name + " · " + lang.pick("پچھلی قیمت ", "पिछली कीमत ") +
            model.settings.amount(item.price, model.draft.currency) + " · " +
            if (item.mode == PriceMode.PER_UNIT) "/" + item.rateUnit.label(lang) else lang.text(Label.LINE_PRICE))
        Actions {
            TextButton(onClick = { model.editItem(item.copy(id = UUID.randomUUID().toString(), originalPhrase = null)) }) {
                Text(lang.text(Label.OPEN_CANDIDATE))
            }
            FilterChip(model.favorites.any { it.name == item.name }, { model.favorite(item) },
                { Text(lang.pick("پسندیدہ", "पसंदीदा")) })
        }
    }
}

@Composable
internal fun DailyTotals(model: BillViewModel) {
    val settings = model.settings
    val lang = settings.language
    var day by remember { mutableStateOf(billDate(System.currentTimeMillis()).take(10)) }
    Field(day, { day = it }, lang.text(Label.DATE), limit = 10)
    model.history.filter { billDate(it.createdAt).startsWith(day) && day.length == 10 }
        .groupBy { it.draft.currency }.forEach { (currency, bills) ->
            Panel {
                Section(lang.text(Label.GRAND_TOTAL) + " " + settings.amount(bills.sumOf { it.totals.grandTotal }, currency))
                SummaryLine(lang.text(Label.RECEIVED), settings.amount(bills.sumOf { it.totals.received }, currency))
                for (direction in listOf(BalanceDirection.DUE, BalanceDirection.CHANGE)) {
                    SummaryLine(lang.balance(direction), settings.amount(bills.filter { it.totals.direction == direction }
                        .sumOf { it.totals.balance }, currency))
                }
            }
        }
}

@Composable
internal fun BackupControls(model: BillViewModel) {
    val lang = model.settings.language
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    fun launch(action: suspend () -> Unit) {
        working = true
        scope.launch {
            try { action() }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { model.notice = Notice.IO_ERROR }
            finally { working = false }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) launch {
            val backup = model.backupHistory()
            withContext(Dispatchers.IO) {
                requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { backup.write(it) }
            }
            model.notice = Notice.EXPORTED
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launch {
            val backup = withContext(Dispatchers.IO) {
                requireNotNull(context.contentResolver.openInputStream(uri)).use { HistoryBackup.read(it) }
            }
            model.previewBackup(backup)
        }
    }
    Section(lang.pick("محفوظ بلوں کا مقامی بیک اپ", "सहेजे बिलों का स्थानीय बैकअप"))
    Actions {
        OutlinedButton(onClick = { save.launch("voice-calculator-history.json") }, enabled = !working) {
            Text(lang.text(Label.SAVE))
        }
        OutlinedButton(onClick = { load.launch(arrayOf("application/json", "text/plain")) },
            enabled = !working && model.draft.savedId == null) { Text(lang.pick("بحال کریں", "बहाल करें")) }
    }
    val preview = model.importPreview ?: return
    var replace by remember(preview) { mutableStateOf(false) }
    AlertDialog(onDismissRequest = { model.previewBackup(null) },
        title = { Text(lang.text(Label.BILLS) + " · " + preview.bills.size) },
        text = { ColumnForBackup(preview, model, replace) { replace = it } },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { model.restoreHistory(replace) }) {
            Text(lang.text(Label.CONFIRM))
        } },
        dismissButton = { TextButton(onClick = { model.previewBackup(null) }) { Text(lang.text(Label.CANCEL)) } })
}

@Composable
private fun ColumnForBackup(preview: HistoryBackup, model: BillViewModel, replace: Boolean, change: (Boolean) -> Unit) {
    val lang = model.settings.language
    androidx.compose.foundation.layout.Column {
        Text(preview.bills.take(3).joinToString { it.bill.number })
        Text(lang.pick("ضم کرنے سے موجودہ بل محفوظ رہیں گے۔ تبدیل کرنے سے پوری موجودہ ہسٹری ہٹ جائے گی۔",
            "मिलाने पर मौजूदा बिल रहेंगे। बदलने पर पूरा मौजूदा इतिहास हट जाएगा।"))
        FilterChip(!replace, { change(false) }, { Text(lang.pick("ضم کریں", "मिलाएँ")) })
        FilterChip(replace, { change(true) }, { Text(lang.pick("پوری ہسٹری تبدیل کریں", "पूरा इतिहास बदलें")) })
    }
}
