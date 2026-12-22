package com.soultechnologies.souledge.core

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** One piece that has to come out of a board, in centimetres. */
data class CutPiece(
    val id: String,
    val labelAr: String,
    val wCm: Double,
    val hCm: Double,
    /** True when he typed this piece himself rather than the app deriving it. */
    val mine: Boolean = false
)

/** Where a piece sits on a board. */
data class PlacedPiece(
    val piece: CutPiece,
    val xCm: Double,
    val yCm: Double,
    val rotated: Boolean
) {
    val wCm: Double get() = if (rotated) piece.hCm else piece.wCm
    val hCm: Double get() = if (rotated) piece.wCm else piece.hCm
    val areaM2: Double get() = (piece.wCm / 100.0) * (piece.hCm / 100.0)
}

/** One board with its pieces on it. */
data class CutBoard(
    val index: Int,
    val wCm: Double,
    val hCm: Double,
    val placed: List<PlacedPiece>
) {
    val areaM2: Double get() = (wCm / 100.0) * (hCm / 100.0)
    val piecesM2: Double get() = placed.sumOf { it.areaM2 }
    val wastePercent: Double get() = if (areaM2 <= 0.0) 0.0 else (1.0 - piecesM2 / areaM2) * 100.0
}

/**
 * One way to cut the boards. There is never a single answer: which board a piece
 * comes off, and whether a piece is turned, changes the count. He picks.
 */
data class CutProposal(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val noteAr: String,
    val noteEn: String,
    val boards: List<CutBoard>,
    val pieces: List<CutPiece>
) {
    val count: Int get() = boards.size
    val boardsM2: Double get() = boards.sumOf { it.areaM2 }
    val piecesM2: Double get() = pieces.sumOf { (it.wCm / 100.0) * (it.hCm / 100.0) }
    val wastePercent: Double get() = if (boardsM2 <= 0.0) 0.0 else (1.0 - piecesM2 / boardsM2) * 100.0
}

/**
 * The cutting plan: how the boards he is about to buy get cut for one shape.
 *
 * Every piece here comes from the shape's own size through [Layout], never from a
 * separate guess, and the boards are the ones he set in the shape (120x240 or
 * 120x300). Nothing is chosen for him: the screen shows the proposals and he picks
 * one, or adds a piece of his own and it repacks.
 */
object Cutting {

    /** The shape's plan size, the bounding box when he drew a free outline. */
    fun footprintCm(room: Room): Pair<Double, Double> {
        val (w, h) = Layout.localSize(room)
        return w to h
    }

    /** Strips running along the shape's length: how a ceiling is normally boarded. */
    fun stripsAlongLength(room: Room): List<CutPiece> {
        val (l, d) = footprintCm(room)
        val bw = room.boardSize.wCm.toDouble()
        val bl = room.boardSize.hCm.toDouble()
        val out = ArrayList<CutPiece>()
        val strips = max(1, ceil(d / bw - 1e-9).toInt())
        for (i in 0 until strips) {
            val stripW = min(bw, d - i * bw).coerceAtLeast(1.0)
            val segments = max(1, ceil(l / bl - 1e-9).toInt())
            for (j in 0 until segments) {
                val segL = min(bl, l - j * bl).coerceAtLeast(1.0)
                out.add(
                    CutPiece(
                        id = "s-$i-$j",
                        labelAr = "${Fmt.n1(segL / 100.0)} × ${Fmt.n1(stripW / 100.0)} م",
                        wCm = stripW,
                        hCm = segL
                    )
                )
            }
        }
        return out
    }

    /** Strips running the other way: sometimes it is the shorter run that wastes less. */
    fun stripsAcross(room: Room): List<CutPiece> {
        val (l, d) = footprintCm(room)
        val bw = room.boardSize.wCm.toDouble()
        val bl = room.boardSize.hCm.toDouble()
        val out = ArrayList<CutPiece>()
        val strips = max(1, ceil(l / bw - 1e-9).toInt())
        for (i in 0 until strips) {
            val stripW = min(bw, l - i * bw).coerceAtLeast(1.0)
            val segments = max(1, ceil(d / bl - 1e-9).toInt())
            for (j in 0 until segments) {
                val segL = min(bl, d - j * bl).coerceAtLeast(1.0)
                out.add(
                    CutPiece(
                        id = "a-$i-$j",
                        labelAr = "${Fmt.n1(segL / 100.0)} × ${Fmt.n1(stripW / 100.0)} م",
                        wCm = stripW,
                        hCm = segL
                    )
                )
            }
        }
        return out
    }

