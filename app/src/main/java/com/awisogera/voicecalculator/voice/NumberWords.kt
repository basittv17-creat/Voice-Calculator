package com.awasigogera.voicecalculator.voice

import com.awasigogera.voicecalculator.domain.decimal
import java.math.BigDecimal

internal data class SpokenNumber(val end: Int, val value: BigDecimal)

internal object NumberWords {
    private val urdu = listOf(
        "صفر|ایک|دو|تین|چار|پانچ|چھ|سات|آٹھ|نو",
        "دس|گیارہ|بارہ|تیرہ|چودہ|پندرہ|سولہ|سترہ|اٹھارہ|انیس",
        "بیس|اکیس|بائیس|تئیس|چوبیس|پچیس|چھبیس|ستائیس|اٹھائیس|انتیس",
        "تیس|اکتیس|بتیس|تینتیس|چونتیس|پینتیس|چھتیس|سینتیس|اڑتیس|انتالیس",
        "چالیس|اکتالیس|بیالیس|تینتالیس|چوالیس|پینتالیس|چھیالیس|سینتالیس|اڑتالیس|انچاس",
        "پچاس|اکیاون|باون|ترپن|چون|پچپن|چھپن|ستاون|اٹھاون|انسٹھ",
        "ساٹھ|اکسٹھ|باسٹھ|ترسٹھ|چونسٹھ|پینسٹھ|چھیاسٹھ|سڑسٹھ|اڑسٹھ|انہتر",
        "ستر|اکہتر|بہتر|تہتر|چوہتر|پچہتر|چھہتر|ستتر|اٹھہتر|اناسی",
        "اسی|اکیاسی|بیاسی|تراسی|چوراسی|پچاسی|چھیاسی|ستاسی|اٹھاسی|نواسی",
        "نوے|اکانوے|بانوے|ترانوے|چورانوے|پچانوے|چھیانوے|ستانوے|اٹھانوے|ننانوے"
    )
    private val hindi = listOf(
        "शून्य|एक|दो|तीन|चार|पाँच|छह|सात|आठ|नौ",
        "दस|ग्यारह|बारह|तेरह|चौदह|पंद्रह|सोलह|सत्रह|अठारह|उन्नीस",
        "बीस|इक्कीस|बाईस|तेईस|चौबीस|पच्चीस|छब्बीस|सत्ताईस|अट्ठाईस|उनतीस",
        "तीस|इकतीस|बत्तीस|तैंतीस|चौंतीस|पैंतीस|छत्तीस|सैंतीस|अड़तीस|उनतालीस",
        "चालीस|इकतालीस|बयालीस|तैंतालीस|चवालीस|पैंतालीस|छियालीस|सैंतालीस|अड़तालीस|उनचास",
        "पचास|इक्यावन|बावन|तिरपन|चौवन|पचपन|छप्पन|सत्तावन|अट्ठावन|उनसठ",
        "साठ|इकसठ|बासठ|तिरसठ|चौंसठ|पैंसठ|छियासठ|सड़सठ|अड़सठ|उनहत्तर",
        "सत्तर|इकहत्तर|बहत्तर|तिहत्तर|चौहत्तर|पचहत्तर|छिहत्तर|सतहत्तर|अठहत्तर|उनासी",
        "अस्सी|इक्यासी|बयासी|तिरासी|चौरासी|पचासी|छियासी|सत्तासी|अट्ठासी|नवासी",
        "नब्बे|इक्यानवे|बानवे|तिरानवे|चौरानवे|पचानवे|छियानवे|सत्तानवे|अट्ठानवे|निन्यानवे"
    )
    private val english = "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen"
    private val digits = buildMap {
        for (words in listOf(urdu.flatMap { it.split('|') }, hindi.flatMap { it.split('|') }, english.split(' '))) {
            words.forEachIndexed { index, word -> put(word, index) }
        }
        "sifar aik do teen chaar paanch chhay saat aath nau das".split(' ').forEachIndexed { n, word -> put(word, n) }
        putAll(mapOf("ek" to 1, "dou" to 2, "char" to 4, "panch" to 5, "bees" to 20,
            "tees" to 30, "pachas" to 50, "saath" to 60, "nabbe" to 90))
        putAll(mapOf("पांच" to 5, "छः" to 6, "पन्द्रह" to 15, "چھے" to 6, "آٹھارہ" to 18))
    }
    private val tens = listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
        .mapIndexed { index, word -> word to (index + 2) * 10 }.toMap()
    private val scales = mapOf(
        "sau" to 100L, "so" to 100L, "hazaar" to 1000L, "سو" to 100L, "सौ" to 100L, "hundred" to 100L,
        "ہزار" to 1_000L, "हज़ार" to 1_000L, "हजार" to 1_000L, "thousand" to 1_000L,
        "لاکھ" to 100_000L, "लाख" to 100_000L, "lakh" to 100_000L,
        "million" to 1_000_000L, "کروڑ" to 10_000_000L, "करोड़" to 10_000_000L, "crore" to 10_000_000L
    )
    private val conjunctions = setOf("and", "اور", "और")
    private val points = setOf("اعشاریہ", "दशमलव", "point", "decimal")
    private val fractions = mapOf(
        "آدھا" to "0.5", "آدھی" to "0.5", "आधा" to "0.5", "आधी" to "0.5", "half" to "0.5",
        "چوتھائی" to "0.25", "चौथाई" to "0.25", "quarter" to "0.25",
        "ڈیڑھ" to "1.5", "डेढ़" to "1.5", "ڈھائی" to "2.5", "ढाई" to "2.5"
    )

