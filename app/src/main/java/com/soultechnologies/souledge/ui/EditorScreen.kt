package com.soultechnologies.souledge.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Backdrop
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.DetailKind
import com.soultechnologies.souledge.core.EditStep
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.Shapes
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.ui.theme.Arabic
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Ink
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
import kotlin.math.min

/** The six geometries, in his words. */
fun shapeKindName(k: ShapeKind): String = when (k) {
    ShapeKind.RECT -> "مستطيل"
    ShapeKind.CIRCLE -> "دايرة"
    ShapeKind.TRIANGLE -> "مثلث"
    ShapeKind.STEPPED -> "درجات"
    ShapeKind.POLY -> "مضلع حر"
    ShapeKind.ARC -> "قوس"
}

fun shapeKindNameEn(k: ShapeKind): String = when (k) {
    ShapeKind.RECT -> "Rectangle"
    ShapeKind.CIRCLE -> "Circle"
    ShapeKind.TRIANGLE -> "Triangle"
    ShapeKind.STEPPED -> "Stepped"
    ShapeKind.POLY -> "Free polygon"
    ShapeKind.ARC -> "Arc"
}

/** His colour when he picked one, otherwise the colour of the kind of work. */
fun shapeColor(room: Room): Color = room.colorArgb?.let { Color(it) } ?: shapeColor(room.type)

/** One colour per kind of work, so a project of several shapes reads at a glance. */
fun shapeColor(t: WorkType): Color = when (t) {
    WorkType.FLAT_CEILING -> Mint
    WorkType.LIGHT_COVE -> Blue
    WorkType.LINING_WALL -> Warn
    WorkType.PARTITION -> Color(0xFFB388FF)
    WorkType.CURVE -> Color(0xFFFF8A80)
}

/** Pixels per centimetre, and the corner the plan is drawn from. */
private class PlanScale(val scale: Float, val ox: Float, val oy: Float)

private fun planScale(
    w: Float,
    h: Float,
    pad: Float,
    rooms: List<Room>,
    photo: com.soultechnologies.souledge.core.BoxCm?,
    zoom: Float,
    panX: Float,
    panY: Float
): PlanScale {
    val b = Layout.bounds(rooms, photo)
    val base = min(
        (w - 2 * pad) / b.wCm.toFloat().coerceAtLeast(1f),
        (h - 2 * pad) / b.hCm.toFloat().coerceAtLeast(1f)
    )
    val s = base * zoom
    val ox = (w - b.wCm.toFloat() * s) / 2f - b.minX.toFloat() * s + panX
    val oy = (h - b.hCm.toFloat() * s) / 2f - b.minY.toFloat() * s + panY
    return PlanScale(s, ox, oy)
}

/**
 * The project editor: every shape in the job on one plan, in one place.
 *
 * The canvas only draws and moves shapes. Every quantity on this screen comes
 * from [Calc] through the project, exactly like the rest of the app.
 */
