package com.awasigogera.voicecalculator.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.awasigogera.voicecalculator.domain.Language
import java.io.OutputStream

internal class BillPdf(
    private val document: BillDocument,
    private val pageWidth: Int,
    private val pageHeight: Int,
    private val bounds: Rect
) {
    private val rtl = document.language == Language.URDU
    private val width = bounds.width()
    private val pages = mutableListOf<MutableList<Line>>()
    private val heading: Line
    private var height = 0

    private data class Line(val cells: List<Pair<Int, StaticLayout>>, val height: Int, val header: Boolean)

    init {
        require(width >= 220 && bounds.height() >= 240)
        heading = line(document.headings, size = 10f, header = true)
        newPage()
        document.metadata.forEach { (label, value) ->
            val text = "$label — $value"
            val paragraph = line(listOf(text), size = 11f).cells.single().second
            // Split at rendered line breaks to keep long notes legible across pages.
            for (start in 0 until paragraph.lineCount step 4) {
                val first = paragraph.getLineStart(start)
                val last = paragraph.getLineEnd(minOf(start + 3, paragraph.lineCount - 1))
                append(line(listOf(text.substring(first, last).trimEnd()), size = 11f))
            }
        }
        append(heading, table = false)
        document.itemRows.forEach { row ->
            append(line(row.map { cell ->
                when (cell) {
                    is Cell.Text -> cell.value
                    is Cell.Number -> cell.value.toPlainString()
                }
            }, size = 10f), table = true)
        }
        document.summary.forEachIndexed { index, (label, value) ->
            append(line(listOf("$label   ${value.toPlainString()} ${document.draft.currency.name}"),
                size = if (index == 2) 14f else 11f, bold = index == 2))
        }
    }

    val pageCount get() = pages.size

    fun write(output: OutputStream, include: (Int) -> Boolean = { true }, cancelled: () -> Boolean = { false }) {
        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { index, lines ->
                if (cancelled()) return
                if (!include(index)) return@forEachIndexed
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create())
                try {
                    draw(page.canvas, lines, index)
                } finally {
                    pdf.finishPage(page)
                }
            }
            if (!cancelled()) pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }

    private fun newPage() {
        pages.add(mutableListOf())
        height = 0
        val title = line(listOf(document.title), size = 17f, bold = true)
        add(title)
        if (pages.size > 1) add(line(listOf(document.number), size = 10f))
    }

    private fun append(line: Line, table: Boolean = false) {
        if (height + line.height > bounds.height() - 20) {
            newPage()
            if (table) add(heading)
        }
        add(line)
    }

    private fun add(line: Line) {
        pages.last().add(line)
        height += line.height
    }

    private fun line(values: List<String>, size: Float, header: Boolean = false, bold: Boolean = header): Line {
        val weights = if (values.size == 5) listOf(30, 15, 17, 19, 19) else listOf(100)
        var start = 0
        val cells = values.mapIndexed { index, value ->
            val cellWidth = width * weights[index] / 100
            val layout = StaticLayout.Builder.obtain(value, 0, value.length,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = size
                    color = Color.rgb(20, 42, 38)
                    typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                }, (cellWidth - 8).coerceAtLeast(1))
                .setTextDirection(if (rtl) TextDirectionHeuristics.FIRSTSTRONG_RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            val x = if (rtl) width - start - cellWidth else start
            start += cellWidth
            x + 4 to layout
        }
        return Line(cells, cells.maxOf { it.second.height } + 8, header)
    }

    private fun draw(canvas: Canvas, lines: List<Line>, index: Int) {
        val separator = Paint().apply { color = Color.rgb(222, 237, 229) }
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        var top = 0
        lines.forEach { line ->
            if (line.header) canvas.drawRect(0f, top.toFloat(), width.toFloat(), (top + line.height).toFloat(), separator)
            line.cells.forEach { (x, layout) ->
                canvas.save()
                canvas.translate(x.toFloat(), top + 4f)
                layout.draw(canvas)
                canvas.restore()
            }
            top += line.height
        }
        separator.color = Color.DKGRAY
        separator.textSize = 9f
        canvas.drawText("${index + 1} / $pageCount", 4f, bounds.height() - 3f, separator)
        canvas.restore()
    }

    companion object {
        fun a4(document: BillDocument) = BillPdf(document, 595, 842, Rect(32, 32, 563, 810))
    }
}
