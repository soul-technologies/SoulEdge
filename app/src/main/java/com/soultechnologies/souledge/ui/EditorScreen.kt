package com.soultechnologies.souledge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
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

private fun planScale(w: Float, h: Float, pad: Float, rooms: List<Room>, zoom: Float, panX: Float, panY: Float): PlanScale {
    val b = Layout.bounds(rooms)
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
    onDeleted: () -> Unit = onBack,
    selectFirst: Boolean = false
) {
    val project = state.working ?: return
    val rooms = project.rooms
    // A screenshot or a deep link lands on the shape that sits inside another one,
    // so the nesting switch is the first thing on screen.
    var selected by remember {
        mutableIntStateOf(
            if (!selectFirst || rooms.isEmpty()) -1
            else rooms.indexOfFirst { it.parentId != null }.let { if (it >= 0) it else 0 }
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

    LaunchedEffect(project.id) { state.arrangeIfStacked() }

    val roomsState = rememberUpdatedState(rooms)
    val selectedState = rememberUpdatedState(selected)
    val zoomState = rememberUpdatedState(zoom)
    val panXState = rememberUpdatedState(panX)
    val panYState = rememberUpdatedState(panY)

    val measurer = rememberTextMeasurer()
    val area = project.areaM2
    val quote = project.quote(state.prices)

    val hintMove = tr("اسحب الشكل يتحرك · وبالصبعين تكبّر", "Drag a shape to move it · pinch to zoom")
    val hintEmpty = tr("اضغط إضافة شكل", "Tap add shape to start")
    val labelAdd = tr("إضافة شكل", "Add shape")
    val labelQty = tr("الكميات", "Quantities")
    val labelQuote = tr("السعر", "Quote")
    val labelEdit = tr("تعديل", "Edit")
    val labelCopy = tr("نسخ", "Copy")
    val labelDelete = tr("حذف", "Delete")
    val labelInside = tr("جوّه", "Inside")

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = project.name,
            subtitle = tr(
                "${arShapes(rooms.size)} · ${Fmt.n1(area)} م²",
                "${enShapes(rooms.size)} · ${Fmt.n1(area)} m²"
            ),
            onBack = onBack,
            action = {
                Row(verticalAlignment = Alignment.CenterVertically) {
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

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Surface1)
                    .pointerInput(project.id) {
                        detectTapGestures { off ->
                            val r = roomsState.value
                            val ps = planScale(
                                size.width.toFloat(), size.height.toFloat(), 18.dp.toPx(),
                                r, zoomState.value, panXState.value, panYState.value
                            )
                            selected = Layout.hitTestDeep(
                                r,
                                ((off.x - ps.ox) / ps.scale).toDouble(),
                                ((off.y - ps.oy) / ps.scale).toDouble()
                            )
                        }
                    }
                    .pointerInput(project.id) {
                        // One gesture loop: a finger on the selected shape moves it,
                        // anything else pans, two fingers zoom.
                        while (true) {
                            var mode = 0
                            var target = -1
                            detectTransformGestures { centroid, pan, zoomDelta, _ ->
                                val r = roomsState.value
                                val ps = planScale(
                                    size.width.toFloat(), size.height.toFloat(), 18.dp.toPx(),
                                    r, zoomState.value, panXState.value, panYState.value
                                )
                                if (mode == 0) {
                                    val hit = Layout.hitTestDeep(
                                        r,
                                        ((centroid.x - ps.ox) / ps.scale).toDouble(),
                                        ((centroid.y - ps.oy) / ps.scale).toDouble()
                                    )
                                    mode = if (hit >= 0 && hit == selectedState.value && zoomDelta == 1f) 1 else 2
                                    target = hit
                                }
                                if (mode == 1 && target >= 0) {
                                    // 5 cm steps, so his numbers stay round.
                                    val sx = Math.round((pan.x / ps.scale) / 5.0) * 5.0
                                    val sy = Math.round((pan.y / ps.scale) / 5.0) * 5.0
                                    if (sx != 0.0 || sy != 0.0) state.moveRoomLive(target, sx, sy)
                                } else {
                                    panX += pan.x
                                    panY += pan.y
                                    zoom = (zoom * zoomDelta).coerceIn(0.4f, 6f)
                                }
                            }
                            if (mode == 1 && target >= 0) state.persistMoved(target)
                        }
                    }
            ) {
                val ps = planScale(size.width, size.height, 18.dp.toPx(), rooms, zoom, panX, panY)
                val scale = ps.scale
                val ox = ps.ox
                val oy = ps.oy

                rooms.forEachIndexed { i, room ->
                    val poly: List<Pt> = Layout.footprint(room)
                    val path = Path()
                    poly.forEachIndexed { k, p ->
                        val x = ox + p.xCm.toFloat() * scale
                        val y = oy + p.yCm.toFloat() * scale
                        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    val c = shapeColor(room.type)
                    val isSel = i == selected
                    drawPath(path, color = c.copy(alpha = if (isSel) 0.26f else 0.12f))
                    drawPath(
                        path,
                        color = if (isSel) Mint else c.copy(alpha = 0.85f),
                        style = Stroke(width = if (isSel) 3.dp.toPx() else 1.6.dp.toPx())
                    )
                    val box = Layout.box(room)
                    val label = room.name.ifBlank { typeName(room.type) }
                    val net = Calc.netArea(room, rooms)
                    val dims = Fmt.n1(net) + " م²"
                    val st = TextStyle(fontFamily = Arabic, fontSize = 11.sp, color = TextHi)
                    val m = measurer.measure(label, st)
                    val cx = ox + box.centerX.toFloat() * scale
                    val cy = oy + box.centerY.toFloat() * scale
                    drawText(measurer, label, topLeft = Offset(cx - m.size.width / 2f, cy - m.size.height), style = st)
                    val st2 = TextStyle(fontFamily = Arabic, fontSize = 10.sp, color = TextMid)
                    val m2 = measurer.measure(dims, st2)
                    drawText(measurer, dims, topLeft = Offset(cx - m2.size.width / 2f, cy + 2.dp.toPx()), style = st2)
                }

                if (rooms.isEmpty()) {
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
            hintMove,
            style = MaterialTheme.typography.labelSmall,
            color = TextLow,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
        )

        if (selected >= 0 && selected < rooms.size) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionChip(labelEdit, Mint, Icons.Filled.Edit) { onEditShape(selected) }
                ActionChip(labelCopy, Blue, Icons.Filled.ContentCopy) {
                    state.duplicateRoom(selected)
                    selected = (selected + 1).coerceAtMost((state.working?.rooms?.size ?: 1) - 1)
                }
                ActionChip(labelInside, Blue, Icons.Filled.Add) { addingInside = true }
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
            Spacer(Modifier.height(6.dp))
        }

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
        Spacer(Modifier.height(8.dp))
    }

    if (addingInside && selected >= 0 && selected < rooms.size) {
        val parent = rooms[selected]
        AddShapeSheet(
            title = tr("شكل جوّه ${parent.name.ifBlank { typeName(parent.type) }}", "A shape inside ${parent.name.ifBlank { typeNameEn(parent.type) }}"),
            onPick = { t ->
                addingInside = false
                val before = state.working?.rooms?.size ?: 0
                state.addRoomInside(selected, t)
                if ((state.working?.rooms?.size ?: 0) > before) onEditShape(before)
            },
            onDismiss = { addingInside = false }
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
            onPick = { t ->
                adding = false
                val before = state.working?.rooms?.size ?: 0
                state.addRoom(t)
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
    onPick: (WorkType) -> Unit,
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
            Column(Modifier.padding(16.dp)) {
                Text(
                    title.ifBlank { tr("شكل جديد", "New shape") },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("اختار نوع الشغل وبعدها المقاسات", "Pick the kind of work, then its size"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(10.dp))
                WorkType.entries.forEach { t ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPick(t) }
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
                        "بيتحسب لوحده ${Fmt.n1(ownArea)} م² فوق مساحة الشكل اللي حواليه",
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
                    "حط الشكل فوق شكل تاني على الرسمة، وهيقرا لوحده إنه جوّه.",
                    "Put this shape over another one on the plan and it reads that it is inside it."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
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
