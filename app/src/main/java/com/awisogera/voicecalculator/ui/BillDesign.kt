@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.awasigogera.voicecalculator.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.export.ExportFormat
import com.awasigogera.voicecalculator.voice.VoiceInputState
import java.math.BigDecimal

internal val teal = Color(0xFF004F50)
internal val offWhite = Color(0xFFF7F8F7)
internal val mint = Color(0xFFD8F3EB)
private val actionGreen = Color(0xFF007E5B)
private val ink = Color(0xFF172D28)
internal val calculatorColors = lightColorScheme(
    primary = teal, onPrimary = Color.White, primaryContainer = mint, onPrimaryContainer = ink,
    secondary = actionGreen, secondaryContainer = mint, onSecondaryContainer = ink,
    background = offWhite, onBackground = ink, surface = offWhite, onSurface = ink,
    surfaceVariant = Color(0xFFEAF0E9), onSurfaceVariant = Color(0xFF324943)
)

internal enum class Glyph { HOME, BILL, SETTINGS, MENU, BACK, SAVE, SHARE, EDIT, DELETE }

@Composable
internal fun CalculatorTopBar(model: BillViewModel, onShare: (ExportFormat) -> Unit) {
    val settings = model.settings
    val language = settings.language
    var menu by remember { mutableStateOf(false) }
    val screen = model.screen
    val fontScale = LocalDensity.current.fontScale
    CenterAlignedTopAppBar(
        expandedHeight = if (fontScale > 1.25f) 88.dp else 64.dp,
        title = {
            if (screen == Screen.HOME) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics { heading() }) {
                    Text("Voice Calculator", style = MaterialTheme.typography.titleMedium)
                    Text(language.text(Label.APP_SUBTITLE), style = MaterialTheme.typography.labelMedium)
                }
            } else {
                val title = if (screen == Screen.BILL_EDIT && model.draft.savedId != null) {
                    language.text(Label.EDIT_BILL)
                } else screenTitle(screen, language)
                Text(title, Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium)
            }
        },
        navigationIcon = {
            if (screen == Screen.HOME) {
                Box {
                    LabeledIcon(Glyph.MENU, language.text(Label.MENU)) { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        listOf(Screen.BILL_EDIT, Screen.HISTORY, Screen.SETTINGS).forEach { destination ->
                            DropdownMenuItem(text = { Text(screenTitle(destination, language)) }, onClick = {
                                menu = false
                                model.open(destination)
                            })
                        }
                    }
                }
            } else {
                LabeledIcon(Glyph.BACK, language.text(Label.BACK), enabled = !model.busy, click = model::back)
            }
        },
        actions = {
            when (screen) {
                Screen.HOME -> LanguageMenu(settings, !model.busy) { model.writeSettings(settings.copy(language = it)) }
                Screen.BILL_EDIT -> LabeledIcon(Glyph.SAVE, language.text(Label.SAVE_BILL),
                    enabled = model.canSave) { model.save() }
                Screen.CHECKOUT, Screen.SAVED -> LabeledIcon(Glyph.SHARE, language.text(Label.SHARE_PDF),
                    enabled = model.canExport) { onShare(ExportFormat.PDF) }
                else -> Unit
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = teal, titleContentColor = Color.White,
            navigationIconContentColor = Color.White, actionIconContentColor = Color.White
        )
    )
}

@Composable
internal fun LanguageMenu(settings: Settings, enabled: Boolean, select: (Language) -> Unit) {
    val language = settings.language
    var open by remember { mutableStateOf(false) }
    Box(Modifier.padding(end = 8.dp)) {
        FilledTonalButton(onClick = { open = true }, enabled = enabled, contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.semantics { contentDescription = language.text(Label.CHOOSE_LANGUAGE) }) {
            Text(language.text(Label.LANGUAGE_NAME))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("اردو") }, onClick = {
                open = false
                select(Language.URDU)
            })
            DropdownMenuItem(text = { Text("हिन्दी") }, onClick = {
                open = false
                select(Language.HINDI)
            })
        }
    }
}

@Composable
internal fun CalculatorNavigation(screen: Screen, language: Language, open: (Screen) -> Unit) {
    NavigationBar(containerColor = Color.White) {
        for ((destination, glyph) in listOf(Screen.HOME to Glyph.HOME, Screen.HISTORY to Glyph.BILL,
            Screen.SETTINGS to Glyph.SETTINGS)) {
            val name = when (destination) {
                Screen.HOME -> language.text(Label.HOME)
                Screen.HISTORY -> language.text(Label.BILLS)
                else -> language.text(Label.SETTINGS)
            }
            NavigationBarItem(
                selected = screen == destination, onClick = { open(destination) },
                icon = { GlyphIcon(glyph) }, label = { Text(name) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = mint)
            )
        }
    }
}

