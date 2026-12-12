@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.awasigogera.voicecalculator.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.Candidate
import java.math.BigDecimal

internal object PracticeReview {
    fun sample(language: Language) = language.pick(
        "ٹماٹر ایک کلو کل قیمت چار سو روپے\nچینی ایک کلو کل قیمت دو سو روپے",
        "टमाटर एक किलो कुल कीमत चार सौ रुपये\nचीनी एक किलो कुल कीमत दो सौ रुपये"
    )
    fun expectedMatch(rows: List<Item>): Boolean {
        if (rows.size != 2) return false
        fun matches(item: Item, names: Set<String>, amount: String) =
            item.name.lowercase(java.util.Locale.ROOT) in names &&
                item.unit == UnitType.KG && item.quantity.compareTo(BigDecimal.ONE) == 0 &&
                item.mode == PriceMode.LINE_TOTAL && item.price.compareTo(BigDecimal(amount)) == 0
        return rows.count { matches(it, setOf("ٹماٹر", "टमाटर", "tomato"), "400") } == 1 &&
            rows.count { matches(it, setOf("چینی", "चीनी", "sugar"), "200") } == 1
    }
}

private data class PracticeFields(val name: String, val quantity: String, val unit: UnitType?, val mode: PriceMode?, val amount: String) {
    fun item(index: Int): Item? {
        val q = decimal(quantity, 6)?.takeIf { it.signum() > 0 } ?: return null
        val p = decimal(amount, 2) ?: return null
        val u = unit?.takeUnless { it == UnitType.OTHER } ?: return null
        val m = mode ?: return null
        if (name.isBlank() || name.trim().length > 100) return null
        return Item(id = "practice-$index", name = name.trim(), quantity = q, unit = u, mode = m, price = p)
    }
}

@Composable
internal fun PracticeResult(language: Language, candidates: List<Candidate>) {
    var fields by remember(candidates) { mutableStateOf(candidates.map {
        PracticeFields(it.name, it.quantity?.toPlainString().orEmpty(), it.unit, it.mode,
            it.price?.takeUnless { _ -> it.rateUnit?.let { rate -> rate != it.unit } == true || it.mentionedCurrency != null && it.mentionedCurrency != Currency.PKR }?.toPlainString().orEmpty())
    }) }
    var confirmed by remember(candidates) { mutableStateOf(false) }
    fun edit(index: Int, change: (PracticeFields) -> PracticeFields) {
        fields = fields.mapIndexed { i, row -> if (i == index) change(row) else row }
        confirmed = false
    }
    val rows = fields.mapIndexedNotNull { i, row -> row.item(i) }
    fields.forEachIndexed { i, row ->
        key(i) {
            Panel {
                Text(candidates[i].phrase)
                if (candidates[i].conflictingMarkers) ErrorText(language.pick("اصل الفاظ میں تضاد ہے؛ تمام خانے چیک کریں۔", "मूल शब्दों में विरोध है; सभी खाने जाँचें।"))
                Field(row.name, { value -> edit(i) { it.copy(name = value) } }, language.text(Label.ITEM_NAME), limit = 100)
                Field(row.quantity, { value -> edit(i) { it.copy(quantity = value) } }, language.text(Label.QUANTITY), moneyInput = true, limit = 20)
                Actions {
                    UnitType.entries.filter { it != UnitType.OTHER }.forEach { choice ->
                        FilterChip(row.unit == choice, { edit(i) { it.copy(unit = choice) } }, { Text(choice.label(language)) })
                    }
                }
                Field(row.amount, { value -> edit(i) { it.copy(amount = value) } }, language.text(Label.PRICE) + " (PKR)", moneyInput = true, limit = 17)
                Actions {
                    PriceMode.entries.forEach { choice ->
                        FilterChip(row.mode == choice, { edit(i) { it.copy(mode = choice) } }, {
                            Text(language.text(if (choice == PriceMode.PER_UNIT) Label.UNIT_PRICE else Label.LINE_PRICE))
                        })
                    }
                }
                row.item(i)?.let { Text(language.text(Label.ITEM_TOTAL) + ": " + it.lineTotal(Currency.PKR).toPlainString()) }
            }
        }
    }
    val allValid = fields.isNotEmpty() && rows.size == fields.size
    Text(language.pick("متوقع رقم: 600 روپے", "अपेक्षित रकम: 600 रुपये"))
    if (allValid) {
        Text(language.pick("آپ کا حساب: ", "आपका हिसाब: ") + subtotal(Draft(items = rows)).toPlainString() + " PKR")
        if (rows.all { it.unit == UnitType.KG }) Text(language.pick("کل وزن: ", "कुल वजन: ") + rows.fold(BigDecimal.ZERO) { sum, row -> sum + row.quantity }.toPlainString() + " kg")
    } else ErrorText(language.pick("تمام آئٹمز کے خانے مکمل کریں۔", "सभी वस्तुओं के खाने पूरे करें।"))
    Button(enabled = allValid, onClick = { confirmed = true }) {
        Text(language.pick("مقدار اور قیمت کی تصدیق کریں", "मात्रा और कीमत की पुष्टि करें"))
    }
    if (confirmed && allValid) {
        if (PracticeReview.expectedMatch(rows)) Text(language.pick("درست! دونوں آئٹمز اور حساب درست ہیں۔ اصل بل تبدیل نہیں ہوا۔", "सही! दोनों वस्तुएँ और हिसाब सही हैं। वास्तविक बिल नहीं बदला।"))
        else ErrorText(language.pick("ابھی نمونے سے فرق ہے۔ نام، مقدار، قیمت اور قیمت کی قسم دوبارہ چیک کریں۔", "अभी नमूने से अंतर है। नाम, मात्रा, कीमत और कीमत का प्रकार फिर जाँचें।"))
    }
}
