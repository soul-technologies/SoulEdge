package com.soultechnologies.souledge.core

import com.soultechnologies.souledge.core.measure.ArabicMeasureParser
import com.soultechnologies.souledge.core.measure.MeasureParse

/**
 * What he said, turned into a shape he can see before it exists.
 *
 * The parser does the words; this decides what a shape is. Nothing is created from
 * a guess: every sentence comes back as a shape he is shown, in his own units, with
 * a line telling him what was understood - and he confirms it or fixes it. A number
 * with no unit is never silently given one, because a wrong unit moves his prices.
 */
object SpokenShape {

    /** What came out of a sentence. [room] is null when it cannot be drawn safely. */
    data class Understood(
        val room: Room?,
        /** What he reads on screen: the shape and its sizes, or why it cannot be drawn. */
        val lineAr: String,
        val lineEn: String,
        val refused: Boolean
    )

    /**
     * The sentence as he said it.
     *
     * A single bare number is refused: 95 could be centimetres or metres, and picking
     * one silently would move his price. A pair of bare numbers joined as a size
     * ("سقف ٤ في ٣") is read in metres, because that is the only thing it can be, and
     * the line he confirms says so in words.
     */
    fun read(text: String, defaultUnit: ArabicMeasureParser.LengthUnit? = null): Understood {
        val first = ArabicMeasureParser.parse(text, defaultUnit)
        if (first.accepted || defaultUnit != null) return from(first)
        val bare = first.refusal?.reason == ArabicMeasureParser.RefusalReason.MISSING_UNIT
        if (bare && first.measurements.size >= 2) {
            val inMetres = ArabicMeasureParser.parse(text, ArabicMeasureParser.LengthUnit.METRE)
            if (inMetres.accepted) {
                val out = from(inMetres)
                if (out.room != null) {
                    return out.copy(
                        lineAr = out.lineAr.replace("فهمت:", "فهمت (بالمتر):"),
                        lineEn = out.lineEn.replace("Understood:", "Understood (in metres):")
                    )
                }
            }
        }
        return from(first)
    }

    fun from(p: MeasureParse): Understood {
        if (!p.accepted) {
            return Understood(null, refusalAr(p), refusalEn(p), refused = true)
        }
        val length = p.lengthCm ?: p.diameterCm
        val width = p.widthCm
        val height = p.heightCm
        if (length == null) {
            return Understood(
                null,
                "مش لاقي مقاس في الكلام. قول مثلاً: حيطة تلات متر.",
                "No size in that sentence. Say something like: a wall three metres.",
                refused = true
            )
        }
        val type = when (p.kind) {
            ArabicMeasureParser.ShapeKind.WALL -> WorkType.LINING_WALL
            ArabicMeasureParser.ShapeKind.OPENING -> WorkType.LIGHT_COVE
            ArabicMeasureParser.ShapeKind.LINE -> WorkType.LINING_WALL
            ArabicMeasureParser.ShapeKind.FLOOR -> WorkType.FLAT_CEILING
            else -> WorkType.FLAT_CEILING
        }
        val shape = when (p.kind) {
            ArabicMeasureParser.ShapeKind.CIRCLE -> ShapeKind.CIRCLE
            ArabicMeasureParser.ShapeKind.LINE -> ShapeKind.POLY
            else -> ShapeKind.RECT
        }
        val surface = if (p.kind == ArabicMeasureParser.ShapeKind.FLOOR) Surface.FLOOR else surfaceFor(type)
        val l = Math.round(length).toInt().coerceAtLeast(10)
        val w = Math.round(width ?: length).toInt().coerceAtLeast(10)
        val h = Math.round(height ?: if (type.isCeiling) 300.0 else 300.0).toInt().coerceAtLeast(10)
        val room = Room(
            id = "spoken-" + System.currentTimeMillis(),
            name = p.kindPhrase ?: "",
            type = type,
            shape = shape,
            lengthCm = l,
            widthCm = w,
            heightCm = h,
            surface = surface,
            // A circle keeps its own radius: the parser gave a diameter.
            radiusCm = if (shape == ShapeKind.CIRCLE) Math.round((p.diameterCm ?: length) / 2.0).toInt() else 50
        )
        val sizes = if (shape == ShapeKind.CIRCLE) {
            "قطر " + Fmt.n0((room.radiusCm * 2).toDouble()) + " سم"
        } else if (p.widthCm != null) {
            Fmt.n0(room.lengthCm.toDouble()) + " × " + Fmt.n0(room.widthCm.toDouble()) + " سم"
        } else {
            Fmt.n0(room.lengthCm.toDouble()) + " سم"
        }
        return Understood(
            room,
            "فهمت: " + kindAr(p.kind) + " · " + sizes + ". لو صح، دوس ارسمه.",
            "Understood: " + kindEn(p.kind) + " · " + sizes + ". If that is right, tap Draw it.",
            refused = false
        )
    }