@Composable
internal fun VoiceInputButton(model: BillViewModel, onMicrophone: () -> Unit) {
    val language = model.settings.language
    val state = model.voiceState
    val available = model.speech.canRecord(language)
    val enabled = !model.busy && state != VoiceInputState.Preparing && state !is VoiceInputState.Listening && state != VoiceInputState.Processing &&
        state != VoiceInputState.RequestingPermission
    val label = language.text(Label.MIC_ACTION)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(148.dp).background(mint.copy(alpha = .58f), CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(126.dp).background(mint, CircleShape), contentAlignment = Alignment.Center) {
                FilledIconButton(
                    onClick = {
                        model.open(Screen.VOICE)
                        onMicrophone()
                    },
                    modifier = Modifier.size(100.dp).semantics { contentDescription = label },
                    enabled = enabled,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = actionGreen, contentColor = Color.White)
                ) {
                    MicrophoneIcon(Modifier.size(44.dp))
                }
            }
        }
        if (model.recoveryFailed) ErrorText(language.pick(
            "نامکمل بل واپس نہیں کھل سکا۔ نئے بل محفوظ کر سکتے ہیں، مگر اس نشست میں نامکمل بل خودکار محفوظ نہیں ہوگا۔",
            "अधूरा बिल नहीं खुल सका। नए बिल सहेज सकते हैं, पर इस सत्र में अधूरा बिल अपने आप नहीं सहेजा जाएगा।"
        ))
        Panel(mint) {
            Text(language.text(Label.SPEAK_TO_ADD), style = MaterialTheme.typography.titleMedium)
            Text(language.sample(), style = MaterialTheme.typography.bodyMedium)
            if (!available || state != VoiceInputState.Idle) {
                Text(language.voiceState(if (available) state else VoiceInputState.ModelUnavailable),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun GrandTotalCard(label: String, amount: BigDecimal?, settings: Settings, currency: Currency) {
    Surface(color = teal, contentColor = Color.White, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(amount?.let { settings.amount(it, currency) } ?: "—", style = MaterialTheme.typography.headlineLarge)
        }
    }
}

internal fun LazyListScope.billItemsTable(
    draft: Draft, settings: Settings, editable: Boolean = false,
    edit: (Item) -> Unit = {}, duplicate: (Item) -> Unit = {}, remove: (Item) -> Unit = {}
) {
    val language = settings.language
    item(key = "table-heading") {
        if (draft.items.isNotEmpty()) BillTableHeading(language)
        else Panel {
            Text(language.text(Label.EMPTY_ITEMS))
        }
    }
    items(draft.items, key = { it.id }) { item ->
        BillItemRow(item, settings, draft.currency, editable, edit, duplicate, remove)
    }
}

@Composable
private fun BillTableHeading(language: Language) {
    Surface(color = mint, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        ResponsiveTable(
            wide = {
                TableRow(language.text(Label.ITEM), language.text(Label.QUANTITY),
                    language.text(Label.RATE), language.text(Label.LINE_TOTAL), isHeading = true)
            },
            narrow = {
                Text(language.text(Label.ITEM_LIST), Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium)
            }
        )
    }
}

@Composable
private fun BillItemRow(
    item: Item, settings: Settings, currency: Currency, editable: Boolean,
    edit: (Item) -> Unit, duplicate: (Item) -> Unit, remove: (Item) -> Unit
) {
    val language = settings.language
    val quantity = settings.number(item.quantity, trim = true) + " " + item.unitLabel(language)
    val rate = if (item.mode == PriceMode.PER_UNIT) settings.amount(item.price, currency) + "/" + item.rateUnit.label(language)
        else language.text(Label.WHOLE_QUANTITY)
    val total = settings.amount(item.lineTotal(currency), currency)
    Surface(color = Color.White, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            ResponsiveTable(
                wide = { TableRow(item.name, quantity, rate, total) },
                narrow = {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    Text(language.text(Label.QUANTITY) + "  " + quantity)
                    Text(language.text(Label.RATE) + "  " + rate)
                    Text(language.text(Label.LINE_TOTAL) + "  " + total, style = MaterialTheme.typography.titleSmall)
                }
            )
            if (editable) {
                Actions {
                    LabeledIcon(Glyph.EDIT, language.text(Label.EDIT) + " " + item.name) { edit(item) }
                    TextButton(onClick = { duplicate(item) }) { Text(language.text(Label.DUPLICATE)) }
                    LabeledIcon(Glyph.DELETE, language.text(Label.DELETE) + " " + item.name) { remove(item) }
                }
            }
        }
    }
}

@Composable
private fun ResponsiveTable(wide: @Composable () -> Unit, narrow: @Composable ColumnScope.() -> Unit) {
    val scale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        if (maxWidth >= 284.dp && scale <= 1.2f) wide()
        else Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = narrow)
    }
}

