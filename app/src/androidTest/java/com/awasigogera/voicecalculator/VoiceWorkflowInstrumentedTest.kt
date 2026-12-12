package com.awasigogera.voicecalculator

import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.awasigogera.voicecalculator.data.BillingDatabase
import com.awasigogera.voicecalculator.data.BillingRepository
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.ui.BillViewModel
import com.awasigogera.voicecalculator.ui.Screen
import com.awasigogera.voicecalculator.voice.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Deterministic state-machine coverage, not acoustic recognition. */
@RunWith(AndroidJUnit4::class)
class VoiceWorkflowInstrumentedTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private class FakeEngine(private val sample: String) : SpeechRecognitionEngine {
        override val modelStates = MutableStateFlow(Language.entries.associateWith { SpeechModelStatus.BUNDLED })
        private var done = CompletableDeferred<Unit>()
        override fun finish() { done.complete(Unit) }
        override suspend fun transcribe(language: Language, onListening: () -> Unit,
            onPartial: (String) -> Unit, onProcessing: () -> Unit): TranscriptionResult {
            done = CompletableDeferred()
            onListening()
            onPartial(sample.substringBefore(' '))
            done.await()
            onProcessing()
            return TranscriptionResult(sample, language)
        }
    }

    @Test fun urduPermissionPartialFinalReviewUndo() = exercise(Language.URDU,
        "چاول ایک کلو کل قیمت دو سو روپے آٹا دو کلو کل قیمت چار سو روپے")
    @Test fun hindiPermissionPartialFinalReviewUndo() = exercise(Language.HINDI,
        "चावल एक किलो कुल कीमत दो सौ रुपये आटा दो किलो कुल कीमत चार सौ रुपये")

    private fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)
    private fun await(message: String, check: () -> Boolean) {
        repeat(200) {
            var ready = false
            main { ready = check() }
            if (ready) return
            Thread.sleep(25)
        }
        fail(message)
    }

    private fun exercise(language: Language, sample: String) {
        val db = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, BillingDatabase::class.java).build()
        val repository = BillingRepository(db)
        runBlocking { repository.writeSettings(Settings(language = language)) }
        lateinit var model: BillViewModel
        try {
            main {
                model = BillViewModel(repository, SpeechRecognitionRepository(FakeEngine(sample)))
            }
            await("Preferences not restored") { model.preferencesLoaded && model.settings.language == language }
            main {
                model.voiceAction(true) { fail("Unexpected permission request") }
            }
            await("Home partial missing") { (model.voiceState as? VoiceInputState.Listening)?.provisional != null }
            main {
                model.finishVoice()
                model.finishVoice()
            }
            await("Home final missing") { model.transcript == sample }
            main {
                assertTrue(model.pending.isEmpty())
                model.calculateSpeech()
                val stable = model.pending
                model.calculateSpeech()
                assertEquals(stable, model.pending)
                model.updateTranscript(sample + " ")
                model.calculateSpeech()
                assertEquals(2, model.pending.size)
                model.confirmRows()
                assertEquals("600.00", model.subtotal.toPlainString())
                model.undoAddition()
                model.pending.toList().forEach { model.revise(it, emptyList()) }
                model.open(Screen.VOICE)
                model.voiceAction(false) { }
                assertEquals(VoiceInputState.RequestingPermission, model.voiceState)
                model.microphoneResult(false)
                assertEquals(VoiceInputState.PermissionDenied, model.voiceState)
                assertTrue(model.draft.items.isEmpty())
                model.voiceAction(true) { fail("Unexpected permission request") }
            }
            await("Partial text absent") { (model.voiceState as? VoiceInputState.Listening)?.provisional != null }
            main {
                assertTrue(model.activeTranscript.isEmpty())
                assertTrue(model.pending.isEmpty())
                assertTrue(model.draft.items.isEmpty())
                model.finishVoice()
            }
            await("Final result absent") { model.voiceState is VoiceInputState.Recognized }
            main {
                val result = (model.voiceState as VoiceInputState.Recognized).result
                model.acceptSpeech(result, result.text, false)
                assertEquals(sample, model.activeTranscript)
                model.reviewText()
                assertEquals(2, model.pending.size)
                model.pending.toList().forEach { row ->
                    assertNotNull(row.item(Currency.PKR))
                    model.revise(row, listOf(row.copy(selected = true)))
                }
                model.confirmRows()
                assertEquals(2, model.draft.items.size)
                assertEquals("600.00", model.subtotal.toPlainString())
                assertEquals("3", model.draft.items.sumOf { it.quantity }.toPlainString())
                model.confirmRows()
                assertEquals(2, model.draft.items.size)
                model.undoAddition()
                assertTrue(model.draft.items.isEmpty())
                assertEquals(2, model.pending.size)
                model.voiceAction(true) { fail("Unexpected permission request") }
            }
            await("Second session did not start") { model.voiceState is VoiceInputState.Listening }
            main {
                model.stopMicrophone()
                assertEquals(VoiceInputState.Idle, model.voiceState)
                assertTrue(model.draft.items.isEmpty())
                assertEquals(2, model.pending.size)
            }
        } finally {
            main { model.viewModelScope.cancel() }
            instrumentation.waitForIdleSync()
            db.close()
        }
    }
}
