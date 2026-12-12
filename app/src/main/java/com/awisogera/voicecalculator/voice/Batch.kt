package com.awasigogera.voicecalculator.voice

import com.awasigogera.voicecalculator.domain.*
import java.util.UUID

@kotlinx.serialization.Serializable
data class ReviewRow(
    val id: String,
    val start: Int,
    val end: Int,
    val raw: String,
    val text: String = raw,
    val choice: PriceMode? = null,
    val correction: Item? = null,
    val selected: Boolean = false
) {
    val candidate by lazy { BillParser.parse(text.trim().trimEnd(',', '،', ';', '؛', '۔', '।')) }

    fun item(currency: Currency, alternative: PriceMode? = choice): Item? {
        correction?.let { return it }
        val c = candidate
        if (c.conflictingMarkers || c.mentionedCurrency?.let { it != currency } == true) return null
        if (alternative != null && c.mode != null && c.mode != alternative) return null
        val mode = c.mode ?: alternative ?: return null
        val unit = c.unit ?: return null
        if (unit == UnitType.OTHER || !unit.compatible(c.rateUnit ?: unit)) return null
        val quantity = c.quantity ?: return null
        val price = c.price ?: return null
        if (c.name.isBlank() || c.name.length > 100 || quantity.signum() <= 0 ||
            decimal(quantity.toPlainString(), 6) == null || decimal(price.toPlainString(), 2) == null) return null
        return Item(id, c.name, quantity, unit, mode = mode, price = price, originalPhrase = raw,
            rateUnit = if (mode == PriceMode.PER_UNIT) c.rateUnit ?: unit else unit)
    }

    fun decide(mode: PriceMode) = if (correction == null && candidate.mode == null &&
        !candidate.conflictingMarkers) copy(choice = mode, selected = selected && choice == mode) else this
}

object Batch {
    private val boundary = Regex(
        """(?i)(?<![\p{L}\p{M}])(?:روپے|روپیہ|روپیے|रुपये|रुपए|रुपया|रूपये|rupees?|rupaye?|rupe|pkr|inr|usd|aed|rs)(?![\p{L}\p{M}])(?:[ ،,۔।.]+(?:اور |और |and |aur )?)?|[؛;\n]+|(?<!\d)[،,]|[،,](?!\d)"""
    )

    private val trailingConnector = Regex("""(?i)\s+(?:اور|और|and|aur)$""")

    fun parse(source: String, session: String = UUID.randomUUID().toString()): List<ReviewRow> {
        require(source.length <= 1500)
        val rows = mutableListOf<ReviewRow>()
        var start = 0
        fun emit(end: Int) {
            val raw = source.substring(start, end)
            if (raw.isNotBlank()) rows += ReviewRow(UUID.nameUUIDFromBytes("$session:$start".toByteArray()).toString(), start, end, raw)
            start = end
        }
        for (match in boundary.findAll(source)) {
            if (rows.size >= 49) break
            val end = match.range.last + 1
            val part = source.substring(start, end)
            val clean = part.trim().replace(trailingConnector, "")
                .trimEnd(',', '،', '۔', '।', '.').trimEnd()
            val parsed = BillParser.parse(clean)
            if (match.value.first() in "؛;\n" ||
                (parsed.quantity != null && parsed.unit != null && parsed.price != null && parsed.name.isNotBlank())) {
                emit(end)
                if (rows.lastOrNull()?.start == end - part.length) {
                    rows[rows.lastIndex] = rows.last().copy(text = clean)
                }
            }
        }
        if (start < source.length) emit(source.length)
        return rows
    }

    fun apply(draft: Draft, rows: List<ReviewRow>): Pair<Draft, List<ReviewRow>> {
        val used = draft.items.mapTo(mutableSetOf()) { it.id }
        val additions = rows.filter { it.selected }.mapNotNull { it.item(draft.currency) }
            .filter { used.add(it.id) }
        return draft.copy(items = draft.items + additions) to rows.filterNot { it.id in used }
    }
}
