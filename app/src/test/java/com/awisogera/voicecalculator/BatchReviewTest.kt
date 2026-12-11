package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.voice.BatchReview
import com.awasigogera.voicecalculator.domain.PriceMode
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
    @Test fun identicalRowsHaveDifferentRanges() {
        val phrase = "چینی ایک کلو کل قیمت دو سو روپے"
        val rows = BatchReview.rows("$phrase $phrase")
        assertEquals(2, rows.size)
        assertNotEquals(rows[0].start, rows[1].start)
    }
}