@Composable
fun EditorScreen(
    state: AppState,
    onBack: () -> Unit,
    onEditShape: (Int) -> Unit,
    onQuantities: () -> Unit,
    onQuote: () -> Unit,
    onThreeD: () -> Unit,
    onPhotoView: () -> Unit = {},
    onCutting: (Int) -> Unit = {},
    onDeleted: () -> Unit = onBack,
    selectFirst: Boolean = false,
    startFull: Boolean = false,
    /** The screenshot build opens the shape's control sheet on arrival. */
    startMenu: Boolean = false
) {
    val project = state.working ?: return
    val rooms = project.rooms
    val context = LocalContext.current
    // A screenshot or a deep link lands on the shape that sits inside another one,
    // so the nesting switch is the first thing on screen.
    var selected by remember {
        mutableIntStateOf(
            if (!selectFirst || rooms.isEmpty()) -1
            else rooms.indexOfFirst { it.obstacles.isNotEmpty() }
                .let { if (it >= 0) it else rooms.indexOfFirst { r -> r.parentId != null } }
                .let { if (it >= 0) it else 0 }
        )
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var adding by remember { mutableStateOf(false) }
    var addingInside by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var gridOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var photoSheet by remember { mutableStateOf(false) }
    var scaleMode by remember { mutableStateOf(false) }
    // The shape that will receive the one he is dragging, shown before he lets go.
    var dropInto by remember { mutableStateOf(-1) }
    var measuring by remember { mutableStateOf(false) }
    // Full screen for the plan, the same idea as the 3D editor: the drawing takes the
    // phone, the bars go, and a slim strip keeps his numbers and a way back.
    var full by rememberSaveable { mutableStateOf(startFull) }
    // A long press on a shape opens everything about it in one place.
    var menuFor by remember { mutableIntStateOf(if (startMenu && rooms.isNotEmpty()) 0 else -1) }
    // Corners are edited only when he says so: a tap selects, it does not redraw.
    var pointEdit by remember { mutableStateOf(false) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    BackHandler(enabled = full) { full = false }
    val measure = remember { mutableStateListOf<Pt>() }

    val backdrop = project.backdrop
    val photoBox = Layout.photoBox(backdrop)
    val photo: ImageBitmap? = remember(backdrop?.path) {
        backdrop?.path?.let { JobPhotos.load(it, 2000)?.asImageBitmap() }
    }

    // His drawing is never rearranged for him. If shapes sit on top of each other,
    // that is how he left them, and it stays that way until he moves them himself.

    val roomsState = rememberUpdatedState(rooms)
    val selectedState = rememberUpdatedState(selected)
    val zoomState = rememberUpdatedState(zoom)
    val panXState = rememberUpdatedState(panX)
    val panYState = rememberUpdatedState(panY)
    val photoState = rememberUpdatedState(photoBox)
    val scaleState = rememberUpdatedState(scaleMode)

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val path = JobPhotos.importUri(context, uri)
            if (path != null) {
                val (pw, ph) = JobPhotos.pixelSize(path)
                state.setBackdrop(Backdrop(path = path, pixelWidth = pw, pixelHeight = ph))
            }
        }
    }
    var camFile by remember { mutableStateOf<java.io.File?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = camFile
        if (ok && f != null) {
            val path = JobPhotos.importFile(context, f)
            if (path != null) {
                val (pw, ph) = JobPhotos.pixelSize(path)
                state.setBackdrop(Backdrop(path = path, pixelWidth = pw, pixelHeight = ph))
            }
        }
        camFile = null
    }

    val measurer = rememberTextMeasurer()
    val area = project.areaM2
    val quote = project.quote(state.prices)

    val hintMove = tr("اسحب الشكل يتحرك · وبالصبعين تكبّر", "Drag a shape to move it · pinch to zoom")
    val hintEmpty = tr("اضغط إضافة شكل", "Tap add shape to start")
    val hintScale = tr("دوس على نقطتين على الصورة وانت عارف الطول بينهم", "Tap two points on the photo whose real length you know")
    val labelAdd = tr("إضافة شكل", "Add shape")
    val labelQty = tr("الكميات", "Quantities")
    val labelQuote = tr("السعر", "Quote")
    val labelEdit = tr("تعديل", "Edit")
    val labelCopy = tr("نسخ", "Copy")
    val labelDelete = tr("حذف", "Delete")
    val labelInside = tr("جوّه", "Inside")
    val labelColumn = tr("عمود", "Column")
    val labelGrid = tr("شبكة", "Grid")
    val labelLog = tr("السجل", "Log")
    val labelPhoto = tr("صورة", "Photo")
    val labelCut = tr("القص", "Cut")

    Column(Modifier.fillMaxSize().background(Ink)) {
        if (!full) {
        TopBar(
            title = project.name,
            subtitle = tr(
                "${arShapes(rooms.size)} · ${Fmt.n1(area)} م²",
                "${enShapes(rooms.size)} · ${Fmt.n1(area)} m²"
            ),
            onBack = onBack,
            action = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Surface2)
                            .clickable { full = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Fullscreen,
                            contentDescription = tr("شاشة كاملة", "Full screen"),
                            tint = TextHi,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onThreeD() },
                        color = Mint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "3D",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = Mint,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Surface2)
                            .clickable { menuOpen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MoreVert, null, tint = TextHi, modifier = Modifier.size(18.dp))
                    }
                }
            }
        )
        } else {
            PlanTopStrip(
                name = rooms.getOrNull(selected)?.name?.takeIf { it.isNotBlank() },
                onExit = { full = false }
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (full) 0.dp else 12.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Surface1)
                    .pointerInput(project.id, scaleMode) {
                        detectTapGestures(
                            onLongPress = { off ->
                                // One long press on a shape opens everything about it,
                                // and a short buzz says it registered.
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                val r = roomsState.value
                                val ps = planScale(
                                    size.width.toFloat(), size.height.toFloat(), 18.dp.toPx(),
                                    r, photoState.value, zoomState.value, panXState.value, panYState.value
                                )
                                val wx = ((off.x - ps.ox) / ps.scale).toDouble()
                                val wy = ((off.y - ps.oy) / ps.scale).toDouble()
                                val hit = Layout.hitTestDeep(r, wx, wy)
                                if (hit >= 0) {
                                    selected = hit
                                    menuFor = hit
                                }
                            },
                            onTap = { off ->
                            val r = roomsState.value
                            val ps = planScale(
                                size.width.toFloat(), size.height.toFloat(), 18.dp.toPx(),
                                r, photoState.value, zoomState.value, panXState.value, panYState.value
                            )
                            val wx = ((off.x - ps.ox) / ps.scale).toDouble()
                            val wy = ((off.y - ps.oy) / ps.scale).toDouble()
                            if (scaleState.value) {
                                // Two points on the photo, then the real length between them.
                                if (measure.size >= 2) measure.clear()
                                measure.add(Pt(wx, wy))
                                if (measure.size == 2) measuring = true
                            } else {
                                val sel = selectedState.value
                                val selRoom = r.getOrNull(sel)
                                val tol = 16f / ps.scale
                                // A drawn outline is his to change: tap a point to take
                                // it out, tap an edge to put one in, tap it to select it.
                                if (pointEdit && selRoom != null && (selRoom.shape == ShapeKind.POLY || selRoom.outline != null)) {
                                    val pts = selRoom.outline
                                    val near = pts?.indexOfFirst {
                                        Math.hypot(it.xCm - wx, it.yCm - wy) < tol
                                    } ?: -1
                                    if (near >= 0 && (pts?.size ?: 0) > 3) {
                                        val next = pts!!.toMutableList()
                                        next.removeAt(near)
                                        state.updateRoom(sel, selRoom.copy(outline = next))
                                    } else {
                                        val added = addPointNear(selRoom, wx, wy, tol)
                                        if (added != null) state.updateRoom(sel, added)
                                        else selected = Layout.hitTestDeep(r, wx, wy)
                                    }
                                } else {
                                    selected = Layout.hitTestDeep(r, wx, wy)
                                }
                            }
                            }
                        )
                    }
                    .pointerInput(project.id, scaleMode) {
                        // One gesture loop: a finger on the selected shape moves it,
                        // anything else pans, two fingers zoom.
                        while (true) {
                            var mode = 0
                            var target = -1
                            var startGrip: Grip? = null
                            var startRoom: Room? = null
                            detectTransformGestures { centroid, pan, zoomDelta, _ ->
                                if (scaleState.value) {
                                    panX += pan.x
                                    panY += pan.y
                                    zoom = (zoom * zoomDelta).coerceIn(0.4f, 6f)
                                    return@detectTransformGestures
                                }
                                val r = roomsState.value
                                val ps = planScale(
                                    size.width.toFloat(), size.height.toFloat(), 18.dp.toPx(),
                                    r, photoState.value, zoomState.value, panXState.value, panYState.value
                                )
                                val wx = ((centroid.x - ps.ox) / ps.scale).toDouble()
                                val wy = ((centroid.y - ps.oy) / ps.scale).toDouble()
                                if (mode == 0) {
                                    // A handle on the selected shape comes before
                                    // anything else the finger could mean.
                                    val selRoom = r.getOrNull(selectedState.value)
                                    val grip = if (selRoom != null && zoomDelta == 1f) {
                                        gripAt(selRoom, wx, wy, 16f / ps.scale)
                                    } else null
                                    if (grip != null && selRoom != null) {
                                        mode = 3
                                        startGrip = grip
                                        startRoom = selRoom
                                        target = selectedState.value
                                    } else {
                                        val hit = Layout.hitTestDeep(r, wx, wy)
                                        mode = if (hit >= 0 && hit == selectedState.value && zoomDelta == 1f) 1 else 2
                                        target = hit
                                    }
                                }
                                if (mode == 3 && target >= 0 && startRoom != null) {
                                    state.resizeRoomLive(target, pulledTo(startRoom!!, startGrip!!, wx, wy))
                                } else if (mode == 1 && target >= 0) {
                                    // 5 cm steps, so his numbers stay round.
                                    val sx = Math.round((pan.x / ps.scale) / 5.0) * 5.0
                                    val sy = Math.round((pan.y / ps.scale) / 5.0) * 5.0
                                    if (sx != 0.0 || sy != 0.0) state.moveRoomLive(target, sx, sy)
                                    // Show him where it will land while he is still holding it.
                                    dropInto = Layout.containerFor(roomsState.value, target)
                                } else {
                                    panX += pan.x
                                    panY += pan.y
                                    zoom = (zoom * zoomDelta).coerceIn(0.4f, 6f)
                                }
                            }
                            if (mode == 3 && target >= 0) {
                                state.persistMoved(target, "تعديل", "Resize a shape")
                            } else if (mode == 1 && target >= 0) {
                                // Dropping it inside a shape nests it, and the quantities
                                // follow at once; dropping it outside takes it out.
                                state.persistMoved(target)
                                dropInto = -1
                            }
                        }
                    }
            ) {
                val ps = planScale(size.width, size.height, 18.dp.toPx(), rooms, photoBox, zoom, panX, panY)
                val scale = ps.scale
                val ox = ps.ox
                val oy = ps.oy

                // The photo he put under the drawing, at its own scale.
                val box = photoBox
                if (box != null && photo != null) {
                    val x = ox + box.minX.toFloat() * scale
                    val y = oy + box.minY.toFloat() * scale
                    val w = (box.wCm.toFloat() * scale).toInt().coerceAtLeast(1)
                    val h = (box.hCm.toFloat() * scale).toInt().coerceAtLeast(1)
                    drawImage(
                        image = photo,
                        dstOffset = IntOffset(x.toInt(), y.toInt()),
                        dstSize = IntSize(w, h)
                    )
                }

                rooms.forEachIndexed { i, room ->
                    val poly: List<Pt> = Layout.footprint(room)
                    val path = Path()
                    poly.forEachIndexed { k, p ->
                        val x = ox + p.xCm.toFloat() * scale
                        val y = oy + p.yCm.toFloat() * scale
                        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    val c = shapeColor(room)
                    val isSel = i == selected
                    drawPath(path, color = c.copy(alpha = if (isSel) 0.26f else 0.12f))
                    drawPath(
                        path,
                        color = if (isSel) Mint else c.copy(alpha = 0.85f),
                        style = Stroke(width = if (isSel) 3.dp.toPx() else 1.6.dp.toPx())
                    )

                    // The columns and obstacles inside it, and whether each one is
                    // taking its area off the ceiling.
                    room.obstacles.forEach { ob ->
                        val x = ox + ob.xCm.toFloat() * scale
                        val y = oy + ob.yCm.toFloat() * scale
                        val w = (ob.wCm.toFloat() * scale).coerceAtLeast(2f)
                        val h = (ob.hCm.toFloat() * scale).coerceAtLeast(2f)
                        val tint = if (ob.deduct) Bad else Warn
                        drawRect(
                            color = tint.copy(alpha = 0.28f),
                            topLeft = Offset(x, y),
                            size = androidx.compose.ui.geometry.Size(w, h)
                        )
                        drawRect(
                            color = tint,
                            topLeft = Offset(x, y),
                            size = androidx.compose.ui.geometry.Size(w, h),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }

                    // Doors and windows, drawn on the wall they sit in.
                    room.openings.forEach { op ->
                        if (!room.type.isCeiling) {
                            val x0 = ox + (room.xCm + op.offsetCm).toFloat() * scale
                            val x1 = ox + (room.xCm + op.offsetCm + op.widthCm).toFloat() * scale
                            val y = oy + (room.yCm + 6f) * scale
                            drawLine(Ink, Offset(x0, y), Offset(x1, y), strokeWidth = 7.dp.toPx())
                            drawLine(
                                if (op.door) Blue else Warn,
                                Offset(x0, y),
                                Offset(x1, y),
                                strokeWidth = 1.6.dp.toPx()
                            )
                        } else {
                            val x = ox + (room.xCm + op.offsetCm).toFloat() * scale
                            val y = oy + room.yCm.toFloat() * scale
                            val w = (op.widthCm.toFloat() * scale).coerceAtLeast(2f)
                            drawRect(
                                color = (if (op.door) Blue else Warn).copy(alpha = 0.5f),
                                topLeft = Offset(x, y),
                                size = androidx.compose.ui.geometry.Size(w, 5.dp.toPx())
                            )
                        }
                    }

                    // Where the shape he is dragging will land: the shape that will
                    // hold it is lit, and the one in his hand is outlined brighter.
                    if (i == dropInto && dropInto >= 0) {
                        drawPath(path, color = Mint.copy(alpha = 0.9f), style = Stroke(width = 5.dp.toPx()))
                    }
                    if (i == selected && dropInto >= 0) {
                        drawPath(path, color = Mint, style = Stroke(width = 3.dp.toPx()))
                    }

                    // The detail pieces, drawn where they sit on this shape.
                    if (room.details.isNotEmpty()) {
                        val local = Shapes.outline(room)
                        val bx = Layout.box(room)
                        room.details.forEach { d ->
                            when (d.kind) {
                                DetailKind.COVE -> {
                                    val a = local.getOrNull(d.edge % local.size.coerceAtLeast(1))
                                    val c = local.getOrNull((d.edge + 1) % local.size.coerceAtLeast(1))
                                    if (a != null && c != null) {
                                        drawLine(
                                            Mint.copy(alpha = 0.35f),
                                            Offset(ox + (room.xCm + a.xCm).toFloat() * scale, oy + (room.yCm + a.yCm).toFloat() * scale),
                                            Offset(ox + (room.xCm + c.xCm).toFloat() * scale, oy + (room.yCm + c.yCm).toFloat() * scale),
                                            strokeWidth = (d.widthCm * scale).coerceAtLeast(2f)
                                        )
                                    }
                                }
                                DetailKind.TIGHT_CENTRE -> {
                                    val inset = d.widthCm.toDouble()
                                    val x = (ox + (bx.minX + inset) * scale).toFloat()
                                    val y = (oy + (bx.minY + inset) * scale).toFloat()
                                    val w = ((bx.wCm - 2.0 * inset) * scale).toFloat().coerceAtLeast(1f)
                                    val h = ((bx.hCm - 2.0 * inset) * scale).toFloat().coerceAtLeast(1f)
                                    drawRect(
                                        Blue.copy(alpha = 0.8f),
                                        topLeft = Offset(x, y),
                                        size = androidx.compose.ui.geometry.Size(w, h),
                                        style = Stroke(width = 1.4.dp.toPx())
                                    )
                                }
                                DetailKind.STEPPED_DECOR -> {
                                    val n = d.levels.coerceIn(1, 10)
                                    for (k in 1..n) {
                                        val inset = d.widthCm.toDouble() * k
                                        val x = (ox + (bx.minX + inset) * scale).toFloat()
                                        val y = (oy + (bx.minY + inset) * scale).toFloat()
                                        val w = ((bx.wCm - 2.0 * inset) * scale).toFloat().coerceAtLeast(1f)
                                        val h = ((bx.hCm - 2.0 * inset) * scale).toFloat().coerceAtLeast(1f)
                                        drawRect(
                                            Warn.copy(alpha = 0.7f),
                                            topLeft = Offset(x, y),
                                            size = androidx.compose.ui.geometry.Size(w, h),
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                    }
                                }
                                DetailKind.PARTITION_DOOR -> {
                                    val a = local.getOrNull(d.edge % local.size.coerceAtLeast(1))
                                    val c = local.getOrNull((d.edge + 1) % local.size.coerceAtLeast(1))
                                    if (a != null && c != null) {
                                        val x0 = ox + (room.xCm + a.xCm).toFloat() * scale
                                        val y0 = oy + (room.yCm + a.yCm).toFloat() * scale
                                        val x1 = ox + (room.xCm + c.xCm).toFloat() * scale
                                        val y1 = oy + (room.yCm + c.yCm).toFloat() * scale
                                        drawLine(Warn, Offset(x0, y0), Offset(x1, y1), strokeWidth = 3.dp.toPx())
                                        // The door: a gap in the middle of the run.
                                        if (d.doorCm > 0) {
                                            val len = Math.hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat()
                                            val half = (d.doorCm * scale / 2f).coerceAtMost(len / 2f)
                                            val mx = (x0 + x1) / 2f
                                            val my = (y0 + y1) / 2f
                                            val ux = if (len > 0f) (x1 - x0) / len else 1f
                                            val uy = if (len > 0f) (y1 - y0) / len else 0f
                                            drawLine(
                                                Surface1,
                                                Offset(mx - ux * half, my - uy * half),
                                                Offset(mx + ux * half, my + uy * half),
                                                strokeWidth = 4.dp.toPx()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val b = Layout.box(room)
                    val label = room.name.ifBlank { typeName(room.type) }
                    val net = Calc.netArea(room, rooms)
                    val dims = Fmt.n1(net) + " م²"
                    val st = TextStyle(fontFamily = Arabic, fontSize = 11.sp, color = TextHi)
                    val m = measurer.measure(label, st)
                    val cx = ox + b.centerX.toFloat() * scale
                    val cy = oy + b.centerY.toFloat() * scale
                    drawText(measurer, label, topLeft = Offset(cx - m.size.width / 2f, cy - m.size.height), style = st)
                    val st2 = TextStyle(fontFamily = Arabic, fontSize = 10.sp, color = TextMid)
                    val m2 = measurer.measure(dims, st2)
                    drawText(measurer, dims, topLeft = Offset(cx - m2.size.width / 2f, cy + 2.dp.toPx()), style = st2)
                }

                // The handles on the selected shape: pull one and that number changes.
                if (!scaleMode) {
                    rooms.getOrNull(selected)?.let { sel ->
                        gripsOf(sel).forEach { h ->
                            val hx = ox + h.at.xCm.toFloat() * scale
                            val hy = oy + h.at.yCm.toFloat() * scale
                            val r = 6.dp.toPx()
                            drawCircle(Ink, r + 1.5.dp.toPx(), Offset(hx, hy))
                            drawCircle(Mint, r, Offset(hx, hy))
                        }
                    }
                }

                // The two points he marked for the scale, and the line between them.
                if (measure.size == 1) {
                    val p = measure[0]
                    drawCircle(Mint, 6.dp.toPx(), Offset(ox + p.xCm.toFloat() * scale, oy + p.yCm.toFloat() * scale))
                } else if (measure.size == 2) {
                    val a = measure[0]
                    val b2 = measure[1]
                    val ax = ox + a.xCm.toFloat() * scale
                    val ay = oy + a.yCm.toFloat() * scale
                    val bx = ox + b2.xCm.toFloat() * scale
                    val by = oy + b2.yCm.toFloat() * scale
                    drawLine(Mint, Offset(ax, ay), Offset(bx, by), strokeWidth = 2.5.dp.toPx())
                    drawCircle(Mint, 6.dp.toPx(), Offset(ax, ay))
                    drawCircle(Mint, 6.dp.toPx(), Offset(bx, by))
                }

                if (rooms.isEmpty() && photo == null) {
                    val st = TextStyle(fontFamily = Mono, fontSize = 12.sp, color = TextLow)
                    val m = measurer.measure(hintEmpty, st)
                    drawText(
                        measurer,
                        hintEmpty,
                        topLeft = Offset((size.width - m.size.width) / 2f, size.height / 2f),
                        style = st
                    )
                }
            }
        }

        Text(
            if (scaleMode) hintScale else hintMove,
            style = MaterialTheme.typography.labelSmall,
            color = if (scaleMode) Mint else TextLow,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
        )

        if (selected >= 0 && selected < rooms.size && !scaleMode) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionChip(labelEdit, Mint, Icons.Filled.Edit) { onEditShape(selected) }
                ActionChip(labelCopy, Blue, Icons.Filled.ContentCopy) {
                    state.duplicateRoom(selected)
                    selected = (selected + 1).coerceAtMost((state.working?.rooms?.size ?: 1) - 1)
                }
                ActionChip(labelInside, Blue, Icons.Filled.Add) { addingInside = true }
                ActionChip(labelColumn, Warn, Icons.Filled.Add) { state.addObstacle(selected, true) }
                ActionChip(labelGrid, Blue, Icons.Filled.Add) { gridOpen = true }
                val selShape = rooms.getOrNull(selected)
                if (selShape != null && (selShape.shape == ShapeKind.POLY || selShape.outline != null)) {
                    // Corners change only when he arms this: a tap otherwise just selects.
                    ActionChip(
                        if (pointEdit) tr("خلصت النقط", "Done with corners")
                        else tr("تعديل النقط", "Edit corners"),
                        if (pointEdit) Mint else TextHi,
                        Icons.Filled.Edit
                    ) { pointEdit = !pointEdit }
                }
                ActionChip(labelDelete, Bad, Icons.Filled.Delete) {
                    state.removeRoom(selected)
                    selected = -1
                }
            }
            Spacer(Modifier.height(6.dp))
            val sel = rooms[selected]
            val holder = sel.parentId?.let { id -> rooms.firstOrNull { it.id == id } }
            NestingCard(
                room = sel,
                holderName = holder?.let { h -> h.name.ifBlank { typeName(h.type) } },
                holderArea = holder?.let { Calc.grossArea(it) } ?: 0.0,
                ownArea = Calc.grossArea(sel),
                onDeduct = { on -> state.setDeduct(selected, on) },
                onDetach = { state.setParent(selected, null) }
            )
            if (sel.obstacles.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                ObstacleCard(
                    room = sel,
                    onSwitch = { ob, on -> state.setObstacleDeduct(selected, ob, on) },
                    onRemove = { id -> state.removeObstacle(selected, id) }
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        if (scaleMode) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionChip(tr("خلصت", "Done"), Mint, Icons.Filled.Edit) {
                    scaleMode = false
                    measure.clear()
                }
                ActionChip(tr("من الأول", "Start over"), Blue, Icons.Filled.ContentCopy) { measure.clear() }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (full) {
            PlanBottomStrip(area = area, quote = quote)
        }
        if (!full) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatBlock(
                tr("مساحة المشروع", "Project area"),
                Fmt.n1(area),
                "م²",
                modifier = Modifier.weight(1f)
            )
            StatBlock(
                tr("السعر", "Quote"),
                if (quote > 0) Fmt.egp(quote) else "-",
                if (quote > 0) "ج.م" else "",
                color = Mint,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionChip(labelLog, TextMid, Icons.Filled.Edit) { historyOpen = true }
            ActionChip(labelPhoto, Blue, Icons.Filled.Add) { photoSheet = true }
            if (backdrop != null) {
                ActionChip(tr("مقياس", "Scale"), Warn, Icons.Filled.Edit) {
                    scaleMode = !scaleMode
                    measure.clear()
                }
            }
            if (selected >= 0 && selected < rooms.size) {
                ActionChip(labelCut, Mint, Icons.Filled.ContentCopy) { onCutting(selected) }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(16.dp)).clickable { adding = true },
                color = Mint,
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Add, null, tint = Color(0xFF07130C), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            labelAdd,
                            color = Color(0xFF07130C),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier.height(50.dp).clip(RoundedCornerShape(16.dp)).clickable { onQuantities() },
                color = Surface2,
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(labelQty, color = TextHi, style = MaterialTheme.typography.titleSmall)
                }
            }
            Surface(
                modifier = Modifier.height(50.dp).clip(RoundedCornerShape(16.dp)).clickable { onQuote() },
                color = Surface2,
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(labelQuote, color = TextHi, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (menuFor >= 0 && menuFor < rooms.size) {
        val r = rooms[menuFor]
        val idx = menuFor
        ShapeMenu(
            room = r,
            controls = ShapeControls(
                onNudge = { dx, dy -> state.nudge(idx, dx, dy) },
                onMoveTo = { x, y -> state.updateRoom(idx, r.copy(xCm = x, yCm = y)) },
                onResize = { l, w -> state.updateRoom(idx, r.copy(lengthCm = l, widthCm = w)) },
                onTurn = { d -> state.turn(idx, d) }
            ),
            items = ShapeMenuBuilder.forPlan(
                room = r,
                hasParent = r.parentId != null,
                isOutline = r.shape == ShapeKind.POLY || r.outline != null,
                onDuplicate = {
                    state.duplicateRoom(idx)
                    selected = (idx + 1).coerceAtMost((state.working?.rooms?.size ?: 1) - 1)
                },
                onDelete = {
                    state.removeRoom(idx)
                    selected = -1
                },
                onEdit = { onEditShape(idx) },
                onRename = { renaming = true },
                onDetails = { onEditShape(idx) },
                onNote = { onEditShape(idx) },
                onLock = { state.setLocked(idx, !r.locked) },
                onFlip = { state.flip(idx) },
                onSplitLength = { state.splitRoom(idx, true) },
                onSplitWidth = { state.splitRoom(idx, false) },
                onFront = { state.moveToFront(idx) },
                onNest = { state.autoParent(idx) },
                onUnnest = { state.setParent(idx, null) },
                onCorners = {
                    selected = idx
                    pointEdit = true
                }
            ),
            onClose = { menuFor = -1 }
        )
    }

    if (addingInside && selected >= 0 && selected < rooms.size) {
        val parent = rooms[selected]
        AddShapeSheet(
            title = tr("شكل جوّه ${parent.name.ifBlank { typeName(parent.type) }}", "A shape inside ${parent.name.ifBlank { typeNameEn(parent.type) }}"),
            onPick = { t, kind ->
                addingInside = false
                val before = state.working?.rooms?.size ?: 0
                state.addRoomInside(selected, t, kind)
                if ((state.working?.rooms?.size ?: 0) > before) onEditShape(before)
            },
            onDismiss = { addingInside = false }
        )
    }

    if (gridOpen && selected >= 0 && selected < rooms.size) {
        GridSheet(
            shapeName = rooms[selected].name.ifBlank { typeName(rooms[selected].type) },
            onApply = { rows, cols, gx, gy ->
                gridOpen = false
                state.repeatGrid(selected, rows, cols, gx, gy)
            },
            onDismiss = { gridOpen = false }
        )
    }

    if (historyOpen) {
        HistorySheet(
            steps = state.history,
            onRevert = { id -> state.revertStep(id) },
            onReapply = { id -> state.reapplyStep(id) },
            onDismiss = { historyOpen = false }
        )
    }

    if (photoSheet) {
        PhotoSheet(
            hasPhoto = backdrop != null,
            onViewOnPhoto = {
                photoSheet = false
                onPhotoView()
            },
            onCamera = {
                photoSheet = false
                try {
                    val f = JobPhotos.captureFile(context)
                    camFile = f
                    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
                    camera.launch(uri)
                } catch (e: Exception) {
                    // no camera on this device: the gallery is still there
                }
            },
            onGallery = {
                photoSheet = false
                gallery.launch("image/*")
            },
            onRemove = {
                photoSheet = false
                state.clearBackdrop()
            },
            onDismiss = { photoSheet = false }
        )
    }

    if (measuring && measure.size == 2) {
        KnownLengthDialog(
            onDone = { cm ->
                val a = measure[0]
                val b = measure[1]
                val cmPerPx = if (backdrop != null && backdrop.cmPerPx > 0.0) backdrop.cmPerPx else Backdrop.GUESS_CM_PER_PX
                // The two points are in plan centimetres; the photo works in pixels.
                state.setBackdropScale(
                    a.xCm / cmPerPx,
                    a.yCm / cmPerPx,
                    b.xCm / cmPerPx,
                    b.yCm / cmPerPx,
                    cm.toDouble()
                )
                measuring = false
                scaleMode = false
                measure.clear()
            },
            onDismiss = {
                measuring = false
                measure.clear()
            }
        )
    }

    if (menuOpen) {
        JobMenu(
            name = project.name,
            onDismiss = { menuOpen = false },
            onRename = {
                menuOpen = false
                renaming = true
            },
            onDuplicate = {
                menuOpen = false
                val copy = state.duplicateProject(project.id)
                if (copy != null) state.openProject(copy)
            },
            onDelete = {
                menuOpen = false
                deleting = true
            }
        )
    }

    if (renaming) {
        NameDialog(
            title = tr("اسم المشروع", "Job name"),
            initial = project.name,
            onDone = { name ->
                state.renameProject(project.id, name)
                renaming = false
            },
            onDismiss = { renaming = false }
        )
    }

    if (deleting) {
        ConfirmDeleteJob(
            name = project.name,
            onCancel = { deleting = false },
            onDelete = {
                deleting = false
                state.deleteProject(project.id)
                onDeleted()
            }
        )
    }

    if (adding) {
        AddShapeSheet(
            onPick = { t, kind ->
                adding = false
                val before = state.working?.rooms?.size ?: 0
                state.addRoom(t, kind)
                if ((state.working?.rooms?.size ?: 0) > before) onEditShape(before)
            },
            onDismiss = { adding = false }
        )
    }
}

@Composable
private fun ActionChip(label: String, tint: Color, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() },
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = tint, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** The five kinds of work, one tap each. */
@Composable
private fun AddShapeSheet(
    title: String = "",
    onPick: (WorkType, ShapeKind) -> Unit,
    onDismiss: () -> Unit
) {
    var kind by remember { androidx.compose.runtime.mutableStateOf(ShapeKind.RECT) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    title.ifBlank { tr("شكل جديد", "New shape") },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("اختار الشكل ونوع الشغل، وبعدها المقاسات", "Pick the geometry and the kind of work, then its size"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShapeKind.entries.forEach { k ->
                        Pill(text = shapeKindName(k), selected = kind == k) { kind = k }
                    }
                }
                Spacer(Modifier.height(12.dp))
                WorkType.entries.forEach { t ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPick(t, kind) }
                            .padding(vertical = 12.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(shapeColor(t)))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (LocalLang.current == Lang.AR) typeName(t) else typeNameEn(t),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextHi,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.6f)))
                }
            }
        }
    }
}

/**
 * The switch he asked for: this shape sits inside another one, and its area
 * either comes off the shape around it or is counted on its own.
 */
@Composable
private fun NestingCard(
    room: Room,
    holderName: String?,
    holderArea: Double,
    ownArea: Double,
    onDeduct: (Boolean) -> Unit,
    onDetach: () -> Unit
) {
    val inside = holderName != null
    EdgeCard(color = Surface2, padding = 12) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (inside) tr("جوّه: $holderName", "Inside: $holderName")
                else tr("مش جوّه شكل تاني", "Not inside another shape"),
                style = MaterialTheme.typography.titleSmall,
                color = TextHi,
                modifier = Modifier.weight(1f)
            )
            if (inside) {
                Text(
                    tr("امسح", "take out"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow,
                    modifier = Modifier.clickable { onDetach() }
                )
            }
        }
        if (inside) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(
                    text = tr("ينزل من اللي حواليه", "Deducted from the shape around it"),
                    selected = room.deductFromParent
                ) { onDeduct(true) }
                Pill(
                    text = tr("بيتحسب لوحده", "Counted on its own"),
                    selected = !room.deductFromParent
                ) { onDeduct(false) }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                tr(
                    if (room.deductFromParent)
                        "مساحته ${Fmt.n1(ownArea)} م² بتنزل من الشكل اللي حواليه · بيتحسب ${Fmt.n1(ownArea)} م²"
                    else
                        "بيتحسب لوحده ${Fmt.n1(ownArea)} m² فوق مساحة الشكل اللي حواليه",
                    if (room.deductFromParent)
                        "Its ${Fmt.n1(ownArea)} m² comes off the shape around it · it still bills ${Fmt.n1(ownArea)} m²"
                    else
                        "Counted on its own: ${Fmt.n1(ownArea)} m² on top of the shape around it"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
        } else {
            Spacer(Modifier.height(6.dp))
            Text(
                tr(
                    "حط الشكل فوق شكل تاني على الرسمة، وهيتحسب لوحده إنه جوّه.",
                    "Put this shape over another one on the plan and it reads that it is inside it."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
        }
    }
}

/** Every column inside the shape, each with its own switch. */
@Composable
private fun ObstacleCard(room: Room, onSwitch: (String, Boolean) -> Unit, onRemove: (String) -> Unit) {
    EdgeCard(color = Surface2, padding = 12) {
        Text(
            tr("العوائق جوّه الشكل", "Columns inside the shape"),
            style = MaterialTheme.typography.titleSmall,
            color = TextHi
        )
        Spacer(Modifier.height(4.dp))
        Text(
            tr(
                "كل عائق بمفتاحه: شغّله ينزل من السقف، سيبها مقفول يتقرا رسم بس.",
                "Each one has its own switch: on takes its area off the ceiling, off only draws it."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = TextLow
        )
        room.obstacles.forEach { ob ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${ob.name} ${ob.wCm}×${ob.hCm}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextHi,
                    modifier = Modifier.weight(1f)
                )
                Pill(
                    text = if (ob.deduct) tr("بينزل", "Deducts") else tr("رسم بس", "Drawn only"),
                    selected = ob.deduct
                ) { onSwitch(ob.id, !ob.deduct) }
                Spacer(Modifier.width(8.dp))
                Text(
                    tr("امسح", "remove"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Bad,
                    modifier = Modifier.clickable { onRemove(ob.id) }
                )
            }
        }
    }
}

/** Rows and columns on the drawing, at the spacing he types. */
@Composable
private fun GridSheet(
    shapeName: String,
    onApply: (Int, Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var rows by remember { mutableIntStateOf(2) }
    var cols by remember { mutableIntStateOf(2) }
    var gapX by remember { mutableIntStateOf(20) }
    var gapY by remember { mutableIntStateOf(20) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    tr("تكرار $shapeName", "Repeat $shapeName"),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "الصفوف والأعمدة اللي انت عايزها، والمسافة بينهم. الشكل الأصلي هو أول خانة في الشبكة.",
                        "The rows and columns you want, and the gap between them. The shape itself is the first cell."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(tr("صفوف", "Rows"), rows, "صف", Modifier.weight(1f)) { rows = it }
                    NumField(tr("أعمدة", "Columns"), cols, "عمود", Modifier.weight(1f)) { cols = it }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(tr("مسافة أفقية", "Gap across"), gapX, "سم", Modifier.weight(1f)) { gapX = it }
                    NumField(tr("مسافة رأسية", "Gap down"), gapY, "سم", Modifier.weight(1f)) { gapY = it }
                }
                Spacer(Modifier.height(8.dp))
                MonoText(
                    tr(
                        "المجموع ${(rows.coerceAtLeast(1) * cols.coerceAtLeast(1))} شكل",
                        "${(rows.coerceAtLeast(1) * cols.coerceAtLeast(1))} shapes in all"
                    ),
                    size = 13,
                    color = Mint
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable { onDismiss() },
                        color = Surface2,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(tr("سيبها", "Cancel"), color = TextHi, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable {
                            onApply(rows.coerceIn(1, 20), cols.coerceIn(1, 20), gapX, gapY)
                        },
                        color = Mint,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("كرّرها", "Repeat it"),
                                color = Color(0xFF07130C),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The change log. Each line is one change to the job, and each line goes back on
 * its own: undoing the width of one shape leaves everything else where it is.
 */
@Composable
private fun HistorySheet(
    steps: List<EditStep>,
    onRevert: (String) -> Unit,
    onReapply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(520.dp).padding(12.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(tr("سجل التعديلات", "The change log"), style = MaterialTheme.typography.titleLarge, color = TextHi)
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "كل سطر تعديل لوحده. انت اللي تختار ايه اللي يرجع — مش زر واحد بيمشي على الرسمة كلها.",
                        "Every line is one change. You choose which one goes back - not one button walking the whole drawing backwards."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(10.dp))
                if (steps.isEmpty()) {
                    Text(
                        tr("لسه مفيش تعديلات في المشروع ده.", "No changes in this job yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMid
                    )
                }
                androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f)) {
                    items(steps.size) { i ->
                        val step = steps[steps.size - 1 - i]
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (LocalLang.current == Lang.AR) step.labelAr else step.labelEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (step.undone) TextLow else TextHi
                                )
                                Text(
                                    if (step.undone) tr("مرجّع", "undone") else tr("متعمل", "in place"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextLow
                                )
                            }
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                    if (step.undone) onReapply(step.id) else onRevert(step.id)
                                },
                                color = if (step.undone) Mint.copy(alpha = 0.16f) else Surface2,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    if (step.undone) tr("أعدها", "Put it back") else tr("رجّعها", "Undo it"),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (step.undone) Mint else TextHi
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.5f)))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).clickable { onDismiss() },
                    color = Surface2,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(tr("تمام", "Done"), color = TextHi, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

/** Where the photo under the drawing comes from. */
@Composable
private fun PhotoSheet(
    hasPhoto: Boolean,
    onViewOnPhoto: () -> Unit = {},
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(tr("صورة تحت الرسمة", "A photo under the drawing"), style = MaterialTheme.typography.titleLarge, color = TextHi)
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "صوّر الأوضة أو الخريطة، والصورة تتحط تحت الرسمة ترسم فوقها.",
                        "Photograph the room or the plan and it goes under the drawing, to draw on top of."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(14.dp))
                PhotoSheetRow(tr("صوّر دلوقتي", "Take a photo"), onCamera)
                PhotoSheetRow(tr("من صور الموبايل", "From the gallery"), onGallery)
                if (hasPhoto) {
                    PhotoSheetRow(
                        tr("شوف الخطة على الصورة", "See the plan on the photo"),
                        onViewOnPhoto,
                        Mint
                    )
                    PhotoSheetRow(tr("شيل الصورة", "Remove the photo"), onRemove, Bad)
                }
            }
        }
    }
}

@Composable
private fun PhotoSheetRow(label: String, onClick: () -> Unit, tint: Color = TextHi) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = tint)
    }
}

