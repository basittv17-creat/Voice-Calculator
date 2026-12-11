@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.awasigogera.voicecalculator.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.VoiceInputState
import com.awasigogera.voicecalculator.voice.BatchReview
import com.awasigogera.voicecalculator.voice.Candidate
import java.util.UUID

@Composable
internal fun EditItem(model: BillViewModel) {
    val item = model.editor.item
    val candidate = model.editor.candidate
    val settings = model.settings
    val language = settings.language
    val currency = model.draft.currency
    val currencyMismatch = candidate?.mentionedCurrency?.let { it != currency } == true
    var name by rememberSaveable { mutableStateOf(item?.name ?: candidate?.name.orEmpty()) }
    var quantity by rememberSaveable {
        mutableStateOf(item?.quantity?.toPlainString() ?: candidate?.quantity?.toPlainString().orEmpty())
    }
    var unitName by rememberSaveable { mutableStateOf((item?.unit ?: candidate?.unit)?.name) }
    var customUnit by rememberSaveable { mutableStateOf(item?.customUnit.orEmpty()) }
    var modeName by rememberSaveable { mutableStateOf((item?.mode ?: candidate?.mode)?.name) }
    var price by rememberSaveable {
        mutableStateOf(item?.price?.toPlainString() ?: candidate?.price?.takeUnless { currencyMismatch }?.toPlainString().orEmpty())
    }
    val unit = unitName?.let(UnitType::valueOf)
    val mode = modeName?.let(PriceMode::valueOf)
    val quantityValue = decimal(quantity, 6)?.takeIf { it.signum() > 0 }
    val priceValue = decimal(price, currency.scale)
    val canApply = name.isNotBlank() && name.length <= 100 && quantityValue != null &&
        unit != null && (unit != UnitType.OTHER || customUnit.isNotBlank()) && mode != null && priceValue != null
    val example = if (canApply) Item(
        id = item?.id ?: "preview", name = name.trim(), quantity = requireNotNull(quantityValue),
        unit = requireNotNull(unit), customUnit = if (unit == UnitType.OTHER) customUnit.trim() else "",
        mode = requireNotNull(mode), price = requireNotNull(priceValue),
        originalPhrase = item?.originalPhrase ?: candidate?.phrase
    ) else null

    Form {
        (candidate?.phrase ?: item?.originalPhrase)?.let { phrase ->
            Panel {
                Section(language.text(Label.ORIGINAL_TEXT))
                Text(phrase)
            }
        }
        Field(name, { name = it }, language.text(Label.ITEM_NAME), limit = 100,
            error = name.length > 100)
        Field(quantity, { quantity = it }, language.text(Label.QUANTITY),
            moneyInput = true, limit = 20, error = quantity.isNotBlank() && quantityValue == null)
        if (quantity.isNotBlank() && quantityValue == null) {
            ErrorText(language.text(Label.QUANTITY_ERROR))
        }
        Section(language.text(Label.CHOOSE_UNIT))
        Actions {
            UnitType.entries.forEach { option ->
                FilterChip(unit == option, { unitName = option.name }, { Text(option.label(language)) })
            }
        }
        if (unit == UnitType.OTHER) {
            Field(customUnit, { customUnit = it }, language.text(Label.CUSTOM_UNIT), limit = 40)
        }
        Section(language.text(Label.PRICE_MODE))
        if (candidate != null && candidate.mode == null && quantityValue != null && priceValue != null) {
            Panel(mint) {
                Text(language.pick("رقم کی تصدیق کریں", "रकम की पुष्टि करें"))
                Text(language.text(Label.LINE_PRICE) + ": " + settings.amount(money(priceValue, currency), currency))
                Text(language.text(Label.UNIT_PRICE) + ": " + settings.amount(money(quantityValue.multiply(priceValue), currency), currency))
            }
        }
        if (candidate != null && mode == null) {
            ErrorText(language.text(Label.AMBIGUOUS_PRICE))
        }
        if (candidate?.conflictingMarkers == true) {
            Text(language.text(Label.CONFLICTING_TRANSCRIPT))
        }
        Actions {
            FilterChip(mode == PriceMode.PER_UNIT, { modeName = PriceMode.PER_UNIT.name }, {
                Text(language.text(Label.UNIT_PRICE))
            })
            FilterChip(mode == PriceMode.LINE_TOTAL, { modeName = PriceMode.LINE_TOTAL.name }, {
                Text(language.text(Label.LINE_PRICE))
            })
        }
        if (currencyMismatch) {
            ErrorText(language.text(Label.CURRENCY_MISMATCH))
        }
        Field(price, { price = it }, language.text(Label.PRICE) + " (${currency.name})",
            moneyInput = true, limit = 17, error = price.isNotBlank() && priceValue == null)
        if (price.isNotBlank() && priceValue == null) {
            ErrorText(language.text(Label.PRICE_ERROR))
        }
        if (example != null) Panel(mint) {
            Text(language.text(Label.ITEM_TOTAL))
            Text(settings.amount(example.lineTotal(currency), currency), style = MaterialTheme.typography.headlineSmall)
        }
        Button(
            enabled = example != null,
            onClick = {
                example?.let { model.applyItem(if (item == null) it.copy(id = UUID.randomUUID().toString()) else it) }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (item == null) language.text(Label.APPLY_ITEM)
                else language.text(Label.SAVE_EDIT))
        }
    }
}

