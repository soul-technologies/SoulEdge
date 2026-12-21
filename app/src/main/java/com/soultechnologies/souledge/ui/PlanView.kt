package com.soultechnologies.souledge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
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

/** One frame line: horizontal (y fixed) or vertical (x fixed), from - to in cm. */
class Run(val vertical: Boolean, val at: Double, val from: Double, val to: Double)

private class PlanGeometry(
    val poly: List<Pt>,
    val wCm: Double,
    val hCm: Double,
    val omega: List<Run>,
    val cd: List<Run>,
    val hangers: List<Pt>
)

/** The frame, worked out once per room, so a running animation allocates nothing. */
private fun planGeometry(room: Room): PlanGeometry {
    val outline = room.outline
    val poly: List<Pt>
    val wCm: Double
    val hCm: Double
    if (outline != null && outline.size >= 3) {
        poly = outline
        val xs = outline.map { it.xCm }
        val ys = outline.map { it.yCm }
        wCm = max(1.0, (xs.maxOrNull() ?: 1.0) - (xs.minOrNull() ?: 0.0))
        hCm = max(1.0, (ys.maxOrNull() ?: 1.0) - (ys.minOrNull() ?: 0.0))
    } else {
        wCm = max(1.0, room.lengthCm.toDouble())
        hCm = max(1.0, (if (room.type.isCeiling) room.widthCm else room.heightCm).toDouble())
        poly = listOf(Pt(0.0, 0.0), Pt(wCm, 0.0), Pt(wCm, hCm), Pt(0.0, hCm))
    }
    val omega = ArrayList<Run>()
    var y = room.omegaSpacingCm.toDouble()
    while (y < hCm) {
        for (seg in clipHorizontal(poly, y)) omega.add(Run(false, y, seg.first, seg.second))
        y += room.omegaSpacingCm
    }
    val cd = ArrayList<Run>()
    var x = room.cdSpacingCm.toDouble()
    while (x < wCm) {
        for (seg in clipVertical(poly, x)) cd.add(Run(true, x, seg.first, seg.second))
        x += room.cdSpacingCm
    }
    val hangers = ArrayList<Pt>()
    var cx = room.cdSpacingCm.toDouble()
    while (cx < wCm) {
        var cy = room.hangerSpacingCm.toDouble()
        while (cy < hCm) {
            if (inside(poly, cx, cy)) hangers.add(Pt(cx, cy))
            cy += room.hangerSpacingCm
        }
        cx += room.cdSpacingCm
    }
    return PlanGeometry(poly, wCm, hCm, omega, cd, hangers)
}

/**
 * The plan of the room with the frame drawn over it. The geometry is the same
 * geometry the takeoff used, so what he watches appear is what he pays for.
 *
 * The animation progress is read inside the draw pass only, so a running
 * animation invalidates the draw phase and never recomposes the screen.
 */
