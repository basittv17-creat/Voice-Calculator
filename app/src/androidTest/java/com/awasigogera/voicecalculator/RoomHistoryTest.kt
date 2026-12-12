package com.awasigogera.voicecalculator

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.awasigogera.voicecalculator.data.BillConflict
import com.awasigogera.voicecalculator.data.BillingDatabase
import com.awasigogera.voicecalculator.data.BillingRepository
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
