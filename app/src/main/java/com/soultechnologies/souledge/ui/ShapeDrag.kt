package com.soultechnologies.souledge.ui

import com.soultechnologies.souledge.core.Pt

/**
 * The drag rule, on its own so it can be proven without a screen.
 *
 * Three things make a drag feel right, and all three are numbers: nothing moves until
 * the finger has travelled sixteen pixels, the movement is measured from where the
 * finger landed rather than frame by frame, and a single impossible jump is dropped
 * instead of applied. [moveBy] is called with the step to apply right now; the total
 * it has emitted is what the readout shows.
 */
class ShapeDrag(
    private val ground: (Float, Float) -> Pt?,
    private val moveBy: (Double, Double) -> Unit,
    private val slopPx: Float = 16f,
    private val maxStepCm: Double = 250.0
) {
    private var downX = 0f
    private var downY = 0f
    private var anchor: Pt? = null
    private var appliedX = 0.0
    private var appliedY = 0.0
    private var slopPassed = false

    /** The total movement this drag has emitted, in centimetres. */
    var totalX = 0.0
        private set
    var totalY = 0.0
        private set

    /** True once the finger has travelled far enough for this to be a drag. */
    val dragging: Boolean get() = slopPassed

    fun down(x: Float, y: Float) {
        downX = x
        downY = y
        anchor = null
        appliedX = 0.0
        appliedY = 0.0
        totalX = 0.0
        totalY = 0.0
        slopPassed = false
    }

    fun move(x: Float, y: Float) {
        if (!slopPassed) {
            val travel = Math.abs(x - downX) + Math.abs(y - downY)
            if (travel < slopPx) return
            slopPassed = true
            // The drag starts where the slop ended, so the shape does not jump by
            // the slop distance when it first moves.
            anchor = ground(x, y)
            appliedX = 0.0
            appliedY = 0.0
            return
        }
        val start = anchor ?: return
        val at = ground(x, y) ?: return
        val wantX = at.xCm - start.xCm
        val wantY = at.yCm - start.yCm
        val dx = wantX - appliedX
        val dy = wantY - appliedY
        if (!dx.isFinite() || !dy.isFinite()) return
        if (Math.hypot(dx, dy) > maxStepCm) return
        if (dx == 0.0 && dy == 0.0) return
        appliedX = wantX
        appliedY = wantY
        totalX += dx
        totalY += dy
        moveBy(dx, dy)
    }

    fun up() {
        slopPassed = false
        anchor = null
    }
}
