package com.awasigogera.voicecalculator.voice

import com.awasigogera.voicecalculator.domain.Currency
import com.awasigogera.voicecalculator.domain.PriceMode
import com.awasigogera.voicecalculator.domain.UnitType
import com.awasigogera.voicecalculator.domain.normalizeDigits
import com.awasigogera.voicecalculator.domain.compatible
import java.math.BigDecimal
import java.text.Normalizer
import java.util.Locale

data class Candidate(
    val phrase: String,
    val name: String,
    val quantity: BigDecimal?,
    val unit: UnitType?,
    val mode: PriceMode?,
    val price: BigDecimal?,
    val conflictingMarkers: Boolean,
    val mentionedCurrency: Currency?,
    val rateUnit: UnitType? = null
)

object BillParser {
    private val tokensPattern = Regex("-?(?:[0-9]{1,3}(?:[,٬][0-9]{2,3})+|[0-9]+)(?:\\.[0-9]+)?|-?\\.[0-9]+|[\\p{L}\\p{M}]+|[₹₨$]")
    private val grouped = Regex("(?:[0-9]{1,3}(?:[,٬][0-9]{3})+|[0-9]{1,2}(?:[,٬][0-9]{2})+[,٬][0-9]{3})(?:\\.[0-9]+)?")
    private val numericRun = Regex("[0-9]+(?:[.,٬]+[0-9]+)+")
    private val unitWords = listOf(
        UnitType.KG to "کلو|کلوگرام|کلو گرام|كيلو|किलो|किलोग्राम|किलो ग्राम|kg|kgs|kilo|kilos|kilogram|kilograms",
        UnitType.G to "گرام|ग्राम|g|gm|gram|grams",
        UnitType.L to "لیٹر|لیٹرز|لٹر|लीटर|लिटर|l|liter|litre|liters|litres",
        UnitType.ML to "ملی لیٹر|ملی لیٹرز|ملی لٹر|मिली लीटर|मिलीलीटर|ml|milliliter|millilitre",
        UnitType.PIECE to "عدد|پیس|دانہ|नग|पीस|टुकड़ा|pc|pcs|piece|pieces",
        UnitType.DOZEN to "درجن|दर्जन|dozen",
        UnitType.PACKET to "پیکٹ|पैकेट|पैकेट्स|packet|packets|pack|packs",
        UnitType.BOX to "ڈبہ|ڈبے|डिब्बा|डिब्बे|box|boxes"
    ).flatMap { (unit, words) -> words.split('|').map { it.split(' ') to unit } }
        .sortedByDescending { it.first.size }
    private val markers = listOf(
        PriceMode.PER_UNIT to "بحساب|فی|فی یونٹ|ہر|کے حساب سے|प्रति|हर|per unit|per|each|unit price",
        PriceMode.LINE_TOTAL to "kul qeemat|kul keemat|kul|کل قیمت|کل رقم|مجموعی قیمت|کل|کُل|कुल कीमत|कुल क़ीमत|कुल दाम|कुल|line total|total price|total"
    ).flatMap { (mode, phrases) -> phrases.split('|').map { it.split(' ') to mode } }
        .sortedByDescending { it.first.size }
    private val negatives = setOf("نہیں", "نہی", "नहीं", "nahi", "not", "cancel", "noise", "منفی", "مائنس", "माइनस", "ऋणात्मक", "minus", "negative")
    private val explicitCurrencies = mapOf(
        "pkr" to Currency.PKR, "₨" to Currency.PKR,
        "inr" to Currency.INR, "₹" to Currency.INR,
        "usd" to Currency.USD, "$" to Currency.USD, "aed" to Currency.AED
    )
    private val currency = setOf("روپے", "روپیہ", "روپیے", "रुपये", "रुपए", "रुपया", "रूपये",
        "rupay", "rupaye", "rupe", "rs", "rupee", "rupees") + explicitCurrencies.keys

