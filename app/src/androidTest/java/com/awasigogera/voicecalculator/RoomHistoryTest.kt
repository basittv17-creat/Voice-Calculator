package com.awasigogera.voicecalculator

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.awasigogera.voicecalculator.data.BillConflict
import com.awasigogera.voicecalculator.data.BillingDatabase
import com.awasigogera.voicecalculator.data.BillingRepository
import com.awasigogera.voicecalculator.data.MIGRATION_1_2
import com.awasigogera.voicecalculator.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHistoryTest {
    @Test
    fun migratesVersionOneBillWithoutChangingMoneyOrUnit() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-" + UUID.randomUUID() + ".db"
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        try {
            SQLiteDatabase.openOrCreateDatabase(file, null).use { v1 ->
                // The checked-in version 1 entities define this schema; no destructive fallback.
                v1.execSQL("""CREATE TABLE bills (
                    id TEXT NOT NULL PRIMARY KEY, number TEXT NOT NULL, createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL, revision INTEGER NOT NULL, customer TEXT NOT NULL,
                    notes TEXT NOT NULL, currency TEXT NOT NULL, subtotal TEXT NOT NULL, discount TEXT NOT NULL,
                    discountType TEXT NOT NULL, grandTotal TEXT NOT NULL, received TEXT NOT NULL,
                    balance TEXT NOT NULL, direction TEXT NOT NULL, saved INTEGER NOT NULL)""")
                v1.execSQL("CREATE UNIQUE INDEX index_bills_number ON bills (number)")
                v1.execSQL("""CREATE TABLE bill_items (
                    id TEXT NOT NULL PRIMARY KEY, billId TEXT NOT NULL, position INTEGER NOT NULL,
                    name TEXT NOT NULL, quantity TEXT NOT NULL, unit TEXT NOT NULL, customUnit TEXT NOT NULL,
                    mode TEXT NOT NULL, unitPrice TEXT, lineTotal TEXT NOT NULL, originalPhrase TEXT,
                    FOREIGN KEY(billId) REFERENCES bills(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
                v1.execSQL("CREATE INDEX index_bill_items_billId ON bill_items (billId)")
                v1.execSQL("""CREATE TABLE app_settings (id INTEGER NOT NULL PRIMARY KEY, language TEXT NOT NULL,
                    currency TEXT NOT NULL, digits TEXT NOT NULL, speechModel TEXT, speechStatus TEXT NOT NULL)""")
                v1.execSQL("CREATE TABLE bill_number_counter (id INTEGER NOT NULL PRIMARY KEY, nextNumber INTEGER NOT NULL)")
                v1.execSQL("""INSERT INTO bills VALUES
                    ('old-bill','VC-000001',1,1,1,'','','PKR','200.00','0.00','FIXED','200.00','0.00','200.00','DUE',1)""")
                v1.execSQL("""INSERT INTO bill_items VALUES
                    ('old-row','old-bill',0,'چاول','2','KG','','PER_UNIT','100','200.00',NULL)""")
                v1.execSQL("INSERT INTO bill_number_counter VALUES (1,2)")
                v1.version = 1
            }
            val db = Room.databaseBuilder(context, BillingDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2).build()
            try {
                val repo = BillingRepository(db)
                val bill = repo.history.first().single()
                assertEquals("VC-000001", bill.number)
                assertEquals(UnitType.KG, bill.draft.items.single().rateUnit)
                assertEquals("200.00", bill.totals.grandTotal.toPlainString())
                assertNull(repo.recover())
            } finally {
                db.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun reopenEditRollbackAndDelete() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "test-" + UUID.randomUUID() + ".db"
        fun open() = Room.databaseBuilder(context, BillingDatabase::class.java, file).build()
        var database = open()
        try {
            val initial = BillingRepository(database)
            val row = Item(name = "دودھ", unit = UnitType.L, quantity = "2.5".toBigDecimal(),
                mode = PriceMode.PER_UNIT, price = "125.50".toBigDecimal())
            val saved = initial.save(Draft(items = listOf(row), received = "400"))
            initial.writeSettings(Settings(language = Language.HINDI))
            val workspace = com.awasigogera.voicecalculator.data.Workspace(Draft(),
                com.awasigogera.voicecalculator.voice.Batch.parse("Tea 2 kg total 120 rupees"), "pending", 123L)
            initial.checkpoint(workspace)
            database.close()
            database = open()
            val repo = BillingRepository(database)
            assertEquals(workspace, repo.recover())
            assertEquals(Language.HINDI, repo.settings.first().language)
            assertEquals(saved, repo.history.first().single())
            assertEquals("86.25", saved.totals.balance.toPlainString())

            val edited = repo.save(saved.draft.copy(discount = "10"))
            assertEquals(saved.number, edited.number)
            assertEquals(saved.createdAt, edited.createdAt)
            assertTrue(runCatching { repo.save(saved.draft) }.exceptionOrNull() is BillConflict)
            assertTrue(runCatching { repo.delete(saved) }.exceptionOrNull() is BillConflict)

            // Duplicate primary keys must roll back the header and deletion of old rows.
            assertTrue(runCatching {
                repo.save(edited.draft.copy(items = listOf(row, row)))
            }.isFailure)
            assertEquals(edited, repo.history.first().single())
            repo.delete(edited)
            assertTrue(repo.history.first().isEmpty())
            val replacement = repo.save(Draft(items = listOf(row)))
            assertNotEquals(edited.number, replacement.number)
        } finally {
            database.close()
            context.deleteDatabase(file)
        }
    }
}
