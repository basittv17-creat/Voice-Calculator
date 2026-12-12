package com.awasigogera.voicecalculator

import android.media.MediaPlayer
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PackagedGuidePlaybackTest {
    @Test fun urduStartsStopsAndReplays() = exercise("guide_ur_pk")
    @Test fun hindiStartsStopsAndReplays() = exercise("guide_hi_in")

    private fun exercise(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resource = context.resources.getIdentifier(name, "raw", context.packageName)
        assertTrue("Missing packaged recording $name", resource != 0)
        val player = requireNotNull(MediaPlayer.create(context, resource))
        try {
            assertTrue("Invalid duration for $name", player.duration > 1000)
            repeat(2) {
                player.start()
                val deadline = SystemClock.elapsedRealtime() + 5000
                while (player.currentPosition < 150 && SystemClock.elapsedRealtime() < deadline) {
                    SystemClock.sleep(50)
                }
                assertTrue("Playback clock did not advance for $name", player.currentPosition >= 150)
                player.pause()
                assertFalse(player.isPlaying)
                player.seekTo(0)
            }
        } finally {
            player.release()
        }
    }
}
