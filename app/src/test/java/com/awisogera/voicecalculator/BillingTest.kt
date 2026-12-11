package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BillingTest {
    @Test
    fun roundsEachLineBeforeAddingAndSeparatesUnits() {
        val items = listOf(
            item("0.333", "10.00", UnitType.KG, PriceMode.PER_UNIT),
            item("0.333", "10.00", UnitType.KG, PriceMode.PER_UNIT),
            item("2", "10.00", UnitType.L, PriceMode.LINE_TOTAL)
        )
        val result = totals(Draft(items = items, discount = "۰.۶۶", received = "20"))
        assertEquals("16.66", result.subtotal.toPlainString())
        assertEquals("16.00", result.grandTotal.toPlainString())
        assertEquals("4.00", result.balance.toPlainString())
        assertEquals(BalanceDirection.CHANGE, result.direction)
        assertEquals("0.666", quantitySummaries(items).getValue(UnitType.KG to "").toPlainString())
        assertEquals("2", quantitySummaries(items).getValue(UnitType.L to "").toPlainString())
    }

    @Test
    fun distinguishesDueChangeAndExactPayment() {
        val draft = Draft(items = listOf(item("2", "120", UnitType.KG, PriceMode.PER_UNIT)))
        assertEquals(BalanceDirection.DUE, totals(draft.copy(received = "200")).direction)
        assertEquals("40.00", totals(draft.copy(received = "200")).balance.toPlainString())
        assertEquals(BalanceDirection.EXACT, totals(draft.copy(received = "240")).direction)
    }

    @Test
    fun rejectsInvalidDecimalsAndExcessiveDiscount() {
        assertNull(decimal("-2", 6))
        assertNull(decimal("1e5", 2))
        assertNull(decimal("1.234", 2))
        assertEquals("12.5", decimal("१२.५", 6)?.toPlainString())
        val error = assertThrows(InvalidBill::class.java) { totals(Draft(discount = "1")) }
        assertEquals(BillProblem.DISCOUNT_TOO_LARGE, error.problem)
    }

    @Test
    fun validatesRowsAndRoundsHalfUpAtTheLineBoundary() {
        val value = item("0.005", "1", UnitType.L, PriceMode.PER_UNIT)
        assertEquals("0.01", value.lineTotal(Currency.PKR).toPlainString())
        assertThrows(IllegalArgumentException::class.java) { value.copy(quantity = "0".toBigDecimal()) }
        assertThrows(IllegalArgumentException::class.java) { value.copy(price = "-1".toBigDecimal()) }
        assertThrows(IllegalArgumentException::class.java) { value.copy(unit = UnitType.OTHER) }
        assertThrows(InvalidBill::class.java) { totals(Draft(items = listOf(value), received = "-1")) }
    }

    private fun item(quantity: String, price: String, unit: UnitType, mode: PriceMode) =
        Item(name = "Test", quantity = quantity.toBigDecimal(), unit = unit, mode = mode, price = price.toBigDecimal())
}
