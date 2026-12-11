package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.domain.Currency
import com.awasigogera.voicecalculator.domain.PriceMode
import com.awasigogera.voicecalculator.domain.UnitType
import com.awasigogera.voicecalculator.voice.BillParser
import org.junit.Assert.*
import org.junit.Test

class BillParserTest {
    @Test
    fun parsesExamplesInBothScripts() {
        val examples = listOf(
            "آلو دو کلو، فی کلو ایک سو بیس روپے" to "آلو",
            "आलू दो किलो, प्रति किलो एक सौ बीस रुपये" to "आलू"
        )
        examples.forEach { (sentence, name) ->
            val item = BillParser.parse(sentence)
            assertEquals(name, item.name)
            assertEquals("2", item.quantity?.toPlainString())
            assertEquals(UnitType.KG, item.unit)
            assertEquals(PriceMode.PER_UNIT, item.mode)
            assertEquals("120", item.price?.toPlainString())
        }
        val totalExamples = listOf(
            "دودھ ایک لیٹر، کل قیمت دو سو بیس روپے" to (UnitType.L to "220"),
            "दूध एक लीटर, कुल कीमत दो सौ बीस रुपये" to (UnitType.L to "220"),
            "سیب ایک درجن، کل قیمت تین سو ساٹھ روپے" to (UnitType.DOZEN to "360"),
            "सेब एक दर्जन, कुल कीमत तीन सौ साठ रुपये" to (UnitType.DOZEN to "360")
        )
        totalExamples.forEach { (sentence, values) ->
            val item = BillParser.parse(sentence)
            assertEquals("1", item.quantity?.toPlainString())
            assertEquals(PriceMode.LINE_TOTAL, item.mode)
            assertEquals(values.first, item.unit)
            assertEquals(values.second, item.price?.toPlainString())
        }
    }

    @Test
    fun keepsUnmarkedPricesAmbiguous() {
        listOf("دو کلو آلو ۱۲۰ روپے", "दो किलो आलू १२० रुपये", "Apples two kg 120").forEach {
            val candidate = BillParser.parse(it)
            assertNull(candidate.mode)
            assertEquals("120", candidate.price?.toPlainString())
        }
        assertNull(BillParser.parse("دودھ").quantity)
        assertNull(BillParser.parse("دودھ").price)
    }

    @Test
    fun parsesDecimalsCompoundNumbersAndNamedCurrency() {
        val typed = BillParser.parse("Tea ۲٫۵ کلو، فی کلو ۱۲۵٫۵۰ PKR")
        assertEquals("Tea", typed.name)
        assertEquals("2.5", typed.quantity?.toPlainString())
        assertEquals("125.50", typed.price?.toPlainString())
        assertEquals(Currency.PKR, typed.mentionedCurrency)
        val spoken = BillParser.parse("दूध दो दशमलव पाँच लीटर, प्रति लीटर पैंतालीस रुपये")
        assertEquals("2.5", spoken.quantity?.toPlainString())
        assertEquals("45", spoken.price?.toPlainString())
        assertEquals("120000", BillParser.parse("چاول ایک کلو، کل قیمت ایک سو بیس ہزار روپے").price?.toPlainString())
    }

    @Test
    fun flagsConflictingUnitsMarkersAndNegativeValues() {
        listOf("دودھ دو لیٹر، فی کلو 100 روپے", "सेब एक किलो प्रति किलो कुल कीमत सौ रुपये",
            "Tea one kg, total minus twenty rupees").forEach {
            val candidate = BillParser.parse(it)
            assertTrue(candidate.conflictingMarkers)
            assertNull(candidate.mode)
        }
        val negative = BillParser.parse("آلو -2 کلو، فی کلو 120 روپے")
        assertNull(negative.quantity)
        assertNull(negative.price)
    }

    @Test
    fun understandsShopFractionsWithoutGuessingUnmarkedRates() {
        listOf(
            "چینی ساڑھے تین کلو، فی کلو ڈیڑھ سو روپے" to "3.5",
            "चीनी पौने चार किलो, प्रति किलो डेढ़ सौ रुपये" to "3.75",
            "Sugar سوا دو کلو فی کلو 150 روپے" to "2.25"
        ).forEach { (phrase, quantity) ->
            val item = BillParser.parse(phrase)
            assertEquals(quantity, item.quantity?.toPlainString())
            assertEquals("150", item.price?.toPlainString())
            assertEquals(PriceMode.PER_UNIT, item.mode)
        }
        assertNull(BillParser.parse("مکھن آدھا کلو ۲۵۰ روپے").mode)
    }

    @Test
    fun fourKilosAndOneHundredMustNotBecomeOneKilo() {
        listOf("آٹا چار کلو کل قیمت سو روپے", "आटा चार किलो कुल कीमत सौ रुपये").forEach {
            val row = BillParser.parse(it)
            assertEquals("4", row.quantity?.toPlainString())
            assertEquals("100", row.price?.toPlainString())
            assertEquals(PriceMode.LINE_TOTAL, row.mode)
        }
        listOf("آٹا چار کلو فی کلو سو روپے", "आटा चार किलो प्रति किलो सौ रुपये").forEach {
            val row = BillParser.parse(it)
            assertEquals("4", row.quantity?.toPlainString())
            assertEquals("100", row.price?.toPlainString())
            assertEquals(PriceMode.PER_UNIT, row.mode)
        }
        listOf("ٹماٹر ایک کلو قیمت چار سو روپے" to "ٹماٹر",
            "टमाटर एक किलो कीमत चार सौ रुपये" to "टमाटर").forEach { (phrase, name) ->
            val row = BillParser.parse(phrase)
            assertEquals(name, row.name)
            assertEquals("1", row.quantity?.toPlainString())
            assertEquals("400", row.price?.toPlainString())
            assertNull(row.mode)
        }
    }

    @Test
    fun rejectsMalformedOrCompetingAmounts() {
        listOf("Tea 2 kg total 12.3.4 rupees", "Tea 1/2 kg total 120",
            "Tea 2 kg total 1,20 rupees", "آلو ۲ کلو کل قیمت ۱۰۰ ۲۰۰ روپے").forEach {
            val item = BillParser.parse(it)
            assertTrue(item.conflictingMarkers)
            assertNull(item.price)
            assertNull(item.mode)
        }
        assertEquals("125000", BillParser.parse("Tea 2 kg total 1,25,000 rupees").price?.toPlainString())
        assertNull(BillParser.parse("چینی کلو ۱۲۰ روپے").quantity)
    }
}
