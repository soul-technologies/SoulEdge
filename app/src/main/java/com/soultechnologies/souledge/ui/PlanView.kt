package com.soultechnologies.souledge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import kotlin.math.max
import kotlin.math.min

/**
 * The 2D plan of the room with the frame drawn over it: omega lines across,
 * CD lines the other way, a dot at every hanger point, openings cut out.
 * Everything comes from the same numbers the takeoff uses, so what he sees
 * is what he is paying for.
 */
@Composable
fun PlanView(
    room: Room,
    modifier: Modifier = Modifier,
    height: Dp = 210.dp,
    showFrame: Boolean = true,
    showDims: Boolean = true
) {
    val measurer = rememberTextMeasurer()
    val outline = room.outline
    val wCm: Double
    val hCm: Double
    if (outline != null && outline.size >= 3) {
        val xs = outline.map { it.xCm }
        val ys = outline.map { it.yCm }
        wCm = max(1.0, (xs.maxOrNull() ?: 1.0) - (xs.minOrNull() ?: 0.0))
        hCm = max(1.0, (ys.maxOrNull() ?: 1.0) - (ys.minOrNull() ?: 0.0))
    } else {
        wCm = max(1.0, room.lengthCm.toDouble())
        hCm = max(1.0, (if (room.type.isCeiling) room.widthCm else room.heightCm).toDouble())
    }
    val poly: List<Pt> = outline?.takeIf { it.size >= 3 } ?: listOf(
        Pt(0.0, 0.0), Pt(wCm, 0.0), Pt(wCm, hCm), Pt(0.0, hCm)
    )

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val padL = if (showDims) 34.dp.toPx() else 8.dp.toPx()
        val padB = if (showDims) 26.dp.toPx() else 8.dp.toPx()
        val padT = 10.dp.toPx()
        val padR = 10.dp.toPx()
        val availW = size.width - padL - padR
        val availH = size.height - padT - padB
        if (availW <= 0f || availH <= 0f) return@Canvas
        val scale = min(availW / wCm.toFloat(), availH / hCm.toFloat())
        val drawW = wCm.toFloat() * scale
        val drawH = hCm.toFloat() * scale
        val ox = padL + (availW - drawW) / 2f
        val oy = padT + (availH - drawH) / 2f

        fun px(x: Double) = ox + x.toFloat() * scale
        fun py(y: Double) = oy + y.toFloat() * scale

        val path = Path()
        poly.forEachIndexed { i, p ->
            if (i == 0) path.moveTo(px(p.xCm), py(p.yCm)) else path.lineTo(px(p.xCm), py(p.yCm))
        }
        path.close()

        drawPath(path, color = Mint.copy(alpha = 0.07f))
        drawPath(path, color = Mint.copy(alpha = 0.85f), style = Stroke(width = 1.8.dp.toPx()))

        if (showFrame) {
            val omegaSp = room.omegaSpacingCm.toDouble()
            val cdSp = room.cdSpacingCm.toDouble()
            var y = omegaSp
            while (y < hCm) {
                clipHorizontal(poly, y).forEach { (a, b) ->
                    drawLine(
                        color = Mint.copy(alpha = 0.30f),
                        start = Offset(px(a), py(y)),
                        end = Offset(px(b), py(y)),
                        strokeWidth = 1.1.dp.toPx()
                    )
                }
                y += omegaSp
            }
            var x = cdSp
            while (x < wCm) {
                clipVertical(poly, x).forEach { (a, b) ->
                    drawLine(
                        color = Blue.copy(alpha = 0.32f),
                        start = Offset(px(x), py(a)),
                        end = Offset(px(x), py(b)),
                        strokeWidth = 1.1.dp.toPx()
                    )
                }
                x += cdSp
            }
            // hanger points ride the CD lines
            val hg = room.hangerSpacingCm.toDouble()
            var cx = cdSp
            while (cx < wCm) {
                var cy = hg
                while (cy < hCm) {
                    if (inside(poly, cx, cy)) {
                        drawCircle(
                            color = Mint,
                            radius = 2.6.dp.toPx(),
                            center = Offset(px(cx), py(cy))
                        )
                    }
                    cy += hg
                }
                cx += cdSp
            }
        }

        // openings
        room.openings.forEachIndexed { i, op ->
            val ow = op.widthCm.toDouble()
            val oh = min(op.heightCm.toDouble(), hCm)
            val left = 0.0
            val bottom = hCm - oh
            val rectTop = py(bottom)
            val rectLeft = px(left)
            drawRect(
                color = Bad.copy(alpha = 0.10f),
                topLeft = Offset(rectLeft, rectTop),
                size = Size(ow.toFloat() * scale, oh.toFloat() * scale)
            )
            drawRect(
                color = Bad.copy(alpha = 0.75f),
                topLeft = Offset(rectLeft, rectTop),
                size = Size(ow.toFloat() * scale, oh.toFloat() * scale),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )
        }

        if (showDims) {
            val dim = TextStyle(fontFamily = Mono, fontSize = 11.sp, color = TextMid)
            val label = "${fmt(wCm / 100.0)} م"
            val m = measurer.measure(label, dim)
            drawText(
                textMeasurer = measurer,
                text = label,
                topLeft = Offset(ox + drawW / 2f - m.size.width / 2f, py(hCm) + 8.dp.toPx()),
                style = dim
            )
            val side = "${fmt(hCm / 100.0)} م"
            val m2 = measurer.measure(side, dim)
            drawText(
                textMeasurer = measurer,
                text = side,
                topLeft = Offset(ox - m2.size.width - 6.dp.toPx(), oy + drawH / 2f - m2.size.height / 2f),
                style = dim
            )
            // dimension ticks
            drawLine(
                color = TextLow.copy(alpha = 0.5f),
                start = Offset(ox, py(hCm) + 4.dp.toPx()),
                end = Offset(ox + drawW, py(hCm) + 4.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = TextLow.copy(alpha = 0.5f),
                start = Offset(ox - 4.dp.toPx(), oy),
                end = Offset(ox - 4.dp.toPx(), oy + drawH),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}

private fun fmt(x: Double): String {
    val r = Math.round(x * 100.0) / 100.0
    var s = String.format(java.util.Locale.US, "%.2f", r)
    if (s.contains('.')) {
        s = s.trimEnd('0')
        if (s.endsWith('.')) s = s.dropLast(1)
    }
    return s
}

/** x ranges of a horizontal line that fall inside the polygon. */
fun clipHorizontal(poly: List<Pt>, y: Double): List<Pair<Double, Double>> {
    val xs = mutableListOf<Double>()
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        if ((a.yCm > y) != (b.yCm > y)) {
            val t = (y - a.yCm) / (b.yCm - a.yCm)
            xs += a.xCm + t * (b.xCm - a.xCm)
        }
    }
    xs.sort()
    val out = mutableListOf<Pair<Double, Double>>()
    var i = 0
    while (i + 1 < xs.size) {
        out += xs[i] to xs[i + 1]
        i += 2
    }
    return out
}

/** y ranges of a vertical line that fall inside the polygon. */
fun clipVertical(poly: List<Pt>, x: Double): List<Pair<Double, Double>> {
    val ys = mutableListOf<Double>()
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        if ((a.xCm > x) != (b.xCm > x)) {
            val t = (x - a.xCm) / (b.xCm - a.xCm)
            ys += a.yCm + t * (b.yCm - a.yCm)
        }
    }
    ys.sort()
    val out = mutableListOf<Pair<Double, Double>>()
    var i = 0
    while (i + 1 < ys.size) {
        out += ys[i] to ys[i + 1]
        i += 2
    }
    return out
}

fun inside(poly: List<Pt>, x: Double, y: Double): Boolean {
    var c = false
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        if ((a.yCm > y) != (b.yCm > y)) {
            val xi = a.xCm + (y - a.yCm) / (b.yCm - a.yCm) * (b.xCm - a.xCm)
            if (x < xi) c = !c
        }
    }
    return c
}

private fun DrawScope.text(
    measurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    color: Color,
    size: Int = 11
) {
    drawText(
        textMeasurer = measurer,
        text = text,
        topLeft = topLeft,
        style = TextStyle(
            fontFamily = Mono,
            fontSize = size.sp,
            color = color,
            fontWeight = FontWeight.Medium
        )
    )
}
