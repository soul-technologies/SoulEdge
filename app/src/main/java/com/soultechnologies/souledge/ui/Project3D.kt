package com.soultechnologies.souledge.ui

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.Surface as Placement
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The project lifted into 3D: every ceiling flat at its own height, every wall
 * and partition standing up. It is a view, not an editor - a finger turns it.
 *
 * Nothing here computes a quantity. It draws the shapes the editor holds, with
 * their real lengths, widths and heights.
 */
@Composable
fun Project3DView(
    project: Project,
    modifier: Modifier = Modifier,
    initialYaw: Float = 40f,
    initialPitch: Float = 28f,
    resetKey: Int = 0,
    /** The shapes he wants on screen. Null is all of them. */
    visible: Set<String>? = null,
    /** Called with the shape under his finger, or null when he taps empty space. */
    onPick: (String?) -> Unit = {},
    /** A finger held on a shape, without moving: he wants everything about it. */
    onLongPressShape: (String) -> Unit = {},
    /** True while he is drawing in 3D: a tap lands on the floor instead of picking. */
    drawMode: Boolean = false,
    /** The plane he draws on: the floor, or the ceiling he chose, in cm. */
    drawPlaneZ: Float = 0f,
    /** True when dragging should move the selected shape along the ground. */
    moveMode: Boolean = false,
    /** Called with the distance to move the shape, in centimetres, every frame. */
    onMoveBy: (Double, Double) -> Unit = { _, _ -> },
    /** Called when his finger lifts. */
    onMoveEnd: () -> Unit = {},
    /** The grips on the selected shape, in plan centimetres, so he can pull a corner. */
    grips: List<Pt> = emptyList(),
    /** A corner is being pulled: its index, and where on the plan it now sits. */
    onCornerDrag: (Int, Pt) -> Unit = { _, _ -> },
    /** True while the 45° rule is holding the corner he is placing on the diagonal. */
    onAngleLock: (Boolean) -> Unit = {},
    /** A side is being bent with two fingers: its index, and how far it bows. */
    onBend: (Int, Double) -> Unit = { _, _ -> },
    /** Called when a corner pull or a bend ends. */
    onEditEnd: () -> Unit = {},
    /** The last corner of the shape being drawn, so the next one can be squared. */
    lastCorner: Pt? = null,
    /** Called with the point where his finger met the floor, in plan centimetres. */
    onGround: (Pt) -> Unit = {}
) {
    val renderer = remember { SceneRenderer() }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scene = remember { androidx.compose.runtime.mutableStateOf<Scene?>(null) }
    val pickState = rememberUpdatedState(onPick)
    val longPressState = rememberUpdatedState(onLongPressShape)
    val groundState = rememberUpdatedState(onGround)
    val drawState = rememberUpdatedState(drawMode)
    val planeState = rememberUpdatedState(drawPlaneZ)
    val moveState = rememberUpdatedState(moveMode)
    val moveByState = rememberUpdatedState(onMoveBy)
    val angleLockState = rememberUpdatedState(onAngleLock)
    val moveEndState = rememberUpdatedState(onMoveEnd)
    val gripsState = rememberUpdatedState(grips)
    val cornerState = rememberUpdatedState(onCornerDrag)
    val bendState = rememberUpdatedState(onBend)
    val editEndState = rememberUpdatedState(onEditEnd)
    val lastCornerState = rememberUpdatedState(lastCorner)
    var cornerIndex by remember { mutableStateOf(-1) }
    // The framing is frozen while his finger is down. Otherwise the scene reframes as
    // the shape moves, the same pixel maps to a new centimetre, and the shape runs
    // away from his finger.
    var dragScene by remember { mutableStateOf<Scene?>(null) }
    // Where his finger first touched the ground, and how much has been applied so
    // far. The movement is always measured from that first point, so no single bad
    // frame can compound into a shape that runs away.
    var downGround by remember { mutableStateOf<Pt?>(null) }
    var slopPassed by remember { mutableStateOf(false) }
    var heldFrom by remember { mutableStateOf(0L) }
    var heldX by remember { mutableStateOf(0f) }
    var heldY by remember { mutableStateOf(0f) }
    var appliedX by remember { mutableStateOf(0.0) }
    var appliedY by remember { mutableStateOf(0.0) }
    var bendSide by remember { mutableStateOf(-1) }
    val view = remember {
        GLSurfaceView(ctx).apply {
            setEGLContextClientVersion(2)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
            // The renderer asks for a frame itself; posting keeps the request on the
            // thread that owns the view.
            renderer.requestDraw = { post { requestRender() } }
            addOnAttachStateChangeListener(
                object : android.view.View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: android.view.View) {
                        post { requestRender() }
                    }
                    override fun onViewDetachedFromWindow(v: android.view.View) = Unit
                }
            )
        }
    }
    // The drag rule lives in ShapeDrag, which is unit tested on numbers; the view
    // only feeds it his finger.
    val dragSceneRef = remember { java.util.concurrent.atomic.AtomicReference<Scene?>(null) }
    val dragger = remember {
        ShapeDrag(
            ground = { x, y ->
                val sc = dragSceneRef.get() ?: scene.value
                if (sc != null && view.width > 0 && view.height > 0) {
                    Pick3D.groundPoint(
                        sc, renderer.yaw, renderer.pitch, renderer.zoom,
                        view.width, view.height, x, y, floorZ = planeState.value
                    )
                } else null
            },
            moveBy = { dx, dy -> moveByState.value(dx, dy) }
        )
    }
    val dragTouch = remember { ShapeDragTouch(dragger) }
    // Two fingers change how close the camera stands; nothing about the shapes moves.
    val scaleDetector = remember {
        android.view.ScaleGestureDetector(
            ctx,
            object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                    renderer.zoom = (renderer.zoom * detector.scaleFactor).coerceIn(0.35f, 6f)
                    view.requestRender()
                    return true
                }
            }
        )
    }
    // Something he can read when the viewport would otherwise just be black.
    var sceneProblem by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(project, visible) {
        // Building the scene for a big job is real work, and the main thread has a
        // screen to draw. It happens on a worker; only the hand-off is on main.
        val built = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                SceneBuilder.build(project, visible)
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failed: Throwable) {
            val why = failed.javaClass.simpleName + ": " + (failed.message ?: "")
            sceneProblem = "المشهد مش بيتبني: $why"
            com.soultechnologies.souledge.data.LastFault.record(
                ctx,
                "بناء مشهد 3D فشل",
                why + "\n" + failed.stackTrace.take(20).joinToString("\n") { "  at $it" }
            )
            return@LaunchedEffect
        }
        if (DebugScene.delayMs > 0) kotlinx.coroutines.delay(DebugScene.delayMs.toLong())
        scene.value = built
        renderer.setScene(built)
        view.requestRender()
        sceneProblem = null
    }
    // If the surface never draws a frame, say so instead of showing a void.
    LaunchedEffect(project, visible) {
        kotlinx.coroutines.delay(2500)
        if (renderer.framesDrawn == 0) {
            sceneProblem = "الشاشة مش بترسم"
            com.soultechnologies.souledge.data.LastFault.record(
                ctx,
                "محرر 3D لم يرسم أي إطار",
                "surface never drew a frame; scene=" +
                    (if (scene.value == null) "none" else scene.value!!.data.size.toString() + " floats")
            )
        }
    }
    // The camera glides to a new angle instead of jumping: short, eased, and it
    // never makes him wait for it.
    LaunchedEffect(resetKey) {
        val fromYaw = renderer.yaw
        val fromPitch = renderer.pitch
        val fromZoom = renderer.zoom
        val steps = 14
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            val e = t * t * (3f - 2f * t)
            renderer.yaw = fromYaw + (initialYaw - fromYaw) * e
            renderer.pitch = fromPitch + (initialPitch - fromPitch) * e
            renderer.zoom = fromZoom + (1f - fromZoom) * e
            view.requestRender()
            kotlinx.coroutines.delay(18)
        }
    }
    androidx.compose.runtime.DisposableEffect(view) {
        val listener = android.view.View.OnTouchListener { v, e ->
            scaleDetector.onTouchEvent(e)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.tag = floatArrayOf(e.x, e.y, e.x, e.y, 0f)
                    cornerIndex = -1
                    bendSide = -1
                    slopPassed = false
                    heldFrom = android.os.SystemClock.uptimeMillis()
                    heldX = e.x
                    heldY = e.y
                    dragScene = scene.value
                    dragSceneRef.set(scene.value)
                    dragTouch.onTouch(v, e)
                    appliedX = 0.0
                    appliedY = 0.0
                    downGround = if (scene.value != null && v.width > 0 && v.height > 0) {
                        Pick3D.groundPoint(
                            scene.value!!, renderer.yaw, renderer.pitch, renderer.zoom,
                            v.width, v.height, e.x, e.y, floorZ = planeState.value
                        )?.takeIf { p ->
                            val sc = scene.value!!
                            Math.hypot(p.xCm - sc.centerX.toDouble(), p.yCm - sc.centerY.toDouble()) <=
                                sc.radius * 3.0
                        }
                    } else null
                    val sc = scene.value
                    val gs = gripsState.value
                    if (sc != null && gs.isNotEmpty() && v.width > 0 && v.height > 0) {
                        // A corner under his finger wins over everything else.
                        var best = -1
                        var bestD = 28f
                        gs.forEachIndexed { i, g ->
                            val at = Pick3D.project(
                                sc, renderer.yaw, renderer.pitch, renderer.zoom,
                                v.width, v.height, g
                            )
                            if (at != null) {
                                val d = Math.hypot((at.first - e.x).toDouble(), (at.second - e.y).toDouble()).toFloat()
                                if (d < bestD) {
                                    bestD = d
                                    best = i
                                }
                            }
                        }
                        cornerIndex = best
                    }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val last = v.tag as? FloatArray
                    val sc0 = dragScene ?: scene.value
                    if (moveState.value && e.pointerCount == 1 && !drawState.value &&
                        !scaleDetector.isInProgress
                    ) {
                        if (dragTouch.onTouch(v, e)) {
                            v.tag = floatArrayOf(e.x, e.y, last?.get(2) ?: e.x, last?.get(3) ?: e.y, 1f)
                            return@OnTouchListener true
                        }
                    }
                    // Pulling a corner: the point follows his finger on the ground.
                    if (cornerIndex >= 0 && sc0 != null && v.width > 0 && v.height > 0) {
                        val at = Pick3D.groundPoint(
                            sc0, renderer.yaw, renderer.pitch, renderer.zoom,
                            v.width, v.height, e.x, e.y, floorZ = planeState.value
                        )
                        if (at != null) {
                            cornerState.value(cornerIndex, at)
                            v.tag = floatArrayOf(e.x, e.y, last?.get(2) ?: e.x, last?.get(3) ?: e.y, 1f)
                            return@OnTouchListener true
                        }
                    }
                    // Two fingers on a side bow it: the further apart they move, the
                    // more it bends, and bringing them back straightens it.
                    if (e.pointerCount >= 2 && sc0 != null && gripsState.value.isNotEmpty() && v.width > 0 && v.height > 0) {
                        val mx = (e.getX(0) + e.getX(1)) / 2f
                        val my = (e.getY(0) + e.getY(1)) / 2f
                        val gs = gripsState.value
                        if (bendSide < 0) {
                            var best = -1
                            var bestD = 60f
                            for (i in 0 until gs.size - 1) {
                                val a = Pick3D.project(sc0, renderer.yaw, renderer.pitch, renderer.zoom, v.width, v.height, gs[i]) ?: continue
                                val b = Pick3D.project(sc0, renderer.yaw, renderer.pitch, renderer.zoom, v.width, v.height, gs[i + 1]) ?: continue
                                val d = distanceToSegment(mx, my, a.first, a.second, b.first, b.second)
                                if (d < bestD) {
                                    bestD = d
                                    best = i
                                }
                            }
                            bendSide = best
                        }
                        if (bendSide >= 0 && last != null) {
                            val prev = Pick3D.groundPoint(
                                sc0, renderer.yaw, renderer.pitch, renderer.zoom,
                                v.width, v.height, last[0], last[1], floorZ = planeState.value
                            )
                            val now = Pick3D.groundPoint(
                                sc0, renderer.yaw, renderer.pitch, renderer.zoom,
                                v.width, v.height, mx, my, floorZ = planeState.value
                            )
                            if (prev != null && now != null) {
                                val a = gs[bendSide]
                                val b2 = gs[bendSide + 1]
                                val dx = b2.xCm - a.xCm
                                val dy = b2.yCm - a.yCm
                                val len = Math.hypot(dx, dy)
                                if (len > 1e-6) {
                                    // How far he moved across the side, in cm.
                                    val nx = -dy / len
                                    val ny = dx / len
                                    val delta = (now.xCm - prev.xCm) * nx + (now.yCm - prev.yCm) * ny
                                    bendState.value(bendSide, delta)
                                }
                            }
                        }
                        v.tag = floatArrayOf(mx, my, last?.get(2) ?: mx, last?.get(3) ?: my, 1f)
                        return@OnTouchListener true
                    }
                    if (last != null && e.pointerCount == 1 && !scaleDetector.isInProgress) {
                        renderer.yaw += (e.x - last[0]) * 0.35f
                        renderer.pitch = (renderer.pitch - (e.y - last[1]) * 0.3f).coerceIn(4f, 86f)
                        v.tag = floatArrayOf(e.x, e.y, last[2], last[3], last[4] + 1f)
                        (v as? GLSurfaceView)?.requestRender()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (cornerIndex >= 0 || bendSide >= 0) {
                        cornerIndex = -1
                        bendSide = -1
                        editEndState.value()
                        dragScene = null
                        v.tag = floatArrayOf(e.x, e.y, e.x, e.y, 0f)
                        return@OnTouchListener true
                    }
                    val last = v.tag as? FloatArray
                    if (dragger.dragging && moveState.value) {
                        moveEndState.value()
                    }
                    dragTouch.onTouch(v, e)
                    dragSceneRef.set(null)
                    dragScene = null
                    downGround = null
                    if (last != null) {
                        val moved = Math.abs(e.x - last[2]) + Math.abs(e.y - last[3])
                        val dragged = last[4] > 0f
                        val held = android.os.SystemClock.uptimeMillis() - heldFrom
                        val still = Math.abs(e.x - heldX) + Math.abs(e.y - heldY) < 24f
                        if (!dragged && moved < 18f && held >= 520L && still) {
                            val sc = scene.value
                            if (sc != null && v.width > 0 && v.height > 0) {
                                val picked = Pick3D.pick(
                                    sc, renderer.yaw, renderer.pitch, renderer.zoom,
                                    v.width, v.height, e.x, e.y
                                )
                                if (picked != null) {
                                    longPressState.value(picked)
                                    return@OnTouchListener true
                                }
                            }
                        }
                        if (!dragged && moved < 18f && !scaleDetector.isInProgress) {
                            val sc = scene.value
                            // Even with a building tool in his hand, a tap on a shape
                            // selects it. Only empty floor puts a corner down.
                            val hit = if (sc != null && v.width > 0 && v.height > 0) {
                                Pick3D.pick(
                                    sc, renderer.yaw, renderer.pitch, renderer.zoom,
                                    v.width, v.height, e.x, e.y
                                )
                            } else null
                            if (hit != null) {
                                pickState.value(hit)
                            } else if (sc != null && v.width > 0 && v.height > 0 && drawState.value) {
                                val p = Pick3D.groundPoint(
                                    sc,
                                    renderer.yaw,
                                    renderer.pitch,
                                    renderer.zoom,
                                    v.width,
                                    v.height,
                                    e.x,
                                    e.y,
                                    floorZ = planeState.value
                                )
                                // A tap near the horizon would land hundreds of
                                // metres away; that is a miss, not a corner.
                                if (p != null) {
                                    val far = Math.hypot(
                                        p.xCm - sc.centerX.toDouble(),
                                        p.yCm - sc.centerY.toDouble()
                                    )
                                    if (far <= sc.radius * 4.0) {
                                        // What his finger caught: a corner, an edge, a
                                        // grid line - with the tolerance in screen
                                        // pixels, so it feels the same at any zoom.
                                        val pxPerCm = run {
                                            val a = Pick3D.project(
                                                sc, renderer.yaw, renderer.pitch, renderer.zoom,
                                                v.width, v.height, p
                                            )
                                            val b = Pick3D.project(
                                                sc, renderer.yaw, renderer.pitch, renderer.zoom,
                                                v.width, v.height, Pt(p.xCm + 100.0, p.yCm)
                                            )
                                            if (a != null && b != null) {
                                                Math.hypot(
                                                    (a.first - b.first).toDouble(),
                                                    (a.second - b.second).toDouble()
                                                ) / 100.0
                                            } else 0.0
                                        }
                                        val hit = com.soultechnologies.souledge.core.Snap.nearest(
                                            project.rooms,
                                            p.xCm,
                                            p.yCm,
                                            toleranceCm = if (pxPerCm > 0.0) 16.0 / pxPerCm else 0.0,
                                            excludeId = null
                                        )
                                        val from = lastCornerState.value
                                        val at = if (from != null) {
                                            com.soultechnologies.souledge.core.Snap.constrain45(from, hit.at)
                                        } else hit.at
                                        angleLockState.value(
                                            from != null &&
                                                com.soultechnologies.souledge.core.Snap.lockedTo45(from, hit.at)
                                        )
                                        groundState.value(at)
                                    }
                                }
                            } else if (sc != null && v.width > 0 && v.height > 0) {
                                pickState.value(null)
                            }
                        }
                    }
                    true
                }
                else -> true
            }
        }
        view.setOnTouchListener(listener)
        onDispose { view.setOnTouchListener(null) }
    }
    Box(modifier) {
        AndroidView(
            factory = { view },
            modifier = androidx.compose.foundation.layout.fillMaxSize(),
            update = { it.requestRender() }
        )
        val problem = sceneProblem
        if (problem != null) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
                color = Ink.copy(alpha = 0.95f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    problem,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextHi
                )
            }
        }
    }
}


