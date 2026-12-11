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
}
