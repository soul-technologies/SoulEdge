package com.soultechnologies.souledge.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One design system for the whole app.
 *
 * Every screen reads its surfaces, spacing, corners and type from here, so the
 * editor, the job screen and the prices screen cannot drift apart. The numbers are
 * chosen for a phone held in one hand: spacing in fours, corners soft but not
 * round, and a surface ladder where each step is only just visible against the one
 * below it - depth without shadow, because a shadow costs a frame and a border
 * does not.
 */
object Tokens {

    // ---------- surfaces ----------
    /** The page behind everything. */
    val s0: Color = Ink
    /** A panel sitting on the page. */
    val s1: Color = Surface1
    /** A control inside a panel. */
    val s2: Color = Surface2
    /** A control being pressed, or a field he types in. */
    val s3: Color = Surface3

    // ---------- borders ----------
    /** The weight of every hairline in the app. */
    val hair: androidx.compose.ui.unit.Dp = 1.dp
    /** The border of something that has his attention. */
    val hairLit: androidx.compose.ui.unit.Dp = 1.5.dp
    val line: Color = Line
    val lineLit: Color = Mint.copy(alpha = 0.55f)

    // ---------- corners ----------
    val rSm = RoundedCornerShape(10.dp)
    val rMd = RoundedCornerShape(14.dp)
    val rLg = RoundedCornerShape(18.dp)
    val rXl = RoundedCornerShape(22.dp)
    val rPill = RoundedCornerShape(50)

    // ---------- spacing, in fours ----------
    val x1 = 4.dp
    val x2 = 8.dp
    val x3 = 12.dp
    val x4 = 16.dp
    val x5 = 20.dp
    val x6 = 24.dp

    // ---------- type ----------
    val title = 18.sp
    val subtitle = 13.sp
    val body = 14.sp
    val label = 12.sp
    val micro = 11.sp
    /** The readout: big enough to read while his finger is on the screen. */
    val instrument = 20.sp

    // ---------- hierarchy ----------
    /**
     * Three levels of attention, and nothing else competes: what he is touching is
     * the brightest thing on the screen, what he selected is second, everything
     * else recedes.
     */
    val touching: Color = Mint
    val selected: Color = Mint.copy(alpha = 0.75f)
    val resting: Color = TextMid
    val quiet: Color = TextLow

    /** The one glow in the app: only ever on the thing under his finger. */
    fun glow(c: Color) = c.copy(alpha = 0.22f)

    // ---------- motion ----------
    /** Short enough that he never waits for the app to catch up. */
    const val motionMs = 180
    const val cameraMs = 260
}
