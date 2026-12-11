package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.export.BillDocument
import com.awasigogera.voicecalculator.export.SpreadsheetWriter
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class SpreadsheetWriterTest {
    private val draft = Draft(
        customer = "=1+1",
        notes = "SKU _x0041_ <code> & tea",
        items = listOf(Item(name = "آلو & \"سبزی\"", quantity = "2.5".toBigDecimal(), unit = UnitType.KG,
            mode = PriceMode.PER_UNIT, price = "120".toBigDecimal()))
    )
    private val bill = BillDocument(draft, totals(draft), Language.URDU, "VC-000001", 0)

    @Test
    fun csvQuotesUserTextAndGuardsFormulaLikeCells() {
        val output = ByteArrayOutputStream()
        SpreadsheetWriter.csv(bill, output)
        val csv = output.toString("UTF-8")
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"'=1+1\""))
        assertTrue(csv.contains("\"آلو & \"\"سبزی\"\"\""))
        assertTrue(csv.contains(",300.00\r\n"))
    }

    @Test
    fun xlsxContainsWorkbookRelationshipsAndNumericCells() {
        val output = ByteArrayOutputStream()
        SpreadsheetWriter.xlsx(bill, output)
        val parts = linkedMapOf<String, ByteArray>()
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                parts[entry.name] = zip.readBytes()
            }
        }
        assertEquals(setOf("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels", "xl/worksheets/sheet1.xml"), parts.keys)
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        parts.values.forEach { factory.newDocumentBuilder().parse(it.inputStream()) }
        val sheet = parts.getValue("xl/worksheets/sheet1.xml").toString(Charsets.UTF_8)
        assertTrue(sheet.contains("<v>2.5</v>"))
        assertTrue(sheet.contains("<v>300.00</v>"))
        assertTrue(sheet.contains("آلو &amp;"))
        assertTrue(sheet.contains("_x005F_x0041_ &lt;code&gt; &amp; tea"))
        assertFalse(sheet.contains("<f>"))
    }
}
