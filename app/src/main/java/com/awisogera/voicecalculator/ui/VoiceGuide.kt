package com.awasigogera.voicecalculator.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.awasigogera.voicecalculator.domain.Language

/** Versioned, local first-use guide. No speech permission or network required. */
@Composable
internal fun VoiceGuide(language: Language, requested: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("voice-guide", 0) }
    var firstUse by rememberSaveable { mutableStateOf(!prefs.getBoolean("guide-v1-seen", false)) }
    if (!firstUse && !requested) return
    val close = {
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
                Text(language.pick("۱۔ چیز کا نام، مقدار، اکائی اور قیمت واضح بولیں۔",
                    "१। वस्तु का नाम, मात्रा, इकाई और कीमत स्पष्ट बोलें।"))
                Text(language.pick("ٹماٹر ایک کلو، کل قیمت چار سو روپے۔",
                    "टमाटर एक किलो, कुल कीमत चार सौ रुपये।"))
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
        confirmButton = { TextButton(onClick = close) { Text(language.pick("سمجھ گیا", "समझ गया")) } }
    )
}
