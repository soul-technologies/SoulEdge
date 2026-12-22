package com.soultechnologies.souledge.ui

import com.soultechnologies.souledge.core.Fmt

/**
 * The numbers he reads while his finger is on the shape. Kept here, apart from the
 * screen, so a test can check the number against the geometry it claims to describe.
 */
object Readout {

    /** How far the shape has travelled, in centimetres, exactly as drawn. */
    fun movedCm(movedX: Double, movedY: Double): Double = Math.hypot(movedX, movedY)

    /** The direction of that travel, in degrees. */
    fun movedDeg(movedX: Double, movedY: Double): Double = Math.toDegrees(Math.atan2(movedY, movedX))

    /** The digits he reads for the distance: "120". */
    fun movedValue(movedX: Double, movedY: Double): String = Fmt.n0(movedCm(movedX, movedY))

    /**
     * The whole centimetres a step really moves the shape. The plan moves in whole
     * centimetres, so the readout counts the same whole centimetres: adding the
     * finger's raw fraction made the number sit a centimetre away from the shape,
     * which the device test caught as "readout 115, geometry 116".
     */
    fun applied(stepCm: Double): Double = Math.round(stepCm).toDouble()

    /** The digits he reads for the angle: "30". */
    fun angleValue(movedX: Double, movedY: Double): String = Fmt.n0(movedDeg(movedX, movedY))
}
