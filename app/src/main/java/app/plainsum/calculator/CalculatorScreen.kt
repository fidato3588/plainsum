package app.plainsum.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Colours of a desk calculator: slate case, sage LCD, bone number keys, mustard operators.
private val Case = Color(0xFF2B3846)
private val Lcd = Color(0xFFC6D2B4)
private val LcdInk = Color(0xFF1C271D)
private val Bone = Color(0xFFE9EBE6)
private val Ink = Color(0xFF1D2731)
private val Slate = Color(0xFF42546A)
private val DeepSlate = Color(0xFF364658)
private val Mustard = Color(0xFFE3AA3C)

private val Condensed = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Normal),
    Font(DeviceFontFamilyName("sans-serif-condensed-medium"), FontWeight.Medium),
)
private val LcdText = TextStyle(color = LcdInk, fontFamily = Condensed)

private val Kind.face get() = when (this) {
    Kind.Number -> Bone
    Kind.Function -> Slate
    Kind.Control -> DeepSlate
    Kind.Operator -> Mustard
}
private val Kind.edge get() = when (this) {
    Kind.Number -> Color(0xFF9EA09C)
    Kind.Operator -> Color(0xFF9A7429)
    else -> Color(0xFF18212B)
}
private val Kind.legend get() = if (this == Kind.Number || this == Kind.Operator) Ink else Bone

private val CalcError.message get() = when (this) {
    CalcError.Syntax -> "Check what you typed"
    CalcError.DivideByZero -> "Can't divide by zero"
    CalcError.Undefined -> "No real answer"
    CalcError.TooLarge -> "Too large to show"
}

/** Tablets get the same layout drawn larger, so the labels keep up with the keys. */
@Composable
fun CalculatorScreen(state: Calculator, onChange: (Calculator) -> Unit) {
    val density = LocalDensity.current
    val scale = if (LocalConfiguration.current.smallestScreenWidthDp >= 600) 1.6f else 1f
    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
        CalculatorLayout(state, onChange)
    }
}

@Composable
private fun CalculatorLayout(state: Calculator, onChange: (Calculator) -> Unit) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showHistory) { showHistory = false }

    val onKey: (Key) -> Unit = { key ->
        when {
            key === historyKey -> showHistory = true
            key.token != null -> onChange(state.insert(key.token))
            key.action != null -> onChange(state.press(key.action))
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Case).safeDrawingPadding().padding(10.dp)) {
        val wide = maxWidth > maxHeight
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Display(state, Modifier.fillMaxWidth().weight(if (wide) 0.42f else 0.36f))
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when {
                    showHistory -> History(
                        entries = state.history,
                        onPick = { onChange(state.recall(it)); showHistory = false },
                        onClear = { onChange(state.clearHistory()) },
                        onClose = { showHistory = false },
                    )
                    wide -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Keypad(listOf(controlRow) + functionRows, state.second, Modifier.weight(1f), onKey)
                        Keypad(numberRows, state.second, Modifier.weight(1f), onKey)
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Keypad(listOf(controlRow) + functionRows, state.second, Modifier.weight(0.76f), onKey)
                        Keypad(numberRows, state.second, Modifier.weight(1f), onKey)
                    }
                }
            }
        }
    }
}

@Composable
private fun Display(state: Calculator, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(6.dp)).background(Lcd).padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp)) {
        Row(
            Modifier.heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Indicator("2nd", state.second)
            Indicator("Deg", state.degrees)
            Indicator("Rad", !state.degrees)
            Spacer(Modifier.weight(1f))
            state.result?.let { CopyButton(it) }
        }
        Expression(state, Modifier.fillMaxWidth().weight(1f))
        val answer = state.result ?: state.error?.message ?: state.preview
        BasicText(
            text = answer.orEmpty(),
            style = LcdText.copy(
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
                color = LcdInk.copy(alpha = if (state.result == null && state.error == null) 0.72f else 1f),
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = if (state.error == null) 52.sp else 28.sp),
            modifier = Modifier.fillMaxWidth().weight(0.9f).semantics {
                if (state.result != null || state.error != null) liveRegion = LiveRegionMode.Polite
            },
        )
    }
}