/** The one known length that sets the whole scale. */
@Composable
private fun KnownLengthDialog(onDone: (Int) -> Unit, onDismiss: () -> Unit) {
    var cm by remember { mutableIntStateOf(90) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(tr("الطول الحقيقي", "The real length"), style = MaterialTheme.typography.titleLarge, color = TextHi)
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "الطول بين النقطتين اللي علمتهم بالسنتيمتر. الباب عادة ٩٠ سم — كل المقاسات هتتظبط عليه.",
                        "The length between the two points you marked, in centimetres. A door is usually 90 cm - every measurement follows it."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(14.dp))
                NumField(tr("الطول", "Length"), cm, "سم", Modifier.fillMaxWidth()) { cm = it }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).clickable { onDismiss() },
                        color = Surface2,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(tr("سيبها", "Cancel"), color = TextHi, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).clickable { onDone(cm) },
                        color = Mint,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("ظبط المقاسات", "Set the scale"),
                                color = Color(0xFF07130C),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The actions on the job itself: rename, duplicate, delete. */
@Composable
private fun JobMenu(
    name: String,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
                EditorMenuRow(tr("إعادة تسمية", "Rename"), Blue) { onRename() }
                EditorMenuRow(tr("نسخة من المشروع", "Duplicate"), Blue) { onDuplicate() }
                EditorMenuRow(tr("حذف المشروع", "Delete the job"), Bad) { onDelete() }
            }
        }
    }
}