@Composable
fun PlanView(
    room: Room,
    modifier: Modifier = Modifier,
    height: Dp = 210.dp,
    showFrame: Boolean = true,
    showDims: Boolean = true,
    progress: () -> Float = { 1f }
) {
    val measurer = rememberTextMeasurer()
    val geom = remember(room) { planGeometry(room) }
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val p = progress().coerceIn(0f, 1f)
        val padL = if (showDims) 34.dp.toPx() else 8.dp.toPx()
        val padB = if (showDims) 26.dp.toPx() else 8.dp.toPx()
        val padT = 10.dp.toPx()
        val padR = 10.dp.toPx()
        val availW = size.width - padL - padR
        val availH = size.height - padT - padB
        if (availW <= 0f || availH <= 0f) return@Canvas
        val scale = min(availW / geom.wCm.toFloat(), availH / geom.hCm.toFloat())
        val drawW = geom.wCm.toFloat() * scale
        val drawH = geom.hCm.toFloat() * scale
        val ox = padL + (availW - drawW) / 2f
        val oy = padT + (availH - drawH) / 2f
        val path = Path()
        geom.poly.forEachIndexed { i, pt ->
            val x = ox + pt.xCm.toFloat() * scale
            val y = oy + pt.yCm.toFloat() * scale
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = Mint.copy(alpha = 0.07f))
        drawPath(path, color = Mint.copy(alpha = 0.85f), style = Stroke(width = 1.8.dp.toPx()))
        if (showFrame) {
            val omegaPhase = (p / 0.5f).coerceIn(0f, 1f)
            drawRuns(geom.omega, omegaPhase, scale, ox, oy, Mint.copy(alpha = 0.34f), 1.1.dp.toPx())
            val cdPhase = ((p - 0.5f) / 0.3f).coerceIn(0f, 1f)
            drawRuns(geom.cd, cdPhase, scale, ox, oy, Blue.copy(alpha = 0.36f), 1.1.dp.toPx())
            val pointPhase = ((p - 0.8f) / 0.2f).coerceIn(0f, 1f)
            val shown = (pointPhase * geom.hangers.size).toInt()
            for (i in 0 until shown) {
                val h = geom.hangers[i]
                drawCircle(
                    color = Mint,
                    radius = 2.6.dp.toPx(),
                    center = Offset(ox + h.xCm.toFloat() * scale, oy + h.yCm.toFloat() * scale)
                )
            }
        }
        room.openings.forEach { op ->
            val ow = op.widthCm.toDouble()
            val oh = min(op.heightCm.toDouble(), geom.hCm)
            val topLeft = Offset(ox, oy + ((geom.hCm - oh) * scale).toFloat())
            val sz = Size((ow * scale).toFloat(), (oh * scale).toFloat())
            drawRect(color = Bad.copy(alpha = 0.10f), topLeft = topLeft, size = sz)
            drawRect(
                color = Bad.copy(alpha = 0.75f),
                topLeft = topLeft,
                size = sz,
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )
        }
        if (showDims) {
            val dim = TextStyle(fontFamily = Mono, fontSize = 11.sp, color = TextMid)
            val label = fmtCm(geom.wCm / 100.0) + " م"
            val m = measurer.measure(label, dim)
            drawText(
                textMeasurer = measurer,
                text = label,
                topLeft = Offset(ox + drawW / 2f - m.size.width / 2f, oy + drawH + 8.dp.toPx()),
                style = dim
            )
            val side = fmtCm(geom.hCm / 100.0) + " م"
            val m2 = measurer.measure(side, dim)
            drawText(
                textMeasurer = measurer,
                text = side,
                topLeft = Offset(ox - m2.size.width - 6.dp.toPx(), oy + drawH / 2f - m2.size.height / 2f),
                style = dim
            )
            drawLine(
                color = TextLow.copy(alpha = 0.5f),
                start = Offset(ox, oy + drawH + 4.dp.toPx()),
                end = Offset(ox + drawW, oy + drawH + 4.dp.toPx()),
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

/** Draws the runs in order, each one wiping in, driven by the phase. */
private fun DrawScope.drawRuns(
    runs: List<Run>,
    phase: Float,
    scale: Float,
    ox: Float,
    oy: Float,
    color: Color,
    width: Float
) {
    if (phase <= 0f || runs.isEmpty()) return
    val n = runs.size
    for (i in 0 until n) {
        val local = (phase * n - i).coerceIn(0f, 1f)
        if (local <= 0f) continue
        val run = runs[i]
        val start = run.from
        val end = run.from + (run.to - run.from) * local
        val a = if (run.vertical) {
            Offset(ox + run.at.toFloat() * scale, oy + start.toFloat() * scale)
        } else {
            Offset(ox + start.toFloat() * scale, oy + run.at.toFloat() * scale)
        }
        val b = if (run.vertical) {
            Offset(ox + run.at.toFloat() * scale, oy + end.toFloat() * scale)
        } else {
            Offset(ox + end.toFloat() * scale, oy + run.at.toFloat() * scale)
        }
        drawLine(color = color, start = a, end = b, strokeWidth = width)
    }
}

private fun fmtCm(x: Double): String {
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
    val xs = ArrayList<Double>()
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        if ((a.yCm > y) != (b.yCm > y)) {
            val t = (y - a.yCm) / (b.yCm - a.yCm)
            xs.add(a.xCm + t * (b.xCm - a.xCm))
        }
    }
    xs.sort()
    val out = ArrayList<Pair<Double, Double>>()
    var i = 0
    while (i + 1 < xs.size) {
        out.add(xs[i] to xs[i + 1])
        i += 2
    }
    return out
}

/** y ranges of a vertical line that fall inside the polygon. */
fun clipVertical(poly: List<Pt>, x: Double): List<Pair<Double, Double>> {
    val ys = ArrayList<Double>()
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        if ((a.xCm > x) != (b.xCm > x)) {
            val t = (x - a.xCm) / (b.xCm - a.xCm)
            ys.add(a.yCm + t * (b.yCm - a.yCm))
        }
    }
    ys.sort()
    val out = ArrayList<Pair<Double, Double>>()
    var i = 0
    while (i + 1 < ys.size) {
        out.add(ys[i] to ys[i + 1])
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
