package com.soultechnologies.souledge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
        val shot = intent?.getStringExtra("shot")
        var startRoom = -1
        var autoSheet = false
        if (shot != null) {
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
                else -> {
                    val demo = Demo.project()
                    state.working = demo
                    state.projects = listOf(demo)
                }
            }
            when (shot) {
                "takeoff", "motion" -> startRoom = 0
                "curve" -> startRoom = 1
                "formula" -> {
                    startRoom = 0
                    autoSheet = true
                }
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
