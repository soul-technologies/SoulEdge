package com.soultechnologies.souledge.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Icon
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Tokens
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import com.soultechnologies.souledge.ui.theme.Warn

/**
 * The 3D editor.
 *
 * The rule, learned the hard way: a tap selects, it never builds. Building is a
 * tool he picks, and it stays picked until he puts it down. Whatever is selected
 * has its own panel right there - its sizes, its colour, what it sits inside, and
 * every way to change or remove it.
 */
@Composable
fun ThreeDEditorScreen(
    project: Project,
    onBack: () -> Unit,
    initialSelected: String? = null,
    drawingId: String? = null,
    /** Screenshot build: start a real drag and leave the finger down for the picture. */
    demoDrag: Boolean = false,
    onStartDraw: (WorkType, String?) -> Unit = { _, _ -> },
    onAddPoint: (Pt) -> Unit = {},
    onUndoPoint: () -> Unit = {},
    onFinishDraw: () -> Unit = {},
    onUpdateRoom: (Room) -> Unit = {},
    onDeleteRoom: (String) -> Unit = {},
    onDuplicateRoom: (String) -> Unit = {},
    onAddShape: (WorkType) -> Unit = {},
    onSetColor: (String, Int?) -> Unit = { _, _ -> },
    onSetParent: (String, String?) -> Unit = { _, _ -> },
    onSetSurface: (String, com.soultechnologies.souledge.core.Surface) -> Unit = { _, _ -> },
    onSetOffset: (String, Int) -> Unit = { _, _ -> },
    onTurn: (String, Int) -> Unit = { _, _ -> },
    onFlip: (String) -> Unit = {},
    onOpenRoom: (Room) -> Unit = {},
    /** Adds a shape inside the one he picked. */
    onAddInside: (String) -> Unit = {},
    onMoveRoom: (String, Double, Double) -> Unit = { _, _, _ -> },
    onMoveEnd: (String) -> Unit = {},
    onSetScale: (Int) -> Unit = {},
    onLockShape: (String, Boolean) -> Unit = { _, _ -> },
    onNudgeShape: (String, Int, Int) -> Unit = { _, _, _ -> },
    onPullCorner: (String, Int, Pt) -> Unit = { _, _, _ -> },
    onBendSide: (String, Int, Double) -> Unit = { _, _, _ -> },
    onEditEnd: (String) -> Unit = {},
    /** Repeat the shape he picked in a grid, at the spacing he types. */
    onRepeatGrid: (String, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    /** Spread copies of it evenly across a span. */
    onRepeatEvenly: (String, Int, Int) -> Unit = { _, _, _ -> },
    /** Join this shape with the one it sits on, or take that one out of it. */
    onCombine: (String, Boolean) -> Unit = { _, _ -> },
    /** His own saved shapes, and a way to put one into this job. */
    templates: List<Pair<String, String>> = emptyList(),
    onInsertTemplate: (String) -> Unit = {},
    /** A shape he described in words, once he has seen it and confirmed it. */
    onSpokenRoom: (Room) -> Unit = {},
    /** A short line to show him: what just happened. */
    note: String? = null,
    /** His order: draw this one over the others. */
    onBringToFront: (Int) -> Unit = {},
    /** His order: this shape counts as inside the one it sits on. */
    onNestInside: (Int) -> Unit = {},
    startFull: Boolean = false,
    startMenu: Boolean = false
) {
    var resetKey by remember { mutableIntStateOf(0) }
    // Where the camera settles: above the job, or under it looking up the way the
    // customer standing in the room looks at the ceiling.
    var pitch by remember {
        mutableFloatStateOf(
            if (DebugScene.startPitch != 0f) DebugScene.startPitch else 28f
        )
    }
    var speaking by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(initialSelected) }
    var isolated by remember { mutableStateOf<String?>(null) }
    // The layer he is looking at. It changes what the picture shows and nothing else:
    // the quantities and the price are always the whole job.
    var layer by remember { mutableStateOf(0) }
    var hidden by remember { mutableStateOf<Set<String>>(emptySet()) }
    // The tool he picked. Select is the default, and it is what a tap means.
    var tool by remember { mutableStateOf(0) }
    // The live readout: what he is doing right now, in numbers that change with him.
    var movedX by remember { mutableStateOf(0.0) }
    // True while the 45° rule is holding the corner he is placing on the diagonal.
    var angleLocked by remember { mutableStateOf(false) }
    var movedY by remember { mutableStateOf(0.0) }
    var dragging by remember { mutableStateOf(false) }
    var drawKind by remember { mutableStateOf(WorkType.FLAT_CEILING) }

    val all = project.rooms.map { it.id }.toSet()
    val inLayer: Set<String> = com.soultechnologies.souledge.core.Layers.idsFor(project.rooms, layer)
    val visible: Set<String> =
        (if (isolated != null) setOf(isolated!!) else all - hidden) intersect inLayer
    val selRoom = project.rooms.firstOrNull { it.id == selected }
    // The shape the current press landed on: the only one a drag may move.
    var pressedId by remember { mutableStateOf<String?>(null) }
    val drawing = drawingId != null
    // Screenshot builds only: the readout is filled by running the real drag rule on
    // three samples, so the numbers in the picture are the numbers the rule produces.
    // The gesture itself is proven by the device test, not by this picture.
    LaunchedEffect(demoDrag) {
        if (!demoDrag) return@LaunchedEffect
        val d = ShapeDrag(
            ground = { x, y -> Pt(x.toDouble(), y.toDouble()) },
            moveBy = { _, _ -> }
        )
        d.down(0f, 0f)
        d.move(20f, 0f)
        d.move(120f, 30f)
        d.move(320f, 130f)
        movedX = d.totalX
        movedY = d.totalY
        dragging = true
    }

    // Once he stops drawing, the marker goes: it describes the corner he is placing now.
    LaunchedEffect(drawing) { if (!drawing) angleLocked = false }

    // The plane follows the surface of the shape being drawn: a ceiling piece is
    // drawn on its ceiling, a floor piece on the floor, a wall's run on the floor.
    // Full screen: the model takes the phone, and only what he still needs stays on
    // top of it. One tap in, one tap out, and the back button is always a way out.
    var full by rememberSaveable { mutableStateOf(startFull) }
    // The tool panel starts as a handle at the bottom. The model gets the phone by
    // default; the tools are one pull away.
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    // A long press on a shape opens everything about it in one place.
    var menuFor by remember {
        mutableStateOf(if (startMenu) project.rooms.firstOrNull()?.id else null)
    }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    BackHandler(enabled = full) { full = false }

    val drawnRoom = project.rooms.firstOrNull { it.id == drawingId }
    // Drawn inside a shape, the corners land on that shape's top face, exactly the
    // face the scene draws for it. Otherwise they land on the surface he chose.
    val drawnParent = drawnRoom?.parentId?.let { pid -> project.rooms.firstOrNull { it.id == pid } }
    val drawnPlaneZ = if (drawnParent != null) {
        val grandParent = drawnParent.parentId?.let { pid -> project.rooms.firstOrNull { it.id == pid } }
        com.soultechnologies.souledge.ui.SceneBuilder.topOf(drawnParent, grandParent).toFloat()
    } else when (drawnRoom?.surface) {
        com.soultechnologies.souledge.core.Surface.CEILING -> (drawnRoom.heightCm - drawnRoom.offsetCm).toFloat()
        else -> 0f
    }
    if (drawing && tool == 0) tool = 2

    Column(Modifier.fillMaxSize().background(Ink)) {
        if (!full) {
        TopBar(
            title = tr("محرر 3D", "3D editor"),
            // The build he is running is written on the screen, so a picture of a
            // problem names the version it came from.
            subtitle = tr(
                "دوس على أي حاجة تختارها، والأدوات تحت",
                "Tap anything to select it; the tools are below"
            ) + " · " + com.soultechnologies.souledge.BuildConfig.VERSION_NAME,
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
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                            pitch = 28f
                            resetKey++
                        },
                        color = Surface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            tr("زاوية تانية", "Reset view"),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = TextHi,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        )
        }

        if (!full) {
        // The tools: one for choosing, the rest for building. Only one is armed.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Pill(text = tr("اختار", "Select"), selected = tool == 0) {
                tool = 0
            }
            Pill(text = tr("ارسم سقف", "Draw ceiling"), selected = tool == 1) {
                tool = 1
                drawKind = WorkType.FLAT_CEILING
                onStartDraw(WorkType.FLAT_CEILING, selRoom?.id)
            }
            Pill(text = tr("ارسم حيطة", "Draw wall"), selected = tool == 3) {
                tool = 3
                drawKind = WorkType.LINING_WALL
                onStartDraw(WorkType.LINING_WALL, selRoom?.id)
            }
            Pill(text = tr("ارسم قاطع", "Draw partition"), selected = tool == 4) {
                tool = 4
                drawKind = WorkType.PARTITION
                onStartDraw(WorkType.PARTITION, selRoom?.id)
            }
            Pill(text = tr("+ سقف مستطيل", "+ Rectangular ceiling"), selected = false) {
                tool = 0
                onAddShape(WorkType.FLAT_CEILING)
            }
            Pill(text = tr("+ حيطة", "+ Wall"), selected = false) {
                tool = 0
                onAddShape(WorkType.LINING_WALL)
            }
            Pill(text = tr("قول المقاس", "Say the size"), selected = speaking) { speaking = true }
        }

        // Layers: what the picture shows, never what the job costs. The line beside
        // the chips says so, because a hidden shape must never look like a deleted one.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill(
                text = tr("الكل", "Everything"),
                selected = layer == com.soultechnologies.souledge.core.Layers.ALL
            ) { layer = com.soultechnologies.souledge.core.Layers.ALL }
            Pill(
                text = tr("السقوف", "Ceilings"),
                selected = layer == com.soultechnologies.souledge.core.Layers.CEILINGS
            ) { layer = com.soultechnologies.souledge.core.Layers.CEILINGS }
            Pill(
                text = tr("النقط", "Spots"),
                selected = layer == com.soultechnologies.souledge.core.Layers.SPOTS
            ) { layer = com.soultechnologies.souledge.core.Layers.SPOTS }
            Pill(
                text = tr("الحوائط", "Walls"),
                selected = layer == com.soultechnologies.souledge.core.Layers.WALLS
            ) { layer = com.soultechnologies.souledge.core.Layers.WALLS }
            if (layer != com.soultechnologies.souledge.core.Layers.ALL) {
                Text(
                    tr("العرض بس · الحساب للشغل كله", "View only · the price is the whole job"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Tokens.quiet
                )
            }
        }

        if (speaking) {
            SpokenShapeSheet(
                onClose = { speaking = false },
                onDraw = { room ->
                    speaking = false
                    onSpokenRoom(room)
                }
            )
        }

        // The scale in force, always visible: what one centimetre on the drawing means.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                tr(
                    "المقياس: ١ سم على الورق = ${Fmt.n0(project.scaleDenominator / 100.0)} م",
                    "Scale: 1 cm on paper = ${Fmt.n0(project.scaleDenominator / 100.0)} m"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow,
                modifier = Modifier.weight(1f)
            )
            listOf(20, 50, 100, 200).forEach { d ->
                Pill(text = "1:$d", selected = project.scaleDenominator == d) { onSetScale(d) }
                Spacer(Modifier.width(6.dp))
            }
        }

        // The customer's view: from under the job, looking up at what he is buying.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill(text = tr("من فوق", "From above"), selected = pitch >= 0f) {
                pitch = 28f
                resetKey++
            }
            Pill(text = tr("من تحت", "From below"), selected = pitch < 0f) {
                pitch = -34f
                resetKey++
            }
            Text(
                tr("زي ما العميل واقف في الأوضة", "The way the customer sees it"),
                style = MaterialTheme.typography.labelSmall,
                color = Tokens.quiet
            )
        }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (full) 0.dp else 12.dp).clip(RoundedCornerShape(if (full) 0.dp else 20.dp))) {
            Project3DView(
                project = project,
                modifier = Modifier.fillMaxSize(),
                resetKey = resetKey,
                initialPitch = pitch,
                visible = visible,
                onLongPressShape = { id ->
                    // Held still on a shape: a short buzz he can feel, then everything
                    // about that shape in one place.
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    selected = id
                    if (tool != 0) tool = 0
                    menuFor = id
                },
                onPressShape = { id ->
                    if (id != null) {
                        pressedId = id
                        selected = id
                        if (tool != 0) tool = 0
                    }
                },
                onPick = { id ->
                    // A tap on a shape selects it, whatever tool is in his hand.
                    if (id != null) {
                        selected = id
                        if (tool != 0) tool = 0
                    } else if (tool == 0) {
                        selected = null
                    }
                },
                drawMode = drawing,
                drawPlaneZ = drawnPlaneZ,
                onGround = { p -> onAddPoint(p) },
                lastCorner = drawnRoom?.outline?.lastOrNull(),
                moveMode = !drawing && tool == 0,
                onAngleLock = { angleLocked = it },
                onMoveBy = { dx, dy ->
                    val id = pressedId ?: selRoom?.id
                    if (id != null) {
                        // The shape moves in whole centimetres, so the readout counts the
                        // whole centimetres it actually moved. Adding the finger's raw
                        // fraction here let the number drift a centimetre away from the
                        // shape, which the device test caught: readout 115, geometry 116.
                        movedX += Readout.applied(dx)
                        movedY += Readout.applied(dy)
                        dragging = true
                        onMoveRoom(id, dx, dy)
                    }
                },
                grips = selRoom?.let { com.soultechnologies.souledge.core.Layout.footprint(it) } ?: emptyList(),
                onCornerDrag = { corner, at ->
                    val id = pressedId ?: selRoom?.id
                    if (id != null) {
                        dragging = true
                        onPullCorner(id, corner, at)
                    }
                },
                onBend = { side, delta ->
                    val id = pressedId ?: selRoom?.id
                    if (id != null) {
                        dragging = true
                        onBendSide(id, side, delta)
                    }
                },
                onEditEnd = {
                    val id = selRoom?.id
                    dragging = false
                    movedX = 0.0
                    movedY = 0.0
                    if (id != null) onEditEnd(id)
                },
                onMoveEnd = {
                    val id = selRoom?.id
                    dragging = false
                    movedX = 0.0
                    movedY = 0.0
                    if (id != null) onMoveEnd(id)
                }
            )
            // The readout follows what he is doing: the sizes of the shape he is
            // moving, the distance he has moved it, and the angle of his drag.
            if (note != null) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    color = Ink.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        note,
                        modifier = Modifier.padding(horizontal = Tokens.x3, vertical = Tokens.x2),
                        style = MaterialTheme.typography.labelMedium,
                        color = Tokens.touching
                    )
                }
            }
            // Three numbers over the outline we already measured: no disk, no engine,
            // no new geometry. It is cheap enough to recompute on every change of his
            // finger, which is exactly when it must be right.
            val readout = buildReadout(selRoom, movedX, movedY, dragging, drawing)
            if (readout != null) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    color = Ink.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(horizontal = Tokens.x3, vertical = Tokens.x2)) {
                        if (angleLocked) {
                            Text(
                                tr("٤٥° مقفول", "45° locked"),
                                style = MaterialTheme.typography.labelMedium,
                                color = Tokens.touching
                            )
                        }
                        readout.forEachIndexed { i, line ->
                            if (i == 0) {
                                // The number he is changing, in the instrument face.
                                Text(
                                    line,
                                    style = androidx.compose.ui.text.TextStyle(
                                        fontFamily = com.soultechnologies.souledge.ui.theme.Mono,
                                        fontSize = Tokens.instrument,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                        color = Tokens.touching
                                    )
                                )
                            } else {
                                Text(
                                    line,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (i == 1) Tokens.resting else Tokens.quiet
                                )
                            }
                        }
                    }
                }
            }
            if (drawing) {
                val corners = project.rooms.firstOrNull { it.id == drawingId }?.outline?.size ?: 0
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(10.dp),
                    color = Ink.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        tr(
                            "$corners نقطة · دوس على الأرض تحط نقطة، وعلى أي شكل تختاره",
                            "$corners corners · tap the floor to put one, tap a shape to select it"
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Mint
                    )
                }
            }
            if (full) {
                // Only three things stay on the model: the way back to the tools, the
                // shape's name, and the readout that is drawn just below.
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { full = false },
                    color = Ink.copy(alpha = 0.9f),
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
                val shownName = selRoom?.name?.takeIf { it.isNotBlank() }
                if (shownName != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                        color = Ink.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            shownName,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Mint
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (!full) {
            val open = panelOpen || drawing
            PanelHandle(
                open = open,
                onToggle = { panelOpen = !panelOpen },
                onPull = { up -> if (up) panelOpen = true else panelOpen = false }
            )
            if (open) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 330.dp).padding(horizontal = 12.dp)
        ) {
            if (drawing) {
                DrawingPanel(
                    corners = project.rooms.firstOrNull { it.id == drawingId }?.outline?.size ?: 0,
                    onUndo = onUndoPoint,
                    onDone = {
                        onFinishDraw()
                        tool = 0
                    }
                )
            } else if (selRoom != null) {
                SelectedPanel(
                    project = project,
                    room = selRoom,
                    isolated = isolated == selRoom.id,
                    hidden = hidden.contains(selRoom.id),
                    onUpdate = { onUpdateRoom(it) },
                    onDelete = {
                        onDeleteRoom(selRoom.id)
                        selected = null
                    },
                    onDuplicate = { onDuplicateRoom(selRoom.id) },
                    onIsolate = { isolated = if (isolated == selRoom.id) null else selRoom.id },
                    onHide = {
                        hidden = if (hidden.contains(selRoom.id)) hidden - selRoom.id else hidden + selRoom.id
                        if (hidden.contains(selRoom.id)) selected = null
                    },
                    onColor = { argb -> onSetColor(selRoom.id, argb) },
                    onParent = { pid -> onSetParent(selRoom.id, pid) },
                    onSurface = { sf -> onSetSurface(selRoom.id, sf) },
                    onOffset = { v -> onSetOffset(selRoom.id, v) },
                    onTurn = { d -> onTurn(selRoom.id, d) },
                    onFlip = { onFlip(selRoom.id) },
                    onOpen = { onOpenRoom(selRoom) },
                    onAddInside = { onAddInside(selRoom.id) },
                    onLock = { locked -> onLockShape(selRoom.id, locked) },
                    onNudge = { dx, dy -> onNudgeShape(selRoom.id, dx, dy) },
                    onMenu = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        menuFor = selRoom.id
                    },
                    onRepeatGrid = { rows, cols, gap -> onRepeatGrid(selRoom.id, rows, cols, gap) },
                    onRepeatEvenly = { count, span -> onRepeatEvenly(selRoom.id, count, span) },
                    onCombine = { subtract -> onCombine(selRoom.id, subtract) }
                )
            } else {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    if (templates.isNotEmpty()) {
                        Text(
                            tr("قوالبي", "My templates"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMid
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            templates.forEach { (id, name) ->
                                Pill(text = name, selected = false) { onInsertTemplate(id) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        tr("مفيش حاجة مختارة", "Nothing is selected"),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextHi
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(
                            "دوس على أي شكل في الصورة تشوف مقاساته وألوانه وتعدّلها أو تمسحها.",
                            "Tap any shape in the picture to see its sizes and colour, change it, or delete it."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                    if (hidden.isNotEmpty() || isolated != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (isolated != null) tr("شكل واحد باين", "One shape is showing")
                                else tr("${hidden.size} شكل مخفي", "${hidden.size} hidden"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Mint,
                                modifier = Modifier.weight(1f)
                            )
                            Pill(text = tr("ورّي الكل", "Show everything"), selected = false) {
                                isolated = null
                                hidden = emptySet()
                            }
                        }
                    }
                }
            }
        }
            } else {
                PanelPeek(
                    name = selRoom?.name?.takeIf { it.isNotBlank() },
                    hint = tr("اسحب لفوق تفتح الأدوات", "Pull up to open the tools")
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    val menuRoom = menuFor?.let { id -> project.rooms.firstOrNull { it.id == id } }
    if (menuRoom != null) {
        val idx = project.rooms.indexOfFirst { it.id == menuRoom.id }
        ShapeMenu(
            room = menuRoom,
            controls = ShapeControls(
                onNudge = { dx, dy -> if (idx >= 0) onNudgeShape(menuRoom.id, dx, dy) },
                onMoveTo = { x, y ->
                    onUpdateRoom(menuRoom.copy(xCm = x, yCm = y))
                },
                onResize = { l, w -> onUpdateRoom(menuRoom.copy(lengthCm = l, widthCm = w)) },
                onTurn = { d -> onTurn(menuRoom.id, d) }
            ),
            items = ShapeMenuBuilder.forPlan(
                room = menuRoom,
                hasParent = menuRoom.parentId != null,
                isOutline = menuRoom.shape == com.soultechnologies.souledge.core.ShapeKind.POLY ||
                    menuRoom.outline != null,
                onDuplicate = { onDuplicateRoom(menuRoom.id) },
                onDelete = {
                    onDeleteRoom(menuRoom.id)
                    selected = null
                },
                onEdit = { onOpenRoom(menuRoom) },
                onRename = { onOpenRoom(menuRoom) },
                onDetails = { onOpenRoom(menuRoom) },
                onNote = { onOpenRoom(menuRoom) },
                onLock = { onLockShape(menuRoom.id, !menuRoom.locked) },
                onFlip = { onFlip(menuRoom.id) },
                onSplitLength = { onOpenRoom(menuRoom) },
                onSplitWidth = { onOpenRoom(menuRoom) },
                onFront = { if (idx >= 0) onBringToFront(idx) },
                onNest = { if (idx >= 0) onNestInside(idx) },
                onUnnest = { onSetParent(menuRoom.id, null) },
                onCorners = { onOpenRoom(menuRoom) }
            ),
            onClose = { menuFor = null }
        )
    }
}

/**
 * The strip that opens the tool panel. It is the whole bottom of the screen when the
 * panel is shut, and the first thing a finger finds when it wants the tools.
 */
@Composable
private fun PanelHandle(open: Boolean, onToggle: () -> Unit, onPull: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .pointerInput(open) {
                detectVerticalDragGestures { _, dy ->
                    if (dy < -6f) onPull(true) else if (dy > 6f) onPull(false)
                }
            }
            .clickable { onToggle() }
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(width = 46.dp, height = 5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Tokens.quiet.copy(alpha = 0.55f))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (open) tr("اسحب لتحت", "Pull down") else tr("اسحب لفوق للأدوات", "Pull up for the tools"),
            style = MaterialTheme.typography.labelSmall,
            color = Tokens.quiet
        )
    }
}

/** What is left of the panel when it is shut: the shape he picked, and how to open it. */
@Composable
private fun PanelPeek(name: String?, hint: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            name ?: tr("مفيش حاجة مختارة", "Nothing is selected"),
            style = MaterialTheme.typography.titleSmall,
            color = TextHi,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        Text(hint, style = MaterialTheme.typography.labelSmall, color = Tokens.quiet)
    }
}

@Composable
private fun DrawingPanel(corners: Int, onUndo: () -> Unit, onDone: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Surface1, RoundedCornerShape(18.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            tr("$corners نقطة", "$corners corners"),
            style = MaterialTheme.typography.titleSmall,
            color = TextHi,
            modifier = Modifier.weight(1f)
        )
        Pill(text = tr("امسح آخر نقطة", "Undo a corner"), selected = false) { onUndo() }
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onDone() },
            color = Mint,
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                tr("خلصت", "Done"),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF07130C)
            )
        }
    }
}

