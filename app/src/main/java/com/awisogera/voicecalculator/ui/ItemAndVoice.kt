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
import com.awasigogera.voicecalculator.voice.Batch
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
    var denominator by rememberSaveable { mutableStateOf((item?.rateUnit ?: candidate?.rateUnit)?.name) }
    val rateUnit = denominator?.let(UnitType::valueOf) ?: unit
    val canApply = name.isNotBlank() && name.length <= 100 && quantityValue != null &&
        unit != null && (mode != PriceMode.PER_UNIT || (rateUnit != null && unit.compatible(rateUnit))) && (unit != UnitType.OTHER || customUnit.isNotBlank()) && mode != null && priceValue != null
    val example = if (canApply) Item(
        id = item?.id ?: "preview", name = name.trim(), quantity = requireNotNull(quantityValue),
        unit = requireNotNull(unit), customUnit = if (unit == UnitType.OTHER) customUnit.trim() else "",
        mode = requireNotNull(mode), price = requireNotNull(priceValue),
        rateUnit = if (mode == PriceMode.PER_UNIT) requireNotNull(rateUnit) else requireNotNull(unit),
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
        if (mode == PriceMode.PER_UNIT && unit != null) Actions {
            UnitType.entries.filter { unit.compatible(it) }.forEach { option ->
                FilterChip(rateUnit == option, { denominator = option.name }, {
                    Text(language.pick("فی ", "प्रति ") + option.label(language))
                })
            }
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

    val transcript = model.activeTranscript
    val state = model.voiceState
    val result = when (state) {
        is VoiceInputState.Recognized -> state.result
        is VoiceInputState.NeedsCorrection -> state.result
        else -> null
    }
    val ready = model.speech.canRecord(language)
    val visibleState = if (!ready && state == VoiceInputState.Idle) VoiceInputState.ModelUnavailable else state
    val active = state == VoiceInputState.Preparing ||
        state is VoiceInputState.Listening || state == VoiceInputState.Processing
    val modelStates by model.speech.modelStates.collectAsState()
    val modelStatus = modelStates[language] ?: SpeechModelStatus.UNAVAILABLE
    Form {
        if (model.practicing) Panel(mint) {
            Text(language.pick("پریکٹس — اصل بل محفوظ ہے", "अभ्यास — वास्तविक बिल सुरक्षित है"), style = MaterialTheme.typography.titleMedium)
            Text(PracticeReview.sample(language))
            Text(language.pick("متوقع: 2 کلو، 600 روپے۔ دوبارہ بولنے سے پہلے غلط متن درست یا صاف کریں۔", "अपेक्षित: 2 किलो, 600 रुपये। फिर बोलने से पहले गलत पाठ सुधारें या साफ करें।"))
            TextButton(onClick = model::endPractice) { Text(language.pick("پریکٹس ختم کریں", "अभ्यास समाप्त करें")) }
        }
        Section(language.pick("آواز کا متن", "आवाज़ का पाठ"))
        Text(language.pick("بولتے ہوئے عارضی متن آ سکتا ہے۔ بل کے لیے آخری نتیجہ چیک کریں۔",
            "बोलते समय अस्थायी पाठ दिख सकता है। बिल के लिए अंतिम परिणाम जाँचें।"))
        if (state is VoiceInputState.Listening) state.provisional?.let { partial ->
            Panel(mint) {
                Text(language.pick("عارضی متن", "अस्थायी पाठ"), style = MaterialTheme.typography.titleSmall)
                Text(partial, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        Field(transcript, model::updateActiveTranscript, language.pick("متن دیکھیں یا درست کریں", "पाठ देखें या सुधारें"),
            limit = 1500, lines = 5, enabled = !active)
        Panel(mint) {
            if (ready) Text(language.modelStatus(modelStatus))
            Button(onClick = onMicrophone, enabled = ready && result == null && !active && state != VoiceInputState.RequestingPermission,
                modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp)) {
                MicrophoneIcon()
                Spacer(Modifier.width(8.dp))
                Text(if (transcript.isNotBlank()) language.pick("مزید یا دوبارہ بولیں", "और बोलें या फिर से बोलें") else language.text(Label.SPEAK))
            }
            if (state is VoiceInputState.Listening) Button(onClick = model::finishVoice) {
                Text(language.pick("مکمل کریں اور جائزہ لیں", "समाप्त करें और देखें"))
            }
            if (active) TextButton(onClick = model::cancelVoice) {
                Text(language.text(Label.CANCEL))
            }
            Text(language.voiceState(visibleState), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Text(language.text(Label.PERMISSION_REASON))
            TextButton(onClick = onGuide, enabled = !active && state != VoiceInputState.RequestingPermission) { Text(language.pick("بولنے کا طریقہ / دوبارہ سنیں", "बोलने का तरीका / फिर सुनें")) }
        }
        if (result != null) {
            SpeechChoices(model, result)
            OutlinedButton(onClick = { model.cancelVoice(); onMicrophone() }, enabled = ready) {
                Text(language.pick("یہ نتیجہ چھوڑ کر دوبارہ بولیں", "यह परिणाम छोड़कर फिर बोलें"))
            }
            TextButton(onClick = model::cancelVoice) { Text(language.text(Label.CANCEL)) }
        }
        if (!active && result == null) {
            Actions {
                OutlinedButton(onClick = {
                    model.updateActiveTranscript(if (model.practicing) PracticeReview.sample(language) else language.sample())
                }, enabled = transcript.isBlank()) { Text(language.text(Label.LOAD_EXAMPLE)) }
                if (!model.practicing) Button(onClick = model::reviewText, enabled = transcript.isNotBlank()) {
                    Text(language.text(Label.REVIEW_ITEM))
                }
            }
            if (model.practicing) {
                if (transcript.isNotBlank()) key(transcript) {
                    PracticeResult(language, remember(transcript) { Batch.parse(transcript).map { it.candidate } })
                }
            } else BatchReview(model)
        }
    }
}

@Composable
private fun SpeechChoices(model: BillViewModel, result: com.awasigogera.voicecalculator.voice.TranscriptionResult) {
    val lang = model.settings.language
    val currency = if (model.practicing) Currency.PKR else model.draft.currency
    val options = remember(result) {
        listOfNotNull(result.text, result.alternativeText).distinct()
            .filter { it.length <= 1500 }.map { it to Batch.parse(it) }
    }
    if (options.size == 1) {
        Text(if (result.alternativeText == result.text) lang.pick("دونوں ماڈلز نے ایک ہی متن دیا۔", "दोनों मॉडलों ने एक ही पाठ दिया।")
        else lang.pick("دوسرے ماڈل سے قابلِ جائزہ متن دستیاب نہیں۔", "दूसरे मॉडल से समीक्षा योग्य पाठ उपलब्ध नहीं है।"))
    }
    val differingRows = if (options.size == 2) {
        val first = options[0].second.map { it.candidate }
        val second = options[1].second.map { it.candidate }
        (0 until maxOf(first.size, second.size)).filter { index ->
            val a = first.getOrNull(index)
            val b = second.getOrNull(index)
            a == null || b == null || !a.name.equals(b.name, ignoreCase = true) ||
                a.unit != b.unit || a.rateUnit != b.rateUnit || a.mode != b.mode ||
                a.mentionedCurrency != b.mentionedCurrency || a.conflictingMarkers != b.conflictingMarkers ||
                a.quantity?.stripTrailingZeros() != b.quantity?.stripTrailingZeros() ||
                a.price?.stripTrailingZeros() != b.price?.stripTrailingZeros()
        }
    } else emptyList()
    if (differingRows.isNotEmpty()) ErrorText(lang.pick(
        "نشان زدہ قطاروں میں نام یا اس کا رسم الخط، مقدار، اکائی یا قیمت مختلف ہو سکتی ہے۔ اصل الفاظ سے ملا کر انتخاب کریں۔",
        "चिह्नित पंक्तियों में नाम या उसकी लिपि, मात्रा, इकाई या कीमत अलग हो सकती है। मूल शब्दों से मिलाकर चुनें।"
    ))
    for ((text, rows) in options) {
        val items = rows.mapNotNull { it.item(currency) }
        Panel {
            Text(text)
            Text(lang.text(Label.ITEM_LIST) + " · " + rows.size)
            rows.forEachIndexed { index, row ->
                val item = row.item(currency)
                if (index in differingRows) Text(lang.pick("فرق والی قطار", "अलग पंक्ति"),
                    style = MaterialTheme.typography.labelMedium)
                if (item == null) {
                    val candidate = row.candidate
                    val details = listOfNotNull(candidate.name.takeIf { it.isNotBlank() },
                        candidate.quantity?.toPlainString(), candidate.unit?.label(lang),
                        candidate.price?.toPlainString(), candidate.mentionedCurrency?.name)
                    if (details.isNotEmpty()) Text(details.joinToString(" · "))
                    ErrorText(row.raw + " · " + lang.text(Label.REVIEW_WARNING))
                } else Text(item.name + " · " + item.quantity.toPlainString() + " " + item.unitLabel(lang) +
                    " · " + item.price.toPlainString() + " " +
                    (if (item.mode == PriceMode.LINE_TOTAL) lang.text(Label.LINE_PRICE) else "/" + item.rateUnit.label(lang)) +
                    " = " + model.settings.amount(item.lineTotal(currency), currency))
            }
            if (items.size == rows.size && items.isNotEmpty()) {
                Text(model.settings.amount(subtotal(Draft(items = items, currency = currency)), currency))
            }
            Button(onClick = { model.acceptSpeech(result, text, false) }) {
                Text(lang.pick("یہ متن شامل کریں", "यह पाठ जोड़ें"))
            }
            if (model.activeTranscript.isNotBlank()) OutlinedButton(onClick = { model.acceptSpeech(result, text, true) }) {
                Text(lang.pick("صرف موجودہ متن بدلیں", "केवल मौजूदा पाठ बदलें"))
            }
        }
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