@Composable
private fun EditorMenuRow(label: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 13.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = tint)
    }
}

@Composable
private fun ConfirmDeleteJob(name: String, onCancel: () -> Unit, onDelete: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable { onCancel() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(tr("حذف المشروع؟", "Delete this job?"), style = MaterialTheme.typography.titleLarge, color = TextHi)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("«$name» هيتشال بكل أشكاله.", "\"$name\" goes away with all its shapes."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMid
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable { onCancel() },
                        color = Surface2,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(tr("سيبها", "Keep it"), color = TextHi, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable { onDelete() },
                        color = Bad.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(tr("احذف", "Delete"), color = Bad, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

/**
 * What a handle does when he pulls it. A corner moves one point, an edge grip puts
 * a new corner there and moves it, and a side grip stretches the whole shape - which
 * is how a circle becomes an oval.
 */
private const val HANDLE_CORNER = 0
private const val HANDLE_EDGE = 1
private const val HANDLE_SIDE_X = 2
private const val HANDLE_SIDE_Y = 3

/** One grip on a shape: what it does and which point or side it belongs to. */
private class Grip(val kind: Int, val index: Int, val at: Pt)

/**
 * Every grip on a shape, in plan centimetres. A shape he already edited shows its
 * own corners; a preset shows its corners plus the middle of each side, so it can be
 * bent and stretched without typing anything.
 */
private fun gripsOf(room: Room): List<Grip> {
    val ox = room.xCm.toDouble()
    val oy = room.yCm.toDouble()
    val out = ArrayList<Grip>()
    val outline = room.outline
    if (outline != null && outline.size >= 3) {
        // A long outline (a circle is 64 points) shows a spread of its corners, so
        // the grips stay findable with a finger.
        val step = maxOf(1, outline.size / 12)
        var i = 0
        while (i < outline.size) {
            out.add(Grip(HANDLE_CORNER, i, Pt(outline[i].xCm + ox, outline[i].yCm + oy)))
            i += step
        }
        return out
    }
    val local = Shapes.outline(room)
    if (local.size >= 3) {
        local.forEachIndexed { i, p -> out.add(Grip(HANDLE_CORNER, i, Pt(p.xCm + ox, p.yCm + oy))) }
        return out
    }
    val (w, h) = Shapes.size(room)
    out.add(Grip(HANDLE_CORNER, 0, Pt(ox, oy)))
    out.add(Grip(HANDLE_CORNER, 1, Pt(ox + w, oy)))
    out.add(Grip(HANDLE_CORNER, 2, Pt(ox + w, oy + h)))
    out.add(Grip(HANDLE_CORNER, 3, Pt(ox, oy + h)))
    out.add(Grip(HANDLE_EDGE, 0, Pt(ox + w / 2.0, oy)))
    out.add(Grip(HANDLE_EDGE, 1, Pt(ox + w, oy + h / 2.0)))
    out.add(Grip(HANDLE_EDGE, 2, Pt(ox + w / 2.0, oy + h)))
    out.add(Grip(HANDLE_EDGE, 3, Pt(ox, oy + h / 2.0)))
    return out
}

/** The grip under his finger, or null. */
private fun gripAt(room: Room, wx: Double, wy: Double, tolCm: Float): Grip? =
    gripsOf(room).minByOrNull { Math.hypot(it.at.xCm - wx, it.at.yCm - wy) }
        ?.takeIf { Math.hypot(it.at.xCm - wx, it.at.yCm - wy) <= tolCm.toDouble() }

/** The shape's own points, frozen so he can move one of them. */
private fun editablePoints(room: Room): MutableList<Pt> =
    (room.outline ?: Shapes.outline(room)).toMutableList()

/**
 * The shape after one grip is pulled to a point on the plan. A corner moves, an edge
 * grip adds a corner and moves it, and a side grip stretches the shape along one
 * axis. The outline he makes is the shape from then on.
 */
private fun pulledTo(room: Room, grip: Grip, wx: Double, wy: Double): Room {
    val ox = room.xCm.toDouble()
    val oy = room.yCm.toDouble()
    val lx = (wx - ox).coerceAtLeast(0.0)
    val ly = (wy - oy).coerceAtLeast(0.0)
    return when (grip.kind) {
        HANDLE_CORNER -> {
            val pts = editablePoints(room)
            if (grip.index !in pts.indices) return room
            pts[grip.index] = Pt(lx, ly)
            room.copy(outline = pts)
        }
        HANDLE_EDGE -> {
            val pts = editablePoints(room)
            // The grip sits on the middle of a side of the box: split that side.
            val at = when (grip.index) {
                0 -> 0
                1 -> 1
                2 -> 2
                else -> 3
            }
            val boxW = pts.maxOf { it.xCm }
            val boxH = pts.maxOf { it.yCm }
            val insert = when (at) {
                0 -> pts.indexOfFirst { Math.abs(it.yCm) < 0.001 }.coerceAtLeast(0) + 1
                1 -> pts.size
                2 -> pts.indexOfFirst { Math.abs(it.yCm - boxH) < 0.001 }.coerceAtLeast(0) + 1
                else -> 0
            }
            val pos = insert.coerceIn(0, pts.size)
            pts.add(pos, Pt(lx, ly))
            room.copy(outline = pts)
        }
        HANDLE_SIDE_X -> {
            val pts = editablePoints(room)
            val w0 = pts.maxOf { it.xCm }
            if (w0 <= 0.0 || lx <= 0.0) return room
            val k = lx / w0
            room.copy(outline = pts.map { Pt(it.xCm * k, it.yCm) })
        }
        else -> {
            val pts = editablePoints(room)
            val h0 = pts.maxOf { it.yCm }
            if (h0 <= 0.0 || ly <= 0.0) return room
            val k = ly / h0
            room.copy(outline = pts.map { Pt(it.xCm, it.yCm * k) })
        }
    }
}

/** Puts a new point on the edge nearest the finger, for a drawn outline. */
private fun addPointNear(room: Room, wx: Double, wy: Double, tolCm: Float): Room? {
    val pts = room.outline ?: return null
    if (pts.size < 3) return null
    val ox = room.xCm.toDouble()
    val oy = room.yCm.toDouble()
    var best = -1
    var bestD = Double.MAX_VALUE
    for (i in pts.indices) {
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        val vx = b.xCm - a.xCm
        val vy = b.yCm - a.yCm
        val l2 = vx * vx + vy * vy
        val t = if (l2 <= 0.0) 0.0 else (((wx - ox) - a.xCm) * vx + ((wy - oy) - a.yCm) * vy) / l2
        val tc = t.coerceIn(0.0, 1.0)
        val d = Math.hypot((wx - ox) - (a.xCm + vx * tc), (wy - oy) - (a.yCm + vy * tc))
        if (d < bestD) {
            bestD = d
            best = i
        }
    }
    if (best < 0 || bestD > tolCm.toDouble()) return null
    val next = pts.toMutableList()
    next.add(best + 1, Pt(wx - ox, wy - oy))
    return room.copy(outline = next)
}

/** In full screen the plan keeps a name and a way back, and nothing else up top. */
@Composable
private fun PlanTopStrip(name: String?, onExit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onExit() },
            color = Surface2,
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.FullscreenExit,
                    contentDescription = null,
                    tint = TextHi,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    tr("رجّع الأدوات", "Back to tools"),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextHi
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (name != null) {
            Text(
                name,
                style = MaterialTheme.typography.labelMedium,
                color = Mint,
                maxLines = 1
            )
        }
    }
}

/** In full screen the two numbers he works by stay at the bottom, small. */
@Composable
private fun PlanBottomStrip(area: Double, quote: Double) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "${Fmt.n1(area)} م²",
            style = MaterialTheme.typography.labelMedium,
            color = TextMid
        )
        Spacer(Modifier.weight(1f))
        Text(
            if (quote > 0) Fmt.egp(quote) + " ج.م" else "-",
            style = MaterialTheme.typography.labelMedium,
            color = Mint
        )
    }
}
