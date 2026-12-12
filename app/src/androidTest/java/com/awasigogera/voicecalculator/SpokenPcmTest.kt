package com.awasigogera.voicecalculator

import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.awasigogera.voicecalculator.data.BillingDatabase
import com.awasigogera.voicecalculator.data.BillingRepository
import com.awasigogera.voicecalculator.domain.Language
import com.awasigogera.voicecalculator.domain.Settings
import com.awasigogera.voicecalculator.ui.BillViewModel
import com.awasigogera.voicecalculator.ui.CalculatorUi
import com.awasigogera.voicecalculator.voice.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

/** Human read speech via test PCM, NOT a device microphone or spoken grocery benchmark. */
class SpokenPcmTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun urdu() = exercise(Language.URDU, "ur_pk", "کے ساتھ",
        "چاول ایک کلو کل قیمت دو سو روپے، آٹا دو کلو کل قیمت چار سو روپے")
    @Test fun hindi() = exercise(Language.HINDI, "hi_in", "धुआँ",
        "चावल एक किलो कुल कीमत दो सौ रुपये, आटा दो किलो कुल कीमत चार सौ रुपये")

    private fun exercise(language: Language, code: String, anchor: String, correction: String) {
        val inst = InstrumentationRegistry.getInstrumentation()
        val context = inst.targetContext
        val bytes = inst.context.assets.open("fleurs/$code.pcm").use { it.readBytes() }
        val audio = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val fed = AtomicBoolean()
        val closed = AtomicBoolean()
        val engine = LocalEngine(context) {
            object : PcmSource {
                override suspend fun read(samples: ShortArray, offset: Int, size: Int): Int {
                    if (!audio.hasRemaining()) {
                        fed.set(true)
                        return 0
                    }
                    delay(20)
                    val n = minOf(size, audio.remaining())
                    audio.get(samples, offset, n)
                    return n
                }
                override fun fallback() = false
                override fun close() { closed.set(true) }
            }
        }
        val db = Room.inMemoryDatabaseBuilder(context, BillingDatabase::class.java).build()
        val repo = BillingRepository(db)
        runBlocking { repo.writeSettings(Settings(language = language)) }
        lateinit var model: BillViewModel
        try {
            ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario ->
                scenario.onActivity { host ->
                    model = BillViewModel(repo, SpeechRecognitionRepository(engine))
                    host.setContent {
                        CalculatorUi(model, { model.voiceAction(true) { error("PCM fixture") } }, {}, {}, {})
                    }
                }
                compose.waitUntil(20000) { model.preferencesLoaded }
                val field = compose.onNodeWithTag("transcript")
                fun text() = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
                field.assertTextEquals("")
                compose.onNodeWithTag("speech").assertDoesNotExist()
                val start = SystemClock.elapsedRealtime()
                compose.onNodeWithTag("mic").performClick()
                compose.waitUntil(40000) { compose.onAllNodesWithTag("speech").fetchSemanticsNodes().isNotEmpty() }
                val onset = SystemClock.elapsedRealtime()
                compose.waitUntil(18000) { text().isNotBlank() }
                val partial = SystemClock.elapsedRealtime()
                compose.onNodeWithTag("calculate").assertIsNotEnabled()
                compose.waitUntil(14000) { fed.get() }
                val stop = SystemClock.elapsedRealtime()
                compose.onNodeWithTag("stop").performClick()
                compose.waitUntil(60000) { model.voiceState == VoiceInputState.Idle && model.transcript.isNotBlank() }
                Log.i("VoiceFixture", "$code onsetMs=${onset-start} partialMs=${partial-onset} finalMs=${SystemClock.elapsedRealtime()-stop}")
                assertTrue(closed.get())
                assertTrue(text().contains(anchor))
                assertEquals(model.transcript, text())
                compose.onNodeWithTag("speech").assertDoesNotExist()
                compose.onNodeWithTag("sheet").assertDoesNotExist()
                // Non-grocery speech goes through the real parser. Never infer a bill from it.
                compose.onNodeWithTag("calculate").performClick()
                assertTrue(model.pending.isNotEmpty())
                assertTrue(model.pending.none { it.selected })
                // Explicit user replacement is a separate typed billing check.
                field.performTextReplacement(correction)
                compose.onNodeWithTag("calculate").performClick()
                assertEquals(2, model.pending.size)
                compose.onAllNodes(hasText("600.00 PKR") and hasAnyAncestor(hasTestTag("sheet"))).assertCountEquals(1)
            }
        } finally {
            inst.runOnMainSync { model.viewModelScope.cancel() }
            db.close()
        }
    }
}