/** One triangle of the scene, with the shape it belongs to: this is what a tap hits. */
class Tri(val roomId: String, val p: FloatArray)

/** One triangle list, built once per project: position + colour, nothing else. */
class Scene(
    val data: FloatArray,
    val centerX: Float,
    val centerY: Float,
    val centerZ: Float,
    val radius: Float,
    val tris: List<Tri> = emptyList()
)

object SceneBuilder {

    private const val SLAB_CM = 12.0

    /**
     * [visible] is the shapes he wants on screen: null means all of them. Hiding or
     * isolating a shape is only a filter here - every shape's triangles come from
     * its own footprint, so nothing has to be rebuilt or booleaned.
     */
    /**
     * The height of the shape's top face, in centimetres above the floor. The scene
     * is built with this number, and the 3D editor draws new corners on this number,
     * so what he taps on is the surface he can see.
     */
    fun topOf(room: Room, parent: Room? = null): Double {
        val off = room.offsetCm.toDouble()
        val nestedInCeiling = parent != null && parent.type.isCeiling && room.type.isCeiling
        return when (room.surface) {
            Placement.FLOOR -> off + SLAB_CM
            Placement.CEILING -> if (nestedInCeiling) SLAB_CM + off else room.heightCm - off
            Placement.WALL -> off + room.heightCm
        }
    }