@Composable
private fun TableRow(name: String, quantity: String, rate: String, total: String, isHeading: Boolean = false) {
    Row(Modifier.fillMaxWidth().semantics { if (isHeading) heading() }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val style = if (isHeading) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium
        Text(name, Modifier.weight(1.2f), style = style)
        Text(quantity, Modifier.weight(1f), style = style)
        Text(rate, Modifier.weight(1f), style = style)
        Text(total, Modifier.weight(1.05f), style = style, textAlign = TextAlign.End)
    }
}

@Composable
internal fun ReceiptEdge() {
    Canvas(Modifier.fillMaxWidth().height(10.dp).background(Color.White)) {
        val step = 16.dp.toPx()
        var x = step / 2
        while (x < size.width) {
            drawCircle(offWhite, radius = 5.dp.toPx(), center = Offset(x, size.height))
            x += step
        }
    }
}

@Composable
internal fun SummaryLine(label: String, amount: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        Text(amount, Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@Composable
private fun LabeledIcon(glyph: Glyph, label: String, enabled: Boolean = true, click: () -> Unit) {
    IconButton(onClick = click, enabled = enabled, modifier = Modifier.semantics { contentDescription = label }) {
        GlyphIcon(glyph)
    }
}

@Composable
private fun GlyphIcon(glyph: Glyph) {
    val color = LocalContentColor.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.9.dp.toPx()
        fun x(value: Float) = size.width * value / 24
        fun y(value: Float) = size.height * value / 24
        fun point(a: Float, b: Float) = Offset(x(a), y(b))
        fun segment(a: Float, b: Float, c: Float, d: Float) =
            drawLine(color, point(a, b), point(c, d), stroke, StrokeCap.Round)
        fun outline(vararg points: Pair<Float, Float>) {
            val path = Path().apply {
                moveTo(x(points.first().first), y(points.first().second))
                points.drop(1).forEach { (a, b) -> lineTo(x(a), y(b)) }
            }
            drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        when (glyph) {
            Glyph.HOME -> outline(3f to 11f, 12f to 4f, 21f to 11f, 19f to 11f, 19f to 20f,
                14f to 20f, 14f to 15f, 10f to 15f, 10f to 20f, 5f to 20f, 5f to 11f, 3f to 11f)
            Glyph.BILL -> {
                outline(6f to 3f, 18f to 3f, 18f to 20f, 15f to 18f, 12f to 20f, 9f to 18f, 6f to 20f, 6f to 3f)
                segment(9f, 8f, 15f, 8f)
                segment(9f, 12f, 15f, 12f)
            }
            Glyph.SETTINGS -> {
                drawCircle(color, x(3f), point(12f, 12f), style = Stroke(stroke))
                outline(9f to 4f, 15f to 4f, 16f to 7f, 19f to 8f, 21f to 12f, 19f to 16f, 16f to 17f,
                    15f to 20f, 9f to 20f, 8f to 17f, 5f to 16f, 3f to 12f, 5f to 8f, 8f to 7f, 9f to 4f)
            }
            Glyph.MENU -> for (row in listOf(6f, 12f, 18f)) segment(4f, row, 20f, row)
            Glyph.BACK -> {
                val tip = if (rtl) 20f else 4f
                val tail = if (rtl) 4f else 20f
                val base = if (rtl) 13f else 11f
                segment(tail, 12f, tip, 12f)
                outline(base to 5f, tip to 12f, base to 19f)
            }
            Glyph.SAVE -> {
                outline(4f to 4f, 17f to 4f, 20f to 7f, 20f to 20f, 4f to 20f, 4f to 4f)
                outline(8f to 4f, 8f to 9f, 16f to 9f, 16f to 4f)
                outline(8f to 20f, 8f to 14f, 16f to 14f, 16f to 20f)
            }
            Glyph.SHARE -> {
                outline(18f to 5f, 6f to 12f, 18f to 19f)
                listOf(point(18f, 5f), point(6f, 12f), point(18f, 19f)).forEach {
                    drawCircle(color, x(2.5f), it)
                }
            }
            Glyph.EDIT -> {
                outline(4f to 16f, 16f to 4f, 20f to 8f, 8f to 20f, 4f to 20f, 4f to 16f)
                segment(13f, 7f, 17f, 11f)
            }
            Glyph.DELETE -> {
                segment(4f, 7f, 20f, 7f)
                outline(8f to 7f, 8f to 4f, 16f to 4f, 16f to 7f)
                outline(6f to 7f, 7f to 20f, 17f to 20f, 18f to 7f)
                segment(10f, 10f, 10f, 17f)
                segment(14f, 10f, 14f, 17f)
            }
        }
    }
}
