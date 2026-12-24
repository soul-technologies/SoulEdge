package com.soultechnologies.souledge.ui

/**
 * Only the screenshot pass sets this: it holds the built scene back for a while, so
 * the run proves the screen still draws when the scene arrives long after the screen
 * is up. That is the case that left his phone with an empty black viewport. The
 * shipped app never sets it, so it is always zero there.
 */
object DebugScene {
    @Volatile
    var delayMs: Int = 0

    /** Only the screenshot pass sets this: start the 3D editor looking up from below. */
    @Volatile
    var startPitch: Float = 0f
}