    fun build(project: Project, visible: Set<String>? = null): Scene {
        val out = ArrayList<Float>(4096)
        val tris = ArrayList<Tri>(1024)
        val rooms = if (visible == null) project.rooms else project.rooms.filter { visible.contains(it.id) }
        val b = Layout.bounds(rooms)
        val floorZ = 0.0

        // A dark floor under everything, so the model reads as standing on something.
        val pad = 60.0
        val floor = listOf(
            Pt(b.minX - pad, b.minY - pad),
            Pt(b.maxX + pad, b.minY - pad),
            Pt(b.maxX + pad, b.maxY + pad),
            Pt(b.minX - pad, b.maxY + pad)
        )
        addFace(out, floor, floorZ, 0.10f, 0.11f, 0.13f, tris, "")

        val byId = rooms.associateBy { it.id }
        var topZ = 0.0
        rooms.forEach { room ->
            val poly = Layout.footprint(room)
            // A drawn path can cross itself. Where it does, nothing is filled: a
            // fill there would invent surfaces he never drew.
            val solid = Layout.isSimple(poly)
            // A wall drawn with a finger is a fence that follows his path. It has
            // no top surface to fill, and its path is not closed.
            val fence = !room.type.isCeiling && room.shape == ShapeKind.POLY && room.outline != null
            // A shape drawn inside a ceiling sits at its own level inside it - the
            // cove is recessed up into the slab, not stacked on top of it.
            val holder = room.parentId?.let { byId[it] }
            val nestedInCeiling = holder != null && holder.type.isCeiling && room.type.isCeiling
            // Where he put this shape decides where it is drawn. Nothing is guessed
            // from its kind: a ceiling piece on the floor lies on the floor, a floor
            // piece on a ceiling hangs on the ceiling, and a wall stands on a wall.
            val off = room.offsetCm.toDouble()
            val roomTop = room.heightCm.toDouble()
            // The top face comes from topOf, the same call the drawing plane uses, so
            // the corner he places and the surface he sees can never disagree.
            val h = floorZ + topOf(room, holder)
            val baseZ = when (room.surface) {
                Placement.FLOOR -> floorZ + off
                Placement.CEILING -> h - SLAB_CM
                Placement.WALL -> floorZ + off
            }
            if (h > topZ) topZ = h
            val c = shapeColor(room)
            val r = c.red
            val g = c.green
            val bl = c.blue
            if (room.surface != Placement.WALL) {
                // A sheet of board: a face, its underside, and the edge between them.
                if (solid) {
                    addFace(out, poly, h, r * 0.95f, g * 0.95f, bl * 0.95f, tris, room.id)
                    addFace(out, poly, baseZ, r * 0.45f, g * 0.45f, bl * 0.45f, tris, room.id)
                    addBand(out, poly, baseZ, h, r * 0.7f, g * 0.7f, bl * 0.7f, tris, room.id)
                } else {
                    // A path that crosses itself has no honest surface. It is drawn
                    // as the flat strips of his own path, so he sees what he drew and
                    // no surface is invented for him.
                    addPathStrips(out, poly, h, r * 0.9f, g * 0.9f, bl * 0.9f, tris, room.id)
                }
            } else if (fence) {
                // The fence: one face per stretch of his path, no cap across it.
                addBand(out, poly, baseZ, h, r * 0.8f, g * 0.8f, bl * 0.8f, tris, room.id, closed = false)
                addTopStrip(out, poly, h, r * 0.95f, g * 0.95f, bl * 0.95f, tris, room.id)
            } else {
                // A wall or a partition stands up from the floor to its height.
                addBand(out, poly, baseZ, h, r * 0.8f, g * 0.8f, bl * 0.8f, tris, room.id)
                if (solid) addFace(out, poly, h, r * 0.95f, g * 0.95f, bl * 0.95f, tris, room.id)
            }
        }

        val arr = FloatArray(out.size)
        for (i in out.indices) arr[i] = out[i]
        val radius = max(max(b.wCm, b.hCm), max(topZ, 100.0)) * 0.75
        return Scene(
            data = arr,
            centerX = b.centerX.toFloat(),
            centerY = b.centerY.toFloat(),
            centerZ = (topZ * 0.5).toFloat(),
            radius = radius.toFloat(),
            tris = tris
        )
    }

