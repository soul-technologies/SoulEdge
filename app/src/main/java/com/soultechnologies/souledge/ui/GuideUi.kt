package com.soultechnologies.souledge.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.core.GuideBeat
import com.soultechnologies.souledge.core.GuideStep
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid

/**
 * The "علّمني" button every screen carries. A screen puts it in its own top bar by
 * reading this; a screen that does not have a top bar puts it in its header.
 */
val LocalLearn = compositionLocalOf<(() -> Unit)?> { null }

@Composable
fun LearnChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ar = LocalLang.current == Lang.AR
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        color = Mint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Lightbulb,
                contentDescription = null,
                tint = Mint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                if (ar) "علّمني" else "Show me",
                color = Mint,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

/**
 * The walkthrough's own strip. It is a row of the layout, not a sheet over the
 * screen: the screen moves down under it, so a step can never sit on top of the
 * button it is asking him to press.
 */
@Composable
fun GuideStrip(
    step: GuideStep?,
    number: Int,
    total: Int,
    onStop: () -> Unit,
    onLearn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ar = LocalLang.current == Lang.AR
    Surface(
        modifier = modifier.fillMaxWidth().height(96.dp),
        color = Surface1,
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step == null) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (ar) "خلصت الدليل" else "Guide finished",
                        style = MaterialTheme.typography.titleSmall,
                        color = Mint
                    )
                    Text(
                        if (ar) "جربت كل خطوة بإيدك. الدليل موجود في «عن التطبيق» وقت ما تحتاجه."
                        else "You did every step yourself. The guide stays in About.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                }
            } else {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (ar) "خطوة $number من $total" else "Step $number of $total",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                    Text(
                        if (ar) step.ar else step.en,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextHi,
                        maxLines = 2
                    )
                    val see = if (ar) step.seeAr else step.seeEn
                    if (see.isNotBlank()) {
                        Text(
                            (if (ar) "هتشوف: " else "You should see: ") + see,
                            style = MaterialTheme.typography.labelSmall,
                            color = Mint,
                            maxLines = 2
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            LearnChip(onClick = onLearn)
            Spacer(Modifier.width(8.dp))
            Surface(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onStop() },
                color = Surface2,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    if (ar) "وقفني" else "Stop",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    color = TextMid,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

/**
 * "Show me" on the screen he is standing on: the real screen stays behind, dimmed,
 * and a ring points at the part that does the work for a couple of beats. Two to
 * four words per beat, then it is gone. Tap anywhere to leave early.
 */
@Composable
fun LearnOverlay(
    beats: List<GuideBeat>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (beats.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val ar = LocalLang.current == Lang.AR
    var i by remember { mutableIntStateOf(0) }

    LaunchedEffect(beats) {
        var at = 0
        while (at < beats.size) {
            kotlinx.coroutines.delay(1700)
            at += 1
            i = at
        }
        onClose()
    }

    val pulse by rememberInfiniteTransition(label = "ring").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "ringSize"
    )

    val beat = beats[i.coerceIn(0, beats.size - 1)]

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClose() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height * when (beat.zone) {
                0 -> 0.10f
                1 -> 0.48f
                else -> 0.84f
            }
            val radius = size.minDimension * 0.22f * pulse
            val cx = size.width * 0.5f
            val dim = Color(0f, 0f, 0f, 0.62f)
            val left = cx - radius
            val right = cx + radius
            val top = cy - radius
            val bottom = cy + radius
            // Everything but the ring is pushed back, so the eye has one place to go.
            drawRect(dim, Offset.Zero, Size(size.width, top.coerceAtLeast(0f)))
            drawRect(dim, Offset(0f, bottom), Size(size.width, (size.height - bottom).coerceAtLeast(0f)))
            drawRect(dim, Offset(0f, top), Size(left.coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f)))
            drawRect(dim, Offset(right, top), Size((size.width - right).coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f)))
            drawCircle(
                color = Mint.copy(alpha = 0.95f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 5.dp.toPx())
            )
        }

        // The card sits away from the ring, so it never covers the thing it is
        // pointing at: under a high ring, over a low one.
        val cardAtTop = beat.zone == 2
        Surface(
            modifier = Modifier
                .align(if (cardAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = if (cardAtTop) 112.dp else 0.dp,
                    bottom = if (cardAtTop) 0.dp else 96.dp
                )
                .fillMaxWidth(0.94f),
            color = Ink,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (ar) beat.ar else beat.en,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = TextHi,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (k in beats.indices) {
                        Box(
                            Modifier
                                .size(if (k == i) 7.dp else 5.dp)
                                .background(
                                    if (k <= i) Mint else Surface2,
                                    RoundedCornerShape(50)
                                )
                        )
                    }
                }
            }
        }
    }
}
