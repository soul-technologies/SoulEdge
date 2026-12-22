package com.soultechnologies.souledge.ui

import android.view.MotionEvent
import android.view.View

/**
 * The finger path of a drag, as a touch listener, so the same code the phone runs
 * can be driven in a test by real MotionEvents instead of a picture of a screen.
 *
 * It only routes: [ShapeDrag] owns the rule, and [onEnd] lets the screen settle
 * once the finger lifts.
 */
class ShapeDragTouch(
    private val drag: ShapeDrag,
    private val onEnd: () -> Unit = {}
) : View.OnTouchListener {

    override fun onTouch(v: View, e: MotionEvent): Boolean = when (e.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            drag.down(e.x, e.y)
            true
        }
        MotionEvent.ACTION_MOVE -> {
            drag.move(e.x, e.y)
            drag.dragging
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            drag.up()
            onEnd()
            false
        }
        else -> false
    }
}