    /** A flat polygon facing up, as triangles. */
    private fun addFace(
        out: ArrayList<Float>,
        poly: List<Pt>,
        z: Double,
        r: Float,
        g: Float,
        b: Float,
        tris: ArrayList<Tri>,
        roomId: String
    ) {
        val tri = Layout.triangulate(poly)
        tri.forEach { t ->
            vertex(out, t[0], z, r, g, b)
            vertex(out, t[1], z, r, g, b)
            vertex(out, t[2], z, r, g, b)
            tris.add(
                Tri(
                    roomId,
                    floatArrayOf(
                        t[0].xCm.toFloat(), t[0].yCm.toFloat(), z.toFloat(),
                        t[1].xCm.toFloat(), t[1].yCm.toFloat(), z.toFloat(),
                        t[2].xCm.toFloat(), t[2].yCm.toFloat(), z.toFloat()
                    )
                )
            )
        }
    }

    /** Flat strips along a path: his outline drawn on the ground, nothing filled in. */
    private fun addPathStrips(
        out: ArrayList<Float>,
        poly: List<Pt>,
        z: Double,
        r: Float,
        g: Float,
        b: Float,
        tris: ArrayList<Tri>,
        roomId: String
    ) {
        val half = 4.0
        for (i in poly.indices) {
            val a = poly[i]
            val c = poly[(i + 1) % poly.size]
            val dx = c.xCm - a.xCm
            val dy = c.yCm - a.yCm
            val len = sqrt(dx * dx + dy * dy)
            if (len < 1e-6) continue
            val nx = -dy / len * half
            val ny = dx / len * half
            addFace(
                out,
                listOf(
                    Pt(a.xCm + nx, a.yCm + ny),
                    Pt(c.xCm + nx, c.yCm + ny),
                    Pt(c.xCm - nx, c.yCm - ny),
                    Pt(a.xCm - nx, a.yCm - ny)
                ),
                z, r, g, b, tris, roomId
            )
        }
    }

