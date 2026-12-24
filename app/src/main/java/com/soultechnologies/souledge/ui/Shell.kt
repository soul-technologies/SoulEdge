package com.soultechnologies.souledge.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.Dest
import com.soultechnologies.souledge.core.Guide
import com.soultechnologies.souledge.core.GuideMilestone
import com.soultechnologies.souledge.ui.theme.Ink

/** Navigation shell: one back stack, RTL when the language is Arabic. */
@Composable
fun SoulEdgeShell(
    state: AppState,
    shot: String? = null,
    startRoom: Int = -1,
    autoSheet: Boolean = false
) {
    // The screenshot build shows the picture the quote button makes, on its own.
    if (shot == "snapshot") {
        SnapshotProof(state)
        return
    }

    val initial: Dest = when {
        shot == null -> Dest.Home
        startRoom >= 0 -> Dest.Room(startRoom)
        shot == "project" || shot == "warnings" -> Dest.Project
        shot == "prices" || shot == "custommat" -> Dest.Prices
        shot == "draw" -> Dest.Draw
        shot == "quote" -> Dest.Quote
        shot == "editor" || shot == "nested" || shot == "nestedoff" || shot == "grid" ||
            shot == "history" || shot == "columns" || shot == "photo" || shot == "scale" ||
            shot == "shapes" || shot == "editorfull" || shot == "menu" -> Dest.Editor
        shot == "projects" -> Dest.Projects
        shot == "templates" -> Dest.Templates
        shot == "photoview" -> Dest.PhotoView
        shot == "cutting" -> Dest.Cutting
        shot == "client" -> Dest.Client
        shot == "3d" || shot == "3d2" || shot == "nest3d" || shot == "3dsel" ||
            shot == "draw3d" || shot == "3ddrag" || shot == "3dfull" || shot == "menu3d" ||
            shot == "3dempty" || shot == "3dlate" || shot == "3dbelow" -> Dest.ThreeD
        shot == "about" -> Dest.About
        shot == "diag" || shot == "diagsample" -> Dest.Diagnostics
        else -> Dest.Home
    }
    var dest by remember { mutableStateOf(initial) }
    var stack by remember { mutableStateOf(listOf<Dest>()) }
    var drawRoom by remember { mutableStateOf(0) }
    var cuttingRoom by remember { mutableIntStateOf(0) }

    // The guide: the phone's own Arabic voice, the step in front of him, and the
    // "show me" overlay for the screen he is standing on.
    val context = androidx.compose.ui.platform.LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.close() } }
    var learning by remember { mutableStateOf(shot == "learn") }
    val guideStepNow = state.guideStep
    LaunchedEffect(state.guideOn, guideStepNow?.milestone, state.guideSound, state.lang) {
        // Speaking is one background thread's job; this effect only asks for it.
        if (state.guideOn && state.guideSound && guideStepNow != null) {
            speaker.say(if (state.lang == Lang.AR) guideStepNow.ar else guideStepNow.en)
        }
    }
    val learnKey = when (dest) {
        Dest.Home -> "home"
        Dest.Projects -> "projects"
        Dest.Templates -> "templates"
        Dest.PhotoView -> "photoview"
        Dest.Editor -> "editor"
        Dest.Cutting -> "cutting"
        Dest.Client -> "client"
        Dest.ThreeD -> "threed"
        is Dest.Room -> "room"
        Dest.Draw -> "draw"
        Dest.Project -> "project"
        Dest.Quote -> "quote"
        Dest.Prices -> "prices"
        Dest.About -> "about"
        Dest.Diagnostics -> "about"
    }

    fun go(d: Dest) {
        stack = stack + dest
        dest = d
    }

    fun back() {
        dest = stack.lastOrNull() ?: Dest.Home
        stack = stack.dropLast(1)
    }

    BackHandler(enabled = dest != Dest.Home) { back() }

    // If the app freezes, «آخر عطل» should say where.
    LaunchedEffect(dest) {
        com.soultechnologies.souledge.data.LastFault.setWhere(
            when (dest) {
                Dest.Home -> "الرئيسية"
                is Dest.Room -> "صفحة الشكل"
                Dest.Editor -> "الرسمة 2D"
                Dest.ThreeD -> "محرر 3D"
                Dest.Project -> "المشروع"
                Dest.Prices -> "الأسعار"
                Dest.Quote -> "العرض"
                Dest.Draw -> "الرسم بالإيد"
                Dest.Projects -> "الشغل المحفوظ"
                Dest.Templates -> "القوالب"
                Dest.Cutting -> "القص"
                Dest.Client -> "بيانات العميل"
                Dest.PhotoView -> "الخطة على الصورة"
                Dest.About -> "عن التطبيق"
                Dest.Diagnostics -> "آخر عطل"
            }
        )
    }

    val dir = if (state.lang == Lang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Site mode: everything on the screen grows, because a phone in the sun is held
    // further away and looked at through gloves.
    val base = androidx.compose.ui.platform.LocalDensity.current
    val scaled = if (state.siteMode) {
        androidx.compose.ui.unit.Density(base.density * 1.18f, base.fontScale * 1.18f)
    } else base

    // Site mode also lifts the contrast of everything drawn: a phone in the sun washes
    // out the greys first, so the whole screen is pushed apart around the middle.
    val contrast: androidx.compose.ui.graphics.RenderEffect? = remember(state.siteMode) {
        if (!state.siteMode || android.os.Build.VERSION.SDK_INT < 31) {
            null
        } else {
            val c = 1.35f
            val t = (-0.5f * c + 0.5f) * 255f
            val matrix = android.graphics.ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            android.graphics.RenderEffect
                .createColorFilterEffect(android.graphics.ColorMatrixColorFilter(matrix))
                .asComposeRenderEffect()
        }
    }

    CompositionLocalProvider(
        LocalLang provides state.lang,
        LocalLayoutDirection provides dir,
        androidx.compose.ui.platform.LocalDensity provides scaled
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxSize()
                .background(Ink)
                .graphicsLayer { renderEffect = contrast }
        ) {
            // The guide takes a strip of its own at the top and the screen moves down
            // under it, so a step line can never sit on top of the button it asks for.
            androidx.compose.foundation.layout.Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = if (state.guideOn) 96.dp else 0.dp)
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalLearn provides { learning = true }
                ) {
            when (val d = dest) {
                Dest.Home -> HomeScreen(
                    state = state,
                    onNewProject = {
                        state.newProject()
                        go(Dest.Room(0))
                    },
                    onOpenProject = { p ->
                        state.openProject(p)
                        go(Dest.Editor)
                    },
                    onProjects = { go(Dest.Projects) },
                    onPrices = { go(Dest.Prices) },
                    onAbout = { go(Dest.About) },
                    onTemplates = { go(Dest.Templates) }
                )
                Dest.Projects -> ProjectsScreen(
                    state = state,
                    onBack = { back() },
                    onOpen = { p ->
                        state.openProject(p)
                        go(Dest.Editor)
                    },
                    onNew = {
                        state.newProject()
                        go(Dest.Editor)
                    }
                )
                Dest.Templates -> TemplatesScreen(
                    state = state,
                    onBack = { back() },
                    onStarted = { go(Dest.Editor) }
                )
                Dest.PhotoView -> PhotoViewScreen(
                    state = state,
                    onBack = { back() },
                    onDraw = { go(Dest.Draw) }
                )
                Dest.Editor -> EditorScreen(
                    state = state,
                    onBack = { back() },
                    onEditShape = { go(Dest.Room(it)) },
                    onQuantities = { go(Dest.Project) },
                    onQuote = { go(Dest.Quote) },
                    onThreeD = {
                        state.markGuide(GuideMilestone.THREE_D)
                        go(Dest.ThreeD)
                    },
                    onPhotoView = { go(Dest.PhotoView) },
                    onCutting = { i ->
                        cuttingRoom = i
                        go(Dest.Cutting)
                    },
                    onDeleted = {
                        state.working = null
                        stack = emptyList()
                        dest = Dest.Projects
                    },
                    startFull = shot == "editorfull",
                    startMenu = shot == "menu",
                    selectFirst = shot == "editor" || shot == "menu" || shot == "nested" || shot == "nestedoff" ||
                        shot == "columns" || shot == "grid" || shot == "history" || shot == "photo" ||
                        shot == "scale" || shot == "shapesroom" || shot == "details"
                )
                Dest.Cutting -> CuttingScreen(
                    state = state,
                    startIndex = cuttingRoom,
                    onBack = { back() }
                )
                Dest.Client -> ClientScreen(state = state, onBack = { back() })
                Dest.ThreeD -> ThreeDEditorScreen(
                    project = state.working ?: com.soultechnologies.souledge.core.Project(
                        id = "empty",
                        name = ""
                    ),
                    onBack = { back() },
                    initialSelected = if (shot == "3dsel" || shot == "3ddrag" || shot == "3dfull") state.working?.rooms?.firstOrNull()?.id else null,
                    drawingId = state.drawRoomId,
                    demoDrag = shot == "3ddrag" || shot == "3dfull",
                    startFull = shot == "3dfull",
                    startMenu = shot == "menu3d",
                    onStartDraw = { t, parent -> state.startDraw3D(t, parent) },
                    onAddPoint = { p -> state.addDrawPoint(p.xCm, p.yCm) },
                    onUndoPoint = { state.undoDrawPoint() },
                    onFinishDraw = { state.finishDraw3D() },
                    onUpdateRoom = { room ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == room.id } ?: -1
                        if (i >= 0) state.updateRoom(i, room)
                    },
                    onDeleteRoom = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.removeRoom(i)
                    },
                    onDuplicateRoom = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.duplicateRoom(i)
                    },
                    onRepeatGrid = { id, r, c, g ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.repeatGrid(i, r, c, g, g)
                    },
                    onRepeatEvenly = { id, count, span ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.repeatEvenly(i, count, span)
                    },
                    onCombine = { id, subtract ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.combineWithNeighbour(i, subtract)
                    },
                    note = if (state.lang == Lang.AR) state.noteAr else state.noteEn,
                    templates = state.shapeTemplates.map { it.id to it.name },
                    onInsertTemplate = { id -> state.insertShapeTemplate(id) },
                    onSpokenRoom = { room -> state.addSpokenRoom(room) },
                    onAddShape = { t -> state.addRoom(t) },
                    onSetColor = { id, argb ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.setColor(i, argb)
                    },
                    onSetParent = { id, pid ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.setParent(i, pid)
                    },
                    onOpenRoom = { room ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == room.id } ?: -1
                        if (i >= 0) go(Dest.Room(i))
                    },
                    onMoveRoom = { id, dx, dy ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.moveRoomLive(i, dx, dy)
                    },
                    onMoveEnd = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.persistMoved(i)
                    },
                    onSetScale = { d -> state.setScaleDenominator(d) },
                    onPullCorner = { id, corner, at ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.pullCorner(i, corner, at)
                    },
                    onBendSide = { id, side, delta ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.bendSide(i, side, delta)
                    },
                    onLockShape = { id, locked ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.setLocked(i, locked)
                    },
                    onNudgeShape = { id, dx, dy ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.nudge(i, dx, dy)
                    },
                    onEditEnd = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.persistMoved(i, "تعديل", "Edit a shape")
                    },
                    onSetSurface = { id, sf ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.setSurface(i, sf)
                    },
                    onSetOffset = { id, v ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.setOffset(i, v)
                    },
                    onTurn = { id, d ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.turn(i, d)
                    },
                    onFlip = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.flip(i)
                    },
                    onAddInside = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.addRoomInside(i, com.soultechnologies.souledge.core.WorkType.FLAT_CEILING)
                    },
                    onBringToFront = { i -> state.moveToFront(i) },
                    onNestInside = { i -> state.autoParent(i) }
                )
                is Dest.Room -> RoomScreen(
                    state = state,
                    index = d.index,
                    onBack = { back() },
                    onProject = { go(Dest.Project) },
                    onDraw = {
                        drawRoom = d.index
                        go(Dest.Draw)
                    },
                    autoSheet = autoSheet,
                    slowMotion = shot == "motion"
                )
                Dest.Draw -> DrawScreen(
                    photoPath = state.working?.backdrop?.path,
                    demo = shot == "draw",
                    onCancel = { back() },
                    onDone = { poly ->
                        val project = state.working
                        val room = project?.rooms?.getOrNull(drawRoom)
                        if (project != null && room != null) {
                            val w = poly.maxOf { it.xCm }
                            val h = poly.maxOf { it.yCm }
                            state.updateRoom(
                                drawRoom,
                                room.copy(
                                    outline = poly,
                                    lengthCm = Math.round(w).toInt(),
                                    widthCm = Math.round(h).toInt()
                                )
                            )
                        }
                        if (poly.size >= 3) state.markGuide(GuideMilestone.ROOM_BY_HAND)
                        back()
                    }
                )
                Dest.Templates -> TemplatesScreen(
                    state = state,
                    onBack = { back() },
                    onStarted = { go(Dest.Editor) }
                )
                Dest.Editor -> EditorScreen(
                    state = state,
                    onBack = { back() },
                    onEditShape = { go(Dest.Room(it)) },
                    onQuantities = { go(Dest.Project) },
                    onQuote = { go(Dest.Quote) },
                    onThreeD = { go(Dest.ThreeD) },
                    onPhotoView = { go(Dest.PhotoView) },
                    onCutting = { i ->
                        cuttingRoom = i
                        go(Dest.Cutting)
                    },
                    onDeleted = {
                        state.working = null
                        stack = emptyList()
                        dest = Dest.Projects
                    },
                    selectFirst = shot == "editor" || shot == "nested" || shot == "nestedoff" ||
                        shot == "columns" || shot == "grid" || shot == "history" || shot == "photo" ||
                        shot == "scale" || shot == "shapesroom" || shot == "details"
                )
                Dest.Cutting -> CuttingScreen(
                    state = state,
                    startIndex = cuttingRoom,
                    onBack = { back() }
                )
                Dest.Client -> ClientScreen(state = state, onBack = { back() })
                Dest.ThreeD -> ThreeDEditorScreen(
                    project = state.working ?: com.soultechnologies.souledge.core.Project(
                        id = "empty",
                        name = ""
                    ),
                    onBack = { back() },
                    initialSelected = if (shot == "3dsel") state.working?.rooms?.firstOrNull()?.id else null,
                    drawingId = state.drawRoomId,
                    demoDrag = shot == "3ddrag",
                    onStartDraw = { t, parent -> state.startDraw3D(t, parent) },
                    onAddPoint = { p -> state.addDrawPoint(p.xCm, p.yCm) },
                    onUndoPoint = { state.undoDrawPoint() },
                    onFinishDraw = { state.finishDraw3D() },
                    onUpdateRoom = { room ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == room.id } ?: -1
                        if (i >= 0) state.updateRoom(i, room)
                    },
                    onDeleteRoom = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.removeRoom(i)
                    },
                    onDuplicateRoom = { id ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.duplicateRoom(i)
                    },
                    onRepeatGrid = { id, r, c, g ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.repeatGrid(i, r, c, g, g)
                    },
                    onRepeatEvenly = { id, count, span ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.repeatEvenly(i, count, span)
                    },
                    onCombine = { id, subtract ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.combineWithNeighbour(i, subtract)
                    },
                    note = if (state.lang == Lang.AR) state.noteAr else state.noteEn,
                    templates = state.shapeTemplates.map { it.id to it.name },
                    onInsertTemplate = { id -> state.insertShapeTemplate(id) },
                    onSpokenRoom = { room -> state.addSpokenRoom(room) },
                    onAddShape = { t -> state.addRoom(t) },
                    onSetColor = { id, argb ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.setColor(i, argb)
                    },
                    onSetParent = { id, pid ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == id } ?: -1
                        if (i >= 0) state.setParent(i, pid)
                    },
                    onOpenRoom = { room ->
                        val i = state.working?.rooms?.indexOfFirst { it.id == room.id } ?: -1
                        if (i >= 0) go(Dest.Room(i))
                    }
                )
                is Dest.Room -> RoomScreen(
                    state = state,
                    index = d.index,
                    onBack = { back() },
                    onProject = { go(Dest.Project) },
                    onDraw = {
                        drawRoom = d.index
                        go(Dest.Draw)
                    },
                    autoSheet = autoSheet,
                    slowMotion = shot == "motion"
                )
                Dest.Draw -> DrawScreen(
                    photoPath = state.working?.backdrop?.path,
                    demo = shot == "draw",
                    onCancel = { back() },
                    onDone = { poly ->
                        val project = state.working
                        val room = project?.rooms?.getOrNull(drawRoom)
                        if (project != null && room != null) {
                            val w = poly.maxOf { it.xCm }
                            val h = poly.maxOf { it.yCm }
                            state.updateRoom(
                                drawRoom,
                                room.copy(
                                    outline = poly,
                                    lengthCm = Math.round(w).toInt(),
                                    widthCm = Math.round(h).toInt()
                                )
                            )
                        }
                        back()
                    }
                )
                Dest.Project -> ProjectScreen(
                    state = state,
                    onBack = { back() },
                    onOpenRoom = { go(Dest.Room(it)) },
                    onQuote = { go(Dest.Quote) },
                    onThreeD = {
                        state.markGuide(GuideMilestone.THREE_D)
                        go(Dest.ThreeD)
                    },
                    onEditor = { go(Dest.Editor) },
                    onClient = { go(Dest.Client) },
                    onCutting = {
                        cuttingRoom = 0
                        go(Dest.Cutting)
                    }
                )
                Dest.Quote -> QuoteScreen(state = state, onBack = { back() }, onClient = { go(Dest.Client) })
                Dest.Prices -> PricesScreen(state = state, onBack = { back() })
                Dest.About -> AboutScreen(
                    state = state,
                    onBack = { back() },
                    onDiagnostics = { go(Dest.Diagnostics) }
                )
                Dest.Diagnostics -> DiagnosticsScreen(state = state, onBack = { back() })
            }
                }
            }
            if (state.guideOn) {
                GuideStrip(
                    modifier = Modifier.align(Alignment.TopCenter),
                    step = guideStepNow,
                    number = state.guideNumber,
                    total = Guide.steps.size,
                    onStop = { state.stopGuide() },
                    onLearn = { learning = true }
                )
            }
            if (learning) {
                LearnOverlay(
                    beats = Guide.learn(learnKey),
                    onClose = { learning = false }
                )
            }
        }
    }
}