    fun parse(phrase: String): Candidate {
        val normalized = normalizeDigits(Normalizer.normalize(phrase, Normalizer.Form.NFC))
            .replace('−', '-').replace('–', '-').replace('－', '-')
            .replace(Regex("-\\s+(?=[0-9.])"), "-")
        val malformed = numericRun.findAll(normalized).any {
            !grouped.matches(it.value) && !it.value.matches(Regex("[0-9]+\\.[0-9]+"))
        } || Regex("[0-9]\\s*[/⁄]\\s*[0-9]").containsMatchIn(normalized)
        val grocery = Regex("(آٹا|چینی|گھی|چاول|دال|مکھن|آلو|گوشت|مصالحہ|پنیر)")
        val weighed = if (grocery.containsMatchIn(normalized)) normalized
            .replace(Regex("(?<!\\S)(ایک\\s+)?پاؤ(?!\\S|\\s+کلو)"), "250 گرام")
            .replace(Regex("(?<!\\S)دو\\s+250 گرام"), "500 گرام") else normalized
        val original = tokensPattern.findAll(weighed).map { it.value }.toList()
        val tokens = original.map { word ->
            word.lowercase(Locale.ROOT).replace('ي', 'ی').replace('ك', 'ک')
                .replace(",", "").replace("٬", "")
        }
        val markerSpans = mutableListOf<Triple<Int, Int, PriceMode>>()
        var cursor = 0
        while (cursor < tokens.size) {
            val marker = markers.firstOrNull { (words, _) -> tokens.matches(cursor, words) }
            if (marker == null) cursor++ else {
                markerSpans += Triple(cursor, cursor + marker.first.size, marker.second)
                cursor += marker.first.size
            }
        }
        val bare = tokens.indexOfFirst { it in setOf("قیمت", "कीमत", "قیمتیں", "price", "qeemat", "keemat", "بھاؤ", "भाव", "bhao", "rate", "ریٹ", "रेट") }
        val firstMarker = markerSpans.firstOrNull()?.first ?: bare.takeIf { it >= 0 } ?: tokens.size
        val unitSpans = tokens.indices.mapNotNull { index ->
            unitWords.firstOrNull { (words, _) -> tokens.matches(index, words) }
                ?.let { Triple(index, index + it.first.size, it.second) }
        }.filter { span ->
            // Compound units take precedence over a unit nested inside them.
            unitWords.none { (words, _) ->
                words.size > span.second - span.first &&
                    (maxOf(0, span.first - words.size + 1)..span.first).any { start ->
                        start + words.size >= span.second && tokens.matches(start, words)
                    }
            }
        }
        val numbers = mutableListOf<Pair<Int, SpokenNumber>>()
        cursor = 0
        while (cursor < tokens.size) {
            val number = NumberWords.read(tokens, cursor)
            if (number == null) cursor++ else {
                numbers += cursor to number
                cursor = number.end
            }
        }
        val itemUnits = unitSpans.filter { it.first < firstMarker }
        val adjacentUnit = itemUnits.firstNotNullOfOrNull { unit ->
            val quantity = numbers.firstOrNull { it.second.end == unit.first }
                ?: numbers.firstOrNull { it.first == unit.second && tokens.getOrNull(it.second.end) !in currency }
            quantity?.let { unit to it }
        }
        val unit = adjacentUnit?.first ?: itemUnits.singleOrNull()
        val quantity = adjacentUnit?.second
        val priceNumbers = numbers.filter { (start, number) ->
            tokens.getOrNull(number.end) in currency || tokens.getOrNull(start - 1) in currency
        }.filter { it != quantity }
        val price = when {
            priceNumbers.isNotEmpty() -> priceNumbers.singleOrNull()
            markerSpans.size == 1 -> numbers.filter { it.first >= markerSpans.first().second }.singleOrNull()
            bare >= 0 -> numbers.filter { it.first > bare }.singleOrNull()
            quantity != null -> numbers.filter { it.first >= maxOf(quantity.second.end, requireNotNull(unit).second) }
                .singleOrNull()
            else -> null
        }
        val bareNumbers = numbers.filter { it.first < firstMarker && it != price }
        val quantityValue = quantity?.second?.value ?: bareNumbers.singleOrNull()?.second?.value
        val priceBoundary = minOf(firstMarker, price?.first ?: tokens.size)
        // Bare price labels identify the amount, not the price mode or item name.
        val barePriceLabels = setOf("قیمت", "قيمت", "कीमत", "क़ीमत", "price")
        val barePriceLabel = price?.first?.minus(1)?.takeIf { index ->
            index >= 0 && tokens[index] in barePriceLabels && index < firstMarker
        }
        val name = tokens.indices.filter { index ->
            index < priceBoundary && index != barePriceLabel && tokens[index] !in currency && tokens[index] !in negatives &&
                numbers.none { (start, number) -> index in start until number.end } &&
                unitSpans.none { index in it.first until it.second }
        }.joinToString(" ") { original[it] }
        val rateUnits = unitSpans.filter { it.first >= firstMarker }
        val negative = tokens.any { it.startsWith('-') || it in negatives }
        val currencies = tokens.mapNotNull(explicitCurrencies::get).distinct()
        val extraNumbers = numbers.size > 2 || bareNumbers.size > 1
        val unparsed = tokens.indices.any { i ->
            i > firstMarker && tokens[i] !in currency &&
                markerSpans.none { i in it.first until it.second } &&
                unitSpans.none { i in it.first until it.second } &&
                numbers.none { i in it.first until it.second.end }
        }
        val invalidAmounts = unparsed || "پاؤ" in tokens || negative || malformed || extraNumbers || currencies.size > 1
        val conflicting = invalidAmounts || markerSpans.size > 1 || itemUnits.size > 1 || priceNumbers.size > 1 ||
            rateUnits.size > 1 || (unit != null && rateUnits.any { !unit.third.compatible(it.third) })
        return Candidate(
            phrase, name, quantityValue.takeUnless { invalidAmounts }, unit?.third,
            markerSpans.singleOrNull()?.third?.takeUnless { conflicting },
            price?.second?.value?.takeUnless { invalidAmounts }, conflicting, currencies.singleOrNull(), rateUnits.singleOrNull()?.third
        )
    }

    private fun List<String>.matches(index: Int, words: List<String>) =
        index + words.size <= size && words.indices.all { this[index + it] == words[it] }
}