    /** A thin top along a drawn path: the wall's own thickness, never a filled cap. */
    private fun addTopStrip(
        out: ArrayList<Float>,
        poly: List<Pt>,
        z: Double,
        r: Float,
        g: Float,
        b: Float,
        tris: ArrayList<Tri>,
        roomId: String
    ) {
        val half = 3.0
        for (i in 0 until poly.size - 1) {
            val a = poly[i]
            val c = poly[i + 1]
            val dx = c.xCm - a.xCm
            val dy = c.yCm - a.yCm
            val len = sqrt(dx * dx + dy * dy)
            if (len < 1e-6) continue
            val nx = -dy / len * half
            val ny = dx / len * half
            val quad = listOf(
                Pt(a.xCm + nx, a.yCm + ny),
                Pt(c.xCm + nx, c.yCm + ny),
                Pt(c.xCm - nx, c.yCm - ny),
                Pt(a.xCm - nx, a.yCm - ny)
            )
            addFace(out, quad, z, r, g, b, tris, roomId)
        }
    }

    /** The vertical faces around a polygon, from z0 to z1. */
    private fun addBand(
        out: ArrayList<Float>,
        poly: List<Pt>,
        z0: Double,
        z1: Double,
        r: Float,
        g: Float,
        b: Float,
        tris: ArrayList<Tri>,
        roomId: String,
        closed: Boolean = true
    ) {
        if (poly.size < 2) return
        val last = if (closed) poly.size else poly.size - 1
        for (i in 0 until last) {
            val a = poly[i]
            val c = poly[(i + 1) % poly.size]
            val dx = c.xCm - a.xCm
            val dy = c.yCm - a.yCm
            val len = sqrt(dx * dx + dy * dy)
            if (len < 1e-6) continue
            // Light from the top left: a face turned away from it is a little darker.
            val nx = (dy / len).toFloat()
            val ny = (-dx / len).toFloat()
            val lit = (0.62f + 0.38f * (nx * -0.5f + ny * -0.7f + 0.5f)).coerceIn(0.45f, 1f)
            val rr = r * lit
            val gg = g * lit
            val bb = b * lit
            vertex(out, Pt(a.xCm, a.yCm), z0, rr, gg, bb)
            vertex(out, Pt(c.xCm, c.yCm), z0, rr, gg, bb)
            vertex(out, Pt(c.xCm, c.yCm), z1, rr, gg, bb)
            vertex(out, Pt(a.xCm, a.yCm), z0, rr, gg, bb)
            vertex(out, Pt(c.xCm, c.yCm), z1, rr, gg, bb)
            vertex(out, Pt(a.xCm, a.yCm), z1, rr, gg, bb)
            val quad = floatArrayOf(
                a.xCm.toFloat(), a.yCm.toFloat(), z0.toFloat(),
                c.xCm.toFloat(), c.yCm.toFloat(), z0.toFloat(),
                c.xCm.toFloat(), c.yCm.toFloat(), z1.toFloat(),
                a.xCm.toFloat(), a.yCm.toFloat(), z1.toFloat()
            )
            tris.add(Tri(roomId, floatArrayOf(quad[0], quad[1], quad[2], quad[3], quad[4], quad[5], quad[6], quad[7], quad[8])))
            tris.add(Tri(roomId, floatArrayOf(quad[0], quad[1], quad[2], quad[6], quad[7], quad[8], quad[9], quad[10], quad[11])))
        }
    }

