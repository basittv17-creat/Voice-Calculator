package com.awasigogera.voicecalculator.export

import com.awasigogera.voicecalculator.domain.Language
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal object SpreadsheetWriter {
    fun csv(document: BillDocument, output: OutputStream) {
        val writer = output.bufferedWriter(Charsets.UTF_8)
        writer.write("\uFEFF")
        document.sheetRows().forEach { row ->
            // Keep the same five fields on metadata, summary and item records.
            val fields = row + List(document.headings.size - row.size) { Cell.Text("") }
            writer.write(fields.joinToString(",") { cell ->
                when (cell) {
                    is Cell.Number -> cell.value.toPlainString()
                    is Cell.Text -> {
                        val first = cell.value.firstOrNull { !it.isWhitespace() && it != '\uFEFF' }
                        val guarded = if (first in setOf('=', '+', '-', '@') ||
                            cell.value.firstOrNull() in setOf('\t', '\r', '\n')) "'${cell.value}" else cell.value
                        "\"${guarded.replace("\"", "\"\"")}\""
                    }
                }
            })
            writer.write("\r\n")
        }
        writer.flush()
    }

    fun xlsx(document: BillDocument, output: OutputStream) {
        val zip = ZipOutputStream(output)
        fun entry(path: String, body: String) {
            zip.putNextEntry(ZipEntry(path))
            zip.write((declaration + body.trimIndent()).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        try {
            entry("[Content_Types].xml", """
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>
            """)
            entry("_rels/.rels", """
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="$office/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
            """)
            entry("xl/workbook.xml", """
                <workbook xmlns="$sheet" xmlns:r="$office">
                  <bookViews><workbookView activeTab="0"/></bookViews>
                  <sheets><sheet name="Bill" sheetId="1" r:id="rId1"/></sheets>
                </workbook>
            """)
            entry("xl/_rels/workbook.xml.rels", """
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="$office/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>
            """)
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val writer = zip.bufferedWriter(Charsets.UTF_8)
            val rtl = document.language == Language.URDU
            writer.write("${declaration}<worksheet xmlns=\"$sheet\"><sheetViews><sheetView workbookViewId=\"0\" rightToLeft=\"${if (rtl) 1 else 0}\"/></sheetViews>")
            writer.write("<cols><col min=\"1\" max=\"1\" width=\"36\" customWidth=\"1\"/><col min=\"2\" max=\"5\" width=\"21\" customWidth=\"1\"/></cols><sheetData>")
            document.sheetRows().forEachIndexed { index, row ->
                val rowNumber = index + 1
                writer.write("<row r=\"$rowNumber\">")
                row.forEachIndexed { column, cell ->
                    val ref = "${'A' + column}$rowNumber"
                    writer.write(when (cell) {
                        is Cell.Text -> textCell(ref, cell.value)
                        is Cell.Number -> if (cell.value.stripTrailingZeros().precision() <= 15) {
                            "<c r=\"$ref\"><v>${cell.value.toPlainString()}</v></c>"
                        } else textCell(ref, cell.value.toPlainString())
                    })
                }
                writer.write("</row>")
            }
            writer.write("</sheetData></worksheet>")
            writer.flush()
            zip.closeEntry()
        } finally {
            zip.close()
        }
    }

    private fun textCell(ref: String, value: String) =
        "<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${xmlText(value)}</t></is></c>"

    private val excelEscape = Regex("_(?=[xX][0-9A-Fa-f]{4}_)")

    private fun xmlText(input: String) = buildString {
        // Preserve literal escape-like text such as product codes containing _x0041_.
        excelEscape.replace(input, "_x005F_").codePoints().forEach { code ->
            when (code) {
                '&'.code -> append("&amp;")
                '<'.code -> append("&lt;")
                '>'.code -> append("&gt;")
                9, 10, 13 -> appendCodePoint(code)
                in 32..0xD7FF, in 0xE000..0xFFFD, in 0x10000..0x10FFFF -> appendCodePoint(code)
                else -> Unit
            }
        }
    }

    private const val declaration = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
    private const val sheet = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val office = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
}
