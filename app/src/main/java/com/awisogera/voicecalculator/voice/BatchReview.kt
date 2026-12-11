package com.awasigogera.voicecalculator.voice

/** Conservative currency-ended segmentation. Keep unclear boundaries intact for editing. */
object BatchReview {
    data class Row(val start: Int, val end: Int, val candidate: Candidate)
    private val endPrice = Regex("(?iu)(?:^|\\s)(?:روپے|روپیہ|روپیے|रुपये|रुपए|रुपया|rupees|rupee|pkr|rs)(?:[،,।.!?؛;]*)(?=\\s|$)")
    private fun complete(c: Candidate) = c.name.isNotBlank() && c.quantity != null &&
        c.unit != null && c.price != null && !c.conflictingMarkers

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
