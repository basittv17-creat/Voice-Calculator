package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.*
import org.junit.Assert.*
import org.junit.Test

class BatchTest {
    @Test fun practiceRequiresCorrectFieldsEvenWhenTotalMatches() {
        val practice = com.awasigogera.voicecalculator.ui.PracticeReview
        for (language in Language.entries) {
            val rows = Batch.parse(practice.sample(language)).map { requireNotNull(it.item(Currency.PKR)) }
            assertTrue(practice.expectedMatch(rows))
            assertFalse(practice.expectedMatch(listOf(rows.first().copy(quantity = "2".toBigDecimal()), rows.last())))
            assertFalse(practice.expectedMatch(listOf(rows.first().copy(name = "Tea"), rows.last())))
        }
    }

    private val ur = "آٹا دو کلو کل قیمت پانچ سو روپے چاول چار کلو کل قیمت چھ سو روپے چینی دو کلو کل قیمت چار سو روپے مٹھائی ایک کلو کل قیمت نو سو روپے"
    private val hi = "आटा दो किलो कुल कीमत पाँच सौ रुपये चावल चार किलो कुल कीमत छह सौ रुपये चीनी दो किलो कुल कीमत चार सौ रुपये मिठाई एक किलो कुल कीमत नौ सौ रुपये"

    @Test fun explicitTotalsInTwoScripts() {
        for (source in listOf(ur, hi)) {
            val rows = Batch.parse(source, "a")
            assertEquals(source, rows.joinToString("") { it.raw })
            assertEquals(4, rows.size)
            val (bill, rest) = Batch.apply(Draft(), rows.map { it.copy(selected = true) })
            assertTrue(rest.isEmpty())
            assertEquals("2400.00", subtotal(bill).toPlainString())
            assertEquals("9", bill.items.sumOf { it.quantity }.toPlainString())
            assertEquals(Currency.PKR, bill.currency)
        }
    }

    @Test fun explicitBatchChoiceAndReplay() {
        val rows = Batch.parse(ur.replace("کل قیمت", "قیمت"), "a").map { it.copy(selected = true) }
        assertTrue(Batch.apply(Draft(), rows).first.items.isEmpty())
        for ((mode, expected) in listOf(PriceMode.LINE_TOTAL to "2400.00", PriceMode.PER_UNIT to "5100.00")) {
            val chosen = rows.map { it.decide(mode).copy(selected = true) }
            val bill = Batch.apply(Draft(), chosen).first
            assertEquals(expected, subtotal(bill).toPlainString())
            assertEquals(bill, Batch.apply(bill, chosen).first)
        }
        val explicit = Batch.parse(ur).first()
        assertEquals(explicit, explicit.decide(PriceMode.PER_UNIT))
    }

    @Test fun repeatedPhrasesAndUnknownTailRemainDistinct() {
        val phrase = "Tea do kilo kul qeemat paanch sau rupay"
        val rows = Batch.parse("$phrase $phrase noise")
        assertEquals(3, rows.size)
        assertEquals(3, rows.map { it.id }.distinct().size)
        val (draft, pending) = Batch.apply(Draft(), rows.map { it.copy(selected = true) })
        assertEquals(2, draft.items.size)
        assertEquals("noise", pending.single().raw)
        assertThrows(IllegalArgumentException::class.java) { Batch.parse("x".repeat(1501)) }
    }

    @Test fun explicitDenominatorsPreserveInputQuantity() {
        for ((s, amount) in listOf("Tea 250 g per kg 400 rupees" to "100.00",
            "Tea 1.5 kg per kg 120 rupees" to "180.00", "Milk २५० ml per litre ۴۰۰ روپے" to "100.00")) {
            val item = requireNotNull(Batch.parse(s).single().item(Currency.PKR))
            assertEquals(amount, item.lineTotal(Currency.PKR).toPlainString())
        }
        assertNull(Batch.parse("Tea 2 kg per litre 400 rupees").single().item(Currency.PKR))
        assertNull(Batch.parse("Tea 2 kg total 400 noise rupees").single().item(Currency.PKR))
    }
}
