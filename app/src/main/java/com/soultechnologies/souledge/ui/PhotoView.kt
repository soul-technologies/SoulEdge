package com.soultechnologies.souledge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Homography
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Shapes
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.Tokens
import kotlin.math.min

/**
 * The plan laid on his photo, for checking the work against the room.
 *
 * He taps the four corners of the room in order and the plan is solved onto the
 * picture. This is a checking view, not a measurement: the numbers that go on the
 * quote still come from the plan and the tape, never from the picture. The screen
 * says so, because a view that looks like a measurement and is not one is worse
 * than no view at all.
 */
@Composable
fun PhotoViewScreen(
    state: AppState,
    onBack: () -> Unit,
    onDraw: () -> Unit
) {
    val project = state.working
    val path = project?.backdrop?.path
    val photo: ImageBitmap? = remember(path) { path?.let { JobPhotos.load(it, 2000)?.asImageBitmap() } }
    val rooms = project?.rooms ?: emptyList()

    // Where his finger landed on the picture, in photo pixels, in the order he tapped.
    var taps by remember { mutableStateOf(listOf<Pt>()) }
    // How he lines the plan up once it is solved: he can drag it, pinch it and turn it.
    var turn by remember { mutableStateOf(0f) }
    var zoom by remember { mutableStateOf(1f) }
    var shiftX by remember { mutableStateOf(0f) }
    var shiftY by remember { mutableStateOf(0f) }

    var canvasW by remember { mutableStateOf(0) }
    var canvasH by remember { mutableStateOf(0) }

    val box = remember(rooms) { Layout.bounds(rooms) }
    val planCorners = remember(box) {
        listOf(
            Pt(box.minX, box.minY),
            Pt(box.maxX, box.minY),
            Pt(box.maxX, box.maxY),
            Pt(box.minX, box.maxY)
        )
    }
    val solve = remember(taps) {
        if (taps.size == 4) Homography.fromFourPoints(planCorners, taps) else null
    }

    // The picture is drawn whole, fitted into the screen, and the taps are stored in
    // the picture's own pixels, so the solve does not change when the screen does.
    val fit: Float = remember(photo, canvasW, canvasH) {
        val pw = photo?.width ?: 0
        val ph = photo?.height ?: 0
        if (pw <= 0 || ph <= 0 || canvasW <= 0 || canvasH <= 0) 0f
        else min(canvasW.toFloat() / pw, canvasH.toFloat() / ph)
    }
    val drawW = ((photo?.width ?: 0) * fit).toInt()
    val drawH = ((photo?.height ?: 0) * fit).toInt()
    val offX = (canvasW - drawW) / 2
    val offY = (canvasH - drawH) / 2

    fun toPhoto(at: Offset): Pt = Pt(
        ((at.x - offX) / if (fit > 0f) fit else 1f).toDouble(),
        ((at.y - offY) / if (fit > 0f) fit else 1f).toDouble()
    )

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("الخطة على الصورة", "The plan on the photo"),
            subtitle = tr(
                "دي نظرة تحقّق على الصورة، مش قياس",
                "A check against the room, not a measurement"
            )
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { canvasW = it.width; canvasH = it.height }
                .pointerInput(solve) {
                    detectTransformGestures { _, pan, gestureZoom, gestureTurn ->
                        if (solve != null) {
                            shiftX += pan.x
                            shiftY += pan.y
                            zoom = (zoom * gestureZoom).coerceIn(0.2f, 6f)
                            turn += gestureTurn
                        }
                    }
                }
                .pointerInput(photo, fit, taps.size, offX, offY) {
                    // A tap marks a corner; a finger that travels is him moving the
                    // plan, which the transform gesture below owns.
                    detectTapGestures { at ->
                        if (taps.size < 4 && fit > 0f) {
                            val p = toPhoto(at)
                            if (p.xCm >= 0 && p.yCm >= 0 &&
                                p.xCm <= (photo?.width ?: 0) && p.yCm <= (photo?.height ?: 0)
                            ) {
                                taps = taps + p
                                if (taps.size == 4) {
                                    turn = 0f
                                    zoom = 1f
                                    shiftX = 0f
                                    shiftY = 0f
                                }
                            }
                        }
                    }
                }
        ) {
            if (photo == null) {
                // No photo on this job: say so plainly instead of showing a black screen.
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        tr(
                            "مفيش صورة على الشغل ده. صوّر الأوضة من شاشة الرسم الأول.",
                            "This job has no photo yet. Take one from the drawing screen first."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Tokens.quiet
                    )
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val img = photo
                if (img != null && drawW > 0 && drawH > 0) {
                    drawImage(
                        image = img,
                        dstOffset = IntOffset(offX, offY),
                        dstSize = IntSize(drawW, drawH)
                    )
                }
                // The corners he has tapped so far, numbered in the order he gave them.
                taps.forEachIndexed { i, t ->
                    val at = Offset((offX + t.xCm * fit).toFloat(), (offY + t.yCm * fit).toFloat())
                    drawCircle(Tokens.touching, radius = 9f, center = at)
                    drawCircle(Color.White, radius = 9f, center = at, style = Stroke(width = 2f))
                }
                // The plan, mapped onto the picture through the four-point solve.
                val h = solve
                if (h != null) {
                    val c = Offset(canvasW / 2f + shiftX, canvasH / 2f + shiftY)
                    fun onPhoto(p: Pt): Offset {
                        val q = h.toPhoto(p)
                        val px = Offset((offX + q.xCm * fit).toFloat(), (offY + q.yCm * fit).toFloat())
                        // Line-up: turn, scale and shift around the middle of the screen.
                        val dx = (px.x - canvasW / 2f) * zoom
                        val dy = (px.y - canvasH / 2f) * zoom
                        val cos = Math.cos(turn.toDouble()).toFloat()
                        val sin = Math.sin(turn.toDouble()).toFloat()
                        return Offset(c.x + dx * cos - dy * sin, c.y + dx * sin + dy * cos)
                    }
                    rooms.forEach { room ->
                        val outline = Shapes.outline(room)
                        if (outline.size >= 2) {
                            val pts = outline.map { onPhoto(it) }
                            for (i in 0 until pts.size) {
                                drawLine(
                                    color = Tokens.touching,
                                    start = pts[i],
                                    end = pts[(i + 1) % pts.size],
                                    strokeWidth = 4f
                                )
                            }
                        }
                    }
                }
            }
        }
        Surface(color = Surface2, shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)) {
            Column(Modifier.padding(Tokens.x3), verticalArrangement = Arrangement.spacedBy(Tokens.x2)) {
                Text(
                    if (taps.isEmpty()) {
                        tr(
                            "دوس على أربع زوايا الأوضة بالترتيب: شمال فوق، يمين فوق، يمين تحت، شمال تحت",
                            "Tap the room's four corners in order: top left, top right, bottom right, bottom left"
                        )
                    } else if (taps.size < 4) {
                        tr(
                            "فاضل " + (4 - taps.size) + " زاوية",
                            (4 - taps.size).toString() + " corners to go"
                        )
                    } else if (solve == null) {
                        tr(
                            "الأربع نقط مش مربع كفاية، جرّب تاني",
                            "Those four points do not solve; tap them again"
                        )
                    } else {
                        tr(
                            "الخطة متطابقة على الصورة · حرّكها بصباعين لو محتاجة تظبيط",
                            "The plan is on the photo · move it with two fingers if it needs lining up"
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Tokens.resting
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Tokens.x2)) {
                    Pill(
                        text = tr("امسح النقط وابدأ من جديد", "Clear the taps and start again"),
                        selected = false
                    ) {
                        taps = listOf()
                        turn = 0f
                        zoom = 1f
                        shiftX = 0f
                        shiftY = 0f
                    }
                    Pill(text = tr("ارسم الأول", "Draw first"), selected = false) { onDraw() }
                    Pill(text = tr("رجوع", "Back"), selected = false) { onBack() }
                }
            }
        }
    }
}
