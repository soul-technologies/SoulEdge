package com.soultechnologies.souledge.ui

/**
 * When a scene and the screen that shows it arrive in the wrong order.
 *
 * The 3D view only draws when it is asked to, and asking before the surface exists
 * is a request nobody hears. The scene is now built on a worker, so it can arrive
 * either before or after the surface: before, the request would be lost and the
 * screen would stay black until a finger touched it. This keeps track of a draw
 * that is owed, so it is asked for again the moment the surface is ready.
 *
 * Plain Kotlin on purpose: the rule is tested on its own, without a phone.
 */
class SceneDelivery {

    private var surfaceReady = false
    private var drawOwed = false

    /** A scene was handed over. True means: ask for a draw now. */
    fun sceneArrived(): Boolean {
        if (surfaceReady) return true
        drawOwed = true
        return false
    }

    /** The surface is up. True means: a draw was owed, ask for it now. */
    fun surfaceBecameReady(): Boolean {
        surfaceReady = true
        if (drawOwed) {
            drawOwed = false
            return true
        }
        return false
    }

    /** True while a scene is waiting for a surface that does not exist yet. */
    val owed: Boolean get() = drawOwed
}