    private fun kindAr(k: ArabicMeasureParser.ShapeKind) = when (k) {
        ArabicMeasureParser.ShapeKind.WALL -> "حيطة"
        ArabicMeasureParser.ShapeKind.CEILING -> "سقف"
        ArabicMeasureParser.ShapeKind.FLOOR -> "أرضية"
        ArabicMeasureParser.ShapeKind.OPENING -> "فتحة"
        ArabicMeasureParser.ShapeKind.RECTANGLE -> "مستطيل"
        ArabicMeasureParser.ShapeKind.CIRCLE -> "دايرة"
        ArabicMeasureParser.ShapeKind.LINE -> "خط"
        ArabicMeasureParser.ShapeKind.UNKNOWN -> "شكل"
    }

    private fun kindEn(k: ArabicMeasureParser.ShapeKind) = when (k) {
        ArabicMeasureParser.ShapeKind.WALL -> "a wall"
        ArabicMeasureParser.ShapeKind.CEILING -> "a ceiling"
        ArabicMeasureParser.ShapeKind.FLOOR -> "a floor"
        ArabicMeasureParser.ShapeKind.OPENING -> "an opening"
        ArabicMeasureParser.ShapeKind.RECTANGLE -> "a rectangle"
        ArabicMeasureParser.ShapeKind.CIRCLE -> "a circle"
        ArabicMeasureParser.ShapeKind.LINE -> "a line"
        ArabicMeasureParser.ShapeKind.UNKNOWN -> "a shape"
    }

    private fun refusalAr(p: MeasureParse): String = when (p.refusal?.reason) {
        ArabicMeasureParser.RefusalReason.MISSING_UNIT ->
            "الرقم من غير وحدة. قول سم ولا متر، ومش هخمّن."
        ArabicMeasureParser.RefusalReason.MISSING_KIND ->
            "مش عارف الشكل. قول: سقف، ولا حيطة، ولا فتحة."
        ArabicMeasureParser.RefusalReason.NO_MEASUREMENT ->
            "مفيش مقاس في الكلام."
        ArabicMeasureParser.RefusalReason.EMPTY ->
            "مفيش كلام."
        ArabicMeasureParser.RefusalReason.AMBIGUOUS_FRACTION ->
            "الكسر ده مش رقم صحيح بالسنتيمتر. قوله بالسنتيمتر."
        ArabicMeasureParser.RefusalReason.UNSUPPORTED_UNIT ->
            "الوحدة دي مش بتاعتنا. قولها بالسنتيمتر ولا بالمتر."
        else -> "الكلام ده مش واضح. جرّب: حيطة تلات متر."
    }

    private fun refusalEn(p: MeasureParse): String = when (p.refusal?.reason) {
        ArabicMeasureParser.RefusalReason.MISSING_UNIT ->
            "That number has no unit. Say cm or metres - I will not guess."
        ArabicMeasureParser.RefusalReason.MISSING_KIND ->
            "I do not know which shape. Say ceiling, wall, or opening."
        ArabicMeasureParser.RefusalReason.NO_MEASUREMENT -> "No size in that sentence."
        ArabicMeasureParser.RefusalReason.EMPTY -> "Nothing was said."
        ArabicMeasureParser.RefusalReason.AMBIGUOUS_FRACTION ->
            "That fraction is not a whole number of centimetres. Say it in centimetres."
        ArabicMeasureParser.RefusalReason.UNSUPPORTED_UNIT ->
            "That unit is not one of ours. Say it in centimetres or metres."
        else -> "That sentence is not clear. Try: a wall three metres."
    }
}