/**
 * He says the size in his own words, the app shows what it understood, and only then
 * does a shape exist. A sentence it cannot read safely draws nothing and says why.
 */
@Composable
private fun SpokenShapeSheet(onClose: () -> Unit, onDraw: (Room) -> Unit) {
    var text by remember { mutableStateOf("") }
    var out by remember { mutableStateOf<com.soultechnologies.souledge.core.SpokenShape.Understood?>(null) }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable { onClose() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            color = Surface1,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    tr("قول المقاس", "Say the size"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "اكتب زي ما بتتكلم: حيطة تلات متر، سقف ٤ في ٣، دايرة قطرها مترين.",
                        "Write it the way you say it: a wall three metres, a ceiling 4 by 3, a circle two metres across."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(10.dp))
                TextFieldRow(
                    label = tr("الكلام", "The words"),
                    value = text,
                    placeholder = tr("حيطة تلات متر", "a wall three metres"),
                    onChange = { text = it; out = null }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(text = tr("فهم", "Read it"), selected = false) {
                        out = com.soultechnologies.souledge.core.SpokenShape.read(text)
                    }
                    val understood = out
                    if (understood?.room != null) {
                        Pill(text = tr("ارسمه", "Draw it"), selected = true) { onDraw(understood.room) }
                    }
                    Pill(text = tr("إلغاء", "Cancel"), selected = false) { onClose() }
                }
                val shown = out
                if (shown != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (LocalLang.current == Lang.AR) shown.lineAr else shown.lineEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (shown.refused) Warn else Mint
                    )
                }
            }
        }
    }
}

