package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Detail
import com.soultechnologies.souledge.core.DetailKind
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.ShapeKind

import com.soultechnologies.souledge.core.LedSpec
import com.soultechnologies.souledge.core.MaterialKeys
import com.soultechnologies.souledge.core.Obstacle
import com.soultechnologies.souledge.core.Opening
import com.soultechnologies.souledge.core.ProjectNote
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

    /**
     * A flat ceiling with a light cove drawn inside it: the case he described.
     * [deduct] is his switch - the cove's area comes off the ceiling, or is
     * counted on its own.
     */
    fun nestedProject(deduct: Boolean): Project {
        val ceiling = Room(
            id = "room-1",
            name = "سقف الصالة",
            type = WorkType.FLAT_CEILING,
            lengthCm = 400,
            widthCm = 500,
            heightCm = 300,
            omegaSpacingCm = 50,
            cdSpacingCm = 100,
            xCm = 0,
            yCm = 0
        )
        val cove = Room(
            id = "room-2",
            name = "بيت نور",
            type = WorkType.LIGHT_COVE,
            lengthCm = 300,
            widthCm = 200,
            heightCm = 300,
            dropCm = 20,
            coveBandCm = 30,
            wastePercent = 15,
            xCm = 50,
            yCm = 100,
            parentId = ceiling.id,
            deductFromParent = deduct
        )
        return Project(
            id = "demo-nested",
            name = "شقة المعادي · صالة",
            customer = "أ. محمود",
            rooms = listOf(ceiling, cove),
            marginPercent = 25
        )
    }

    /** A few jobs, so the projects list has something real in it. */
    fun savedProjects(): List<Project> = listOf(
        Project(
            id = "p-demo-1",
            name = "شقة المعادي",
            customer = "أ. محمود",
            dateMs = 1766361600000L,
            rooms = project().rooms,
            marginPercent = 25
        ),
        Project(
            id = "p-demo-2",
            name = "فيلا الشيخ زايد",
            customer = "م. هشام",
            dateMs = 1765843200000L,
            rooms = listOf(
                Room(
                    id = "z1",
                    name = "سقف الريسبشن",
                    lengthCm = 600,
                    widthCm = 450,
                    xCm = 0,
                    yCm = 0
                ),
                Room(
                    id = "z2",
                    name = "قاطع الأوضة",
                    type = WorkType.PARTITION,
                    lengthCm = 320,
                    heightCm = 270,
                    xCm = 0,
                    yCm = 560
                )
            ),
            marginPercent = 30
        ),
        Project(
            id = "p-demo-3",
            name = "محل وسط البلد",
            customer = "أ. سامي",
            dateMs = 1765324800000L,
            rooms = listOf(
                Room(
                    id = "s1",
                    name = "سقف المحل",
                    lengthCm = 500,
                    widthCm = 400,
                    xCm = 0,
                    yCm = 0
                )
            ),
            marginPercent = 20
        )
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
                cdSpacingCm = 100,
                xCm = 0,
                yCm = 0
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
                wastePercent = 20,
                xCm = 0,
                yCm = 560
            ),
            Room(
                id = "room-3",
                name = "حيطة التلفزيون",
                type = WorkType.LINING_WALL,
                lengthCm = 400,
                heightCm = 300,
                xCm = 0,
                yCm = 760
            ),
            Room(
                id = "room-4",
                name = "قاطع الأوضة",
                type = WorkType.PARTITION,
                lengthCm = 300,
                heightCm = 270,
                xCm = 580,
                yCm = 560
            ),
            Room(
                id = "room-5",
                name = "بيت نور المطبخ",
                type = WorkType.LIGHT_COVE,
                lengthCm = 300,
                widthCm = 250,
                coveBandCm = 30,
                wastePercent = 15,
                xCm = 460,
                yCm = 0
            )
        ),
        marginPercent = 25,
        paid = 0.0
    )
}

/**
 * The screenshot build's richer job: a column he switched on, a light cove with
 * the LED on, a door and a window drawn on their walls, the customer's details
 * and a note. Only the emulator ever sees this.
 */
fun richProject(): Project {
    val ceiling = Room(
        id = "r1",
        name = "سقف الصالة",
        type = WorkType.FLAT_CEILING,
        lengthCm = 500,
        widthCm = 450,
        xCm = 0,
        yCm = 0,
        obstacles = listOf(
            Obstacle(
                id = "ob1",
                name = "عمود",
                xCm = 200,
                yCm = 180,
                wCm = 40,
                hCm = 40,
                deduct = true,
                column = true
            )
        )
    )
    val cove = Room(
        id = "r2",
        name = "بيت نور",
        type = WorkType.LIGHT_COVE,
        lengthCm = 300,
        widthCm = 200,
        dropCm = 20,
        coveBandCm = 30,
        wastePercent = 15,
        xCm = 100,
        yCm = 120,
        parentId = ceiling.id,
        deductFromParent = true,
        led = LedSpec(enabled = true, stripWPerM = 9.6, driverW = 100.0, rollM = 5.0, sparePercent = 10)
    )
    val wall = Room(
        id = "r3",
        name = "حيطة التلفزيون",
        type = WorkType.LINING_WALL,
        lengthCm = 400,
        heightCm = 300,
        xCm = 0,
        yCm = 520,
        openings = listOf(Opening(id = "o1", widthCm = 120, heightCm = 120, door = false, offsetCm = 80))
    )
    val part = Room(
        id = "r4",
        name = "قاطع الأوضة",
        type = WorkType.PARTITION,
        lengthCm = 300,
        heightCm = 270,
        xCm = 560,
        yCm = 520,
        openings = listOf(Opening(id = "o2", widthCm = 90, heightCm = 210, door = true, offsetCm = 60))
    )
    return Project(
        id = "demo-22",
        name = "شقة المعادي · صالة",
        customer = "أ. محمود",
        customerPhone = "0100 123 4567",
        customerAddress = "المعادي، شارع ٩، عمارة ٤",
        rooms = listOf(ceiling, cove, wall, part),
        marginPercent = 25,
        paid = 2000.0,
        notes = listOf(
            ProjectNote(
                id = "n1",
                text = "العميل عايز البيت نور بطنية ٢٠ سم، والصبح بس هو اللي موجود."
            )
        ),
        templateId = null
    )
}

