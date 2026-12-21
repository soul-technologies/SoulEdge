package com.soultechnologies.souledge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.TakeoffLine
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.Surface3
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import com.soultechnologies.souledge.ui.theme.Warn

/**
 * Tap any line of the takeoff and see the arithmetic that produced it.
 * Nothing is hidden: the exact number sits above the formula, and the
 * number he actually buys is spelled out with its sale unit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormulaSheet(
    line: TakeoffLine,
    price: Double,
    pieces: Int,
    calculated: Int,
    overridden: Boolean,
    onOverride: (Int?) -> Unit,
    onPrice: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface1,
        contentColor = TextHi
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Text(
                if (LocalLang.current == Lang.AR) line.nameAr else line.nameEn,
                style = MaterialTheme.typography.headlineSmall,
                color = TextHi
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Fmt.n4(line.exact),
                    color = Mint,
                    style = TextStyle(
                        fontFamily = Mono,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (LocalLang.current == Lang.AR) line.unitAr else line.unitEn,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextMid,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Spacer(Modifier.height(16.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Surface2)
                    .border(1.dp, Line, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Text(
                    tr("المعادلة", "The arithmetic"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(6.dp))
                line.steps.forEachIndexed { i, st ->
                    if (i > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Line.copy(alpha = 0.5f))
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${i + 1}. " + (if (LocalLang.current == Lang.AR) st.labelAr else st.labelEn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMid,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            st.expr,
                            style = TextStyle(
                                fontFamily = Mono,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextHi,
                                textAlign = TextAlign.End,
                                textDirection = TextDirection.Ltr
                            ),
                            textAlign = TextAlign.End
                        )
                        if (st.unitAr.isNotEmpty()) {
                            Text(
                                " " + (if (LocalLang.current == Lang.AR) st.unitAr else st.unitEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextLow,
                                modifier = Modifier.width(58.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            InfoRow(
                tr("قبل الهدر", "Before waste"),
                Fmt.n4(line.rawExact) + " " + (if (LocalLang.current == Lang.AR) line.unitAr else line.unitEn)
            )
            InfoRow(
                tr("الوحدة اللي بتتباع", "Sale unit"),
                (if (LocalLang.current == Lang.AR) line.saleUnitAr else line.saleUnitEn) +
                    " · " + Fmt.n2(line.packSize)
            )
            InfoRow(
                tr("اللي هتشتريه", "You buy"),
                "$pieces × " + (if (LocalLang.current == Lang.AR) line.saleUnitAr else line.saleUnitEn),
                Mint
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("عدّل الكمية", "Change the quantity"),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMid,
                    modifier = Modifier.weight(1f)
                )
                StepButton("-") { onOverride((pieces - 1).coerceAtLeast(0)) }
                Text(
                    "$pieces",
                    style = TextStyle(fontFamily = Mono, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    color = TextHi,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                StepButton("+") { onOverride(pieces + 1) }
            }
            if (overridden) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("ده رقمك أنت · المحسوب $calculated", "Your number · calculated $calculated"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Warn,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        tr("رجّع للمحسوب", "Reset to calculated"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Mint,
                        modifier = Modifier.clickable { onOverride(null) }
                    )
                }
            }

            val own = if (LocalLang.current == Lang.AR) line.ownNumberAr else line.ownNumberEn
            if (own != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Warn.copy(alpha = 0.10f))
                        .padding(12.dp)
                ) {
                    Text(
                        own,
                        style = MaterialTheme.typography.labelMedium,
                        color = Warn
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                tr("سعر الوحدة", "Price per unit"),
                style = MaterialTheme.typography.labelMedium,
                color = TextMid
            )
            Spacer(Modifier.height(6.dp))
            PriceField(value = price, onChange = onPrice)
            Spacer(Modifier.height(6.dp))
            Text(
                tr("ده سعرك أنت، التطبيق مش بيفترض أسعار.", "Your price. The app does not assume any."),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, color: androidx.compose.ui.graphics.Color = TextHi) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextLow, modifier = Modifier.weight(1f))
        Text(
            value,
            style = TextStyle(fontFamily = Mono, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = color
        )
    }
}

@Composable
fun PriceField(
    value: Double,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (Double) -> Unit
) {
    var text by remember {
        mutableStateOf(if (value <= 0.0) "" else Fmt.n2(value))
    }
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Surface3)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = text,
            onValueChange = { s ->
                val clean = s.filter { it.isDigit() || it == '.' }.take(9)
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
        Text(tr("ج.م", "EGP"), style = MaterialTheme.typography.labelMedium, color = TextLow)
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Surface3)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = TextHi, style = MaterialTheme.typography.titleMedium)
    }
}
