package com.awasigogera.voicecalculator

import android.Manifest
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Actual app launch, first-use localized UI and emulator audio capture smoke, no speech-quality claim. */
@RunWith(AndroidJUnit4::class)
class UiOfflineSmokeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val automation = instrumentation.uiAutomation

    @Test fun firstLaunchLanguageAndAudioRecord() {
        if (InstrumentationRegistry.getArguments().getString("ciOffline") == "true") {
            assertEquals(1, Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0))
            assertEquals(0, Settings.Global.getInt(context.contentResolver, "wifi_on", -1))
        }
        context.getSharedPreferences("voice-guide", 0).edit().clear().commit()
        automation.grantRuntimePermission(context.packageName, Manifest.permission.RECORD_AUDIO)
        val activity = instrumentation.startActivitySync(Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            waitFor("آواز سے درست بل کیسے بنائیں؟")
            click("हिन्दी")
            waitFor("आवाज़ से सही बिल कैसे बनाएँ?")
            click("समझ गया")
            waitFor("Voice Calculator")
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
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    private fun find(node: AccessibilityNodeInfo?, label: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.contains(label) == true ||
            node.contentDescription?.toString()?.contains(label) == true) return node
        for (i in 0 until node.childCount) find(node.getChild(i), label)?.let { return it }
        return null
    }
    private fun waitFor(label: String): AccessibilityNodeInfo {
        val deadline = SystemClock.elapsedRealtime() + 15000
        while (SystemClock.elapsedRealtime() < deadline) {
            find(automation.rootInActiveWindow, label)?.let { return it }
            SystemClock.sleep(150)
        }
        throw AssertionError("Missing visible UI text: " + label)
    }
    private fun click(label: String) {
        var node: AccessibilityNodeInfo? = waitFor(label)
        while (node != null) {
            if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
            node = node.parent
        }
        throw AssertionError("Could not click: " + label)
    }
}