/** Like a real LCD, the segments that are off stay faintly visible. */
@Composable
private fun Indicator(text: String, on: Boolean) {
    BasicText(
        text,
        style = LcdText.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = LcdInk.copy(alpha = if (on) 1f else 0.16f)),
        modifier = if (on) Modifier else Modifier.clearAndSetSemantics { },
    )
}

@Composable
private fun CopyButton(result: String) {
    val context = LocalContext.current
    BasicText(
        "Copy",
        style = LcdText.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, LcdInk, RoundedCornerShape(4.dp))
            .clickable(role = Role.Button) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                // Other apps expect a plain hyphen for minus.
                clipboard.setPrimaryClip(ClipData.newPlainText("Answer", result.replace('−', '-')))
            }
            .heightIn(min = 36.dp)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}

@Composable
private fun Expression(state: Calculator, modifier: Modifier) {
    val scroll = rememberScrollState()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val offset = state.tokens.take(state.cursor).sumOf { it.length }
    LaunchedEffect(layout, offset) {
        layout?.let { if (offset <= it.layoutInput.text.length) scroll.scrollTo(it.getCursorRect(offset).top.toInt()) }
    }
    Box(modifier.verticalScroll(scroll)) {
        BasicText(
            state.expression,
            style = LcdText.copy(fontSize = 26.sp),
            onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth().drawWithContent {
                drawContent()
                val text = layout ?: return@drawWithContent
                if (state.result == null && offset <= text.layoutInput.text.length) {
                    val caret = text.getCursorRect(offset)
                    val x = caret.left.coerceAtLeast(1.dp.toPx())
                    drawLine(LcdInk, Offset(x, caret.top), Offset(x, caret.bottom), strokeWidth = 2.dp.toPx())
                }
            },
        )
    }
}

@Composable
private fun Keypad(rows: List<List<Key>>, second: Boolean, modifier: Modifier, onKey: (Key) -> Unit) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in rows) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (key in row) {
                    val shown = key.second?.takeIf { second } ?: key
                    val lit = second && (key.second != null || key.action == Action.Second)
                    KeyButton(shown, lit, Modifier.weight(1f).fillMaxHeight()) { onKey(shown) }
                }
            }
        }
    }
}

/** A key with a visible front edge; pressing it pushes the face down over the edge. */
@Composable
private fun KeyButton(key: Key, lit: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(5.dp)
    val travel = 3.dp
    Box(
        modifier
            .clickable(interaction, indication = null, role = Role.Button) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .semantics { contentDescription = key.spoken },
    ) {
        val face = key.kind.face
        Box(Modifier.fillMaxSize().padding(top = travel).background(key.kind.edge, shape))
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = travel)
                .offset(y = if (pressed) travel else 0.dp)
                .background(face, shape)
                .then(if (focused) Modifier.border(2.dp, Color.White, shape) else Modifier)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                key.label,
                style = TextStyle(
                    color = if (lit) Mustard else key.kind.legend,
                    fontFamily = Condensed,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 8.sp,
                    maxFontSize = if (key.kind == Kind.Number || key.kind == Kind.Operator) 28.sp else 19.sp,
                ),
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
}

@Composable
private fun History(entries: List<HistoryEntry>, onPick: (HistoryEntry) -> Unit, onClear: () -> Unit, onClose: () -> Unit) {
    val text = TextStyle(color = Bone, fontFamily = Condensed, fontSize = 18.sp)
    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton("Back to keys", onClose)
            Spacer(Modifier.weight(1f))
            if (entries.isNotEmpty()) TextButton("Clear history", onClear)
        }
        if (entries.isEmpty()) {
            BasicText("Your answers will be listed here.", style = text, modifier = Modifier.padding(12.dp))
        }
        LazyColumn(Modifier.fillMaxWidth()) {
            items(entries) { entry ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "use this answer") { onPick(entry) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    BasicText(entry.expression, style = text)
                    BasicText(
                        entry.result,
                        style = text.copy(color = Mustard, fontSize = 26.sp, textAlign = TextAlign.End),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TextButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = TextStyle(color = Bone, fontFamily = Condensed, fontWeight = FontWeight.Medium, fontSize = 17.sp))
    }
}