    private fun vertex(out: ArrayList<Float>, p: Pt, z: Double, r: Float, g: Float, b: Float) {
        out.add(p.xCm.toFloat())
        out.add(p.yCm.toFloat())
        out.add(z.toFloat())
        out.add(r)
        out.add(g)
        out.add(b)
    }

}

/** Draws one [Scene] with OpenGL ES 2.0 and nothing else. */
class SceneRenderer : GLSurfaceView.Renderer {

    @Volatile
    var yaw: Float = 40f

    @Volatile
    var pitch: Float = 28f

    /** How close the camera stands: pinch moves this, nothing about the geometry. */
    @Volatile
    var zoom: Float = 1f

    @Volatile
    private var scene: Scene? = null

    /**
     * The view's own request for a frame. Without it, a scene that arrives after the
     * surface's first frame is never drawn: the screen stays black with the tools on
     * it, which is exactly what his phone showed.
     */
    @Volatile
    var requestDraw: (() -> Unit)? = null

    /** Frames this surface has actually drawn. Zero after a moment means a dead screen. */
    @Volatile
    var framesDrawn = 0

    private val delivery = SceneDelivery()

    private var program = 0
    private var aPos = 0
    private var aCol = 0
    private var uMvp = 0
    private var buffer: FloatBuffer? = null
    private var count = 0
    private var width = 1
    private var height = 1

    fun setScene(s: Scene) {
        scene = s
        buffer = null
        // If the surface is not up yet, the request is remembered and made when it is.
        if (delivery.sceneArrived()) requestDraw?.invoke()
    }

