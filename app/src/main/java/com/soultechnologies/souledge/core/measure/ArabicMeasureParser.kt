package com.soultechnologies.souledge.core.measure

/**
 * ArabicMeasureParser
 *
 * Turns ONE Egyptian-Arabic spoken sentence into a shape kind plus its measurements in
 * centimetres, or refuses with the reason and whatever it did understand.
 *
 *   "حيطة تلات متر"                          -> WALL, length 300 cm
 *   "سقف ٤ في ٣"                             -> CEILING, 400 x 300 cm
 *   "فتحة نور عشرين سنتي على خمسين من الحيطة" -> OPENING, 20 cm, at 50 cm from the wall
 *   "خمسة وتسعين"                            -> refused MISSING_UNIT, number 95 kept
 *
 * Deterministic: no model, no network, no Android, no dependency outside the Kotlin
 * standard library. Same input always gives the same result.
 *
 * The parser never guesses a unit and never guesses a shape. When it cannot be sure it
 * returns `refusal != null` and fills in everything it did read, so the screen can say
 * "I understood this, fix it" instead of drawing a wrong wall.
 *
 * `source`, `start` and `end` on every value refer to [MeasureParse.normalized], not to the
 * raw input: normalisation drops diacritics and rewrites digits, so raw offsets would drift.
 */
object ArabicMeasureParser {

    const val CM_PER_METRE = 100.0

    /**
     * @param text the sentence, as the speech recogniser returned it.
     * @param defaultUnit what a bare number means when he says no unit at all. Pass null
     *   (the default) to refuse bare numbers, or CENTIMETRE / METRE to accept them.
     */
    @JvmStatic
    @JvmOverloads
    fun parse(
        text: String,
        defaultUnit: LengthUnit? = null,
        defaultKind: ShapeKind? = null
    ): MeasureParse {
        val normalized = normalize(text)
        if (normalized.isBlank()) {
            return MeasureParse(
                input = text,
                normalized = normalized,
                kind = ShapeKind.UNKNOWN,
                kindPhrase = null,
                measurements = emptyList(),
                position = null,
                spacing = null,
                count = null,
                unplacedAnchor = Anchor.UNSPECIFIED,
                refusal = Refusal(RefusalReason.EMPTY, "the sentence is empty")
            )
        }
        val atoms = atomize(normalized)
        return assemble(text, normalized, atoms, defaultUnit, defaultKind)
    }

    // ----------------------------------------------------------------------------------
    // Result model
    // ----------------------------------------------------------------------------------

    enum class ShapeKind { WALL, CEILING, FLOOR, OPENING, RECTANGLE, CIRCLE, LINE, UNKNOWN }

    enum class LengthUnit { METRE, CENTIMETRE, NONE }

    enum class MeasureRole { LENGTH, WIDTH, HEIGHT, DIAMETER, RADIUS, GENERIC }

    enum class Anchor { WALL, CORNER, CEILING, FLOOR, LEFT, RIGHT, UNSPECIFIED }

    enum class RefusalReason {
        /** Nothing was said. */
        EMPTY,

        /** No number at all, so there is nothing to draw from. */
        NO_MEASUREMENT,

        /** A number was found but no unit, and the caller passed no default. */
        MISSING_UNIT,

        /** Measurements were found but he never said what shape they belong to. */
        MISSING_KIND,

        /** A third of a metre and the like: not a round number of centimetres. */
        AMBIGUOUS_FRACTION,

        /** Millimetres, inches, feet, square metres: not this parser's job. */
        UNSUPPORTED_UNIT,

        /** Two different shapes named in one sentence. */
        AMBIGUOUS_KIND,

        /** Two values competing for the same role, or two positions. */
        CONFLICTING_MEASUREMENTS,

        /** More than two dimensions ("4 by 3 by 2"). */
        TOO_MANY_DIMENSIONS
    }

    // ----------------------------------------------------------------------------------
    // Normalisation: digits, letter shapes, diacritics, the multiplication sign
    // ----------------------------------------------------------------------------------

