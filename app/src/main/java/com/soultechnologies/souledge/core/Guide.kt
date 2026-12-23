package com.soultechnologies.souledge.core

/**
 * The walkthrough. It is a list of things to DO, not a list of pages to read: each
 * step has a milestone, and a step is only behind him once the app has seen the
 * thing itself happen. Nothing here knows about screens or buttons, so the whole of
 * it can be tested without a phone.
 */
enum class GuideMilestone {
    PROJECT,
    ROOM_BY_HAND,
    ROOM_BY_WORDS,
    CEILING,
    SPOT_LINE,
    PRICES,
    THREE_D,
    EXPORT
}

data class GuideStep(
    val milestone: GuideMilestone,
    val ar: String,
    val en: String
)

/** One beat of the "show me" animation: what to say and where to look. */
data class GuideBeat(
    val ar: String,
    val en: String,
    /** 0 = the top bar, 1 = the middle of the screen, 2 = the bottom bar. */
    val zone: Int
)

object Guide {

    /** A sample job from an empty screen to a drawing he can send. */
    val steps: List<GuideStep> = listOf(
        GuideStep(
            GuideMilestone.PROJECT,
            "دوس «مشروع جديد» وسمّيه باسم الشغل",
            "Tap New job and name it"
        ),
        GuideStep(
            GuideMilestone.ROOM_BY_HAND,
            "ارسم الأوضة بإيدك: من «الشكل» دوس «ارسم بإيدك»",
            "Draw the room by hand"
        ),
        GuideStep(
            GuideMilestone.ROOM_BY_WORDS,
            "أو قول المقاس: «سقف ٤ في ٣»",
            "Or say the size"
        ),
        GuideStep(
            GuideMilestone.CEILING,
            "ضيف سقف فلات للشغل",
            "Add a flat ceiling"
        ),
        GuideStep(
            GuideMilestone.SPOT_LINE,
            "ضيف بيت نور للخط",
            "Add a spot line"
        ),
        GuideStep(
            GuideMilestone.PRICES,
            "ظبّط سعر المتر في «أسعارك»",
            "Set the metre price"
        ),
        GuideStep(
            GuideMilestone.THREE_D,
            "شوف الشغل كله 3D",
            "See the whole job in 3D"
        ),
        GuideStep(
            GuideMilestone.EXPORT,
            "نزّل الرسمة PDF",
            "Export the drawing"
        )
    )

    fun done(raw: Set<String>): Set<GuideMilestone> {
        val out = mutableSetOf<GuideMilestone>()
        for (name in raw) {
            for (m in GuideMilestone.values()) if (m.name == name) out.add(m)
        }
        return out
    }

    /** The one step in front of him, or null when the walkthrough is finished. */
    fun current(raw: Set<String>): GuideStep? {
        val d = done(raw)
        return steps.firstOrNull { it.milestone !in d }
    }

    /** 1-based number of the current step; the total once it is finished. */
    fun number(raw: Set<String>): Int {
        val cur = current(raw) ?: return steps.size
        val i = steps.indexOfFirst { it.milestone == cur.milestone }
        return if (i < 0) steps.size else i + 1
    }

    /** Adds a milestone, and gives the same set back when it was already there. */
    fun mark(raw: Set<String>, m: GuideMilestone): Set<String> =
        if (raw.contains(m.name)) raw else raw + m.name

    fun finished(raw: Set<String>): Boolean = current(raw) == null

    fun progress(raw: Set<String>): Float {
        val total = steps.size
        if (total == 0) return 0f
        return (done(raw).size.toFloat() / total).coerceIn(0f, 1f)
    }

    /**
     * What a screen is for, in two beats. Short on purpose: he does not read, he
     * watches. The zone is where the ring points, so the animation lands on the part
     * of the screen that does the work.
     */
    fun learn(key: String): List<GuideBeat> = when (key) {
        "home" -> listOf(
            GuideBeat("من هنا تبدأ شغل جديد", "Start a new job here", 1),
            GuideBeat("وأسعارك بتتظبط مرة واحدة", "Your prices are set once", 2)
        )
        "room" -> listOf(
            GuideBeat("اكتب الاسم والمقاسات", "Name it, then size it", 1),
            GuideBeat("أو ارسمها بإيدك", "Or draw it by hand", 2)
        )
        "editor" -> listOf(
            GuideBeat("كل شكل ليه مقاسه", "Every shape carries its size", 1),
            GuideBeat("دوس على أي شكل تعدّله", "Tap a shape to change it", 2)
        )
        "project" -> listOf(
            GuideBeat("التكلفة والبيع والربح", "Cost, sale, profit", 1),
            GuideBeat("ونزّل الرسمة PDF", "Export the drawing", 2)
        )
        "prices" -> listOf(
            GuideBeat("سعر كل خامة هنا", "Each material's price", 1),
            GuideBeat("عدّله وخلاص", "Change it, done", 2)
        )
        "threed" -> listOf(
            GuideBeat("الشغل كله مجسّم", "The whole job in 3D", 1),
            GuideBeat("اسحب أي شكل بإيدك", "Drag any shape", 2)
        )
        "draw" -> listOf(
            GuideBeat("ارسم على الأرضية", "Draw on the floor", 1),
            GuideBeat("والمقاس بيتظبط لوحده", "The size follows by itself", 2)
        )
        "quote" -> listOf(
            GuideBeat("ده العرض للعميل", "This is the customer's quote", 1),
            GuideBeat("من غير أسعار الخامات", "Without your material prices", 2)
        )
        "projects" -> listOf(
            GuideBeat("كل شغلك محفوظ هنا", "Every job is kept here", 1),
            GuideBeat("والبحث بالعميل", "Search by customer", 2)
        )
        "templates" -> listOf(
            GuideBeat("ابدأ من شقة جاهزة", "Start from a ready flat", 1),
            GuideBeat("بدل ما ترسم من الصفر", "Instead of from scratch", 2)
        )
        else -> listOf(
            GuideBeat("دي شاشة الشغل", "This is a job screen", 1),
            GuideBeat("وكل حاجة فيها بالعربي", "Everything here is in Arabic", 2)
        )
    }
}