    override fun onSurfaceCreated(gl: javax.microedition.khronos.opengles.GL10?, config: javax.microedition.khronos.egl.EGLConfig?) {
        val vs = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec3 aCol;
            varying vec3 vCol;
            void main() {
                vCol = aCol;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()
        val fs = """
            precision mediump float;
            varying vec3 vCol;
            void main() {
                gl_FragColor = vec4(vCol, 1.0);
            }
        """.trimIndent()
        val v = compile(GLES20.GL_VERTEX_SHADER, vs)
        val f = compile(GLES20.GL_FRAGMENT_SHADER, fs)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, v)
        GLES20.glAttachShader(program, f)
        GLES20.glLinkProgram(program)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aCol = GLES20.glGetAttribLocation(program, "aCol")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glClearColor(0.055f, 0.059f, 0.071f, 1f)
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    override fun onSurfaceChanged(gl: javax.microedition.khronos.opengles.GL10?, w: Int, h: Int) {
        width = max(1, w)
        height = max(1, h)
        GLES20.glViewport(0, 0, width, height)
        // A scene may have been handed over before this surface existed.
        if (delivery.surfaceBecameReady()) requestDraw?.invoke()
    }

    override fun onDrawFrame(gl: javax.microedition.khronos.opengles.GL10?) {
        framesDrawn++
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val s = scene ?: return
        if (program == 0) return
        if (buffer == null) {
            val fb = ByteBuffer.allocateDirect(s.data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            fb.put(s.data)
            fb.position(0)
            buffer = fb
            count = s.data.size / 6
        }
        val yawR = Math.toRadians(yaw.toDouble())
        val pitchR = Math.toRadians(pitch.toDouble())
        val dist = s.radius * 3.4f / zoom.coerceIn(0.35f, 6f)
        val ex = s.centerX + (dist * cos(pitchR) * cos(yawR)).toFloat()
        val ey = s.centerY + (dist * cos(pitchR) * sin(yawR)).toFloat()
        val ez = s.centerZ + (dist * sin(pitchR)).toFloat()
        val view = lookAt(ex, ey, ez, s.centerX, s.centerY, s.centerZ)
        val proj = perspective(42f, width.toFloat() / height.toFloat(), max(10f, dist * 0.05f), dist * 6f)
        val mvp = multiply(proj, view)

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        val fb = buffer ?: return
        fb.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, fb)
        fb.position(3)
        GLES20.glEnableVertexAttribArray(aCol)
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, 24, fb)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aCol)
    }

    private fun perspective(fovY: Float, aspect: Float, near: Float, far: Float): FloatArray {
        val f = 1.0f / tan(Math.toRadians(fovY / 2.0).toFloat())
        val m = FloatArray(16)
        m[0] = f / aspect
        m[5] = f
        m[10] = (far + near) / (near - far)
        m[11] = -1f
        m[14] = 2f * far * near / (near - far)
        return m
    }

    private fun lookAt(ex: Float, ey: Float, ez: Float, cx: Float, cy: Float, cz: Float): FloatArray {
        var fx = cx - ex
        var fy = cy - ey
        var fz = cz - ez
        val fl = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-4f)
        fx /= fl
        fy /= fl
        fz /= fl
        // Up is Z: the plan lies on the floor and height goes up.
        var ux = 0f
        var uy = 0f
        var uz = 1f
        var sx = fy * uz - fz * uy
        var sy = fz * ux - fx * uz
        var sz = fx * uy - fy * ux
        val sl = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-4f)
        sx /= sl
        sy /= sl
        sz /= sl
        ux = sy * fz - sz * fy
        uy = sz * fx - sx * fz
        uz = sx * fy - sy * fx
        val m = FloatArray(16)
        m[0] = sx
        m[4] = sy
        m[8] = sz
        m[1] = ux
        m[5] = uy
        m[9] = uz
        m[2] = -fx
        m[6] = -fy
        m[10] = -fz
        m[12] = -(sx * ex + sy * ey + sz * ez)
        m[13] = -(ux * ex + uy * ey + uz * ez)
        m[14] = (fx * ex + fy * ey + fz * ez)
        m[15] = 1f
        return m
    }

    private fun multiply(a: FloatArray, b: FloatArray): FloatArray {
        val r = FloatArray(16)
        for (c in 0 until 4) {
            for (row in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) sum += a[k * 4 + row] * b[c * 4 + k]
                r[c * 4 + row] = sum
            }
        }
        return r
    }
}

