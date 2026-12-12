package com.awasigogera.voicecalculator

import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.awasigogera.voicecalculator.data.BillingDatabase
import com.awasigogera.voicecalculator.data.BillingRepository
import com.awasigogera.voicecalculator.data.HistoryBackup
import com.awasigogera.voicecalculator.domain.Item
import com.awasigogera.voicecalculator.domain.PriceMode
import com.awasigogera.voicecalculator.domain.UnitType
import com.awasigogera.voicecalculator.export.BillDocument
import com.awasigogera.voicecalculator.export.BillExports
import com.awasigogera.voicecalculator.export.ExportFormat
import com.awasigogera.voicecalculator.ui.BillViewModel
import com.awasigogera.voicecalculator.ui.Screen
import com.awasigogera.voicecalculator.voice.SpeechRecognitionRepository
import com.awasigogera.voicecalculator.voice.UnavailableSpeechEngine
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(AndroidJUnit4::class)
class ManualBillExportTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private fun main(block: () -> Unit) = instrumentation.runOnMainSync(block)

    private fun waitUntil(check: () -> Boolean) {
        repeat(200) {
            var ready = false
            main { ready = check() }
            if (ready) return
            Thread.sleep(25)
        }
        fail("Bill state did not settle")
    }

    @Suppress("DEPRECATION")
    @Test fun manualEditSaveRestoreAndShareExports() {
        val database = Room.inMemoryDatabaseBuilder(context, BillingDatabase::class.java).build()
        val repository = BillingRepository(database)
        lateinit var model: BillViewModel
        lateinit var document: BillDocument
        val rice = Item(name = "چاول", quantity = "1".toBigDecimal(), unit = UnitType.KG,
            mode = PriceMode.LINE_TOTAL, price = "200".toBigDecimal())
        try {
            main { model = BillViewModel(repository, SpeechRecognitionRepository(UnavailableSpeechEngine)) }
            waitUntil { model.preferencesLoaded }
            main {
                model.newBill()
                model.editItem()
                model.applyItem(rice)
                model.editItem(rice)
                model.applyItem(rice.copy(price = "400".toBigDecimal()))
                model.duplicateItem(model.draft.items.single())
                assertEquals(2, model.draft.items.map { it.id }.toSet().size)
                model.removeItem(model.draft.items.last())
                assertEquals("400.00", model.subtotal.toPlainString())
                model.checkout()
                model.save()
            }
            waitUntil { model.screen == Screen.SAVED && !model.busy }
            main { document = requireNotNull(model.document()) }
            runBlocking {
                val bill = repository.history.first().single()
                val bytes = ByteArrayOutputStream().also { repository.backup().write(it) }.toByteArray()
                repository.delete(bill)
                assertTrue(repository.history.first().isEmpty())
                repository.restore(HistoryBackup.read(bytes.inputStream()), replace = true)
                assertEquals(bill, repository.history.first().single())

                for (format in ExportFormat.entries) {
                    val intent = BillExports.share(context, document, format)
                    assertEquals(Intent.ACTION_SEND, intent.action)
                    assertEquals(format.mime, intent.type)
                    if (format == ExportFormat.TEXT) {
                        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                        assertTrue(text.contains("چاول") && text.contains("400.00"))
                        continue
                    }
                    val uri = requireNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
                    assertEquals("content", uri.scheme)
                    assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
                    when (format) {
                        ExportFormat.PDF -> {
                            val fd = requireNotNull(context.contentResolver.openFileDescriptor(uri, "r"))
                            PdfRenderer(fd).use { pdf -> assertTrue(pdf.pageCount > 0) }
                        }
                        ExportFormat.CSV -> {
                            val csv = requireNotNull(context.contentResolver.openInputStream(uri))
                                .bufferedReader().use { it.readText() }
                            assertTrue(csv.contains("چاول") && csv.contains("400.00"))
                        }
                        ExportFormat.XLSX -> {
                            val input = requireNotNull(context.contentResolver.openInputStream(uri))
                            ZipInputStream(input).use { zip ->
                                val sheet = generateSequence { zip.nextEntry }
                                    .first { it.name == "xl/worksheets/sheet1.xml" }
                                assertNotNull(sheet)
                                val xml = zip.readBytes().decodeToString()
                                assertTrue(xml.contains("چاول") && xml.contains("<v>400.00</v>"))
                            }
                        }
                        ExportFormat.TEXT -> error("Text verified above")
                    }
                }
            }
        } finally {
            main { model.viewModelScope.cancel() }
            instrumentation.waitForIdleSync()
            database.close()
        }
    }
}
