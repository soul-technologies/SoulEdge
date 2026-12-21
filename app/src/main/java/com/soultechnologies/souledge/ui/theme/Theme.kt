package com.soultechnologies.souledge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.R

// SoulEdge carries the same identity as the rest of the Soul Technologies apps:
// mint on near-black, calm surfaces, numbers in a mono face.
val Mint = Color(0xFF3DDC84)
val MintDim = Color(0xFF1F6B45)
val Ink = Color(0xFF0E0F12)
val Surface1 = Color(0xFF17181C)
val Surface2 = Color(0xFF1D1F25)
val Surface3 = Color(0xFF24272F)
val Line = Color(0xFF2C3038)
val TextHi = Color(0xFFF2F4F7)
val TextMid = Color(0xFFA0A7B4)
val TextLow = Color(0xFF6B7280)
val Blue = Color(0xFF64D2FF)
val Warn = Color(0xFFFFB020)
val Bad = Color(0xFFFF6B6B)

val Arabic = FontFamily(
    Font(R.font.ibmplexsansarabic_regular, FontWeight.Normal),
    Font(R.font.ibmplexsansarabic_medium, FontWeight.Medium),
    Font(R.font.ibmplexsansarabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibmplexsansarabic_bold, FontWeight.Bold)
)

val Mono = FontFamily(
    Font(R.font.ibmplexmono_regular, FontWeight.Normal),
    Font(R.font.ibmplexmono_medium, FontWeight.Medium),
    Font(R.font.ibmplexmono_semibold, FontWeight.SemiBold)
)

private val scheme = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF07130C),
    primaryContainer = Color(0xFF16301F),
    onPrimaryContainer = Mint,
    secondary = TextMid,
    onSecondary = Ink,
    secondaryContainer = Surface3,
    onSecondaryContainer = TextHi,
    tertiary = Blue,
    onTertiary = Color(0xFF04141C),
    background = Ink,
    onBackground = TextHi,
    surface = Surface1,
    onSurface = TextHi,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextMid,
    surfaceContainerLowest = Color(0xFF0A0B0D),
    surfaceContainerLow = Surface1,
    surfaceContainer = Surface2,
    surfaceContainerHigh = Surface3,
    surfaceContainerHighest = Color(0xFF2D313B),
    outline = Line,
    outlineVariant = Color(0xFF22252C),
    error = Bad,
    onError = Color(0xFF2A0909),
    errorContainer = Color(0xFF3D1A1A),
    onErrorContainer = Color(0xFFFFB4AB)
)

private fun style(size: Int, weight: FontWeight, line: Int = size + 6) = TextStyle(
    fontFamily = Arabic,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp
)

private val type = Typography(
    displaySmall = style(34, FontWeight.Bold, 40),
    headlineLarge = style(28, FontWeight.Bold, 34),
    headlineMedium = style(24, FontWeight.SemiBold, 30),
    headlineSmall = style(20, FontWeight.SemiBold, 26),
    titleLarge = style(18, FontWeight.SemiBold, 24),
    titleMedium = style(16, FontWeight.SemiBold, 22),
    titleSmall = style(14, FontWeight.Medium, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 21),
    bodySmall = style(12, FontWeight.Normal, 18),
    labelLarge = style(14, FontWeight.SemiBold, 18),
    labelMedium = style(12, FontWeight.Medium, 16),
    labelSmall = style(11, FontWeight.Medium, 14)
)

private val shapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
)

@Composable
fun SoulEdgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, shapes = shapes, content = content)
}
