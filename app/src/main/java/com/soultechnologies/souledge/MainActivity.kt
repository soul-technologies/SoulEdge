package com.soultechnologies.souledge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.soultechnologies.souledge.core.Backdrop
import com.soultechnologies.souledge.core.StarterPrices
import com.soultechnologies.souledge.data.Store
import com.soultechnologies.souledge.ui.SoulEdgeShell
import com.soultechnologies.souledge.ui.theme.SoulEdgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        val state = AppState(store)

        // Screenshot mode: the CI emulator launches the app with an extra so the
        // screens can be captured without tapping through the UI. Nothing here
        // runs from the launcher.
        // Before the first screen draws: keep the reason for the next crash or freeze.
        com.soultechnologies.souledge.data.LastFault.install(this)

        val shot = intent?.getStringExtra("shot")
        var startRoom = -1
        var autoSheet = false
        if (shot != null) {
            // The walkthrough has its own two pictures; every other picture is of the
            // app without the strip, so nothing is judged through a banner.
            if (shot != "guide" && shot != "learn") state.guideOn = false
            // The prices screen shows the starter list he will see on first run;
            // every other screen shows his own numbers.
            state.prices = if (shot == "prices") StarterPrices.prices() else Demo.prices()
            when (shot) {
                "projects" -> {
                    state.projects = Demo.savedProjects()
                }
                "nested", "nestedoff", "nest3d" -> {
                    val nested = Demo.nestedProject(deduct = shot != "nestedoff")
                    state.working = nested
                    state.projects = listOf(nested) + Demo.savedProjects()
                }
                "shapes", "shapesroom", "details", "draw3d" -> {
                    val shapes = shapesProject()
                    state.working = shapes
                    state.projects = listOf(shapes) + Demo.savedProjects()
                    if (shot == "draw3d") {
                        state.drawRoomId = "s5"
                    }
                }
                "warnings" -> {
                    // Two things that look wrong on purpose, so the strip shows itself.
                    val rich = richProject()
                    val loud = rich.copy(
                        rooms = rich.rooms.map { r ->
                            when (r.id) {
                                "r3" -> r.copy(heightCm = 180)
                                "r1" -> r.copy(lengthCm = 1200, widthCm = 1000)
                                else -> r
                            }
                        }
                    )
                    state.working = loud
                    state.projects = listOf(loud)
                }
                "custommat" -> {
                    val rich = richProject()
                    state.working = rich
                    state.projects = listOf(rich) + Demo.savedProjects()
                    state.customMaterials = listOf(
                        com.soultechnologies.souledge.core.CustomMaterial(
                            key = "custom-shot",
                            nameAr = "شريط فويل عازل",
                            nameEn = "Foil tape",
                            unitAr = "لفة",
                            unitEn = "roll"
                        )
                    )
                    state.prices = state.prices.with("custom-shot", 95.0)
                }
                "templates", "cutting", "client", "led", "3dsel", "3ddrag" -> {
                    val rich = richProject()
                    state.working = rich
                    state.projects = listOf(rich) + Demo.savedProjects()
                }
                "columns", "grid", "photo", "scale", "history", "photoview" -> {
                    var p = if (shot == "grid") gridProject() else richProject()
                    if (shot == "photo" || shot == "scale" || shot == "photoview") {
                        val path = photoFile(this)
                        if (path != null) {
                            p = p.copy(
                                backdrop = Backdrop(
                                    path = path,
                                    pixelWidth = 1200,
                                    pixelHeight = 900,
                                    cmPerPx = if (shot == "scale") 0.5 else 0.0
                                )
                            )
                        }
                    }
                    state.working = p
                    state.projects = listOf(p)
                }
                // A room with nothing in it yet: the floor must still be drawn.
                // The view he complained about: standing under the room looking up.
                "3dbelow" -> {
                    com.soultechnologies.souledge.ui.DebugScene.startPitch = -34f
                    val demo = Demo.project()
                    state.working = demo
                    state.projects = listOf(demo)
                }
                "3dempty" -> {
                    val bare = Demo.project().copy(rooms = emptyList())
                    state.working = bare
                    state.projects = listOf(bare)
                }
                // The scene held back five seconds: the screen is up long before the
                // scene is, and nothing touches it. His phone's case, on purpose.
                "3dlate" -> {
                    com.soultechnologies.souledge.ui.DebugScene.delayMs = 5000
                    val demo = Demo.project()
                    state.working = demo
                    state.projects = listOf(demo)
                }
                else -> {
                    val demo = Demo.project()
                    state.working = demo
                    state.projects = listOf(demo)
                }
            }
            when (shot) {
                "takeoff", "motion" -> startRoom = 0
                "curve" -> startRoom = 1
                "led" -> startRoom = 1
                "shapesroom" -> startRoom = 1
                "details" -> startRoom = 0
                "formula" -> {
                    startRoom = 0
                    autoSheet = true
                }
                // The walkthrough, on an empty app, exactly as a new man meets it.
                "guide", "learn" -> {
                    state.guideDone = emptySet()
                    state.guideOn = true
                }
                // The fault screen, once empty and once with a sample entry in it so the
                // shape of a real one can be seen. The sample says it is a sample.
                "diag" -> com.soultechnologies.souledge.data.LastFault.clear(this)
                "diagsample" -> com.soultechnologies.souledge.data.LastFault.writeSample(this)
                else -> {}
            }
        }

        setContent {
            SoulEdgeTheme {
                SoulEdgeShell(
                    state = state,
                    shot = shot,
                    startRoom = startRoom,
                    autoSheet = autoSheet
                )
            }
        }
    }
}
