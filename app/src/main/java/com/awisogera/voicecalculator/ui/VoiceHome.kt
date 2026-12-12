@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.awasigogera.voicecalculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.VoiceInputState

private val sea = Color(0xff00796b)
private val foam = Color(0xffcdf2e4)
private val VoiceInputState.locked get() = this is VoiceInputState.Listening ||
    this == VoiceInputState.Preparing || this == VoiceInputState.Processing || this == VoiceInputState.RequestingPermission

@Composable
internal fun VoiceBar(m: BillViewModel, guide: () -> Unit) {
    val l = m.settings.language
    var menu by remember { mutableStateOf(false) }
    val enabled = !m.voiceState.locked && !m.busy
    TopAppBar(title = { Text("Voice Calculator", style = MaterialTheme.typography.titleMedium) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = sea, titleContentColor = Color.White,
            actionIconContentColor = Color.White), actions = {
            LanguageMenu(m.settings, enabled) { m.writeSettings(m.settings.copy(language = it)) }
            IconButton(guide, enabled = enabled, modifier = Modifier.semantics {
                contentDescription = l.pick("رہنمائی","मदद")
            }) { Text("?") }
            Box {
                IconButton({ menu = true }, enabled = enabled, modifier = Modifier.semantics {
                    contentDescription = l.text(Label.MENU)
                }) { Text("☰") }
                DropdownMenu(menu, { menu = false }) {
                    listOf(Screen.BILL_EDIT, Screen.HISTORY, Screen.SETTINGS, Screen.VOICE).forEach { screen ->
                        DropdownMenuItem({ Text(screenTitle(screen,l)) }, { menu = false; m.open(screen) })
                    }
                    DropdownMenuItem({ Text(screenTitle(Screen.CHECKOUT,l)) }, { menu = false; m.checkout() },
                        enabled = m.draft.items.isNotEmpty())
                }
            }
        })
}

@Composable
internal fun VoiceControls(m: BillViewModel, mic: () -> Unit) {
    val l = m.settings.language
    val state = m.voiceState
    val ready = !state.locked && !m.busy
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(m::finishVoice, Modifier.testTag("stop").weight(1f), enabled = state is VoiceInputState.Listening ||
                state == VoiceInputState.Preparing, contentPadding = PaddingValues(5.dp)) {
                Text(l.pick("روکیں","रोकें"))
            }
            FilledIconButton(mic, Modifier.testTag("mic").size(76.dp).semantics { contentDescription = l.text(Label.MIC_ACTION) },
                enabled = ready, colors = IconButtonDefaults.filledIconButtonColors(containerColor = sea, contentColor = Color.White)) {
                MicrophoneIcon(Modifier.size(36.dp))
            }
            Button(m::calculateSpeech, Modifier.weight(1f).testTag("calculate"), enabled = ready && m.transcript.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = sea), contentPadding = PaddingValues(5.dp)) {
                Text(l.pick("حساب کریں","कैल्कुलेट"))
            }
        }
    }
}

