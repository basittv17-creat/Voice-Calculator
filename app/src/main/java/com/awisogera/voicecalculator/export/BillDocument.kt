package com.awasigogera.voicecalculator.export

import com.awasigogera.voicecalculator.domain.*
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal sealed interface Cell {
    data class Text(val value: String) : Cell
    data class Number(val value: BigDecimal) : Cell
}

data class BillDocument(
    val draft: Draft,
    val totals: Totals,
    val language: Language,
    val number: String,
    val timestamp: Long
) {
    val fileName get() = if (number.startsWith("VC-")) number else "Voice-Calculator-Draft"

    private fun label(urdu: String, hindi: String) = if (language == Language.URDU) urdu else hindi

    val title = "Voice Calculator — " + label("بول کر حساب", "बोलकर हिसाब")
    val date: String = SimpleDateFormat("yyyy-MM-dd HH:mm Z", Locale.ROOT).format(Date(timestamp))
    val metadata = listOf(
        label("دکان", "दुकान") to draft.shop,
        label("بل نمبر", "बिल नंबर") to number,
        label("تاریخ", "दिनांक") to date,
        label("کرنسی", "मुद्रा") to draft.currency.name,
        label("گاہک", "ग्राहक") to draft.customer,
        label("نوٹس", "नोट्स") to draft.notes
    ).filter { it.second.isNotBlank() }
    val headings = listOf(
        label("آئٹم", "सामान"), label("مقدار", "मात्रा"), label("اکائی", "इकाई"),
        label("فی اکائی قیمت", "प्रति इकाई कीमत"), label("کل قیمت", "कुल कीमत")
    )
    val summary = listOf(
        label("ذیلی کل", "उप-योग") to totals.subtotal,
        label("رعایت", "छूट") to totals.discount,
        label("حتمی کل", "कुल देय") to totals.grandTotal,
        label("وصول شدہ", "प्राप्त राशि") to totals.received,
        when (totals.direction) {
            BalanceDirection.DUE -> label("بقیہ واجب الادا", "बकाया")
            BalanceDirection.CHANGE -> label("واپس کرنے کی رقم", "वापसी की राशि")
            BalanceDirection.EXACT -> label("بقایا (پورا ادا ہوا)", "बकाया (पूरा भुगतान)")
        } to totals.balance
    )

    internal val itemRows = draft.items.map { item ->
        val unit = item.unitLabel(language)
        val unitWithRate = if (item.mode == PriceMode.PER_UNIT && item.unit != item.rateUnit) {
            "$unit (" + label("فی ", "प्रति ") + item.rateUnit.label(language) + ")"
        } else unit
        listOf(
            Cell.Text(item.name), Cell.Number(item.quantity), Cell.Text(unitWithRate),
            if (item.mode == PriceMode.PER_UNIT) Cell.Number(item.price) else Cell.Text(""),
            Cell.Number(item.lineTotal(draft.currency))
        )
    }

    fun plainText() = sheetRows().joinToString("\n") { row ->
        row.joinToString(" · ") { cell -> when (cell) {
            is Cell.Text -> cell.value
            is Cell.Number -> cell.value.toPlainString()
        } }
    }

    internal fun sheetRows(): Sequence<List<Cell>> = sequence {
        yield(listOf(Cell.Text(title)))
        metadata.forEach { (key, value) -> yield(listOf(Cell.Text(key), Cell.Text(value))) }
        yield(emptyList())
        yield(headings.map { Cell.Text(it) })
        yieldAll(itemRows)
        yield(emptyList())
        summary.forEach { (key, value) -> yield(listOf(Cell.Text(key), Cell.Number(value))) }
    }
}
