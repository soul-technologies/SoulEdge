package com.soultechnologies.souledge.core

/**
 * Ready layouts to start from instead of drawing from zero.
 *
 * A template is nothing but a set of shapes with real sizes, laid out on the plan
 * the way a flat actually sits. Applying one creates a normal job: every shape is
 * editable, every number is his, and nothing is locked.
 */
data class Template(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val noteAr: String,
    val noteEn: String,
    val rooms: List<Room>
) {
    val areaM2: Double get() = rooms.sumOf { Calc.netArea(it, rooms) }
    val shapes: Int get() = rooms.size
}

object Templates {

    private fun ceiling(
        id: String,
        name: String,
        l: Int,
        w: Int,
        x: Int,
        y: Int,
        type: WorkType = WorkType.FLAT_CEILING
    ) = Room(
        id = id,
        name = name,
        type = type,
        lengthCm = l,
        widthCm = w,
        xCm = x,
        yCm = y,
        wastePercent = Room.defaultWaste(type)
    )

    private fun wall(
        id: String,
        name: String,
        l: Int,
        h: Int,
        x: Int,
        y: Int,
        type: WorkType = WorkType.LINING_WALL
    ) = Room(
        id = id,
        name = name,
        type = type,
        lengthCm = l,
        heightCm = h,
        xCm = x,
        yCm = y,
        wastePercent = Room.defaultWaste(type)
    )

    /** A typical three-bedroom flat: the job most crews quote first. */
    private fun flat3(): List<Room> = listOf(
        ceiling("t1-living", "الصالة", 500, 450, 0, 0),
        ceiling("t1-master", "أوضة النوم الرئيسية", 400, 350, 560, 0),
        ceiling("t1-kids", "أوضة الأولاد", 350, 300, 560, 410),
        ceiling("t1-kitchen", "المطبخ", 300, 250, 0, 510, WorkType.LIGHT_COVE),
        ceiling("t1-bath", "الحمام", 200, 180, 330, 510),
        ceiling("t1-hall", "الطرقة", 520, 120, 0, 760),
        wall("t1-part", "قاطع الصالة", 450, 270, 1010, 0, WorkType.PARTITION)
    )

    /** The small flat: one bedroom and a living room. */
    private fun flat1(): List<Room> = listOf(
        ceiling("t2-living", "الصالة", 420, 350, 0, 0),
        ceiling("t2-bed", "الأوضة", 350, 300, 480, 0),
        ceiling("t2-kitchen", "المطبخ", 250, 200, 0, 410, WorkType.LIGHT_COVE),
        ceiling("t2-bath", "الحمام", 180, 160, 300, 410)
    )

    /** A shop: a big ceiling with a cove inside it, and a lined shopfront. */
    private fun shop(): List<Room> {
        val main = ceiling("t3-main", "سقف المحل", 500, 400, 0, 0)
        val cove = ceiling("t3-cove", "بيت نور الواجهة", 380, 220, 60, 90, WorkType.LIGHT_COVE)
            .copy(parentId = main.id, deductFromParent = true, coveBandCm = 30, wastePercent = 15)
        val front = wall("t3-front", "واجهة المحل", 500, 320, 0, 460)
        return listOf(main, cove, front)
    }

    /** A full villa floor: reception, three rooms, kitchen, two baths, corridor. */
    private fun villa(): List<Room> = listOf(
        ceiling("t4-recep", "الريسبشن", 700, 500, 0, 0, WorkType.LIGHT_COVE),
        ceiling("t4-master", "أوضة الماستر", 450, 400, 760, 0),
        ceiling("t4-room2", "أوضة ٢", 380, 350, 760, 460),
        ceiling("t4-room3", "أوضة ٣", 380, 350, 760, 860),
        ceiling("t4-kitchen", "المطبخ", 350, 300, 0, 560),
        ceiling("t4-bath1", "حمام ١", 200, 180, 410, 560),
        ceiling("t4-bath2", "حمام ٢", 200, 180, 410, 790),
        ceiling("t4-hall", "الطرقة", 640, 150, 0, 1010),
        wall("t4-part", "قاطع الريسبشن", 500, 300, 1200, 0, WorkType.PARTITION)
    )

    val all: List<Template> = listOf(
        Template(
            id = "flat3",
            nameAr = "شقة ٣ أوض وصالة",
            nameEn = "3-bedroom flat",
            noteAr = "٧ أشكال: صالة، أوضتين، مطبخ ببيت نور، حمام، طرقة، وقاطع. المقاسات اللي بتتكرر في أغلب الشقق — عدّلها على الواقع.",
            noteEn = "7 shapes: living room, two bedrooms, a kitchen with a cove, a bath, a corridor and a partition.",
            rooms = flat3()
        ),
        Template(
            id = "flat1",
            nameAr = "شقة أوضة وصالة",
            nameEn = "1-bedroom flat",
            noteAr = "٤ أشكال: صالة، أوضة، مطبخ ببيت نور، وحمام.",
            noteEn = "4 shapes: living room, bedroom, kitchen with a cove, and a bath.",
            rooms = flat1()
        ),
        Template(
            id = "shop",
            nameAr = "محل",
            nameEn = "Shop",
            noteAr = "سقف المحل وبيت نور الواجهة جوّاه، وواجهة تبطين. البيت نور بينزل من سقف المحل — والمفتاح بتاعك.",
            noteEn = "The shop ceiling with a cove inside it, plus a lined shopfront.",
            rooms = shop()
        ),
        Template(
            id = "villa",
            nameAr = "فيلا — دور كامل",
            nameEn = "Villa floor",
            noteAr = "٩ أشكال: ريسبشن ببيت نور، ٣ أوض، مطبخ، ٢ حمام، طرقة، وقاطع.",
            noteEn = "9 shapes: a reception with a cove, three rooms, kitchen, two baths, corridor and partition.",
            rooms = villa()
        )
    )

    fun byId(id: String): Template? = all.firstOrNull { it.id == id }

    /**
     * A new job from this template. Every shape gets a fresh id so two jobs made
     * from the same template never share one, and the nesting is re-pointed.
     */
    fun toProject(template: Template, name: String = template.nameAr): Project {
        val stamp = System.currentTimeMillis()
        val map = HashMap<String, String>()
        template.rooms.forEachIndexed { i, r -> map[r.id] = "t$stamp-$i" }
        val rooms = template.rooms.map { r ->
            r.copy(
                id = map[r.id] ?: r.id,
                parentId = r.parentId?.let { map[it] },
                obstacles = r.obstacles.map { o -> o.copy(id = o.id + "-" + (map[r.id] ?: "")) },
                openings = r.openings.map { o -> o.copy(id = o.id + "-" + (map[r.id] ?: "")) }
            )
        }
        return Project(
            id = "p-$stamp",
            name = name,
            dateMs = stamp,
            rooms = rooms,
            marginPercent = 25,
            templateId = template.id
        )
    }
}
