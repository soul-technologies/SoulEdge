package com.soultechnologies.souledge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** A rectilinear edge of the drawn outline, in centimetres. */
private data class Edge(val horizontal: Boolean, val lengthCm: Double)

/**
 * Draw the room with a finger. The stroke is simplified and snapped to right
 * angles, then scaled by the one length the contractor types, so a quick sketch
 * becomes a polygon the takeoff can use: area and perimeter from the same shape.
 */
@Composable
fun DrawScreen(
    onCancel: () -> Unit,
    onDone: (List<Pt>) -> Unit,
    demo: Boolean = false,
    /** The job's photo, if there is one: he traces the ceiling's edge in the picture. */
    photoPath: String? = null
) {
    var canvasSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var stroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var snapped by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var realLongestCm by remember { mutableStateOf(0) }
    var straight by remember { mutableStateOf(true) }
    var scaled by remember { mutableStateOf<List<Pt>>(emptyList()) }

    fun rebuild(scale: Double) {
        if (snapped.size < 3) return
        val minX = snapped.minOf { it.x }
        val minY = snapped.minOf { it.y }
        scaled = snapped.map { Pt((it.x - minX) * scale, (it.y - minY) * scale) }
    }

    androidx.compose.runtime.LaunchedEffect(canvasSize, demo) {
        if (demo && stroke.isEmpty() && canvasSize.width > 0) {
            val w = canvasSize.width.toFloat()
            val h = canvasSize.height.toFloat()
            val x0 = w * 0.18f
            val y0 = h * 0.22f
            val x1 = w * 0.84f
            val y1 = h * 0.80f
            val wobbly = ArrayList<Offset>()
            var x = x0
            while (x < x1) { wobbly.add(Offset(x, y0 + (if ((x / 40).toInt() % 2 == 0) 2f else -3f))); x += 9f }
            var y = y0
            while (y < y1) { wobbly.add(Offset(x1 + (if ((y / 40).toInt() % 2 == 0) -2f else 3f), y)); y += 9f }
            x = x1
            while (x > x0) { wobbly.add(Offset(x, y1 + (if ((x / 40).toInt() % 2 == 0) 3f else -2f))); x -= 9f }
            y = y1
            while (y > y0) { wobbly.add(Offset(x0 + (if ((y / 40).toInt() % 2 == 0) -3f else 2f), y)); y -= 9f }
            stroke = wobbly
            snapped = snapToRightAngles(wobbly)
            realLongestCm = 500
            val longest = longestEdge(snapped)
            if (longest > 0) rebuild(500.0 / longest)
        }
    }


    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("ارسم الأوضة بإيدك", "Draw the room"),
            subtitle = tr(
                "ارسم حدود السقف أو الحيطة، والتطبيق هيعدلها لمستقيمات",
                "Sketch the ceiling or wall outline; it snaps to right angles"
            ),
            onBack = onCancel
        )

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Surface1)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { p ->
                            stroke = listOf(p)
                            snapped = emptyList()
                            scaled = emptyList()
                            realLongestCm = 0
                        },
                        onDrag = { change, _ -> stroke = stroke + change.position },
                        onDragEnd = {
                            snapped = if (straight) snapToRightAngles(stroke) else freeShape(stroke)
                        }
                    )
                }
        ) {
            val photo: androidx.compose.ui.graphics.ImageBitmap? = remember(photoPath) {
                photoPath?.let { JobPhotos.load(it, 2000)?.asImageBitmap() }
            }
            Canvas(Modifier.fillMaxSize()) {
                // The photo goes under his finger: he draws over the room itself, so
                // the edge he traces is the edge in the picture.
                val img = photo
                if (img != null && canvasSize.width > 0 && canvasSize.height > 0) {
                    val fit = minOf(
                        canvasSize.width.toFloat() / img.width,
                        canvasSize.height.toFloat() / img.height
                    )
                    val w = (img.width * fit).toInt()
                    val h = (img.height * fit).toInt()
                    drawImage(
                        image = img,
                        dstOffset = androidx.compose.ui.unit.IntOffset(
                            (canvasSize.width - w) / 2,
                            (canvasSize.height - h) / 2
                        ),
                        dstSize = androidx.compose.ui.unit.IntSize(w, h)
                    )
                }
                if (stroke.size > 1) {
                    val p = Path()
                    stroke.forEachIndexed { i, o ->
                        if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y)
                    }
                    drawPath(p, color = Mint.copy(alpha = 0.30f), style = Stroke(width = 2.dp.toPx()))
                }
                if (snapped.size > 1) {
                    val p = Path()
                    snapped.forEachIndexed { i, o ->
                        if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y)
                    }
                    p.close()
                    drawPath(p, color = Mint.copy(alpha = 0.08f))
                    drawPath(p, color = Mint, style = Stroke(width = 2.4.dp.toPx()))
                    snapped.forEach { o -> drawCircle(color = Blue, radius = 4.dp.toPx(), center = o) }
                }
            }
            if (stroke.isEmpty()) {
                Text(
                    tr("اسحب صباعك على الشاشة", "Drag your finger on the screen"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLow,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(text = tr("مستقيمات", "Straight"), selected = straight) { straight = true }
                Spacer(Modifier.width(8.dp))
                Pill(text = tr("حر", "Free"), selected = !straight) { straight = false }
                Spacer(Modifier.width(10.dp))
                Text(
                    tr(
                        "الحر بياخد الشكل زي ما هو، والمساحة من نفس الرسمة.",
                        "Free keeps the shape as drawn; the area comes from that shape."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            if (snapped.size >= 3) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumField(
                        label = tr("أطول ضلع (سم)", "Longest edge (cm)"),
                        value = realLongestCm,
                        suffix = "سم",
                        modifier = Modifier.weight(1f)
                    ) {
                        realLongestCm = it
                        val longestPx = longestEdge(snapped)
                        if (it > 0 && longestPx > 0) rebuild(it / longestPx)
                    }
                    Spacer(Modifier.width(12.dp))
                    Pill(text = tr("امسح", "Clear"), selected = false) {
                        stroke = emptyList()
                        snapped = emptyList()
                        scaled = emptyList()
                        realLongestCm = 0
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (scaled.size >= 3) {
                    val area = com.soultechnologies.souledge.core.Calc.polyAreaM2(scaled)
                    val perim = com.soultechnologies.souledge.core.Calc.polyPerimeterM(scaled)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Surface2)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        StatBlock(tr("المساحة", "Area"), Fmt.n2(area), "م²")
                        StatBlock(tr("المحيط", "Perimeter"), Fmt.n2(perim), "م")
                        StatBlock(tr("الأضلاع", "Edges"), scaled.size.toString(), "")
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onDone(scaled) },
                        color = Mint,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("استخدم الرسمة", "Use this shape"),
                                color = androidx.compose.ui.graphics.Color(0xFF07130C),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                } else {
                    Text(
                        tr(
                            "اكتب طول أطول ضلع بالسنتيمتر علشان نحول الرسمة لمقاسات",
                            "Type the longest edge in centimetres so the sketch becomes real sizes"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMid
                    )
                }
            } else {
                Text(
                    tr(
                        "ارسم شكل مقفول بإيدك، وبعدها اكتب طول أطول ضلع.",
                        "Draw a closed shape with your finger, then type the longest edge."
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMid
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Longest edge of a closed polyline, in pixels. */
private fun longestEdge(pts: List<Offset>): Double {
    var best = 0.0
    for (i in pts.indices) {
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        best = max(best, hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()))
    }
    return best
}

/**
 * Turns a wobbly finger stroke into a closed, right-angled polygon:
 * simplify the points, then force every segment onto the axis it mostly follows.
 */
fun snapToRightAngles(stroke: List<Offset>, epsilon: Float = 14f): List<Offset> {
    if (stroke.size < 4) return emptyList()
    val simplified = simplify(stroke, epsilon)
    if (simplified.size < 3) return emptyList()
    val out = ArrayList<Offset>()
    simplified.forEachIndexed { i, p ->
        if (i == 0) {
            out.add(p)
        } else {
            val prev = out[out.size - 1]
            val dx = abs(p.x - prev.x)
            val dy = abs(p.y - prev.y)
            out.add(if (dx >= dy) Offset(p.x, prev.y) else Offset(prev.x, p.y))
        }
    }
    if (out.size >= 3) {
        val first = out[0]
        val last = out[out.size - 1]
        val dx = abs(first.x - last.x)
        val dy = abs(first.y - last.y)
        if (dx < 24f && dy < 24f) {
            out[out.size - 1] = Offset(first.x, last.y)
        } else if (dx >= dy) {
            out.add(Offset(last.x, first.y))
        } else {
            out.add(Offset(first.x, last.y))
        }
    }
    val cleaned = ArrayList<Offset>()
    out.forEach { p ->
        val prev = cleaned.lastOrNull()
        if (prev == null || abs(prev.x - p.x) > 6f || abs(prev.y - p.y) > 6f) cleaned.add(p)
    }
    if (cleaned.size > 2) {
        val a = cleaned[0]
        val b = cleaned[cleaned.size - 1]
        if (abs(a.x - b.x) < 12f && abs(a.y - b.y) < 12f) cleaned.removeAt(cleaned.size - 1)
    }
    return if (cleaned.size >= 4) cleaned else emptyList()
}

/** The stroke as drawn, only smoothed: no right angles forced on it. */
fun freeShape(stroke: List<Offset>, epsilon: Float = 10f): List<Offset> {
    if (stroke.size < 4) return emptyList()
    val simplified = simplify(stroke, epsilon)
    return if (simplified.size >= 3) simplified else emptyList()
}

/** Ramer-Douglas-Peucker: keeps the corners, drops the jitter. */
private fun simplify(points: List<Offset>, epsilon: Float): List<Offset> {
    if (points.size < 3) return points
    var maxDist = 0f
    var index = 0
    val first = points.first()
    val last = points.last()
    for (i in 1 until points.size - 1) {
        val d = perpendicular(points[i], first, last)
        if (d > maxDist) {
            maxDist = d
            index = i
        }
    }
    return if (maxDist > epsilon) {
        val left = simplify(points.subList(0, index + 1), epsilon)
        val right = simplify(points.subList(index, points.size), epsilon)
        left.dropLast(1) + right
    } else {
        listOf(first, last)
    }
}

private fun perpendicular(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (len == 0f) return hypot((p.x - a.x).toDouble(), (p.y - a.y).toDouble()).toFloat()
    return abs(dy * p.x - dx * p.y + b.x * a.y - b.y * a.x) / len
}
