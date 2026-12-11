package com.awasigogera.voicecalculator.voice

import com.awasigogera.voicecalculator.domain.*

/** Conservative currency-ended segmentation. Keep unclear boundaries intact for editing. */
object BatchReview {
    data class Row(val start: Int, val end: Int, val candidate: Candidate)
    private val endPrice = Regex("(?iu)(?:^|\\s)(?:روپے|روپیہ|روپیے|रुपये|रुपए|रुपया|rupees|rupee|pkr|rs)(?:[،,।.!?؛;]*)(?=\\s|$)")
    private fun complete(c: Candidate) = c.name.isNotBlank() && c.quantity != null &&
        c.unit != null && c.price != null && !c.conflictingMarkers

    /** A choice can resolve a bare price but never override explicit mode or conflicting fields. */
    fun item(candidate: Candidate, choice: PriceMode?, currency: Currency, id: String): Item? {
        if (candidate.conflictingMarkers || (candidate.mentionedCurrency != null && candidate.mentionedCurrency != currency)) return null
        val mode = candidate.mode ?: choice ?: return null
        if (choice != null && candidate.mode != null && candidate.mode != choice) return null
        val quantity = candidate.quantity ?: return null
        val unit = candidate.unit ?: return null
        val price = candidate.price ?: return null
        return runCatching {
            Item(id = id, name = candidate.name, quantity = quantity, unit = unit, mode = mode,
                price = price, originalPhrase = candidate.phrase)
        }.getOrNull()
    }

    /** Remove only confirmed ranges; retain the text of every unselected row. */
    fun remaining(text: String, rows: List<Row>, indices: Set<Int>): String {
        var result = text
        indices.sortedDescending().forEach { index ->
            val row = rows[index]
            result = result.removeRange(row.start, row.end)
        }
        return result.trim()
    }

    fun rows(text: String): List<Row> {
        val result = mutableListOf<Row>()
        var offset = 0
        for (line in text.split('\n')) {
            if (line.isNotBlank()) {
                val cuts = endPrice.findAll(line).map { it.range.last + 1 }
                    .filter { line.substring(it).isNotBlank() }.toList()
                val bounds = listOf(0) + cuts + line.length
                val pieces = bounds.zipWithNext().map { (start, end) ->
                    Row(offset + start, offset + end, BillParser.parse(line.substring(start, end).trim()))
                }
                if (pieces.size > 1 && pieces.all { complete(it.candidate) }) result += pieces
                else result += Row(offset, offset + line.length, BillParser.parse(line.trim()))
            }
            offset += line.length + 1
        }
        return result
    }
}
