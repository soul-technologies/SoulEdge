package com.soultechnologies.souledge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.CutBoard
import com.soultechnologies.souledge.core.CutPiece
import com.soultechnologies.souledge.core.CutProposal
import com.soultechnologies.souledge.core.Cutting
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.ui.theme.Arabic
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.Surface3
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid

/**
 * The cutting plan. Three ways to cut the same shape are drawn; he picks one, or
 * adds a piece of his own and the boards are packed again. Nothing is chosen for
 * him, and the piece count is what the buy list already says for that shape.
 */
@Composable
fun CuttingScreen(
    state: AppState,
    startIndex: Int = 0,
    onBack: () -> Unit
) {
    val project = state.working ?: return
    if (project.rooms.isEmpty()) {
        Column(Modifier.fillMaxSize().background(Ink)) {
            TopBar(title = tr("خطة القص", "Cutting plan"), onBack = onBack)
            Text(
                tr("مفيش أشكال في المشروع.", "The job has no shapes yet."),
                style = MaterialTheme.typography.bodyMedium,
                color = TextMid,
                modifier = Modifier.padding(20.dp)
            )
        }
        return
    }
    var index by remember { mutableIntStateOf(startIndex.coerceIn(0, project.rooms.size - 1)) }
    var chosen by remember { mutableStateOf("along") }
    var adding by remember { mutableStateOf(false) }
    val room = project.rooms[index]
    val mine = state.cutPiecesFor(room.id)
    val proposals = remember(room, mine) {
        Cutting.proposals(room, mine)
    }
    val shown = proposals.firstOrNull { it.id == chosen } ?: proposals.first()
    val fewest = Cutting.fewest(proposals)
    val (fw, fd) = Layout.localSize(room)

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("خطة القص", "Cutting plan"),
            subtitle = tr(
                "${room.name.ifBlank { typeName(room.type) }} · ${Fmt.n1(fw / 100.0)} × ${Fmt.n1(fd / 100.0)} م",
                "${room.name.ifBlank { typeName(room.type) }} · ${Fmt.n1(fw / 100.0)} × ${Fmt.n1(fd / 100.0)} m"
            ),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)
        ) {
            item {
                if (project.rooms.size > 1) {
                    PillRow {
                        project.rooms.forEachIndexed { i, r ->
                            Pill(
                                text = r.name.ifBlank { typeName(r.type) },
                                selected = i == index
                            ) {
                                index = i
                                chosen = "along"
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    tr(
                        "القطع محسوبة على مقاس الشكل ومقاس اللوح اللي انت مختاره (${room.boardSize.wCm}×${room.boardSize.hCm}). لو الشكل مرسوم بإيدك، القطع على المستطيل اللي بيحوطه.",
                        "The pieces come from the shape's size and the board you picked (${room.boardSize.wCm}×${room.boardSize.hCm}). For a shape drawn by hand they use the box around it."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(12.dp))
            }

            items(proposals.size) { i ->
                val p = proposals[i]
                ProposalCard(
                    proposal = p,
                    selected = p.id == shown.id,
                    best = fewest != null && p.id == fewest.id && fewest.count < proposals.maxOf { it.count },
                    onPick = { chosen = p.id }
                )
                Spacer(Modifier.height(10.dp))
            }

            item {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("اللوح اللي اخترته", "The boards for your pick"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextHi,
                        modifier = Modifier.weight(1f)
                    )
                    MonoText("${shown.count} لوح", size = 13, color = Mint)
                }
                Spacer(Modifier.height(8.dp))
            }

            items((shown.boards.size + 1) / 2) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (k in 0 until 2) {
                        val bi = row * 2 + k
                        if (bi < shown.boards.size) {
                            Box(Modifier.weight(1f)) {
                                BoardCanvas(shown.boards[bi])
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            item {
                Spacer(Modifier.height(10.dp))
                EdgeCard(color = Surface2, padding = 14) {
                    Text(
                        tr("قطعة من عندك", "A piece of your own"),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextHi
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(
                            "لو عندك قطعة عايز تدخلها في نفس الألواح، اكتب مقاسها وهي هتتحسب مع الباقي.",
                            "If you have a piece to fit on the same boards, type its size and it is packed with the rest."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { adding = true },
                            color = Mint.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(tr("+ أضيف قطعة", "+ Add a piece"), color = Mint, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                    mine.forEach { piece ->
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tr(
                                    "${Fmt.n1(piece.wCm / 100.0)} × ${Fmt.n1(piece.hCm / 100.0)} م",
                                    "${Fmt.n1(piece.wCm / 100.0)} × ${Fmt.n1(piece.hCm / 100.0)} m"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextHi,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                tr("امسح", "remove"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Bad,
                                modifier = Modifier.clickable { state.removeCutPiece(room.id, piece.id) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    tr(
                        "الأرقام دي خطة قص، مش أمر شراء. عدد الألواح اللي هتشتريها لسه هو اللي في قائمة المشتريات، وممكن تختلف لو الخشب جه مقصوص.",
                        "This is a cutting plan, not a purchase order. The boards you buy are still the number on the buy list, and it can differ if the timber arrives pre-cut."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
        }
    }

    if (adding) {
        AddPieceDialog(
            onDone = { w, h ->
                adding = false
                if (w > 0 && h > 0) {
                    state.addCutPiece(
                        room.id,
                        CutPiece(
                            id = "mine-" + System.currentTimeMillis(),
                            labelAr = "قطعة بيدك",
                            wCm = w.toDouble().coerceAtMost(room.boardSize.wCm.toDouble()),
                            hCm = h.toDouble().coerceAtMost(room.boardSize.hCm.toDouble()),
                            mine = true
                        )
                    )
                }
            },
            onDismiss = { adding = false }
        )
    }
}

@Composable
private fun ProposalCard(
    proposal: CutProposal,
    selected: Boolean,
    best: Boolean,
    onPick: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Mint.copy(alpha = 0.12f) else Surface1)
            .clickable { onPick() }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (LocalLang.current == Lang.AR) proposal.nameAr else proposal.nameEn,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) Mint else TextHi,
                modifier = Modifier.weight(1f)
            )
            if (best) {
                Surface(color = Blue.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        tr("أقل ألواح", "Fewest boards"),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Blue
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MonoText("${proposal.count} لوح", size = 15, color = TextHi, weight = FontWeight.SemiBold)
            MonoText("${Fmt.n0(proposal.wastePercent)}% هدر", size = 15, color = TextMid)
            MonoText("${proposal.pieces.size} قطعة", size = 15, color = TextMid)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (LocalLang.current == Lang.AR) proposal.noteAr else proposal.noteEn,
            style = MaterialTheme.typography.labelSmall,
            color = TextLow
        )
    }
}

/** One board, drawn to scale with its pieces on it. */
@Composable
private fun BoardCanvas(board: CutBoard) {
    val measurer = rememberTextMeasurer()
    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio((board.wCm / board.hCm).toFloat())
                .clip(RoundedCornerShape(8.dp))
                .background(Surface2)
        ) {
            val s = minOf(size.width / board.wCm.toFloat(), size.height / board.hCm.toFloat())
            val w = board.wCm.toFloat() * s
            val h = board.hCm.toFloat() * s
            drawRect(
                color = Surface3,
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
            board.placed.forEach { p ->
                val x = p.xCm.toFloat() * s
                val y = p.yCm.toFloat() * s
                val pw = (p.wCm.toFloat() * s).coerceAtLeast(1f)
                val ph = (p.hCm.toFloat() * s).coerceAtLeast(1f)
                drawRect(
                    color = if (p.piece.mine) Blue.copy(alpha = 0.30f) else Mint.copy(alpha = 0.14f),
                    topLeft = Offset(x, y),
                    size = Size(pw, ph)
                )
                // The cut itself: a light line on a dark board, thick enough to
                // read on a phone and on a printed sheet.
                drawRect(
                    color = if (p.piece.mine) TextHi else Mint,
                    topLeft = Offset(x, y),
                    size = Size(pw, ph),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                )
                if (pw > 40f && ph > 22f) {
                    val st = TextStyle(fontFamily = Arabic, fontSize = 8.sp, color = TextHi)
                    val text = "${Fmt.n0(p.piece.wCm)}×${Fmt.n0(p.piece.hCm)}"
                    val m = measurer.measure(text, st)
                    if (m.size.width < pw - 4f) {
                        drawText(measurer, text, topLeft = Offset(x + 3f, y + 3f), style = st)
                    }
                }
            }
            drawRect(
                color = Line,
                topLeft = Offset.Zero,
                size = Size(w, h),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
        }
        Spacer(Modifier.height(4.dp))
        MonoText(
            "لوح ${board.index} · ${Fmt.n0(board.wastePercent)}% هدر",
            size = 10,
            color = TextLow
        )
    }
}

@Composable
private fun AddPieceDialog(onDone: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    var w by remember { mutableIntStateOf(60) }
    var h by remember { mutableIntStateOf(120) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            color = Surface3,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    tr("قطعة من عندك", "A piece of your own"),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("المقاس بالسنتيمتر.", "The size in centimetres."),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(tr("العرض", "Width"), w, "سم", Modifier.weight(1f)) { w = it }
                    NumField(tr("الطول", "Length"), h, "سم", Modifier.weight(1f)) { h = it }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onDismiss() },
                        color = Surface2,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(tr("سيبها", "Cancel"), color = TextHi, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onDone(w, h) },
                        color = Mint,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("ضيفها", "Add it"),
                                color = Color(0xFF07130C),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}
