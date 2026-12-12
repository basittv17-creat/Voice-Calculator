package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.export.BillDocument
import com.awasigogera.voicecalculator.export.SpreadsheetWriter
import com.awasigogera.voicecalculator.voice.Batch
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class OwnerVoiceBillTest {
    private data class Fixture(
        val language: Language,
        val names: List<String>,
        val unit: String,
        val bare: String,
        val explicit: String
    )

    private val fixtures = listOf(
        Fixture(Language.URDU, listOf("چاول", "آٹا"), "کلو",
            "چاول ایک کلو قیمت دو سو روپے آٹا دو کلو قیمت چار سو روپے",
            "چاول ایک کلو کل قیمت دو سو روپے آٹا دو کلو کل قیمت چار سو روپے"),
        Fixture(Language.HINDI, listOf("चावल", "आटा"), "किलो",
            "चावल एक किलो कीमत दो सौ रुपये आटा दो किलो कीमत चार सौ रुपये",
            "चावल एक किलो कुल कीमत दो सौ रुपये आटा दो किलो कुल कीमत चार सौ रुपये")
    )

    @Test fun explicitAndAmbiguousRiceAndFlour() {
        fixtures.forEach { fixture ->
            val ambiguous = Batch.parse(fixture.bare)
            assertEquals(fixture.bare, ambiguous.joinToString("") { it.raw })
            assertEquals(2, ambiguous.size)
            assertTrue(ambiguous.all { it.candidate.mode == null && it.item(Currency.PKR) == null })
            assertTrue(Batch.apply(Draft(), ambiguous.map { it.copy(selected = true) }).first.items.isEmpty())
            for (mode in PriceMode.entries) {
                val selected = ambiguous.map { it.decide(mode).copy(selected = true) }
                val (bill, remaining) = Batch.apply(Draft(), selected)
                assertTrue(remaining.isEmpty())
                assertEquals(bill, Batch.apply(bill, selected).first)
                assertEquals(fixture.names, bill.items.map { it.name })
                assertEquals(listOf("1", "2"), bill.items.map { it.quantity.toPlainString() })
                assertEquals(listOf(UnitType.KG, UnitType.KG), bill.items.map { it.unit })
                assertEquals(listOf(mode, mode), bill.items.map { it.mode })
                assertEquals(listOf("200", "400"), bill.items.map { it.price.toPlainString() })
                assertEquals("3", bill.items.sumOf { it.quantity }.toPlainString())
                val expected = if (mode == PriceMode.LINE_TOTAL) "600.00" else "1000.00"
                assertEquals(expected, totals(bill).grandTotal.toPlainString())
            }
            val explicit = Batch.parse(fixture.explicit)
            assertEquals(2, explicit.size)
            assertTrue(explicit.all { it.candidate.mode == PriceMode.LINE_TOTAL })
            assertEquals("600.00",
                totals(Batch.apply(Draft(), explicit.map { it.copy(selected = true) }).first).grandTotal.toPlainString())
        }
    }

    @Test fun fourKilosKeepTheirQuantityInEitherExplicitPriceMode() {
        val examples = listOf(
            Triple("آٹا", "آٹا چار کلو کل قیمت سو روپے", "آٹا چار کلو فی کلو سو روپے"),
            Triple("आटा", "आटा चार किलो कुल कीमत सौ रुपये", "आटा चार किलो प्रति किलो सौ रुपये")
        )
        for ((name, fullPrice, unitPrice) in examples) {
            for ((text, mode, expected) in listOf(
                Triple(fullPrice, PriceMode.LINE_TOTAL, "100.00"),
                Triple(unitPrice, PriceMode.PER_UNIT, "400.00")
            )) {
                val row = Batch.parse(text).single()
                val (bill, remaining) = Batch.apply(Draft(), listOf(row.copy(selected = true)))
                val item = bill.items.single()
                assertEquals(name, item.name)
                assertEquals(mode, item.mode)
                assertEquals(UnitType.KG, item.unit)
                assertEquals("4", item.quantity.toPlainString())
                assertEquals(Currency.PKR, bill.currency)
                assertEquals(expected, totals(bill).grandTotal.toPlainString())
                assertTrue(remaining.isEmpty())
                assertEquals(bill, Batch.apply(bill, listOf(row.copy(selected = true))).first)
            }
        }
    }

    @Test fun exportPreservesTwoLineTotalsAndNumericQuantities() {
        fixtures.forEach { fixture ->
            val rows = Batch.parse(fixture.explicit).map { it.copy(selected = true) }
            val bill = Batch.apply(Draft(), rows).first
            val document = BillDocument(bill, totals(bill), fixture.language, "VC-000001", 0)
            val csvBytes = ByteArrayOutputStream()
            SpreadsheetWriter.csv(document, csvBytes)
            val csv = csvBytes.toString("UTF-8")
            assertTrue(csv.contains("\"${fixture.names[0]}\",1,\"${fixture.unit}\",\"\",200.00\r\n"))
            assertTrue(csv.contains("\"${fixture.names[1]}\",2,\"${fixture.unit}\",\"\",400.00\r\n"))
            assertTrue(csv.contains(",600.00,"))
            val xlsx = ByteArrayOutputStream()
            SpreadsheetWriter.xlsx(document, xlsx)
            val sheet = ZipInputStream(xlsx.toByteArray().inputStream()).use { zip ->
                generateSequence { zip.nextEntry }.first { it.name == "xl/worksheets/sheet1.xml" }
                zip.readBytes().toString(Charsets.UTF_8)
            }
            fixture.names.forEach { assertTrue(sheet.contains(">$it</t>")) }
            assertTrue(Regex("<c r=\"B[0-9]+\"><v>2</v></c>").containsMatchIn(sheet))
            assertTrue(Regex("<c r=\"E[0-9]+\"><v>400\\.00</v></c>").containsMatchIn(sheet))
            assertTrue(sheet.contains("<v>600.00</v>"))
            assertFalse(sheet.contains("<f>"))
        }
    }
}
