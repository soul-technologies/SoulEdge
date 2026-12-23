package com.soultechnologies.souledge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.ui.theme.Arabic
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.Surface3
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid

enum class Lang { AR, EN }

val LocalLang = staticCompositionLocalOf { Lang.AR }

@Composable
fun tr(ar: String, en: String): String = if (LocalLang.current == Lang.AR) ar else en

@Composable
fun EdgeCard(
    modifier: Modifier = Modifier,
    color: Color = Surface1,
    padding: Int = 16,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color,
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(padding.dp), content = content)
    }
}

@Composable
fun MonoText(
    text: String,
    size: Int = 16,
    color: Color = TextHi,
    weight: FontWeight = FontWeight.Medium,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = TextStyle(
            fontFamily = Mono,
            fontSize = size.sp,
            fontWeight = weight,
            textAlign = align,
            lineHeight = (size + 4).sp
        ),
        textAlign = align,
        maxLines = 1
    )
}

@Composable
fun Pill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Mint.copy(alpha = 0.16f) else Surface2,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Mint else Line)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            color = if (selected) Mint else TextMid,
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
fun PillRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScopeLite.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content(RowScopeLite)
    }
}

object RowScopeLite

@Composable
fun NumField(
    label: String,
    value: Int,
    suffix: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    onChange: (Int) -> Unit
) {
    var text by remember { mutableStateOf(if (value == 0) "" else value.toString()) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMid)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Surface2)
                .border(1.dp, Line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = text,
                onValueChange = { s ->
                    val digits = s.filter { it.isDigit() }.take(5)
                    text = digits
                    onChange(digits.toIntOrNull() ?: 0)
                },
                textStyle = TextStyle(
                    fontFamily = Mono,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextHi,
                    textAlign = TextAlign.End
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(suffix, style = MaterialTheme.typography.labelMedium, color = TextLow)
        }
        if (hint != null) {
            Spacer(Modifier.height(4.dp))
            Text(hint, style = MaterialTheme.typography.labelSmall, color = TextLow)
        }
    }
}

/** A one-line text field in the same shape as the number fields. */
@Composable
fun TextFieldRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit
) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMid)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Surface2)
                .border(1.dp, Line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = TextStyle(
                    fontFamily = Arabic,
                    fontSize = 17.sp,
                    color = TextHi
                ),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                singleLine = true,
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = TextLow)
                    }
                    inner()
                }
            )
        }
    }
}

/** A field for a number with a decimal point: watts per metre, a roll length. */
@Composable
fun DecField(
    label: String,
    value: Double,
    suffix: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    onChange: (Double) -> Unit
) {
    var text by remember { mutableStateOf(com.soultechnologies.souledge.core.Fmt.n(value, 2)) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMid)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Surface2)
                .border(1.dp, Line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = text,
                onValueChange = { s ->
                    val clean = s.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.').take(6)
                    text = clean
                    onChange(clean.toDoubleOrNull() ?: 0.0)
                },
                textStyle = TextStyle(
                    fontFamily = Mono,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextHi,
                    textAlign = TextAlign.End
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(suffix, style = MaterialTheme.typography.labelMedium, color = TextLow)
        }
        if (hint != null) {
            Spacer(Modifier.height(4.dp))
            Text(hint, style = MaterialTheme.typography.labelSmall, color = TextLow)
        }
    }
}

@Composable
fun OptionRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMid)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (key, title) ->
                Pill(text = title, selected = key == selected) { onSelect(key) }
            }
        }
    }
}

/**
 * Arabic counted noun: 1 and 11 and up take the singular, 2 takes the dual,
 * 3 to 10 take the plural. "1 غرف" is wrong, "غرفة واحدة" is right.
 */
fun arRooms(n: Int): String = when {
    n == 1 -> "غرفة واحدة"
    n == 2 -> "غرفتان"
    n in 3..10 -> "$n غرف"
    else -> "$n غرفة"
}

fun enRooms(n: Int): String = if (n == 1) "1 room" else "$n rooms"

/** Same agreement, for the shapes a project holds now that it holds more than rooms. */
fun arShapes(n: Int): String = when {
    n == 1 -> "شكل واحد"
    n == 2 -> "شكلين"
    n in 3..10 -> "$n أشكال"
    else -> "$n شكل"
}

fun enShapes(n: Int): String = if (n == 1) "1 shape" else "$n shapes"

@Composable
fun SectionLabel(text: String, trailing: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = TextMid,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) MonoText(trailing, size = 12, color = TextLow)
    }
}

@Composable
fun TopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Surface2)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = TextHi,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextHi)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextLow)
            }
        }
        val learn = LocalLearn.current
        if (learn != null) {
            LearnChip(onClick = learn)
            Spacer(Modifier.width(8.dp))
        }
        if (action != null) action()
    }
}

@Composable
fun StatBlock(
    label: String,
    value: String,
    unit: String,
    color: Color = TextHi,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextLow)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                color = color,
                style = TextStyle(
                    fontFamily = Mono,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 30.sp
                ),
                maxLines = 1
            )
            Spacer(Modifier.width(4.dp))
            Text(unit, style = MaterialTheme.typography.labelSmall, color = TextMid)
        }
    }
}

/**
 * A number that counts up to its final value as the progress runs 0 to 1.
 * The progress is quantised to 18 steps, so a screen full of these costs at most
 * 18 recompositions instead of one per frame: this has to stay smooth on a 4 GB phone.
 */
@Composable
fun CountUp(
    value: Double,
    decimals: Int,
    suffix: String = "",
    progress: () -> Float,
    size: Int = 16,
    color: Color = TextHi,
    weight: FontWeight = FontWeight.Medium,
    align: TextAlign = TextAlign.Start,
    group: Boolean = false
) {
    val steps = 18
    val step = (progress().coerceIn(0f, 1f) * steps).toInt()
    val text = remember(step, value, decimals, suffix, group) {
        val shown = value * step / steps
        if (group) {
            com.soultechnologies.souledge.core.Fmt.egp(shown)
        } else {
            com.soultechnologies.souledge.core.Fmt.n(shown, decimals) + suffix
        }
    }
    MonoText(text, size = size, color = color, weight = weight, align = align)
}