    private val offsets = mapOf(
        "ساڑھے" to "0.5", "साढ़े" to "0.5",
        "سوا" to "0.25", "सवा" to "0.25",
        "پونے" to "-0.25", "पौने" to "-0.25"
    )

    private fun fractional(tokens: List<String>, start: Int): SpokenNumber? {
        val token = tokens[start]
        var end = start + 1
        val fraction = fractions[token]?.toBigDecimal() ?: run {
            val adjustment = offsets[token]?.toBigDecimal() ?: return null
            val next = tokens.getOrNull(end) ?: return null
            val base = digits[next]?.toBigDecimal() ?: decimal(next, 0) ?: return null
            if (base.signum() <= 0) return null
            end++
            base + adjustment
        }
        val scale = tokens.getOrNull(end)?.let(scales::get)
        return if (scale == null) SpokenNumber(end, fraction)
        else SpokenNumber(end + 1, (fraction * scale.toBigDecimal()).stripTrailingZeros())
    }

    fun read(tokens: List<String>, start: Int): SpokenNumber? {
        if (start !in tokens.indices) return null
        fractional(tokens, start)?.let { return it }
        var cursor = start
        var group = 0L
        var total = 0L
        var lastScale = Long.MAX_VALUE
        var component = false
        var englishTens = false
        var usedHundred = false
        while (cursor < tokens.size) {
            val token = tokens[cursor]
            val scale = scales[token]
            val number = digits[token]?.toLong() ?: tens[token]?.toLong()
            val numeral = decimal(token, 6)
            when {
                scale != null && scale < lastScale && (scale != 100L || !usedHundred) -> {
                    if ((component || usedHundred) && group == 0L) break
                    val multiplier = if (component || usedHundred) group else 1L
                    if (multiplier > 999_999_999_999L / scale) break
                    val scaled = multiplier * scale
                    if (scale == 100L) {
                        group = scaled
                        usedHundred = true
                    } else {
                        total += scaled
                        group = 0
                        usedHundred = false
                        lastScale = scale
                    }
                    component = false
                    englishTens = false
                }
                number != null || numeral != null -> {
                    if (component && !(englishTens && number != null && number in 1L..9L)) break
                    if (numeral != null && numeral.scale() > 0) {
                        return SpokenNumber(cursor + 1, numeral + BigDecimal.valueOf(total + group))
                    }
                    group += number ?: requireNotNull(numeral).longValueExact()
                    component = true
                    englishTens = token in tens
                }
                token in conjunctions && !component && cursor > start &&
                    (tokens.getOrNull(cursor + 1) in digits || tokens.getOrNull(cursor + 1) in tens) -> Unit
                else -> break
            }
            cursor++
        }
        val whole = total + group
        if (tokens.getOrNull(cursor) in points) {
            val fraction = StringBuilder()
            var end = cursor + 1
            while (end < tokens.size) {
                val token = tokens[end]
                val digitsAfterPoint = digits[token]?.toString() ?: token.takeIf { it.matches(Regex("[0-9]+")) }
                if (digitsAfterPoint == null || fraction.length + digitsAfterPoint.length > 6) break
                fraction.append(digitsAfterPoint)
                end++
            }
            if (fraction.isNotEmpty()) return SpokenNumber(end, "$whole.$fraction".toBigDecimal())
        }
        return if (cursor == start) null else SpokenNumber(cursor, BigDecimal.valueOf(whole))
    }
}
