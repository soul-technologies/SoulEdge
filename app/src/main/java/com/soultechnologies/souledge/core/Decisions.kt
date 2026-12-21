package com.soultechnologies.souledge.core

/**
 * One trade-off, in money and in consequence. The money comes from the
 * contractor own prices, so it is his number and not an average.
 */
data class Decision(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val currentAr: String,
    val currentEn: String,
    val alternativeAr: String,
    val alternativeEn: String,
    val deltaMoney: Double,
    val priced: Boolean,
    val consequenceAr: String,
    val consequenceEn: String,
    val recommendedAr: String,
    val recommendedEn: String
)

object Decisions {

    private fun cost(room: Room, prices: Prices): Double = Calc.takeoff(room).cost(prices)

    fun forRoom(room: Room, prices: Prices): List<Decision> {
        val out = mutableListOf<Decision>()
        val base = cost(room, prices)
        val priced = base > 0.0

        if (room.type.isCeiling) {
            val altOmega = if (room.omegaSpacingCm == 60) 50 else 60
            val omegaDelta = cost(room.copy(omegaSpacingCm = altOmega), prices) - base
            out += Decision(
                id = "omega",
                titleAr = "مسافة الأوميجا",
                titleEn = "Omega spacing",
                currentAr = "${room.omegaSpacingCm} سم",
                currentEn = "${room.omegaSpacingCm} cm",
                alternativeAr = "$altOmega سم",
                alternativeEn = "$altOmega cm",
                deltaMoney = omegaDelta,
                priced = priced && prices.has(MaterialKeys.OMEGA),
                consequenceAr = if (altOmega == 60) {
                    "60 سم بيوفر شوية حديد، بس ده اللي بيخلي السقف يهبط وتبان فيه الموجات. كناوف بتقول 40-50."
                } else {
                    "50 سم هو المدى اللي كناوف بتحدده والسقف بيفضل مفرود. الفرق بيبان بعد شهور."
                },
                consequenceEn = if (altOmega == 60) {
                    "60 cm saves a little steel, and it is what makes a ceiling sag. Knauf specifies 40-50."
                } else {
                    "50 cm is the range Knauf specifies and the ceiling stays flat. The difference shows months later."
                },
                recommendedAr = if (altOmega == 50) "المسافة الصح" else "توفير على حساب الجودة",
                recommendedEn = if (altOmega == 50) "The correct spacing" else "Saving at the ceiling's expense"
            )

            val altSusp = if (room.suspension == Suspension.JANSH) Suspension.TISH_SET else Suspension.JANSH
            val suspDelta = cost(room.copy(suspension = altSusp), prices) - base
            out += Decision(
                id = "suspension",
                titleAr = "نظام التعليق",
                titleEn = "Suspension",
                currentAr = if (room.suspension == Suspension.JANSH) "جنش" else "تيش + أكمون",
                currentEn = if (room.suspension == Suspension.JANSH) "Jansh" else "Tish set",
                alternativeAr = if (altSusp == Suspension.JANSH) "جنش" else "تيش + أكمون",
                alternativeEn = if (altSusp == Suspension.JANSH) "Jansh" else "Tish set",
                deltaMoney = suspDelta,
                priced = priced && prices.has(if (altSusp == Suspension.JANSH) MaterialKeys.JANSH else MaterialKeys.AKMON),
                consequenceAr = if (altSusp == Suspension.TISH_SET) {
                    "التيش بيتظبط في السقوط بالسنتيمتر وبيشيل أحمال أكبر، بس 4 قطع لكل نقطة بدل قطعة."
                } else {
                    "الجنش قطعة واحدة لكل نقطة وأسرع في التركيب، ومناسب للسقوط الصغير."
                },
                consequenceEn = if (altSusp == Suspension.TISH_SET) {
                    "A tish set is adjusted to the millimetre and carries more load, at four parts per point."
                } else {
                    "One piece per point and faster to fit; fine for a small drop."
                },
                recommendedAr = if (altSusp == Suspension.TISH_SET) "لما السقوط كبير" else "الأسرع والأرخص",
                recommendedEn = if (altSusp == Suspension.TISH_SET) "For a deep drop" else "Faster and cheaper"
            )
        }

        val altThick = if (room.boardThicknessMm <= 10.0) 12.5 else 9.5
        val thickDelta = cost(room.copy(boardThicknessMm = altThick), prices) - base
        out += Decision(
            id = "thickness",
            titleAr = "تخانة اللوح",
            titleEn = "Board thickness",
            currentAr = if (room.boardThicknessMm <= 10.0) "9.5 مم" else "12.5 مم",
            currentEn = if (room.boardThicknessMm <= 10.0) "9.5 mm" else "12.5 mm",
            alternativeAr = if (altThick <= 10.0) "9.5 مم" else "12.5 مم",
            alternativeEn = if (altThick <= 10.0) "9.5 mm" else "12.5 mm",
            deltaMoney = thickDelta,
            priced = priced && prices.has(MaterialKeys.boardKey(altThick)),
            consequenceAr = if (altThick <= 10.0) {
                "9.5 بيوفر في سعر اللوح وبينفع في القواطع. في السقف الواسع بيبقى عرضة للتلوي."
            } else {
                "12.5 بيقلل التلوي وبيستحمل أكتر، وده اللي بيتعمل في السقوف والصالات."
            },
            consequenceEn = if (altThick <= 10.0) {
                "9.5 mm saves on the board and is fine in partitions; on a wide ceiling it sags more."
            } else {
                "12.5 mm resists sagging and carries more, which is what ceilings usually get."
            },
            recommendedAr = if (altThick > 10.0) "الأمان للسقف" else "توفير في السعر",
            recommendedEn = if (altThick > 10.0) "Safer for ceilings" else "Cheaper"
        )

        val altLayers = if (room.layers == 1) 2 else 1
        val layerDelta = cost(room.copy(layers = altLayers), prices) - base
        out += Decision(
            id = "layers",
            titleAr = "عدد الطبقات",
            titleEn = "Layers",
            currentAr = if (room.layers == 1) "طبقة" else "طبقتين",
            currentEn = if (room.layers == 1) "1 layer" else "2 layers",
            alternativeAr = if (altLayers == 1) "طبقة" else "طبقتين",
            alternativeEn = if (altLayers == 1) "1 layer" else "2 layers",
            deltaMoney = layerDelta,
            priced = priced && prices.has(MaterialKeys.boardKey(room.boardThicknessMm)),
            consequenceAr = if (altLayers == 2) {
                "طبقة تانية بتضاعف الألواح والمسامير والشاش والمعجون، وبتزود الصلابة والصوت."
            } else {
                "طبقة واحدة أرخص وأسرع، وبتبان أضعف في الصوت والخبطات."
            },
            consequenceEn = if (altLayers == 2) {
                "A second layer doubles boards, screws, tape and compound, and adds stiffness and sound."
            } else {
                "One layer is cheaper and faster, and weaker on sound and knocks."
            },
            recommendedAr = if (altLayers == 2) "للجودة والصوت" else "للاقتصاد",
            recommendedEn = if (altLayers == 2) "For quality and sound" else "For economy"
        )

        return out
    }
}