/** A shape repeated in a grid, so the screenshot shows what the repeat does. */
fun gridProject(): Project {
    val base = Room(
        id = "g0",
        name = "سقف",
        type = WorkType.FLAT_CEILING,
        lengthCm = 120,
        widthCm = 120,
        xCm = 0,
        yCm = 0
    )
    val rooms = ArrayList<Room>()
    for (row in 0 until 2) {
        for (col in 0 until 3) {
            rooms.add(
                base.copy(
                    id = "g-$row-$col",
                    name = "سقف $row-$col",
                    xCm = col * 140,
                    yCm = row * 140
                )
            )
        }
    }
    return Project(id = "demo-grid", name = "تكرار شبكة ٢×٣", customer = "أ. محمود", rooms = rooms)
}

/**
 * A stand-in photograph of a room, drawn into a file. The emulator has no camera
 * and no gallery, so the screenshot of "drawing over a photo" needs a photo; this
 * is the only place one is made, and it never runs from the launcher.
 */
fun photoFile(context: android.content.Context): String? {
    return try {
        val w = 1200
        val h = 900
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(android.graphics.Color.rgb(196, 188, 176))
        val wall = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(120, 112, 100)
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        val dim = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(90, 84, 74)
            strokeWidth = 3f
            isAntiAlias = true
        }
        // The room's outline as it would sit on a photographed plan.
        c.drawRect(140f, 160f, 1040f, 760f, wall)
        // A door gap on the bottom wall.
        c.drawLine(140f, 760f, 400f, 760f, android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(196, 188, 176)
            strokeWidth = 8f
        })
        c.drawLine(400f, 760f, 400f, 900f, dim)
        // A window on the top wall.
        c.drawLine(620f, 160f, 860f, 160f, android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(150, 180, 200)
            strokeWidth = 12f
        })
        // Two dimension lines, the way a hand sketch carries them.
        c.drawLine(140f, 110f, 1040f, 110f, dim)
        c.drawLine(140f, 100f, 140f, 120f, dim)
        c.drawLine(1040f, 100f, 1040f, 120f, dim)
        c.drawLine(1090f, 160f, 1090f, 760f, dim)
        val dir = java.io.File(context.cacheDir, "capture").apply { mkdirs() }
        val f = java.io.File(dir, "demo-plan.jpg")
        java.io.FileOutputStream(f).use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it) }
        f.absolutePath
    } catch (e: Exception) {
        null
    }
}

/**
 * One shape of every kind, with the four details on them. The screenshot build
 * uses this to prove the shape library and the details library on a real screen.
 * Only the emulator ever sees it.
 */
fun shapesProject(): Project {
    val rect = Room(
        id = "s1", name = "مستطيل", type = WorkType.FLAT_CEILING,
        lengthCm = 400, widthCm = 300, xCm = 0, yCm = 0,
        details = listOf(
            Detail(id = "d1", kind = DetailKind.COVE, edge = 0, widthCm = 40),
            Detail(id = "d2", kind = DetailKind.PARTITION_DOOR, edge = 1, widthCm = 260, doorCm = 90)
        )
    )
    val circle = Room(
        id = "s2", name = "دايرة", type = WorkType.FLAT_CEILING,
        shape = ShapeKind.CIRCLE, radiusCm = 150, xCm = 520, yCm = 0,
        details = listOf(Detail(id = "d3", kind = DetailKind.TIGHT_CENTRE, widthCm = 40))
    )
    val triangle = Room(
        id = "s3", name = "مثلث", type = WorkType.FLAT_CEILING,
        shape = ShapeKind.TRIANGLE, lengthCm = 300, widthCm = 240, xCm = 0, yCm = 420
    )
    val stepped = Room(
        id = "s4", name = "درجات", type = WorkType.FLAT_CEILING,
        shape = ShapeKind.STEPPED, stepCount = 4, stepWidthCm = 90, stepDepthCm = 45,
        xCm = 420, yCm = 420,
        details = listOf(Detail(id = "d4", kind = DetailKind.STEPPED_DECOR, levels = 2, widthCm = 25, dropCm = 20))
    )
    val poly = Room(
        id = "s5", name = "مضلع حر", type = WorkType.FLAT_CEILING,
        shape = ShapeKind.POLY, lengthCm = 300, widthCm = 220, xCm = 0, yCm = 800,
        outline = listOf(
            Pt(0.0, 0.0), Pt(260.0, 0.0), Pt(300.0, 120.0), Pt(180.0, 220.0), Pt(0.0, 160.0)
        )
    )
    val arc = Room(
        id = "s6", name = "قوس", type = WorkType.FLAT_CEILING,
        shape = ShapeKind.ARC, radiusCm = 200, sweepDeg = 120, widthCm = 60, xCm = 480, yCm = 800
    )
    return Project(
        id = "demo-shapes",
        name = "مكتب · كل الأشكال",
        customer = "م. هشام",
        customerPhone = "0111 222 3333",
        rooms = listOf(rect, circle, triangle, stepped, poly, arc),
        marginPercent = 25,
        paid = 0.0
    )
}