/** The 3D screen: the model, a hint, and the two things he can do with it. */
@Composable
fun Project3DScreen(
    project: Project,
    onBack: () -> Unit,
    initialYaw: Float = 40f,
    initialPitch: Float = 28f,
    /** The shape the screenshot build lands on, so the picking is visible in a picture. */
    initialSelected: String? = null,
    /** The shape being drawn in 3D, when he is drawing one. */
    drawingId: String? = null,
    onStartDraw: (com.soultechnologies.souledge.core.WorkType) -> Unit = {},
    onAddPoint: (Pt) -> Unit = {},
    onUndoPoint: () -> Unit = {},
    onFinishDraw: () -> Unit = {},
    /** Edits a shape from here: the same numbers the room screen owns. */
    onUpdateRoom: (com.soultechnologies.souledge.core.Room) -> Unit = {},
    onOpenRoom: (com.soultechnologies.souledge.core.Room) -> Unit = {}
) {
    var resetKey by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var selected by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<String?>(initialSelected)
    }
    var isolated by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var hidden by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<Set<String>>(emptySet())
    }
    val all = project.rooms.map { it.id }.toSet()
    val visible: Set<String> = when {
        isolated != null -> setOf(isolated!!)
        else -> all - hidden
    }
    val selRoom = project.rooms.firstOrNull { it.id == selected }
    val hiddenNames = project.rooms.filter { hidden.contains(it.id) }

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("المشروع 3D", "Project in 3D"),
            subtitle = tr(
                "لف بالصبع · بصباعين زوم · دوس على شكل تختاره",
                "drag to turn · pinch to zoom · tap a shape to pick it"
            ),
            onBack = onBack,
            action = {
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { resetKey++ },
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
        )
        Box(Modifier.weight(1f).fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(20.dp))) {
            Project3DView(
                project = project,
                modifier = Modifier.fillMaxSize(),
                initialYaw = initialYaw,
                initialPitch = initialPitch,
                resetKey = resetKey,
                visible = visible,
                onPick = { id -> selected = id },
                drawMode = drawingId != null,
                onGround = { p -> onAddPoint(p) }
            )
            if (drawingId != null) {
                val drawn = project.rooms.firstOrNull { it.id == drawingId }
                val corners = drawn?.outline?.size ?: 0
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(10.dp),
                    color = Ink.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        tr(
                            "$corners نقطة · دوس على الأرض تحط نقطة، ولف عشان تشوف الشكل",
                            "$corners corners · tap the floor to put one, turn the view to see it"
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Mint
                    )
                }
            }
            Text(
                tr(
                    "ده المشروع زي ما هو مرسوم. اللي مخفي مش بيتشال من الشغل، بس مش باين هنا.",
                    "This is the job as drawn. Hiding a shape only hides it here; nothing is taken off the job."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow,
                modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp)
            )
        }
        Spacer(Modifier.height(4.dp))

        // Drawing in 3D: his corners, his shape, and nothing done for him.
        if (drawingId != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onUndoPoint() },
                    color = Surface2,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        tr("امسح آخر نقطة", "Undo a corner"),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextHi
                    )
                }
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onFinishDraw() },
                    color = Mint,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        tr("خلصت", "Done"),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF07130C)
                    )
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                        onStartDraw(com.soultechnologies.souledge.core.WorkType.FLAT_CEILING)
                    },
                    color = Surface2,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        tr("ارسم سقف في 3D", "Draw a ceiling in 3D"),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextHi
                    )
                }
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                        onStartDraw(com.soultechnologies.souledge.core.WorkType.LINING_WALL)
                    },
                    color = Surface2,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        tr("ارسم حيطة في 3D", "Draw a wall in 3D"),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextHi
                    )
                }
            }
        }

        if (selRoom != null) {
            val name = selRoom.name.ifBlank { typeName(selRoom.type) }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextHi,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                        isolated = if (isolated == selRoom.id) null else selRoom.id
                    },
                    color = (if (isolated == selRoom.id) Mint else Surface2).copy(alpha = if (isolated == selRoom.id) 0.9f else 1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        tr("اعرضه لوحده", "Show it alone"),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isolated == selRoom.id) Color(0xFF07130C) else TextHi
                    )
                }
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                        hidden = if (hidden.contains(selRoom.id)) hidden - selRoom.id else hidden + selRoom.id
                        if (hidden.contains(selRoom.id) && isolated == selRoom.id) isolated = null
                        selected = null
                    },
                    color = Surface2,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (hidden.contains(selRoom.id)) tr("رجّعه", "Show it") else tr("شيله", "Hide it"),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextHi
                    )
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    tr("دوس على أي شكل تشوف اسمه وتعمله لوحده", "Tap a shape to name it and work on it"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA0A7B4)
                )
            }
        }

        // His numbers, in 3D: the sizes he came here to see are the ones he can change.
        if (selRoom != null && drawingId == null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumField(
                    tr("الطول", "Length"),
                    selRoom.lengthCm,
                    "سم",
                    Modifier.weight(1f)
                ) { v -> onUpdateRoom(selRoom.copy(lengthCm = v.coerceAtLeast(10))) }
                NumField(
                    tr("العرض", "Width"),
                    selRoom.widthCm,
                    "سم",
                    Modifier.weight(1f)
                ) { v -> onUpdateRoom(selRoom.copy(widthCm = v.coerceAtLeast(10))) }
                NumField(
                    tr("الارتفاع", "Height"),
                    selRoom.heightCm,
                    "سم",
                    Modifier.weight(1f)
                ) { v -> onUpdateRoom(selRoom.copy(heightCm = v.coerceAtLeast(10))) }
                NumField(
                    tr("النزول", "Drop"),
                    selRoom.dropCm,
                    "سم",
                    Modifier.weight(1f)
                ) { v -> onUpdateRoom(selRoom.copy(dropCm = v.coerceAtLeast(1))) }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
                Text(
                    tr("افتح الشكل بالكامل", "Open the shape"),
                    style = MaterialTheme.typography.labelMedium,
                    color = Mint,
                    modifier = Modifier.clickable { onOpenRoom(selRoom) }
                )
            }
        }

        if (hiddenNames.isNotEmpty() || isolated != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isolated != null) {
                        tr("شكل واحد بس باين", "One shape is showing")
                    } else {
                        tr("${hiddenNames.size} شكل مخفي", "${hiddenNames.size} hidden")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Mint,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                        isolated = null
                        hidden = emptySet()
                    },
                    color = Surface2,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        tr("ورّي الكل", "Show everything"),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextHi
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** How far a point is from a stretch of screen, in pixels. */
private fun distanceToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax
    val dy = by - ay
    val l2 = dx * dx + dy * dy
    if (l2 <= 0f) return Math.hypot((px - ax).toDouble(), (py - ay).toDouble()).toFloat()
    val t = (((px - ax) * dx + (py - ay) * dy) / l2).coerceIn(0f, 1f)
    return Math.hypot((px - (ax + dx * t)).toDouble(), (py - (ay + dy * t)).toDouble()).toFloat()
}