@Composable
internal fun VoiceScreen(model: BillViewModel, onMicrophone: () -> Unit, onGuide: () -> Unit) {
    val language = model.settings.language
    var reviewText by rememberSaveable { mutableStateOf<String?>(null) }
    val state = model.voiceState
    val result = when (state) {
        is VoiceInputState.Recognized -> state.result
        is VoiceInputState.NeedsCorrection -> state.result
        else -> null
    }
    val ready = model.speech.isReady(language)
    val visibleState = if (!ready && state == VoiceInputState.Idle) VoiceInputState.ModelUnavailable else state
    val active = state == VoiceInputState.Listening || state == VoiceInputState.Processing
    val transcript = model.activeTranscript
    val reviewed = reviewText == transcript && reviewText != null
    val candidates = remember(reviewed, transcript, model.practicing) {
        if (reviewed) model.reviewText() else emptyList()
    }
    LaunchedEffect(state) {
        if (state is VoiceInputState.Recognized || state is VoiceInputState.NeedsCorrection) {
            reviewText = transcript
        }
    }

    Form {
        if (model.practicing) Panel(mint) {
            Text(language.pick("پریکٹس — اصل بل محفوظ ہے", "अभ्यास — वास्तविक बिल सुरक्षित है"), style = MaterialTheme.typography.titleMedium)
            Text(PracticeReview.sample(language))
            Text(language.pick("متوقع: 2 کلو، 600 روپے۔ دوبارہ بولنے سے پہلے غلط متن درست یا صاف کریں۔", "अपेक्षित: 2 किलो, 600 रुपये। फिर बोलने से पहले गलत पाठ सुधारें या साफ करें।"))
            TextButton(onClick = model::endPractice) { Text(language.pick("پریکٹس ختم کریں", "अभ्यास समाप्त करें")) }
        }
        Panel(mint) {
            if (ready) Text(language.text(Label.EVALUATION))
            Button(onClick = onMicrophone, enabled = ready && !active && state != VoiceInputState.RequestingPermission,
                modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp)) {
                MicrophoneIcon()
                Spacer(Modifier.width(8.dp))
                Text(if (transcript.isNotBlank()) language.pick("مزید بولیں", "और बोलें") else language.text(Label.SPEAK))
            }
            if (active) TextButton(onClick = model::cancelVoice) {
                Text(language.text(Label.STOP_MIC))
            }
            Text(language.voiceState(visibleState), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Text(language.text(Label.PERMISSION_REASON))
            TextButton(onClick = onGuide, enabled = !active && state != VoiceInputState.RequestingPermission) { Text(language.pick("بولنے کا طریقہ / دوبارہ سنیں", "बोलने का तरीका / फिर सुनें")) }
        }
        Text(language.pick("آپ کے بولے گئے الفاظ — بل میں شامل کرنے سے پہلے دیکھیں", "आपके बोले हुए शब्द — बिल में जोड़ने से पहले जाँचें"), style = MaterialTheme.typography.titleMedium)
        if (active) Text(language.pick("موجودہ انجن ریکارڈنگ کے بعد متن دکھاتا ہے۔", "मौजूदा इंजन रिकॉर्डिंग के बाद शब्द दिखाता है।"))
        Field(transcript, {
            model.updateActiveTranscript(it)
            reviewText = null
        }, language.text(Label.TRANSCRIPT_INPUT), limit = 1500, lines = 6, enabled = !active)
        result?.alternativeText?.let { alternative ->
            Panel {
                Text(language.pick("دوسرے زبان ماڈل کا نتیجہ — صرف موازنے کے لیے", "दूसरे भाषा मॉडल का परिणाम — केवल तुलना के लिए"))
                Text(alternative)
                Text(language.pick("دونوں نتائج میں مقدار اور قیمت چیک کریں؛ کوئی بھی نتیجہ خودکار طور پر درست نہیں سمجھا جاتا۔", "दोनों परिणामों में मात्रा और कीमत जाँचें; कोई भी परिणाम स्वतः सही नहीं माना जाता।"))
                Text(language.pick("اگر دوسرا متن بہتر ہو تو اوپر صرف متعلقہ حصہ خود درست کریں۔", "यदि दूसरा पाठ बेहतर हो तो ऊपर केवल संबंधित भाग स्वयं सुधारें।"))
            }
        }
        Actions {
            OutlinedButton(onClick = { model.updateActiveTranscript(if (model.practicing) PracticeReview.sample(language) else language.sample()); reviewText = null }, enabled = !active && transcript.isBlank()) {
                Text(language.text(Label.LOAD_EXAMPLE))
            }
            Button(onClick = { reviewText = transcript }, enabled = !active && transcript.isNotBlank()) {
                Text(language.text(Label.REVIEW_ITEM))
            }
        }
        if (model.practicing && reviewed && !active) {
            key(transcript) { PracticeResult(language, candidates) }
        }
        if (!model.practicing && reviewed && !active && state != VoiceInputState.RequestingPermission && candidates.isNotEmpty()) {
            key(transcript, model.draft.currency) {
                VoiceBatchPanel(model, transcript, candidates) {
                    reviewText = model.activeTranscript
                }
            }
        }
        if (!model.practicing) candidates.forEachIndexed { index, candidate ->
            Panel {
                Text(candidate.phrase)
                val fieldsMissing = candidate.name.isBlank() || candidate.quantity == null ||
                    candidate.unit == null || candidate.price == null
                if (fieldsMissing || candidate.mode == null || candidate.conflictingMarkers) {
                    ErrorText(language.text(Label.REVIEW_WARNING))
                }
                OutlinedButton(enabled = !active && state != VoiceInputState.RequestingPermission, onClick = { model.editItem(candidate = candidate, rowIndex = index) }) {
                    Text(language.text(Label.OPEN_CANDIDATE))
                }
            }
        }
    }
}