    internal fun normalize(input: String): String {
        val sb = StringBuilder(input.length + 16)
        for (ch in input) {
            val code = ch.code
            when {
                code in 0x064B..0x065F -> Unit          // harakat
                code == 0x0670 -> Unit                  // superscript alef
                code == 0x0640 -> Unit                  // tatweel
                ch in '\u0660'..'\u0669' -> sb.append('0' + (ch - '\u0660'))
                ch in '\u06F0'..'\u06F9' -> sb.append('0' + (ch - '\u06F0'))
                ch == '\u066B' -> sb.append('.')        // Arabic decimal separator
                ch == '\u066C' -> sb.append(' ')
                ch == '\u060C' -> sb.append(' ')        // Arabic comma
                ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ' || ch == 'ٲ' || ch == 'ٳ' -> sb.append('ا')
                ch == 'ى' -> sb.append('ي')
                ch == 'ة' -> sb.append('ه')
                ch == 'ؤ' -> sb.append('و')
                ch == 'ئ' -> sb.append('ي')
                ch == '×' || ch == '*' -> sb.append(" x ")
                ch == 'x' || ch == 'X' -> sb.append(" x ")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private class Tok(val text: String, val start: Int, val end: Int)

    /**
     * Splits into runs: digits (with at most the dots between them) and letters.
     * "٢٥سم" arrives already normalised as "25سم" and becomes "25" + "سم".
     */
    private fun tokenize(s: String): List<Tok> {
        val out = ArrayList<Tok>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (!isWordChar(c)) {
                i++
                continue
            }
            val runStart = i
            val digitRun = isDigitChar(c)
            while (i < s.length && isWordChar(s[i]) && isDigitChar(s[i]) == digitRun) i++
            var st = runStart
            var en = i
            if (digitRun) {
                while (st < en && s[st] == '.') st++
                while (en > st && s[en - 1] == '.') en--
            }
            if (en > st) out.add(Tok(s.substring(st, en), st, en))
        }
        return out
    }

    private fun isWordChar(c: Char) = c.isLetterOrDigit() || c == '.'

    private fun isDigitChar(c: Char) = c in '0'..'9' || c == '.'

    private fun numericValue(t: String): Double? {
        if (t.isEmpty()) return null
        var dots = 0
        for (c in t) {
            when {
                c == '.' -> dots++
                c in '0'..'9' -> Unit
                else -> return null
            }
        }
        if (dots > 1) return null
        return t.toDoubleOrNull()
    }

    /** Drops a leading "ال" so "الحيطة" and "حيطة" are the same word. */
    private fun base(w: String): String =
        if (w.length > 2 && w.startsWith("ال")) w.substring(2) else w

    private val POSSESSIVE_SUFFIXES = listOf("ها", "هم", "ه", "ك")

    /** "ارتفاعها" and "ارتفاع" are the same role word; "قطرها" and "قطر" the same. */
    private fun stripPossessive(w: String): String {
        for (suffix in POSSESSIVE_SUFFIXES) {
            if (w.length > suffix.length + 2 && w.endsWith(suffix)) return w.dropLast(suffix.length)
        }
        return w
    }

    /** Exact spelling first, then without "ال", then without a possessive suffix. */
    private fun <V> lookup(map: Map<String, V>, word: String): V? {
        map[word]?.let { return it }
        val b = base(word)
        map[b]?.let { return it }
        return map[stripPossessive(b)]
    }

    private fun inSet(set: Set<String>, word: String): Boolean =
        set.contains(word) || set.contains(base(word)) || set.contains(stripPossessive(base(word)))

    /** A place word after a preposition names where the thing sits, not a second shape. */
    private fun anchorFor(kind: ShapeKind): Anchor = when (kind) {
        ShapeKind.WALL -> Anchor.WALL
        ShapeKind.CEILING -> Anchor.CEILING
        ShapeKind.FLOOR -> Anchor.FLOOR
        else -> Anchor.UNSPECIFIED
    }

    // ----------------------------------------------------------------------------------
    // Vocabulary
    // ----------------------------------------------------------------------------------

    private val KIND_WORDS: Map<String, ShapeKind> = mapOf(
        "حيطه" to ShapeKind.WALL, "حيط" to ShapeKind.WALL, "حايط" to ShapeKind.WALL,
        "حيطان" to ShapeKind.WALL, "حوايط" to ShapeKind.WALL, "حيطات" to ShapeKind.WALL,
        "سقف" to ShapeKind.CEILING, "سقوف" to ShapeKind.CEILING, "اسقف" to ShapeKind.CEILING,
        "ارضيه" to ShapeKind.FLOOR, "ارض" to ShapeKind.FLOOR, "ارضيات" to ShapeKind.FLOOR,
        "فتحه" to ShapeKind.OPENING, "فتحات" to ShapeKind.OPENING, "برواز" to ShapeKind.OPENING,
        "براويز" to ShapeKind.OPENING, "سبوت" to ShapeKind.OPENING, "سبوتات" to ShapeKind.OPENING,
        "حلقه" to ShapeKind.OPENING,
        "مستطيل" to ShapeKind.RECTANGLE, "مستطيله" to ShapeKind.RECTANGLE,
        "دايره" to ShapeKind.CIRCLE, "دواير" to ShapeKind.CIRCLE,
        "خط" to ShapeKind.LINE, "خطوط" to ShapeKind.LINE, "شرطه" to ShapeKind.LINE
    )

    /** Plural words that carry a count. A few of them also tell us the kind. */
    private val COUNT_WORDS: Map<String, ShapeKind?> = mapOf(
        "سبوتات" to ShapeKind.OPENING,
        "فتحات" to ShapeKind.OPENING,
        "لمبات" to ShapeKind.OPENING,
        "براويز" to ShapeKind.OPENING,
        "قطع" to null,
        "وحدات" to null,
        "حلقات" to ShapeKind.OPENING
    )

    private val UNIT_WORDS: Map<String, LengthUnit> = mapOf(
        "متر" to LengthUnit.METRE, "متره" to LengthUnit.METRE, "مترو" to LengthUnit.METRE,
        "امتار" to LengthUnit.METRE, "مترات" to LengthUnit.METRE, "م" to LengthUnit.METRE,
        "سم" to LengthUnit.CENTIMETRE, "سنتي" to LengthUnit.CENTIMETRE,
        "سنتيم" to LengthUnit.CENTIMETRE, "سنتيمتر" to LengthUnit.CENTIMETRE,
        "سنتيمتره" to LengthUnit.CENTIMETRE, "سنتمتر" to LengthUnit.CENTIMETRE,
        "سنتيمترات" to LengthUnit.CENTIMETRE
    )

    /** "مترين" is not one metre, it is two: handled as a number plus a unit. */
    private val DUAL_UNIT_WORDS: Map<String, Pair<Double, LengthUnit>> = mapOf(
        "مترين" to (2.0 to LengthUnit.METRE),
        "سنتيمترين" to (2.0 to LengthUnit.CENTIMETRE)
    )

    private val UNSUPPORTED_UNIT_WORDS: Set<String> = setOf(
        "مم", "مللي", "مليمتر", "ميلليمتر", "ملم", "ممتر",
        "كيلو", "كيلومتر", "كم",
        "بوصه", "انش", "انشه", "قدم", "يارده", "يارده"
    )

    /** Words that make a unit an area or a volume: "متر مربع" is not a length. */
    private val AREA_TAIL: Set<String> = setOf("مربع", "مربعه", "مكعب", "مكعبه")

    private val FRACTIONS: Map<String, Double> = mapOf(
        "نص" to 0.5, "نصف" to 0.5,
        "ربع" to 0.25, "ربعه" to 0.25
    )

    private val BAD_FRACTIONS: Set<String> = setOf("تلت", "ثلث", "تلتين", "ثلثين")

    private val PREPOSITIONS: Set<String> = setOf(
        "على", "علي", "في", "من", "جوه", "تحت", "فوق", "عند", "وسط", "بين"
    )

    private val DIM_SEPARATORS: Set<String> = setOf("في", "x")

    private val POSITION_MARKERS: Set<String> = setOf("على", "علي", "يبعد", "بعد")

    private val SPACING_MARKERS: Set<String> = setOf(
        "كل", "بينهم", "بينها", "المسافه", "مسافه", "المسافات", "مسافات", "بين"
    )

    private val COUNT_MARKERS: Set<String> = setOf("عدد", "عددهم")

    private val ANCHOR_WORDS: Map<String, Anchor> = mapOf(
        "حيطه" to Anchor.WALL, "حيط" to Anchor.WALL, "حايط" to Anchor.WALL,
        "ركنه" to Anchor.CORNER, "ركن" to Anchor.CORNER, "زاويه" to Anchor.CORNER,
        "سقف" to Anchor.CEILING, "ارض" to Anchor.FLOOR, "ارضيه" to Anchor.FLOOR,
        "شمال" to Anchor.LEFT, "يمين" to Anchor.RIGHT
    )

    private val ROLE_WORDS: Map<String, MeasureRole> = mapOf(
        "طول" to MeasureRole.LENGTH, "طوله" to MeasureRole.LENGTH,
        "عرض" to MeasureRole.WIDTH, "عرضه" to MeasureRole.WIDTH,
        "ارتفاع" to MeasureRole.HEIGHT, "ارتفاعه" to MeasureRole.HEIGHT,
        "قطر" to MeasureRole.DIAMETER, "قطره" to MeasureRole.DIAMETER
    )

    /**
     * Numbers as people say and type them, already in normalised spelling.
     * Everything is additive when joined with "و" ("مية وعشرين" = 120), which is how
     * Arabic builds 21-99 and 101-999.
     */
    private val NUMBER_WORDS: Map<String, Double> = buildMap {
        put("صفر", 0.0)
        put("واحد", 1.0); put("واحده", 1.0); put("احد", 1.0)
        put("اتنين", 2.0); put("اثنين", 2.0); put("تنين", 2.0)
        put("اتنان", 2.0); put("اثنان", 2.0); put("اتنتين", 2.0); put("اثنتين", 2.0)
        put("تلاته", 3.0); put("تلات", 3.0); put("ثلاثه", 3.0); put("ثلاث", 3.0)
        put("اربعه", 4.0); put("اربع", 4.0)
        put("خمسه", 5.0); put("خمس", 5.0)
        put("سته", 6.0); put("ست", 6.0)
        put("سبعه", 7.0); put("سبع", 7.0)
        put("تمانيه", 8.0); put("تمنيه", 8.0); put("ثمانيه", 8.0)
        put("تمان", 8.0); put("تمن", 8.0); put("ثمان", 8.0)
        put("تسعه", 9.0); put("تسع", 9.0)
        put("عشره", 10.0); put("عشر", 10.0)
        put("حداشر", 11.0); put("احداشر", 11.0); put("حدعشر", 11.0); put("احدعشر", 11.0)
        put("اتناشر", 12.0); put("اثناشر", 12.0); put("اتنعشر", 12.0); put("اثنعشر", 12.0)
        put("تلاتاشر", 13.0); put("تلتاشر", 13.0); put("تلاتعشر", 13.0)
        put("اربعتاشر", 14.0); put("اربعطاشر", 14.0)
        put("خمستاشر", 15.0); put("خمسطاشر", 15.0)
        put("ستاشر", 16.0); put("سطاشر", 16.0)
        put("سبعتاشر", 17.0)
        put("تمنتاشر", 18.0); put("تمانتاشر", 18.0)
        put("تسعتاشر", 19.0)
        put("عشرين", 20.0)
        put("تلاتين", 30.0); put("ثلاثين", 30.0)
        put("اربعين", 40.0)
        put("خمسين", 50.0)
        put("ستين", 60.0)
        put("سبعين", 70.0)
        put("تمانين", 80.0); put("تمنين", 80.0); put("ثمانين", 80.0)
        put("تسعين", 90.0)
        put("ميه", 100.0); put("مايه", 100.0); put("مئه", 100.0)
        put("ميتين", 200.0)
        put("تلتميه", 300.0); put("تلاتميه", 300.0); put("ثلثميه", 300.0)
        put("اربعميه", 400.0)
        put("خمسميه", 500.0)
        put("ستميه", 600.0)
        put("سبعميه", 700.0)
        put("تمنميه", 800.0); put("تمانميه", 800.0); put("ثمانمايه", 800.0)
        put("تسعميه", 900.0)
        put("الف", 1000.0)
        put("الفين", 2000.0)
    }

    /** "تلات تلاف" = 3000: a multiplier, not an addend. */
    private val THOUSAND_MULTIPLIERS: Set<String> = setOf("تلاف", "الاف")

    // ----------------------------------------------------------------------------------
    // Atoms
    // ----------------------------------------------------------------------------------

    private sealed class Atom {
        abstract val start: Int
        abstract val end: Int

        class Kind(val kind: ShapeKind, val phrase: String, override val start: Int, override val end: Int) : Atom()
        class Num(val value: Double, override val start: Int, override val end: Int) : Atom()
        class UnitA(val unit: LengthUnit, override val start: Int, override val end: Int) : Atom()
        class Frac(val value: Double, override val start: Int, override val end: Int) : Atom()
        class BadFrac(val source: String, override val start: Int, override val end: Int) : Atom()
        class BadUnit(val source: String, override val start: Int, override val end: Int) : Atom()
        class DimSep(override val start: Int, override val end: Int) : Atom()
        class PosMark(override val start: Int, override val end: Int) : Atom()
        class SpacingMark(override val start: Int, override val end: Int) : Atom()
        class CountMark(override val start: Int, override val end: Int) : Atom()
        class CountWord(val kind: ShapeKind?, override val start: Int, override val end: Int) : Atom()
        class AnchorA(val anchor: Anchor, override val start: Int, override val end: Int) : Atom()
        class RoleA(val role: MeasureRole, override val start: Int, override val end: Int) : Atom()
        class Word(override val start: Int, override val end: Int) : Atom()
    }

    private class Core(val text: String, val joined: Boolean)

    /** Is this a word this parser knows, in any of its vocabularies? */
    private fun isKnownWord(w: String): Boolean =
        lookup(NUMBER_WORDS, w) != null ||
            lookup(FRACTIONS, w) != null ||
            inSet(THOUSAND_MULTIPLIERS, w) ||
            numericValue(w) != null ||
            lookup(KIND_WORDS, w) != null ||
            lookup(UNIT_WORDS, w) != null ||
            lookup(DUAL_UNIT_WORDS, w) != null ||
            lookup(ROLE_WORDS, w) != null ||
            lookup(ANCHOR_WORDS, w) != null ||
            COUNT_WORDS.containsKey(w) ||
            inSet(SPACING_MARKERS, w) ||
            inSet(POSITION_MARKERS, w) ||
            inSet(COUNT_MARKERS, w)

    /**
     * "وعشرين" is "عشرين" glued to the conjunction "و": that "و" is what makes 100+20, and
     * "وعرضها" is "عرضها" glued to the same conjunction.
     */
    private fun core(tok: String): Core {
        if (tok.length > 1 && tok[0] == 'و') {
            val rest = tok.substring(1)
            if (isKnownWord(rest)) return Core(rest, true)
        }
        return Core(tok, false)
    }

    private fun atomize(norm: String): List<Atom> {
        val tokens = tokenize(norm)
        val atoms = ArrayList<Atom>()
        var i = 0
        var prevWasPreposition = false

        while (i < tokens.size) {
            val t = tokens[i]
            val c = core(t.text)
            val w = c.text
            val b = base(w)
            val nextC = if (i + 1 < tokens.size) core(tokens[i + 1].text) else Core("", false)
            val nextW = nextC.text
            val nextIsQuantity = lookup(NUMBER_WORDS, nextW) != null ||
                numericValue(nextW) != null ||
                lookup(FRACTIONS, nextW) != null ||
                lookup(UNIT_WORDS, nextW) != null ||
                lookup(DUAL_UNIT_WORDS, nextW) != null

            // "نصف قطر" / "نص قطر" is a radius, not a half of something.
            if ((w == "نصف" || w == "نص") && lookup(ROLE_WORDS, nextW) == MeasureRole.DIAMETER) {
                atoms.add(Atom.RoleA(MeasureRole.RADIUS, t.start, tokens[i + 1].end))
                i += 2
                prevWasPreposition = false
                continue
            }

            // "من الحيطة" / "من الركنة": what a position is measured from.
            if (base(w) == "من") {
                val anchor = lookup(ANCHOR_WORDS, nextW)
                if (anchor != null) {
                    atoms.add(Atom.AnchorA(anchor, t.start, tokens[i + 1].end))
                    i += 2
                    prevWasPreposition = false
                    continue
                }
            }

            // "في" is a dimension separator only when a quantity follows it.
            if (DIM_SEPARATORS.contains(w) && nextIsQuantity) {
                atoms.add(Atom.DimSep(t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }

            // "كل ٣٠ سم" / "المسافة بينهم ٣٠"
            if (inSet(SPACING_MARKERS, w)) {
                atoms.add(Atom.SpacingMark(t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }

            // "على خمسين من الحيطة". Checked before the plain prepositions, or "على"
            // would be swallowed as an ordinary preposition and the position lost.
            if (inSet(POSITION_MARKERS, w)) {
                atoms.add(Atom.PosMark(t.start, t.end))
                i++
                prevWasPreposition = true
                continue
            }

            if (inSet(PREPOSITIONS, w)) {
                atoms.add(Atom.Word(t.start, t.end))
                i++
                prevWasPreposition = true
                continue
            }

            if (COUNT_WORDS.containsKey(w) || COUNT_WORDS.containsKey(base(w))) {
                atoms.add(Atom.CountWord(COUNT_WORDS[w] ?: COUNT_WORDS[base(w)], t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }

            // A shape word after a preposition is a place, not a second shape:
            // "سبوت على السقف" is one shape (an opening) on the ceiling.
            val kindWord = lookup(KIND_WORDS, w)
            if (kindWord != null) {
                if (prevWasPreposition) {
                    atoms.add(Atom.AnchorA(anchorFor(kindWord), t.start, t.end))
                } else {
                    atoms.add(Atom.Kind(kindWord, t.text, t.start, t.end))
                }
                i++
                prevWasPreposition = false
                continue
            }

            // Units, including the ones we deliberately do not handle.
            if (inSet(UNSUPPORTED_UNIT_WORDS, w)) {
                atoms.add(Atom.BadUnit(t.text, t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }
            val unit = lookup(UNIT_WORDS, w)
            if (unit != null) {
                if (inSet(AREA_TAIL, nextW)) {
                    atoms.add(Atom.BadUnit("${t.text} ${tokens[i + 1].text}", t.start, tokens[i + 1].end))
                    i += 2
                } else {
                    atoms.add(Atom.UnitA(unit, t.start, t.end))
                    i++
                }
                prevWasPreposition = false
                continue
            }
            val dual = lookup(DUAL_UNIT_WORDS, w)
            if (dual != null) {
                atoms.add(Atom.Num(dual.first, t.start, t.end))
                atoms.add(Atom.UnitA(dual.second, t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }

            // Fractions.
            val frac = lookup(FRACTIONS, w)
            if (frac != null) {
                atoms.add(Atom.Frac(frac, t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }
            if (inSet(BAD_FRACTIONS, w)) {
                atoms.add(Atom.BadFrac(t.text, t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }

            // Numbers.
            val numberWord = lookup(NUMBER_WORDS, w)
            if (numberWord != null) {
                addNumber(atoms, numberWord, t.start, t.end, c.joined)
                i++
                prevWasPreposition = false
                continue
            }
            if (inSet(THOUSAND_MULTIPLIERS, w)) {
                val last = atoms.lastOrNull()
                if (last is Atom.Num) {
                    atoms[atoms.size - 1] = Atom.Num(last.value * 1000.0, last.start, t.end)
                } else {
                    atoms.add(Atom.Num(1000.0, t.start, t.end))
                }
                i++
                prevWasPreposition = false
                continue
            }
            val numeric = numericValue(t.text)
            if (numeric != null) {
                addNumber(atoms, numeric, t.start, t.end, c.joined)
                i++
                prevWasPreposition = false
                continue
            }

            // Markers.
            if (inSet(COUNT_MARKERS, w)) {
                atoms.add(Atom.CountMark(t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }
            val role = lookup(ROLE_WORDS, w)
            if (role != null) {
                atoms.add(Atom.RoleA(role, t.start, t.end))
                i++
                prevWasPreposition = false
                continue
            }

            atoms.add(Atom.Word(t.start, t.end))
            i++
            prevWasPreposition = false
        }
        return atoms
    }

    /**
     * Joins a number onto the previous one only when he glued it with "و":
     * "مية وعشرين" is 120, but "4 5" stays two numbers and gets refused rather than
     * silently becoming 9 or 45.
     */
    private fun addNumber(atoms: ArrayList<Atom>, value: Double, start: Int, end: Int, joined: Boolean) {
        val last = atoms.lastOrNull()
        if (joined && last is Atom.Num) {
            atoms[atoms.size - 1] = Atom.Num(last.value + value, last.start, end)
        } else {
            atoms.add(Atom.Num(value, start, end))
        }
    }

    // ----------------------------------------------------------------------------------
    // Assembly
    // ----------------------------------------------------------------------------------

    private class Chunk(
        val rawValue: Double,
        val unit: LengthUnit,
        val source: String,
        val start: Int,
        val end: Int,
        val roleHint: MeasureRole?,
        val afterDimSep: Boolean,
        val isPosition: Boolean,
        val isSpacing: Boolean,
        val isCount: Boolean,
        val anchor: Anchor
    )

    private fun unitToCm(value: Double, unit: LengthUnit): Double? = when (unit) {
        LengthUnit.METRE -> value * CM_PER_METRE
        LengthUnit.CENTIMETRE -> value
        LengthUnit.NONE -> null
    }

    private fun assemble(
        input: String,
        norm: String,
        atoms: List<Atom>,
        defaultUnit: LengthUnit?,
        defaultKind: ShapeKind?
    ): MeasureParse {
        val kinds = LinkedHashMap<ShapeKind, String>()
        var badFrac: Atom.BadFrac? = null
        var badUnit: Atom.BadUnit? = null
        var roleHint: MeasureRole? = null
        var pendingPosition = false
        var pendingSpacing = false
        var pendingCount = false
        var pendingDimSep = false
        var pendingAnchor = Anchor.UNSPECIFIED
        var leftoverAnchor = Anchor.UNSPECIFIED
        var dimSepCount = 0
        val chunks = ArrayList<Chunk>()

        var i = 0
        while (i < atoms.size) {
            val a = atoms[i]
            when (a) {
                is Atom.Kind -> {
                    if (!kinds.containsKey(a.kind)) kinds[a.kind] = a.phrase
                    i++
                }

                is Atom.BadFrac -> {
                    if (badFrac == null) badFrac = a
                    i++
                }

                is Atom.BadUnit -> {
                    if (badUnit == null) badUnit = a
                    i++
                }

                is Atom.RoleA -> {
                    roleHint = a.role
                    i++
                }

                is Atom.AnchorA -> {
                    pendingAnchor = a.anchor
                    leftoverAnchor = a.anchor
                    pendingPosition = false
                    i++
                }

                is Atom.PosMark -> {
                    pendingPosition = true
                    i++
                }

                is Atom.SpacingMark -> {
                    pendingSpacing = true
                    i++
                }

                is Atom.CountMark -> {
                    pendingCount = true
                    i++
                }

                is Atom.DimSep -> {
                    pendingDimSep = true
                    dimSepCount++
                    i++
                }

                is Atom.CountWord -> {
                    if (a.kind != null && !kinds.containsKey(a.kind)) kinds[a.kind] = ""
                    i++
                }

                is Atom.Num, is Atom.UnitA, is Atom.Frac -> {
                    val startPos = a.start
                    var endPos = a.end
                    var value = 1.0
                    var unit = LengthUnit.NONE
                    var j = i

                    val first = atoms[j]
                    if (first is Atom.Frac) {
                        value = first.value
                        j++
                    }
                    if (j < atoms.size) {
                        val maybeNum = atoms[j]
                        if (maybeNum is Atom.Num) {
                            value = maybeNum.value
                            endPos = maybeNum.end
                            j++
                        }
                    }
                    if (j < atoms.size) {
                        val maybeUnit = atoms[j]
                        if (maybeUnit is Atom.UnitA) {
                            unit = maybeUnit.unit
                            endPos = maybeUnit.end
                            j++
                        }
                    }
                    // "٢ متر ونص", "٢٥ سم وربع": the fraction is of the same unit.
                    while (j < atoms.size) {
                        val maybeFrac = atoms[j]
                        if (maybeFrac is Atom.Frac) {
                            value += maybeFrac.value
                            endPos = maybeFrac.end
                            j++
                        } else break
                    }
                    var isCount = pendingCount
                    if (j < atoms.size) {
                        val maybeCount = atoms[j]
                        if (maybeCount is Atom.CountWord) {
                            isCount = true
                            endPos = maybeCount.end
                            if (maybeCount.kind != null && !kinds.containsKey(maybeCount.kind)) {
                                kinds[maybeCount.kind] = ""
                            }
                            j++
                        }
                    }
                    // The anchor usually follows the number: "على ٥٠ من الحيطة".
                    var chunkAnchor = pendingAnchor
                    if (pendingPosition && j < atoms.size) {
                        val maybeAnchor = atoms[j]
                        if (maybeAnchor is Atom.AnchorA) {
                            chunkAnchor = maybeAnchor.anchor
                            endPos = maybeAnchor.end
                            j++
                        }
                    }
                    chunks.add(
                        Chunk(
                            rawValue = value,
                            unit = unit,
                            source = norm.substring(startPos, endPos),
                            start = startPos,
                            end = endPos,
                            roleHint = roleHint,
                            afterDimSep = pendingDimSep,
                            isPosition = pendingPosition,
                            isSpacing = pendingSpacing,
                            isCount = isCount,
                            anchor = chunkAnchor
                        )
                    )
                    roleHint = null
                    pendingPosition = false
                    pendingSpacing = false
                    pendingCount = false
                    pendingDimSep = false
                    pendingAnchor = Anchor.UNSPECIFIED
                    i = j
                }

                else -> i++
            }
        }

        // ---- counts, spacing, position -------------------------------------------------
        var count: ItemCount? = null
        var spacing: Spacing? = null
        var position: Position? = null
        var secondPosition = false
        var missingUnit: Chunk? = null
        val measureChunks = ArrayList<Chunk>()

        for (c in chunks) {
            val effectiveUnit = if (c.unit == LengthUnit.NONE && defaultUnit != null) defaultUnit else c.unit
            val cm = unitToCm(c.rawValue, effectiveUnit)
            when {
                c.isCount -> if (count == null) {
                    count = ItemCount(c.rawValue.toInt(), c.source, c.start, c.end)
                }

                c.isSpacing -> {
                    if (spacing == null) {
                        spacing = Spacing(
                            c.rawValue, effectiveUnit, c.unit != LengthUnit.NONE, cm, c.source, c.start, c.end
                        )
                    }
                    if (cm == null && missingUnit == null) missingUnit = c
                }

                c.isPosition -> {
                    if (position == null) {
                        position = Position(
                            c.anchor, c.rawValue, effectiveUnit, c.unit != LengthUnit.NONE,
                            cm, c.source, c.start, c.end
                        )
                    } else {
                        secondPosition = true
                    }
                    if (cm == null && missingUnit == null) missingUnit = c
                }

                else -> measureChunks.add(c)
            }
        }

        // ---- roles ---------------------------------------------------------------------
        val roles = arrayOfNulls<MeasureRole>(measureChunks.size)
        for (k in measureChunks.indices) {
            val c = measureChunks[k]
            if (c.afterDimSep && k > 0) {
                if (roles[k - 1] == null) roles[k - 1] = MeasureRole.LENGTH
                if (roles[k] == null) roles[k] = MeasureRole.WIDTH
            }
        }
        for (k in measureChunks.indices) {
            if (roles[k] == null && measureChunks[k].roleHint != null) roles[k] = measureChunks[k].roleHint
        }
        for (k in measureChunks.indices) {
            if (roles[k] == null) roles[k] = if (k == 0) MeasureRole.LENGTH else MeasureRole.GENERIC
        }

        var roleConflict = false
        val used = HashSet<MeasureRole>()
        for (k in measureChunks.indices) {
            val r = roles[k]!!
            if (r == MeasureRole.GENERIC) roleConflict = true
            if (!used.add(r)) roleConflict = true
        }

        // A dimension pair shares one unit, the way people actually say it: "٤ في ٣ متر",
        // "٤ متر في ٣". Carried across the separator only, never across a preposition, and
        // `unitStated` keeps the difference visible to the caller.
        val effectiveUnits = Array(measureChunks.size) { measureChunks[it].unit }
        for (k in measureChunks.indices) {
            if (!measureChunks[k].afterDimSep || k == 0) continue
            if (effectiveUnits[k] == LengthUnit.NONE && effectiveUnits[k - 1] != LengthUnit.NONE) {
                effectiveUnits[k] = effectiveUnits[k - 1]
            }
            if (effectiveUnits[k - 1] == LengthUnit.NONE && effectiveUnits[k] != LengthUnit.NONE) {
                effectiveUnits[k - 1] = effectiveUnits[k]
            }
        }

        val measurements = ArrayList<Measurement>(measureChunks.size)
        for (k in measureChunks.indices) {
            val c = measureChunks[k]
            val unit = when {
                effectiveUnits[k] != LengthUnit.NONE -> effectiveUnits[k]
                defaultUnit != null -> defaultUnit
                else -> LengthUnit.NONE
            }
            val cm = unitToCm(c.rawValue, unit)
            if (cm == null && missingUnit == null) missingUnit = c
            measurements.add(
                Measurement(
                    role = roles[k]!!,
                    rawValue = c.rawValue,
                    unit = unit,
                    unitStated = c.unit != LengthUnit.NONE,
                    valueCm = cm,
                    source = c.source,
                    start = c.start,
                    end = c.end
                )
            )
        }

        // ---- refusal -------------------------------------------------------------------
        val kind = kinds.keys.firstOrNull() ?: defaultKind ?: ShapeKind.UNKNOWN
        val kindPhrase = kinds.values.firstOrNull { it.isNotEmpty() }

        val refusal: Refusal? = when {
            badFrac != null -> Refusal(
                RefusalReason.AMBIGUOUS_FRACTION,
                "'${badFrac.source}' is a third: it is not a round number of centimetres, so it is refused instead of rounded"
            )

            badUnit != null -> Refusal(
                RefusalReason.UNSUPPORTED_UNIT,
                "'${badUnit.source}' is not a unit this parser handles (metre and centimetre only)"
            )

            chunks.isEmpty() -> Refusal(
                RefusalReason.NO_MEASUREMENT,
                "no number and no count in the sentence"
            )

            kinds.size > 1 -> Refusal(
                RefusalReason.AMBIGUOUS_KIND,
                "more than one shape named: " + kinds.values.filter { it.isNotEmpty() }.joinToString(", ")
            )

            dimSepCount > 1 -> Refusal(
                RefusalReason.TOO_MANY_DIMENSIONS,
                "more than two dimensions in one shape"
            )

            missingUnit != null -> Refusal(
                RefusalReason.MISSING_UNIT,
                "'${missingUnit.source}' has no unit; pass a default unit or ask him"
            )

            secondPosition -> Refusal(
                RefusalReason.CONFLICTING_MEASUREMENTS,
                "more than one position in the sentence"
            )

            roleConflict -> Refusal(
                RefusalReason.CONFLICTING_MEASUREMENTS,
                "two measurements compete for the same role: " +
                    measurements.joinToString(", ") { "${it.role}=${it.rawValue}" }
            )

            kind == ShapeKind.UNKNOWN -> Refusal(
                RefusalReason.MISSING_KIND,
                "measurements found but no shape named"
            )

            else -> null
        }

        return MeasureParse(
            input = input,
            normalized = norm,
            kind = kind,
            kindPhrase = kindPhrase,
            measurements = measurements,
            position = position,
            spacing = spacing,
            count = count,
            unplacedAnchor = if (position != null) Anchor.UNSPECIFIED else leftoverAnchor,
            refusal = refusal
        )
    }
}

// --------------------------------------------------------------------------------------
// Result types, kept at file level so the caller can refer to them without a qualifier.
// --------------------------------------------------------------------------------------

typealias ShapeKind = ArabicMeasureParser.ShapeKind
typealias LengthUnit = ArabicMeasureParser.LengthUnit
typealias MeasureRole = ArabicMeasureParser.MeasureRole
typealias Anchor = ArabicMeasureParser.Anchor
typealias RefusalReason = ArabicMeasureParser.RefusalReason

data class Measurement(
    /** What this number measures. */
    val role: MeasureRole,
    /** The number exactly as he said it, in [unit]. */
    val rawValue: Double,
    /**
     * The unit this number was read in: the one he said, the one the other side of a
     * dimension pair carried, or the caller's default. NONE means none of those existed.
     */
    val unit: LengthUnit,
    /** True when he said this unit himself; false when it was carried over or defaulted. */
    val unitStated: Boolean,
    /** [rawValue] in centimetres, or null when no unit was said and none was defaulted. */
    val valueCm: Double?,
    /** The slice of [MeasureParse.normalized] this came from. */
    val source: String,
    val start: Int,
    val end: Int
)

data class Position(
    /** What the distance is measured from. */
    val anchor: Anchor,
    val rawValue: Double,
    /** The unit used: the one he said, or the caller's default. NONE if neither. */
    val unit: LengthUnit,
    /** True when he said this unit himself. */
    val unitStated: Boolean,
    val valueCm: Double?,
    val source: String,
    val start: Int,
    val end: Int
)

data class Spacing(
    val rawValue: Double,
    /** The unit used: the one he said, or the caller's default. NONE if neither. */
    val unit: LengthUnit,
    /** True when he said this unit himself. */
    val unitStated: Boolean,
    val valueCm: Double?,
    val source: String,
    val start: Int,
    val end: Int
)

data class ItemCount(
    val count: Int,
    val source: String,
    val start: Int,
    val end: Int
)

data class Refusal(
    val reason: RefusalReason,
    /** Diagnostic text for logs and QA. The screen should map [reason] to its own Arabic wording. */
    val detail: String
)

data class MeasureParse(
    val input: String,
    /** The text the parser actually worked on: digits folded to 0-9, letters unified. */
    val normalized: String,
    val kind: ShapeKind,
    /** The word that named the shape, as it appeared. */
    val kindPhrase: String?,
    val measurements: List<Measurement>,
    val position: Position?,
    val spacing: Spacing?,
    val count: ItemCount?,
    /**
     * A direction he gave with no distance ("خط ٢ متر من الشمال"): the shape is measured
     * correctly but the parser has nowhere to put the direction, so it hands it back
     * instead of dropping it. UNSPECIFIED when there is none.
     */
    val unplacedAnchor: Anchor,
    /** null means accepted: every field above can be used as-is. */
    val refusal: Refusal?
) {
    val accepted: Boolean get() = refusal == null

    fun ofRole(role: MeasureRole): Measurement? = measurements.firstOrNull { it.role == role }

    val lengthCm: Double? get() = ofRole(MeasureRole.LENGTH)?.valueCm
    val widthCm: Double? get() = ofRole(MeasureRole.WIDTH)?.valueCm
    val heightCm: Double? get() = ofRole(MeasureRole.HEIGHT)?.valueCm

    /** Diameter in cm. A radius is doubled here so the caller never has to remember to. */
    val diameterCm: Double?
        get() {
            ofRole(MeasureRole.DIAMETER)?.valueCm?.let { return it }
            val radius = ofRole(MeasureRole.RADIUS)?.valueCm
            return if (radius != null) radius * 2.0 else null
        }

    /** Area in cm2 when the sentence carried two dimensions. */
    val areaCm2: Double?
        get() {
            val l = lengthCm ?: return null
            val w = widthCm ?: return null
            return l * w
        }
}
