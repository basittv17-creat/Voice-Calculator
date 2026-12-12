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

    suspend fun recover() = dao.workspace()?.let { kotlinx.serialization.json.Json.decodeFromString<Workspace>(it) }
    suspend fun checkpoint(value: Workspace) = dao.checkpoint(WorkspaceEntity(content = value.encode()))
    suspend fun save(draft: Draft, afterSave: Workspace? = null): Bill {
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
                total.subtotal.toPlainString(), total.discount.toPlainString(), if (draft.percent) "PERCENT" else "FIXED",
                total.grandTotal.toPlainString(), total.received.toPlainString(),
                total.balance.toPlainString(), total.direction.name, draft.shop, draft.discount.takeIf { draft.percent }, true
            )
            val items = draft.items.mapIndexed { position, item ->
                ItemEntity(item.id, id, position, item.name, item.quantity.toPlainString(),
                    item.unit.name, item.customUnit, item.mode.name,
                    item.price.toPlainString().takeIf { item.mode == PriceMode.PER_UNIT },
                    item.lineTotal(draft.currency).toPlainString(), item.rateUnit.name, item.originalPhrase)
            }
            dao.writeBill(row)
            dao.clearItems(id)
            dao.writeItems(items)
            if (afterSave != null) checkpoint(afterSave)
            StoredBill(row, items).toDomain()
        }
    }

    suspend fun backup() = HistoryBackup(1, dao.allBills())

    suspend fun restore(backup: HistoryBackup, replace: Boolean) {
        backup.validate()
        database.withTransaction {
            if (replace) dao.clearHistory()
            val existing = dao.allBills()
            val ids = existing.mapTo(mutableSetOf()) { it.bill.id }
            val numbers = existing.mapTo(mutableSetOf()) { it.bill.number }
            val maximum = (numbers + backup.bills.map { it.bill.number }).maxOfOrNull {
                it.removePrefix("VC-").toLong()
            } ?: 0L
            dao.writeNumber(BillNumberCounter(nextNumber = maxOf(dao.nextNumber() ?: 1L, maximum + 1)))
            for (stored in backup.bills) {
                if (!ids.add(stored.bill.id)) continue
                val number = if (numbers.add(stored.bill.number)) stored.bill.number else allocateNumber()
                dao.writeBill(stored.bill.copy(number = number))
                dao.writeItems(stored.items)
            }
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

internal fun StoredBill.toDomain() = with(bill) {
    val draft = Draft(id, revision, items.sortedBy(ItemEntity::position).map {
        Item(it.id, it.name, it.quantity.toBigDecimal(), UnitType.valueOf(it.unit), it.customUnit,
            PriceMode.valueOf(it.mode), (it.unitPrice ?: it.lineTotal).toBigDecimal(), it.originalPhrase, UnitType.valueOf(it.rateUnit ?: it.unit))
    }, Currency.valueOf(currency), percentInput ?: discount, received, customer, notes, shop.orEmpty(), discountType == "PERCENT")
    Bill(id, number, createdAt, updatedAt, revision, draft,
        Totals(subtotal.toBigDecimal(), discount.toBigDecimal(), grandTotal.toBigDecimal(),
            received.toBigDecimal(), balance.toBigDecimal(), BalanceDirection.valueOf(direction)))
}