/** Everything about the shape he tapped, in one place. */
@Composable
private fun SelectedPanel(
    project: Project,
    room: Room,
    isolated: Boolean,
    hidden: Boolean,
    onUpdate: (Room) -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onIsolate: () -> Unit,
    onHide: () -> Unit,
    onColor: (Int?) -> Unit,
    onParent: (String?) -> Unit,
    onOpen: () -> Unit,
    onAddInside: () -> Unit,
    onLock: (Boolean) -> Unit,
    onNudge: (Int, Int) -> Unit,
    onSurface: (com.soultechnologies.souledge.core.Surface) -> Unit,
    onOffset: (Int) -> Unit,
    onTurn: (Int) -> Unit,
    onFlip: () -> Unit,
    onMenu: () -> Unit = {},
    onRepeatGrid: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onRepeatEvenly: (Int, Int) -> Unit = { _, _ -> },
    onCombine: (Boolean) -> Unit = {}
) {
    val index = project.rooms.indexOfFirst { it.id == room.id }
    var rows by remember { mutableIntStateOf(1) }
    var cols by remember { mutableIntStateOf(3) }
    var gap by remember { mutableIntStateOf(20) }
    var spread by remember { mutableIntStateOf(4) }
    var span by remember { mutableIntStateOf(400) }
    val name = room.name.ifBlank { typeName(room.type) }
    val area = Calc.netArea(room, project.rooms)
    Column(
        Modifier.fillMaxWidth().background(Surface1, RoundedCornerShape(18.dp))
            .padding(12.dp).verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = TextHi, modifier = Modifier.weight(1f))
            Text(
                Fmt.n1(area) + " م²",
                style = MaterialTheme.typography.labelMedium,
                color = Mint
            )
        }
        // How far this shape sits from the nearest other one. Read from the two
        // outlines, so it is the real gap between them and not a guess from the boxes.
        val nearest = project.rooms.filter { it.id != room.id }.minByOrNull { other ->
            com.soultechnologies.souledge.core.ShapeOps.distance(
                com.soultechnologies.souledge.core.Shapes.outline(room),
                com.soultechnologies.souledge.core.Shapes.outline(other)
            )
        }
        if (nearest != null) {
            val gap = com.soultechnologies.souledge.core.ShapeOps.distance(
                com.soultechnologies.souledge.core.Shapes.outline(room),
                com.soultechnologies.souledge.core.Shapes.outline(nearest)
            )
            Text(
                tr(
                    "أقرب شكل على بُعد " + Fmt.n1(gap) + " سم",
                    "Nearest shape is " + Fmt.n1(gap) + " cm away"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = Tokens.quiet
            )
        }
        Spacer(Modifier.height(8.dp))
        // Actions first: what he does to the whole object.
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionChip(tr("كل حاجة", "Everything"), Mint, onMenu)
            ActionChip(tr("نسخة", "Duplicate"), Mint, onDuplicate)
            ActionChip(if (hidden) tr("رجّعه", "Show it") else tr("شيله", "Hide it"), TextHi, onHide)
            ActionChip(if (isolated) tr("ورّي الكل", "Show all") else tr("لوحده", "Alone"), TextHi, onIsolate)
            ActionChip(tr("افتحه", "Open it"), TextHi, onOpen)
            ActionChip(tr("+ جوّه ده", "+ Inside this"), Mint, onAddInside)
            ActionChip(
                if (room.locked) tr("مقفول · افتحه", "Locked - unlock") else tr("اقفله", "Lock it"),
                if (room.locked) Warn else TextHi,
                { onLock(!room.locked) }
            )
            ActionChip(tr("ضُمّه للي تحته", "Join what it sits on"), Mint) { onCombine(false) }
            ActionChip(tr("اطرح اللي تحته", "Subtract what it sits on"), TextHi) { onCombine(true) }
            ActionChip(tr("امسح", "Delete"), Bad, onDelete)
        }
        Spacer(Modifier.height(10.dp))
        // Repeat: a row of spots or a grid of light openings, in one action, with the
        // spacing his. The copies are normal shapes he can edit one by one.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumField(tr("صفوف", "Rows"), rows, "", Modifier.weight(1f)) { rows = it.coerceIn(1, 20) }
            NumField(tr("أعمدة", "Cols"), cols, "", Modifier.weight(1f)) { cols = it.coerceIn(1, 20) }
            NumField(tr("المسافة", "Gap"), gap, "سم", Modifier.weight(1f)) { gap = it.coerceIn(0, 500) }
            ActionChip(tr("كرر", "Repeat"), Mint) { onRepeatGrid(rows, cols, gap) }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumField(tr("عدد", "Count"), spread, "", Modifier.weight(1f)) { spread = it.coerceIn(2, 20) }
            NumField(tr("على مسافة", "Across"), span, "سم", Modifier.weight(1f)) { span = it.coerceIn(10, 2000) }
            ActionChip(tr("وزّع بالتساوي", "Spread evenly"), TextHi) { onRepeatEvenly(spread, span) }
        }
        Spacer(Modifier.height(10.dp))
        // Sizes: his numbers, typed or nudged.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(tr("الطول", "Length"), room.lengthCm, "سم", Modifier.weight(1f)) {
                onUpdate(room.copy(lengthCm = it.coerceAtLeast(10)))
            }
            NumField(tr("العرض", "Width"), room.widthCm, "سم", Modifier.weight(1f)) {
                onUpdate(room.copy(widthCm = it.coerceAtLeast(10)))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(tr("الارتفاع", "Height"), room.heightCm, "سم", Modifier.weight(1f)) {
                onUpdate(room.copy(heightCm = it.coerceAtLeast(10)))
            }
            NumField(tr("النزول", "Drop"), room.dropCm, "سم", Modifier.weight(1f)) {
                onUpdate(room.copy(dropCm = it.coerceAtLeast(1)))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ActionChip(tr("كبّر", "Bigger"), TextHi) {
                onUpdate(room.copy(lengthCm = room.lengthCm + 10, widthCm = room.widthCm + 10))
            }
            ActionChip(tr("صغّر", "Smaller"), TextHi) {
                onUpdate(room.copy(lengthCm = (room.lengthCm - 10).coerceAtLeast(10), widthCm = (room.widthCm - 10).coerceAtLeast(10)))
            }
            ActionChip(tr("أطول", "Longer"), TextHi) { onUpdate(room.copy(lengthCm = room.lengthCm + 10)) }
            ActionChip(tr("أقصر", "Shorter"), TextHi) { onUpdate(room.copy(lengthCm = (room.lengthCm - 10).coerceAtLeast(10))) }
            ActionChip(tr("أوسع", "Wider"), TextHi) { onUpdate(room.copy(widthCm = room.widthCm + 10)) }
            ActionChip(tr("أضيق", "Narrower"), TextHi) { onUpdate(room.copy(widthCm = (room.widthCm - 10).coerceAtLeast(10))) }
            ActionChip(tr("ارفع", "Raise"), TextHi) { onUpdate(room.copy(heightCm = room.heightCm + 10)) }
            ActionChip(tr("١ سم", "1 cm"), TextHi) { onNudge(1, 0) }
            ActionChip(tr("اوطى", "Lower"), TextHi) { onUpdate(room.copy(heightCm = (room.heightCm - 10).coerceAtLeast(10))) }
        }
        Spacer(Modifier.height(10.dp))
        // Where it sits, and which way it faces: his choice, per shape.
        Text(tr("مكانه", "Where it sits"), style = MaterialTheme.typography.labelSmall, color = TextLow)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val onFloor = room.surface == com.soultechnologies.souledge.core.Surface.FLOOR
            val onCeiling = room.surface == com.soultechnologies.souledge.core.Surface.CEILING
            val onWall = room.surface == com.soultechnologies.souledge.core.Surface.WALL
            Pill(text = tr("على الأرض", "On the floor"), selected = onFloor) {
                onSurface(com.soultechnologies.souledge.core.Surface.FLOOR)
            }
            Pill(text = tr("على السقف", "On the ceiling"), selected = onCeiling) {
                onSurface(com.soultechnologies.souledge.core.Surface.CEILING)
            }
            Pill(text = tr("على حيطة", "On a wall"), selected = onWall) {
                onSurface(com.soultechnologies.souledge.core.Surface.WALL)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(
                tr("بعده عن السطح", "Its offset from that surface"),
                room.offsetCm,
                "سم",
                Modifier.weight(1f),
                hint = tr("رقمك أنت، ومش بيتحسب لوحده", "Your number, never recomputed")
            ) { v -> onOffset(v) }
            Column(Modifier.weight(1f)) {
                Text(tr("لف واقلب", "Turn and flip"), style = MaterialTheme.typography.labelMedium, color = TextMid)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionChip(tr("لف ٩٠°", "Turn 90°"), TextHi) { onTurn(90) }
                    ActionChip(tr("اقلب", "Flip"), TextHi) { onFlip() }
                }
            }
        }
        if (room.rotDeg != 0 || room.flip) {
            Spacer(Modifier.height(4.dp))
            Text(
                tr(
                    "ملفوف ${room.rotDeg}°" + if (room.flip) " ومقلوب" else "",
                    "turned ${room.rotDeg}°" + if (room.flip) " and flipped" else ""
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
        }
        Spacer(Modifier.height(10.dp))
        // Colour, for everything.
        Text(tr("اللون", "Colour"), style = MaterialTheme.typography.labelSmall, color = TextLow)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Palette.forEach { c ->
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(c)
                        .clickable { onColor(c.toArgb()) }
                )
            }
            ActionChip(tr("لون نوعه", "Its kind's colour"), TextHi) { onColor(null) }
        }
        Spacer(Modifier.height(10.dp))
        // What it sits inside.
        Text(tr("جوّه", "Inside"), style = MaterialTheme.typography.labelSmall, color = TextLow)
        Spacer(Modifier.height(6.dp))
        val holders = project.rooms.filter { it.id != room.id && Layout.inside(room, it) }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(text = tr("بره", "Outside"), selected = room.parentId == null) { onParent(null) }
            holders.forEach { h ->
                Pill(
                    text = h.name.ifBlank { typeName(h.type) },
                    selected = room.parentId == h.id
                ) { onParent(h.id) }
            }
        }
        if (holders.isEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                tr(
                    "لو حطيت الشكل جوّه شكل تاني، هتلاقيه هنا.",
                    "When this shape sits inside another one, it shows here."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
        }
        if (room.parentId != null) {
            Spacer(Modifier.height(8.dp))
            ActionChip(
                if (room.deductFromParent) tr("بيتخصم من اللي جوّه", "Deducted from the parent")
                else tr("بيتحسب لوحده", "Counted on its own"),
                Warn
            ) { onUpdate(room.copy(deductFromParent = !room.deductFromParent)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            tr("رقم الشكل: $index", "Shape number: $index"),
            style = MaterialTheme.typography.labelSmall,
            color = TextLow
        )
    }
}

@Composable
private fun ActionChip(text: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(Tokens.rMd).clickable { onClick() },
        color = Tokens.s2,
        shape = Tokens.rMd,
        border = androidx.compose.foundation.BorderStroke(Tokens.hair, Tokens.line)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = Tokens.x3, vertical = Tokens.x2 + 1.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

/** The colours he can paint any shape with. */
private val Palette = listOf(
    Color(0xFF5CE39B),
    Color(0xFF4FC3F7),
    Color(0xFFFFC107),
    Color(0xFFB388FF),
    Color(0xFFFF8A80),
    Color(0xFF9E9E9E),
    Color(0xFF26C6DA),
    Color(0xFFF06292)
)

/**
 * The numbers he reads while his finger is down. They come from the same geometry the
 * takeoff uses, so what he sees is what he gets: the true sizes of the shape he is
 * moving, the distance his finger has travelled, and the angle of that travel.
 */
@Composable
internal fun buildReadout(
    room: Room?,
    movedX: Double,
    movedY: Double,
    dragging: Boolean,
    drawing: Boolean
): List<String>? {
    if (room == null) return null
    val outline = com.soultechnologies.souledge.core.Shapes.outline(room)
    if (outline.isEmpty()) return null
    val w = outline.maxOf { it.xCm }
    val h = outline.maxOf { it.yCm }
    val lines = ArrayList<String>(3)
    lines.add(Fmt.n0(w) + " × " + Fmt.n0(h) + " سم · " + Fmt.n1(Calc.area(room)) + " م²")
    if (dragging) {
        lines.add(
            tr(
                "تحرّك " + Readout.movedValue(movedX, movedY) + " سم",
                "moved " + Readout.movedValue(movedX, movedY) + " cm"
            )
        )
        lines.add(
            tr(
                "الزاوية " + Readout.angleValue(movedX, movedY) + "°",
                "angle " + Readout.angleValue(movedX, movedY) + "°"
            )
        )
    } else if (drawing) {
        val pts = room.outline
        if (pts != null && pts.size >= 2) {
            val a = pts[pts.size - 2]
            val b = pts[pts.size - 1]
            val len = Math.hypot(b.xCm - a.xCm, b.yCm - a.yCm)
            val ang = Math.toDegrees(Math.atan2(b.yCm - a.yCm, b.xCm - a.xCm))
            lines.add(tr("آخر ضلع " + Fmt.n0(len) + " سم", "last side " + Fmt.n0(len) + " cm"))
            lines.add(tr("بزاوية " + Fmt.n0(ang) + "°", "at " + Fmt.n0(ang) + "°"))
        }
    } else {
        lines.add(tr("اسحب الشكل بصباعك، والأرقام بتتحرك معاك", "Drag the shape; the numbers move with you"))
    }
    return lines
}
