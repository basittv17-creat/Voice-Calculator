@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.awasigogera.voicecalculator.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.*

@Composable
internal fun UndoButton(model: BillViewModel) {
    TextButton(onClick = model::undoAddition) {
        Text(model.settings.language.pick("آخری اضافہ واپس لیں", "पिछला जोड़ वापस लें"))
    }
}

@Composable
internal fun BatchReview(model: BillViewModel) {
    val settings = model.settings
    val lang = settings.language
    val rows = model.pending
    val currency = model.draft.currency
    if (rows.isNotEmpty()) {
        Section(lang.pick("صرف مبہم قیمتوں کے لیے", "केवल अस्पष्ट कीमतों के लिए"))
        Actions {
            PriceMode.entries.forEach { mode ->
                OutlinedButton(onClick = { model.chooseAll(mode) }) {
                    Text(lang.text(if (mode == PriceMode.PER_UNIT) Label.UNIT_PRICE else Label.LINE_PRICE))
                }
            }
        }
    }
    rows.forEachIndexed { index, row ->
        key(row.id) {
            val valid = row.item(currency)
            val candidate = row.candidate
            Panel {
                Text(row.raw)
                Field(row.text, { value ->
                    model.revise(row, listOf(row.copy(text = value, correction = null, choice = null, selected = false)))
                }, lang.pick("درست کریں، تقسیم کے لیے نئی سطر", "सुधारें, बाँटने के लिए नई पंक्ति"), limit = 1500, lines = 4)
                if (candidate.mode == null && row.correction == null) Actions {
                    PriceMode.entries.forEach { mode ->
                        val alternative = row.item(currency, mode)
                        if (alternative != null) FilterChip(row.choice == mode, {
                            model.revise(row, listOf(row.decide(mode)))
                        }, {
                            Text(lang.text(if (mode == PriceMode.PER_UNIT) Label.UNIT_PRICE else Label.LINE_PRICE) +
                                " " + settings.amount(alternative.lineTotal(currency), currency))
                        })
                    }
                }
                if (valid == null) ErrorText(lang.text(Label.REVIEW_WARNING))
                else {
                    Text(valid.name + " · " + settings.number(valid.quantity) + " " + valid.unitLabel(lang) +
                        " · " + settings.amount(valid.price, currency) +
                        if (valid.mode == PriceMode.PER_UNIT) "/" + valid.rateUnit.label(lang) else " " + lang.text(Label.LINE_PRICE))
                    FilterChip(row.selected, { model.revise(row, listOf(row.copy(selected = !row.selected))) },
                        { Text(lang.pick("منتخب کریں", "चुनें") + " " + settings.amount(valid.lineTotal(currency), currency)) })
                }
                Actions {
                    TextButton(onClick = { model.reviewRow(row) }) { Text(lang.text(Label.EDIT)) }
                    TextButton(onClick = { model.revise(row, emptyList()) }) { Text(lang.text(Label.DELETE)) }
                    if (row.text.lines().count { it.isNotBlank() } > 1) TextButton(onClick = {
                        val parts = Batch.parse(row.text)
                        if (parts.size > 1) model.revise(row, parts.map {
                            it.copy(raw = row.raw, start = row.start, end = row.end)
                        })
                    }) { Text(lang.pick("تقسیم", "बाँटें")) }
                    val next = rows.getOrNull(index + 1)
                    if (next != null && row.text.length + next.text.length < 1500) TextButton(onClick = {
                        val combinedRaw = if (row.raw == next.raw && row.start == next.start &&
                            row.end == next.end) row.raw else row.raw + "\n" + next.raw
                        model.revise(row, listOf(ReviewRow(row.id, 0, combinedRaw.length,
                            combinedRaw, row.text + " " + next.text)), 2)
                    }) { Text(lang.pick("اگلی سے ملائیں", "अगली से मिलाएँ")) }
                }
            }
        }
    }
    val selectedItems = rows.filter { it.selected }.mapNotNull { it.item(currency) }
    if (selectedItems.isNotEmpty()) {
        Text(lang.pick("منتخب رقم", "चुनी राशि") + " " +
            settings.amount(selectedItems.sumOf { it.lineTotal(currency) }, currency))
    }
    val preview = Batch.apply(model.draft, rows).first
    if (rows.isNotEmpty()) {
        Text(lang.text(Label.SUBTOTAL) + " " + settings.amount(subtotal(preview), currency))
        Button(onClick = model::confirmRows, enabled = !model.staleCalculation && preview != model.draft) {
            Text(lang.pick("منتخب قطاریں بل میں شامل کریں", "चुनी पंक्तियाँ बिल में जोड़ें"))
        }
    }
    if (model.canUndo) UndoButton(model)
}
