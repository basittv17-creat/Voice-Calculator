package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.domain.Language
import com.awasigogera.voicecalculator.ui.guideAudioResource
import com.awasigogera.voicecalculator.voice.TranscriptionResult
import com.awasigogera.voicecalculator.voice.VoiceInputState
import com.awasigogera.voicecalculator.voice.withProvisional
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class VoicePreviewTest {
    @Test fun correctionsReplaceTheListeningPreviewOnly() {
        val listening = VoiceInputState.Listening("آٹا")
        assertEquals(VoiceInputState.Listening("آٹا دو کلو"), listening.withProvisional("آٹا دو کلو"))
        assertSame(listening, listening.withProvisional(" "))
        assertSame(listening, listening.withProvisional("x".repeat(1501)))
        val final = VoiceInputState.Recognized(TranscriptionResult("آٹا دو کلو کل قیمت چار سو روپے", Language.URDU))
        for (state in listOf(VoiceInputState.Idle, VoiceInputState.Preparing, VoiceInputState.Processing,
            VoiceInputState.Error, final)) {
            assertSame(state, state.withProvisional("آٹا"))
        }
    }

    @Test fun guideUsesLanguageSpecificResourceNames() {
        assertEquals("guide_ur_pk", guideAudioResource(Language.URDU))
        assertEquals("guide_hi_in", guideAudioResource(Language.HINDI))
    }
}