/** Explicit selection for complete rows; unresolved rows remain in the transcript. */
@Composable
private fun VoiceBatchPanel(model: BillViewModel, snapshot: String, candidates: List<Candidate>, onApplied: () -> Unit) {
    val language = model.settings.language
    val currency = model.draft.currency
    var choices by remember { mutableStateOf<Map<Int, PriceMode>>(emptyMap()) }
    var selected by remember { mutableStateOf<Set<Int>>(emptySet()) }
    fun chosen(index: Int) = candidates[index].mode ?: choices[index]
    fun preview(index: Int) = BatchReview.item(candidates[index], chosen(index), currency, "preview-$index")
    val ready = selected.mapNotNull { index -> preview(index) }
    Panel(mint) {
        Section(language.pick("آئٹمز ایک ساتھ چیک کریں", "वस्तुएँ एक साथ जाँचें"))
        Text(language.pick("درست آئٹمز خود منتخب کریں۔ نام یا مقدار غلط ہو تو نیچے الگ ترمیم کریں۔", "सही वस्तुएँ स्वयं चुनें। नाम या मात्रा गलत हो तो नीचे अलग सुधारें।"))
        Actions {
            PriceMode.entries.forEach { mode ->
                OutlinedButton(onClick = {
                    val affected = candidates.indices.filter { i -> candidates[i].mode == null && !candidates[i].conflictingMarkers }
                    choices = choices + affected.associateWith { mode }
                    selected = selected - affected.toSet()
                }) {
                    Text(if (mode == PriceMode.LINE_TOTAL)
                        language.pick("تمام غیر واضح: کل قیمت", "सभी अस्पष्ट: कुल कीमत")
                    else language.pick("تمام غیر واضح: فی اکائی", "सभी अस्पष्ट: प्रति इकाई"))
                }
            }
        }
        candidates.forEachIndexed { index, candidate ->
            key(index) {
                HorizontalDivider()
                Text(candidate.phrase)
                Text(candidate.name + " · " + (candidate.quantity?.toPlainString() ?: "—") + " " +
                    (candidate.unit?.label(language) ?: "—") + " · " + (candidate.price?.toPlainString() ?: "—") + " " + currency.name)
                if (candidate.mode == null && !candidate.conflictingMarkers) {
                    Actions {
                        PriceMode.entries.forEach { mode ->
                            val item = BatchReview.item(candidate, mode, currency, "option")
                            FilterChip(selected = chosen(index) == mode,
                                onClick = { choices = choices + (index to mode); selected = selected - index },
                                enabled = item != null,
                                label = {
                                    Text(language.text(if (mode == PriceMode.PER_UNIT) Label.UNIT_PRICE else Label.LINE_PRICE) +
                                        if (item != null) " = " + model.settings.amount(item.lineTotal(currency), currency) else "")
                                })
                        }
                    }
                }
                val item = preview(index)
                if (item == null) ErrorText(language.text(Label.REVIEW_WARNING))
                else {
                    Text(language.text(Label.ITEM_TOTAL) + ": " + model.settings.amount(item.lineTotal(currency), currency))
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = index in selected, onCheckedChange = { value ->
                            selected = if (value) selected + index else selected - index
                        })
                        Text(language.pick("مقدار اور قیمت درست ہیں", "मात्रा और कीमत सही हैं"))
                    }
                }
            }
        }
        val sum = ready.fold(java.math.BigDecimal.ZERO) { total, item -> total + item.lineTotal(currency) }
        Text(language.pick("منتخب آئٹمز کی رقم: ", "चुनी हुई वस्तुओं की रकम: ") + model.settings.amount(sum, currency))
        Button(enabled = ready.isNotEmpty() && ready.size == selected.size, onClick = {
            val modes = selected.mapNotNull { index -> chosen(index)?.let { index to it } }.toMap()
            if (modes.size == selected.size && model.applyVoiceBatch(snapshot, modes)) onApplied()
        }) { Text(language.pick("منتخب آئٹمز بل میں شامل کریں", "चुनी हुई वस्तुएँ बिल में जोड़ें")) }
    }
}

@Composable
internal fun MicrophoneIcon(modifier: Modifier = Modifier.size(24.dp)) {
    val color = LocalContentColor.current
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        drawRoundRect(
            color, topLeft = Offset(size.width * .37f, size.height * .08f),
            size = Size(size.width * .26f, size.height * .5f),
            cornerRadius = CornerRadius(size.width * .13f)
        )
        drawArc(color, startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(size.width * .22f, size.height * .25f),
            size = Size(size.width * .56f, size.height * .52f), style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(color, Offset(size.width * .5f, size.height * .78f),
            Offset(size.width * .5f, size.height * .94f), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width * .36f, size.height * .94f),
            Offset(size.width * .64f, size.height * .94f), stroke, StrokeCap.Round)
    }
}
