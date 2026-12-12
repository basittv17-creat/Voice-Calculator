@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.awasigogera.voicecalculator.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import com.awasigogera.voicecalculator.domain.Language

/** Versioned, local first-use guide. No speech permission or network required. */
@Composable
internal fun VoiceGuide(language: Language, select: (Language) -> Unit, requested: Boolean, onPractice: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("voice-guide", 0) }
    var firstUse by rememberSaveable { mutableStateOf(!prefs.getBoolean("guide-v1-seen", false)) }
    if (!firstUse && !requested) return
    val lifecycle = remember(context) {
        generateSequence<Context>(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<LifecycleOwner>().firstOrNull()?.lifecycle
    }
    var audioState by remember(language) { mutableStateOf(GuideAudioState.LOADING) }
    var narrator by remember(language) { mutableStateOf<VoiceGuideNarration?>(null) }
    DisposableEffect(context, language, lifecycle) {
        val attemptKey = "guide-audio-v1-attempted-" + language.tag
        val auto = firstUse && !prefs.getBoolean(attemptKey, false)
        if (auto) prefs.edit().putBoolean(attemptKey, true).apply()
        val player = lifecycle?.let { VoiceGuideNarration(context, it, language, auto) { state -> audioState = state } }
        narrator = player
        if (player == null) audioState = GuideAudioState.UNAVAILABLE
        onDispose { player?.close() }
    }
    val close = {
        narrator?.stop()
        prefs.edit().putBoolean("guide-v1-seen", true).apply()
        firstUse = false
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(language.pick("آواز سے درست بل کیسے بنائیں؟", "आवाज़ से सही बिल कैसे बनाएँ?")) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Actions {
                    Language.entries.forEach { option ->
                        FilterChip(option == language, { select(option) }, { Text(option.pick("اردو", "हिन्दी")) })
                    }
                }
                Actions {
                    OutlinedButton(enabled = audioState in setOf(GuideAudioState.READY, GuideAudioState.PLAYING, GuideAudioState.FOCUS_BUSY),
                        onClick = { narrator?.play() }) {
                        Text(language.pick("رہنمائی سنیں / دوبارہ سنیں", "निर्देश सुनें / फिर सुनें"))
                    }
                    if (audioState == GuideAudioState.PLAYING) TextButton(onClick = { narrator?.stop() }) {
                        Text(language.pick("آواز بند کریں", "आवाज़ रोकें"))
                    }
                }
                if (audioState == GuideAudioState.LOADING) Text(language.pick("مقامی آواز تلاش کی جا رہی ہے۔", "स्थानीय आवाज़ खोजी जा रही है।"))
                if (audioState == GuideAudioState.FOCUS_BUSY) Text(language.pick(
                    "اس وقت آواز نہیں چل سکی۔ دوبارہ سننے کا بٹن دبائیں۔",
                    "अभी आवाज़ नहीं चल सकी। फिर सुनें बटन दबाएँ।"
                ))
                if (audioState == GuideAudioState.UNAVAILABLE) Text(language.pick("مقامی آواز دستیاب نہیں۔ نیچے تحریری رہنمائی پڑھیں۔", "स्थानीय आवाज़ उपलब्ध नहीं है। नीचे लिखे निर्देश पढ़ें।"))
                Text(guideNarration(language))
                Text(language.pick("۱۔ چیز کا نام، مقدار، اکائی اور قیمت واضح بولیں۔",
                    "१। वस्तु का नाम, मात्रा, इकाई और कीमत स्पष्ट बोलें।"))
                Text(language.pick("ٹماٹر ایک کلو، کل قیمت چار سو روپے۔",
                    "टमाटर एक किलो, कुल कीमत चार सौ रुपये।"))
                Text(language.pick("چینی ایک کلو، کل قیمت دو سو روپے۔", "चीनी एक किलो, कुल कीमत दो सौ रुपये।"))
                Panel(mint) {
                    Text(language.pick("نمونہ بل — اصل بل میں شامل نہیں ہوگا", "नमूना बिल — वास्तविक बिल में नहीं जुड़ेगा"))
                    Text(language.pick("ٹماٹر: 1 کلو — 400 روپے", "टमाटर: 1 किलो — 400 रुपये"))
                    Text(language.pick("چینی: 1 کلو — 200 روپے", "चीनी: 1 किलो — 200 रुपये"))
                    Text(language.pick("کل: 2 کلو — 600 روپے", "कुल: 2 किलो — 600 रुपये"), style = MaterialTheme.typography.titleMedium)
                }
                Text(language.pick("۲۔ کل قیمت اور فی کلو قیمت الگ ہیں۔",
                    "२। कुल कीमत और प्रति किलो कीमत अलग हैं।"))
                Text(language.pick("آٹا چار کلو، کل قیمت سو روپے = 100 روپے۔",
                    "आटा चार किलो, कुल कीमत सौ रुपये = 100 रुपये।"))
                Text(language.pick("آٹا چار کلو، فی کلو سو روپے = 400 روپے۔",
                    "आटा चार किलो, प्रति किलो सौ रुपये = 400 रुपये।"))
                Text(language.pick("۳۔ ہر آئٹم کے بعد تھوڑا وقفہ دیں۔ اسکرین پر لکھا متن، مقدار اور رقم دیکھیں۔ غلطی ہو تو متن یا آئٹم درست کریں، پھر تصدیق کریں۔",
                    "३। हर वस्तु के बाद थोड़ा रुकें। स्क्रीन पर लिखे शब्द, मात्रा और रकम देखें। गलती हो तो सुधारकर पुष्टि करें।"))
                Text(language.pick("وائس ماڈل موجود نہ ہو تو بھی ہاتھ سے بل بنا سکتے ہیں۔",
                    "वॉइस मॉडल न हो तो भी हाथ से बिल बना सकते हैं।"))
            }
        },
        dismissButton = { TextButton(onClick = { close(); onPractice() }) { Text(language.pick("پریکٹس کریں", "अभ्यास करें")) } },
        confirmButton = { TextButton(onClick = close) { Text(language.pick("سمجھ گیا", "समझ गया")) } }
    )
}
