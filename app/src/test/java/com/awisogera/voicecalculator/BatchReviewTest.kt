package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.voice.BatchReview
import com.awasigogera.voicecalculator.domain.*
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class BatchReviewTest {
    @Test fun urduAndHindiDemo() {
        for (text in listOf(
            "ٹماٹر ایک کلو کل قیمت چار سو روپے چینی ایک کلو کل قیمت دو سو روپے",
            "टमाटर एक किलो कुल कीमत चार सौ रुपये चीनी एक किलो कुल कीमत दो सौ रुपये")) {
            val rows = BatchReview.rows(text)
            assertEquals(2, rows.size)
            assertEquals(listOf("400", "200"), rows.map { it.candidate.price?.toPlainString() })
            assertTrue(rows.all { it.candidate.mode == PriceMode.LINE_TOTAL })
            assertEquals(text, rows.joinToString("") { text.substring(it.start, it.end) })
        }
    }
    @Test fun barePriceRemainsAmbiguous() {
        val rows = BatchReview.rows("ٹماٹر ایک کلو قیمت چار سو روپے چینی ایک کلو قیمت دو سو روپے")
        assertEquals(2, rows.size)
        assertTrue(rows.all { it.candidate.mode == null })
    }
    @Test fun incompleteTailPreserved() {
        val text = "ٹماٹر ایک کلو کل قیمت چار سو روپے چینی"
        assertEquals(text, BatchReview.rows(text).single().candidate.phrase)
    }
    @Test fun fourRowsAndExplicitModes() {
        val phrases = listOf(
            "آٹا دو کلو قیمت پانچ سو روپے چاول چار کلو قیمت چھ سو روپے چینی دو کلو قیمت چار سو روپے مٹھائی ایک کلو قیمت نو سو روپے",
            "आटा दो किलो कीमत पाँच सौ रुपये चावल चार किलो कीमत छह सौ रुपये चीनी दो किलो कीमत चार सौ रुपये मिठाई एक किलो कीमत नौ सौ रुपये")
        for (text in phrases) {
            val rows = BatchReview.rows(text)
            assertEquals(4, rows.size)
            assertTrue(rows.all { it.candidate.mode == null })
            assertTrue(rows.all { BatchReview.item(it.candidate, null, Currency.PKR, "test") == null })
            for ((mode, expected) in listOf(PriceMode.LINE_TOTAL to "2400.00", PriceMode.PER_UNIT to "5100.00")) {
                val items = rows.mapIndexed { i, row -> requireNotNull(BatchReview.item(row.candidate, mode, Currency.PKR, "$i")) }
                assertEquals(BigDecimal(expected), subtotal(Draft(items = items)))
                assertEquals(0, items.fold(BigDecimal.ZERO) { sum, item -> sum + item.quantity }.compareTo(BigDecimal("9")))
            }
            val remaining = BatchReview.remaining(text, rows, setOf(0, 2))
            assertEquals(listOf(rows[1].candidate, rows[3].candidate), BatchReview.rows(remaining).map { it.candidate })
        }
    }
    @Test fun explicitModeCannotBeOverridden() {
        val row = BatchReview.rows("ٹماٹر ایک کلو کل قیمت چار سو روپے").single()
        assertNull(BatchReview.item(row.candidate, PriceMode.PER_UNIT, Currency.PKR, "test"))
        assertNotNull(BatchReview.item(row.candidate, PriceMode.LINE_TOTAL, Currency.PKR, "test"))
    }
    @Test fun identicalRowsHaveDifferentRanges() {
        val phrase = "چینی ایک کلو کل قیمت دو سو روپے"
        val rows = BatchReview.rows("$phrase $phrase")
        assertEquals(2, rows.size)
        assertNotEquals(rows[0].start, rows[1].start)
    }
}
