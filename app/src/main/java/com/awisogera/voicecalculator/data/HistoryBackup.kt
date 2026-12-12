package com.awasigogera.voicecalculator.data

import com.awasigogera.voicecalculator.domain.*
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class HistoryBackup(val version: Int, val bills: List<StoredBill>) {
    fun validate() {
        require(version == 1 && bills.size <= 10000)
        val ids = mutableSetOf<String>()
        val numbers = mutableSetOf<String>()
        val rows = mutableSetOf<String>()
        for (stored in bills) {
            val header = stored.bill
            UUID.fromString(header.id)
            require(ids.add(header.id) && numbers.add(header.number))
            require(header.number.matches(Regex("VC-[0-9]{1,15}")))
            require(header.revision > 0 && header.saved && stored.items.isNotEmpty())
            require(header.discountType in setOf("FIXED", "PERCENT"))
            require((header.percentInput != null) == (header.discountType == "PERCENT"))
            require(stored.items.map { it.position }.sorted() == stored.items.indices.toList())
            val bill = stored.toDomain()
            require(totals(bill.draft) == bill.totals)
            val byId = bill.draft.items.associateBy { it.id }
            for (item in stored.items) {
                UUID.fromString(item.id)
                require(item.billId == header.id && rows.add(item.id))
                require((item.unitPrice != null) == (item.mode == PriceMode.PER_UNIT.name))
                require(byId.getValue(item.id).lineTotal(bill.draft.currency) == item.lineTotal.toBigDecimal())
            }
        }
    }

    fun write(output: OutputStream) {
        val bytes = Json.encodeToString(this).toByteArray()
        require(bytes.size <= LIMIT)
        output.write(bytes)
    }

    companion object {
        private const val LIMIT = 16 * 1024 * 1024
        fun read(input: InputStream): HistoryBackup {
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16384)
            while (true) {
                val count = input.read(chunk)
                if (count < 0) break
                require(buffer.size() + count <= LIMIT)
                buffer.write(chunk, 0, count)
            }
            return Json.decodeFromString<HistoryBackup>(buffer.toString("UTF-8")).also { it.validate() }
        }
    }
}