@Composable
internal fun TranscriptSheet(m: BillViewModel) {
    val settings = m.settings
    val l = settings.language
    val state = m.voiceState
    val signal by m.speech.activity.collectAsState()
    val partial = m.previewText.takeIf { state.locked && it.isNotBlank() }
    val badge = state is VoiceInputState.Listening && signal
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(m.transcript + (partial?.let { if (m.transcript.isBlank()) it else "\n$it" } ?: ""),
            m::updateTranscript, Modifier.fillMaxWidth().heightIn(min = 190.dp).testTag("transcript")
                .semantics { contentDescription = l.pick("آواز کا متن","आवाज़ का पाठ") },
            readOnly = state.locked, maxLines = 9, colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = sea, unfocusedBorderColor = Color(0xff86cbb5)))
        val status = when {
            badge -> l.pick("مائیک سن رہا ہے…","माइक सुन रहा है…")
            state == VoiceInputState.Preparing -> l.pick("ماڈل کھل رہا ہے…","मॉडल खुल रहा है…")
            state == VoiceInputState.Processing -> l.pick("متن تیار ہو رہا ہے…","पाठ बन रहा है…")
            state is VoiceInputState.Listening -> l.pick("بولیں، پھر روکیں","बोलें, फिर रोकें")
            state == VoiceInputState.PermissionDenied -> l.pick("سیٹنگز میں مائیک کی اجازت دیں","सेटिंग में माइक की अनुमति दें")
            state == VoiceInputState.Error || state == VoiceInputState.ModelUnavailable -> when (m.problem) {
                "partial" -> l.pick("آخری نتیجہ نہیں ملا۔ عارضی الفاظ درست کریں","अंतिम परिणाम नहीं मिला। अस्थायी शब्द सुधारें")
                "quiet" -> l.pick("آواز واضح نہیں۔ قریب سے بولیں","आवाज़ साफ़ नहीं। पास से बोलें")
                "muted" -> l.pick("مائیک خاموش ہے۔ مائیک کی رسائی چیک کریں","माइक मौन है। माइक एक्सेस देखें")
                "frames","Audio input stalled" -> l.pick("آڈیو نہیں ملی۔ دوسری ریکارڈنگ بند کریں","ऑडियो नहीं मिला। दूसरी रिकॉर्डिंग बंद करें")
                "memory" -> l.pick("میموری کم ہے۔ دوسری ایپس بند کریں","मेमोरी कम है। दूसरे ऐप बंद करें")
                "empty" -> l.pick("الفاظ نہیں ملے۔ زبان چیک کریں","शब्द नहीं मिले। भाषा जाँचें")
                "limit" -> l.pick("متن لمبا ہے۔ چھوٹا حصہ بولیں","पाठ लंबा है। छोटा भाग बोलें")
                else -> l.pick("وائس انجن دستیاب نہیں۔ دوبارہ کوشش کریں","वॉइस इंजन उपलब्ध नहीं। दोबारा कोशिश करें")
            }
            else -> ""
        }
        if (state is VoiceInputState.Listening) Spacer(Modifier.size(1.dp).testTag("capturing"))
        if (status.isNotEmpty()) Text(status, Modifier.testTag(if (badge) "speech" else "status").align(Alignment.CenterHorizontally)
            .background(if (badge) foam else Color.White, MaterialTheme.shapes.medium).padding(6.dp), color = sea)
        if (partial != null) Text(l.pick("آخری حصہ عارضی ہے۔ روک کر درست کریں","अंतिम भाग अस्थायी है। रोककर सुधारें"))
        if (!state.locked && !m.staleCalculation && m.pending.isNotEmpty()) {
            val currency = m.draft.currency
            val items = m.pending.mapNotNull { it.item(currency) }
            @Composable fun line(a: String,b: String,c: String, bg: Color, ink: Color = Color.Black) {
                Row(Modifier.fillMaxWidth().background(bg).padding(9.dp)) {
                    for (cell in listOf(a,b,c)) Text(cell, Modifier.weight(1f), color = ink)
                }
            }
            Column(Modifier.testTag("sheet")) {
                line(l.pick("چیز","वस्तु"),l.pick("مقدار","मात्रा"),l.pick("قیمت","कीमत"),sea,Color.White)
                for (i in items) line(i.name,settings.number(i.quantity)+" "+i.unitLabel(l),
                    settings.amount(i.lineTotal(currency),currency) + if (i.mode == PriceMode.PER_UNIT)
                        "\n"+settings.number(i.price)+"/"+i.rateUnit.label(l) else "", Color(0xffedf9f4))
                if (items.size == m.pending.size) {
                    val sums = items.groupBy { when(it.unit) {
                        UnitType.G -> UnitType.KG.label(l)
                        UnitType.ML -> UnitType.L.label(l)
                        else -> it.unitLabel(l)
                    } }.map { (unit, group) ->
                        settings.number(group.sumOf { if (it.unit == UnitType.G || it.unit == UnitType.ML)
                            it.quantity.movePointLeft(3) else it.quantity }, true)+" "+unit
                    }
                    line(l.pick("کل","कुल"),sums.joinToString(),settings.amount(items.sumOf { it.lineTotal(currency) },currency),foam)
                } else ErrorText(l.text(Label.REVIEW_WARNING))
            }
            BatchReview(m)
        } else if (!state.locked && m.canUndo) UndoButton(m)
        if (!state.locked && m.draft.items.isNotEmpty()) TextButton({ m.open(Screen.BILL_EDIT) }) {
            Text(l.text(Label.EDIT_BILL)+" · "+settings.amount(m.subtotal,m.draft.currency))
        }
    }
}
