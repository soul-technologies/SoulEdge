package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.MaterialKeys
import com.soultechnologies.souledge.core.Prices
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.WorkType

/**
 * Sample data used only by the screenshot build (adb intent extra "shot").
 * It never runs from the launcher and is not seeded for the user.
 */
object Demo {
    fun prices(): Prices = Prices(
        map = mapOf(
            MaterialKeys.BOARD_125 to 165.0,
            MaterialKeys.BOARD_95 to 138.0,
            MaterialKeys.OMEGA to 52.0,
            MaterialKeys.CD to 68.0,
            MaterialKeys.ANGLE to 40.0,
            MaterialKeys.TRACK to 58.0,
            MaterialKeys.STUD to 66.0,
            MaterialKeys.JANSH to 4.5,
            MaterialKeys.AKMON to 3.0,
            MaterialKeys.TISH to 30.0,
            MaterialKeys.ASFOUR to 3.5,
            MaterialKeys.SAMOULA to 1.5,
            MaterialKeys.GYPSUM_SCREW to 145.0,
            MaterialKeys.TEK_SCREW to 110.0,
            MaterialKeys.TAPE to 45.0,
            MaterialKeys.COMPOUND to 210.0,
            MaterialKeys.INSULATION to 95.0,
            MaterialKeys.BATANIA to 22.0
        ),
        marginPercent = 25
    )

    fun project(): Project = Project(
        id = "demo",
        name = "شقة المعادي",
        customer = "أ. محمود",
        rooms = listOf(
            Room(
                id = "room-1",
                name = "الصالة",
                lengthCm = 400,
                widthCm = 500,
                omegaSpacingCm = 50,
                cdSpacingCm = 100
            ),
            Room(
                id = "room-2",
                name = "ديكور منحني",
                type = WorkType.CURVE,
                lengthCm = 500,
                widthCm = 120,
                arcLengthCm = 560,
                omegaSpacingCm = 40,
                cdSpacingCm = 100,
                wastePercent = 20
            )
        ),
        marginPercent = 25,
        paid = 0.0
    )
}