    /**
     * Shelf packing: pieces go on a shelf across the board, and a new shelf starts
     * under it. When [allowRotate] is on a piece may be turned a quarter turn,
     * which is what saves a board when the offcuts are long and thin.
     */
    fun pack(
        pieces: List<CutPiece>,
        boardW: Double,
        boardH: Double,
        allowRotate: Boolean
    ): List<CutBoard> {
        if (pieces.isEmpty()) return emptyList()
        class Shelf(val y: Double, val h: Double, var used: Double)
        class Open(val w: Double, val h: Double) {
            val shelves = ArrayList<Shelf>()
            val placed = ArrayList<PlacedPiece>()
        }
        val boards = ArrayList<Open>()
        val sorted = pieces.sortedWith(compareByDescending<CutPiece> { it.hCm }.thenByDescending { it.wCm })

        fun tryPlace(b: Open, p: CutPiece, rotated: Boolean): Boolean {
            val w = if (rotated) p.hCm else p.wCm
            val h = if (rotated) p.wCm else p.hCm
            if (w > b.w + 1e-9 || h > b.h + 1e-9) return false
            for (s in b.shelves) {
                if (h <= s.h + 1e-9 && s.used + w <= b.w + 1e-9) {
                    b.placed.add(PlacedPiece(p, s.used, s.y, rotated))
                    s.used += w
                    return true
                }
            }
            val y = b.shelves.sumOf { it.h }
            if (y + h <= b.h + 1e-9) {
                b.shelves.add(Shelf(y, h, w))
                b.placed.add(PlacedPiece(p, 0.0, y, rotated))
                return true
            }
            return false
        }

        for (p in sorted) {
            var done = false
            for (b in boards) {
                if (tryPlace(b, p, false)) { done = true; break }
                if (allowRotate && tryPlace(b, p, true)) { done = true; break }
            }
            if (!done) {
                val b = Open(boardW, boardH)
                boards.add(b)
                if (!tryPlace(b, p, false)) {
                    if (allowRotate) tryPlace(b, p, true)
                }
            }
        }
        return boards.mapIndexed { i, b -> CutBoard(i + 1, b.w, b.h, b.placed) }
    }

    /**
     * The proposals for one shape. [mine] are pieces he added by hand; they are
     * cut with the rest, so his own offcut is not thrown away on paper.
     */
    fun proposals(room: Room, mine: List<CutPiece> = emptyList()): List<CutProposal> {
        val bw = room.boardSize.wCm.toDouble()
        val bh = room.boardSize.hCm.toDouble()
        val along = stripsAlongLength(room) + mine
        val across = stripsAcross(room) + mine
        val best = pack(along, bw, bh, allowRotate = true)
        val straight = pack(along, bw, bh, allowRotate = false)
        val other = pack(across, bw, bh, allowRotate = false)
        return listOf(
            CutProposal(
                id = "along",
                nameAr = "شرايح بالطول",
                nameEn = "Strips along the length",
                noteAr = "الألواح بتتقص شرايح بعرض ${bw.toInt()} سم وتمشي في طول الشكل. ده اللي بيتعمل في السقوف عادةً.",
                noteEn = "Boards cut into strips and run along the shape. The usual way a ceiling is boarded.",
                boards = straight,
                pieces = along
            ),
            CutProposal(
                id = "across",
                nameAr = "شرايح بالعرض",
                nameEn = "Strips across",
                noteAr = "نفس الشرايح بس في الاتجاه التاني. جرّبه لو الشكل ضيق وطويل.",
                noteEn = "The same strips the other way. Worth trying when the shape is long and narrow.",
                boards = other,
                pieces = across
            ),
            CutProposal(
                id = "turn",
                nameAr = "أقل هدر — بيتلف القطع",
                nameEn = "Least waste - pieces turned",
                noteAr = "نفس القطع بس بيتلف منها اللي ينفع، فبتدخل في أقل عدد ألواح. اتأكد إن اتجاه التعريق مايفرقش معاك.",
                noteEn = "The same pieces with the ones that fit turned a quarter, so fewer boards. Check the grain does not matter to you.",
                boards = best,
                pieces = along
            )
        )
    }

    /** The proposal with the fewest boards, so the screen can point at it without choosing it. */
    fun fewest(proposals: List<CutProposal>): CutProposal? =
        proposals.minByOrNull { it.count }
}
