package com.awasigogera.voicecalculator

import android.Manifest
import android.content.Intent
import android.net.wifi.WifiManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.*
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Actual app launch, first-use localized UI and emulator audio capture smoke, no speech-quality claim. */
@RunWith(AndroidJUnit4::class)
class UiOfflineSmokeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val automation = instrumentation.uiAutomation

    @get:Rule val compose = createEmptyComposeRule()

    private fun assertAirplaneMode() {
        if (InstrumentationRegistry.getArguments().getString("ciOffline") == "true") {
            assertEquals(1, Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0))
            automation.adoptShellPermissionIdentity(Manifest.permission.ACCESS_WIFI_STATE)
            try {
                val wifi = requireNotNull(context.getSystemService(WifiManager::class.java))
                assertEquals("Wi-Fi radio must be disabled", WifiManager.WIFI_STATE_DISABLED, wifi.wifiState)
            } finally {
                automation.dropShellPermissionIdentity()
            }
        }
    }

    @Test fun firstLaunchSwitchesGuideLanguage() {
        assertAirplaneMode()
        assertTrue(context.getSharedPreferences("voice-guide", 0).edit().clear().commit())
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use {
            waitFor("Voice Calculator")
            compose.onNodeWithTag("transcript").assertTextEquals("")
            compose.onNodeWithTag("calculate").assertIsNotEnabled()
            compose.onNodeWithTag("sheet").assertDoesNotExist()
            compose.onNodeWithText("?").performClick()
            waitFor("آواز سے درست بل کیسے بنائیں؟")
            compose.onNode(hasText("हिन्दी") and hasClickAction()).performClick()
            waitFor("आवाज़ से सही बिल कैसे बनाएँ?")
            compose.onNode(hasText("समझ गया") and hasClickAction()).performClick()
            waitFor("Voice Calculator")
            for (sample in listOf("چاول ایک کلو کل قیمت دو سو روپے، آٹا دو کلو کل قیمت چار سو روپے",
                "चावल एक किलो कुल कीमत दो सौ रुपये, आटा दो किलो कुल कीमत चार सौ रुपये")) {
                val field = compose.onNodeWithTag("transcript")
                field.performTextReplacement("1")
                field.performTextReplacement(sample)

                repeat(2) { compose.onNodeWithTag("calculate").performClick() }
                compose.onNodeWithTag("sheet").assertExists()
                compose.onAllNodes(hasText("600.00 PKR") and hasAnyAncestor(hasTestTag("sheet"))).assertCountEquals(1)
            }
        }
    }

    /** Exercises production init, AudioRecord and Stop on the silent CI guest. */
    @Test fun silentProductionSessionStopsWithoutSpeechBadge() {
        assertAirplaneMode()
        automation.grantRuntimePermission(context.packageName, Manifest.permission.RECORD_AUDIO)
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use {
            waitFor("Voice Calculator")
            val field = compose.onNodeWithTag("transcript")
            val before = field.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText]
            compose.onNodeWithTag("speech").assertDoesNotExist()
            compose.onNodeWithTag("mic").performClick()
            compose.waitUntil(45000) {
                compose.onAllNodesWithTag("capturing").fetchSemanticsNodes().isNotEmpty()
            }
            SystemClock.sleep(1600)
            compose.onNodeWithTag("speech").assertDoesNotExist()
            compose.onNodeWithTag("stop").assertIsEnabled().performClick()
            compose.waitUntil(20000) {
                compose.onAllNodes(hasTestTag("mic") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("status").assertExists()
            compose.onNodeWithTag("speech").assertDoesNotExist()
            compose.onNodeWithTag("stop").assertIsNotEnabled()
            assertEquals(before, field.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText])
        }
    }

    @Test fun captureOfflinePcm() {
        assertAirplaneMode()
        automation.grantRuntimePermission(context.packageName, Manifest.permission.RECORD_AUDIO)
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use {
            // Test the OS recording path while the real activity is foregrounded.
            // Silence is valid here. This is not an ASR or microphone fidelity measurement.
            val channel = AudioFormat.CHANNEL_IN_MONO
            val format = AudioFormat.ENCODING_PCM_16BIT
            val minimum = AudioRecord.getMinBufferSize(16000, channel, format)
            assertTrue(minimum > 0)
            val record = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000,
                channel, format, maxOf(minimum, 4096))
            val buffer = ShortArray(320)
            try {
                assertEquals(AudioRecord.STATE_INITIALIZED, record.state)
                record.startRecording()
                assertEquals(AudioRecord.RECORDSTATE_RECORDING, record.recordingState)
                var read = 0
                val deadline = SystemClock.elapsedRealtime() + 5000
                while (read == 0 && SystemClock.elapsedRealtime() < deadline) {
                    read = record.read(buffer, 0, buffer.size, AudioRecord.READ_NON_BLOCKING)
                    if (read == 0) SystemClock.sleep(20)
                }
                assertTrue("AudioRecord returned no PCM frames: " + read, read > 0)
                record.stop()
                assertEquals(AudioRecord.RECORDSTATE_STOPPED, record.recordingState)
            } finally {
                buffer.fill(0)
                record.release()
            }
        }
    }

    private fun waitFor(label: String) {
        val matcher = hasText(label)
        compose.waitUntil(timeoutMillis = 20000) {
            compose.onAllNodes(matcher).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
        compose.onNodeWithText(label).assertIsDisplayed()
    }
}
