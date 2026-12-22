package com.soultechnologies.souledge.core

data class MaterialInfo(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val unitAr: String,
    val unitEn: String,
    val groupAr: String,
    val groupEn: String
)

/** Everything the contractor can put a price on, in the order he buys it. */
object Materials {
    val all: List<MaterialInfo> = listOf(
        MaterialInfo(MaterialKeys.BOARD_125, "لوح 12.5 مم", "Board 12.5 mm", "لوح", "board", "ألواح", "Boards"),
        MaterialInfo(MaterialKeys.BOARD_95, "لوح 9.5 مم", "Board 9.5 mm", "لوح", "board", "ألواح", "Boards"),
        MaterialInfo(MaterialKeys.OMEGA, "أوميجا", "Omega", "شريط 3 م", "3 m length", "حدايد", "Steel"),
        MaterialInfo(MaterialKeys.CD, "سي CD", "CD profile", "شريط 3 م", "3 m length", "حدايد", "Steel"),
        MaterialInfo(MaterialKeys.ANGLE, "زوي", "Angle bead", "شريط 3 م", "3 m length", "حدايد", "Steel"),
        MaterialInfo(MaterialKeys.TRACK, "ناعم U", "U track", "شريط 3 م", "3 m length", "حدايد", "Steel"),
        MaterialInfo(MaterialKeys.STUD, "خشن C", "C stud", "شريط 3 م", "3 m length", "حدايد", "Steel"),
        MaterialInfo(MaterialKeys.JANSH, "جنش", "Jansh clip", "قطعة", "pc", "تعليق", "Suspension"),
        MaterialInfo(MaterialKeys.AKMON, "أكمون", "Anchor", "قطعة", "pc", "تعليق", "Suspension"),
        MaterialInfo(MaterialKeys.TISH, "تيش", "Tie rod", "شريط 3 م", "3 m length", "تعليق", "Suspension"),
        MaterialInfo(MaterialKeys.ASFOUR, "عصفورة", "Clevis", "قطعة", "pc", "تعليق", "Suspension"),
        MaterialInfo(MaterialKeys.SAMOULA, "صامولة", "Nut", "قطعة", "pc", "تعليق", "Suspension"),
        MaterialInfo(MaterialKeys.GYPSUM_SCREW, "مسامير جبس", "Drywall screws", "علبة 1000", "box of 1000", "مسامير", "Screws"),
        MaterialInfo(MaterialKeys.TEK_SCREW, "مسامير تيك", "Self-tapping screws", "علبة 500", "box of 500", "مسامير", "Screws"),
        MaterialInfo(MaterialKeys.TAPE, "شاش", "Joint tape", "لفة 50 م", "50 m roll", "تشطيب", "Finishing"),
        MaterialInfo(MaterialKeys.COMPOUND, "معجون", "Compound", "شيكارة 25 كجم", "25 kg bag", "تشطيب", "Finishing"),
        MaterialInfo(MaterialKeys.INSULATION, "صوف عزل", "Mineral wool", "لفة 10 م²", "10 m² roll", "عزل", "Insulation"),
        MaterialInfo(MaterialKeys.BATANIA, "بطنية", "Cove frame", "قطعة", "pc", "بيت نور", "Light cove"),
        MaterialInfo(MaterialKeys.LED_STRIP, "شريط ليد", "LED strip", "لفة 5 م", "5 m roll", "بيت نور", "Light cove"),
        MaterialInfo(MaterialKeys.LED_DRIVER, "محول ليد", "LED driver", "قطعة", "pc", "بيت نور", "Light cove")
    )

    /**
     * A material he adds himself. It lives in his own storage rather than in this
     * list, so an app update never wipes it.
     */
    fun info(key: String): MaterialInfo? = all.firstOrNull { it.key == key }

    /** Everything he can price: the built-in list plus his own materials. */
    fun allWith(customs: List<CustomMaterial>): List<MaterialInfo> = all + customs.map { it.info }

    fun info(key: String, customs: List<CustomMaterial>): MaterialInfo? =
        info(key) ?: customs.firstOrNull { it.key == key }?.info
}

/**
 * A material he typed himself: his name, his unit, his price. The key never
 * changes, so his prices and his jobs keep pointing at it across updates.
 */
data class CustomMaterial(
    val key: String,
    val nameAr: String,
    val nameEn: String = nameAr,
    val unitAr: String = "قطعة",
    val unitEn: String = "pc",
    val groupAr: String = "خاماتك",
    val groupEn: String = "Your materials"
) {
    val info: MaterialInfo
        get() = MaterialInfo(key, nameAr, nameEn, unitAr, unitEn, groupAr, groupEn)
}
