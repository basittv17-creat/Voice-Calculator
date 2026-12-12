package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.voice.Batch
import com.awasigogera.voicecalculator.domain.*
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class BatchReviewTest {
    @Test fun urduAndHindiDemo() {
        for (text in listOf(
            "ٹماٹر ایک کلو کل قیمت چار سو روپے چینی ایک کلو کل قیمت دو سو روپے",
            "टमाटर एक किलो कुल कीमत चार सौ रुपये चीनी एक किलो कुल कीमत दो सौ रुपये")) {
            val rows = Batch.parse(text)
            assertEquals(2, rows.size)
            assertEquals(listOf("400", "200"), rows.map { it.candidate.price?.toPlainString() })
            assertTrue(rows.all { it.candidate.mode == PriceMode.LINE_TOTAL })
            assertEquals(text, rows.joinToString("") { text.substring(it.start, it.end) })
        }
    }
    @Test fun barePriceRemainsAmbiguous() {
        val rows = Batch.parse("ٹماٹر ایک کلو قیمت چار سو روپے چینی ایک کلو قیمت دو سو روپے")
        assertEquals(2, rows.size)
        assertTrue(rows.all { it.candidate.mode == null })
    }
    @Test fun incompleteTailPreserved() {
        val text = "ٹماٹر ایک کلو کل قیمت چار سو روپے چینی"
        val rows = Batch.parse(text)
        assertEquals(text, rows.joinToString("") { it.raw })
        assertNull(rows.last().item(Currency.PKR))
    }
    @Test fun fourRowsAndExplicitModes() {
        val phrases = listOf(
            "آٹا دو کلو قیمت پانچ سو روپے چاول چار کلو قیمت چھ سو روپے چینی دو کلو قیمت چار سو روپے مٹھائی ایک کلو قیمت نو سو روپے",
            "आटा दो किलो कीमत पाँच सौ रुपये चावल चार किलो कीमत छह सौ रुपये चीनी दो किलो कीमत चार सौ रुपये मिठाई एक किलो कीमत नौ सौ रुपये")
        for (text in phrases) {
            val rows = Batch.parse(text)
            assertEquals(4, rows.size)
            assertTrue(rows.all { it.candidate.mode == null })
            assertTrue(rows.all { it.item(Currency.PKR) == null })
            for ((mode, expected) in listOf(PriceMode.LINE_TOTAL to "2400.00", PriceMode.PER_UNIT to "5100.00")) {
                val items = rows.map { requireNotNull(it.item(Currency.PKR, mode)) }
                assertEquals(BigDecimal(expected), subtotal(Draft(items = items)))
                assertEquals(0, items.fold(BigDecimal.ZERO) { sum, item -> sum + item.quantity }.compareTo(BigDecimal("9")))
            }
            val (_, remaining) = Batch.apply(Draft(), rows.mapIndexed { i, row ->
                row.decide(PriceMode.LINE_TOTAL).copy(selected = i == 0 || i == 2)
            })
            assertEquals(listOf(rows[1].id, rows[3].id), remaining.map { it.id })
        }
    }
    @Test fun explicitModeCannotBeOverridden() {
        val row = Batch.parse("ٹماٹر ایک کلو کل قیمت چار سو روپے").single()
        assertNull(row.item(Currency.PKR, PriceMode.PER_UNIT))
        assertNotNull(row.item(Currency.PKR, PriceMode.LINE_TOTAL))
    }
    @Test fun currencyBoundariesAndRateDenominatorsUseActiveReview() {
        val text = "Tea 250 g per kg 400 PKR Sugar 1 kg total 200 INR"
        val rows = Batch.parse(text)
        assertEquals(text, rows.joinToString("") { it.raw })
        assertEquals(2, rows.size)
        val tea = requireNotNull(rows[0].item(Currency.PKR))
        assertEquals(UnitType.G, tea.unit)
        assertEquals(UnitType.KG, tea.rateUnit)
        assertEquals("250", tea.quantity.toPlainString())
        assertEquals("100.00", tea.lineTotal(Currency.PKR).toPlainString())
        assertNull(rows[1].item(Currency.PKR))
        assertEquals("200.00", requireNotNull(rows[1].item(Currency.INR)).lineTotal(Currency.INR).toPlainString())
    }

    @Test fun identicalRowsHaveDifferentRanges() {
        val phrase = "چینی ایک کلو کل قیمت دو سو روپے"
        val rows = Batch.parse("$phrase $phrase")
        assertEquals(2, rows.size)
        assertNotEquals(rows[0].start, rows[1].start)
    }
}
