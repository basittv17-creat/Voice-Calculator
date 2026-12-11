package com.awasigogera.voicecalculator.data

import androidx.room.withTransaction
import com.awasigogera.voicecalculator.domain.*
import kotlinx.coroutines.flow.map
import java.util.UUID

class BillConflict : IllegalStateException()

class BillingRepository(private val database: BillingDatabase) {
    private val dao = database.billing()
    val history = dao.history().map { rows -> rows.map(StoredBill::toDomain) }
    val settings = dao.settings().map { row ->
        row?.let {
            Settings(Language.valueOf(it.language), Currency.valueOf(it.currency), Digits.valueOf(it.digits),
                it.speechModel, SpeechModelStatus.valueOf(it.speechStatus))
        } ?: Settings()
    }

    suspend fun writeSettings(settings: Settings) = dao.writeSettings(
        SettingsEntity(language = settings.language.name, currency = settings.currency.name,
            digits = settings.digits.name, speechModel = settings.speechModel,
            speechStatus = settings.speechStatus.name)
    )

    suspend fun save(draft: Draft): Bill {
        require(draft.items.isNotEmpty())
        val total = totals(draft)
        return database.withTransaction {
            val existing = draft.savedId?.let {
                dao.find(it)?.takeIf { row -> row.revision == draft.expectedRevision } ?: throw BillConflict()
            }
            val id = existing?.id ?: UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val row = BillEntity(
                id, existing?.number ?: allocateNumber(),
                existing?.createdAt ?: now, now, (existing?.revision ?: 0) + 1,
                draft.customer, draft.notes, draft.currency.name,
                total.subtotal.toPlainString(), total.discount.toPlainString(), "FIXED",
                total.grandTotal.toPlainString(), total.received.toPlainString(),
                total.balance.toPlainString(), total.direction.name, true
            )
            val items = draft.items.mapIndexed { position, item ->
                ItemEntity(item.id, id, position, item.name, item.quantity.toPlainString(),
                    item.unit.name, item.customUnit, item.mode.name,
                    item.price.toPlainString().takeIf { item.mode == PriceMode.PER_UNIT },
                    item.lineTotal(draft.currency).toPlainString(), item.originalPhrase)
            }
            dao.writeBill(row)
            dao.clearItems(id)
            dao.writeItems(items)
            StoredBill(row, items).toDomain()
        }
    }

    private suspend fun allocateNumber(): String {
        val next = dao.nextNumber() ?: 1L
        dao.writeNumber(BillNumberCounter(nextNumber = next + 1))
        return "VC-${next.toString().padStart(6, '0')}"
    }

    suspend fun delete(bill: Bill) {
        if (dao.delete(bill.id, bill.revision) == 0) throw BillConflict()
    }
}

private fun StoredBill.toDomain() = with(bill) {
    val draft = Draft(id, revision, items.sortedBy(ItemEntity::position).map {
        Item(it.id, it.name, it.quantity.toBigDecimal(), UnitType.valueOf(it.unit), it.customUnit,
            PriceMode.valueOf(it.mode), (it.unitPrice ?: it.lineTotal).toBigDecimal(), it.originalPhrase)
    }, Currency.valueOf(currency), discount, received, customer, notes)
    Bill(id, number, createdAt, updatedAt, revision, draft,
        Totals(subtotal.toBigDecimal(), discount.toBigDecimal(), grandTotal.toBigDecimal(),
            received.toBigDecimal(), balance.toBigDecimal(), BalanceDirection.valueOf(direction)))
}
