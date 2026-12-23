package com.soultechnologies.souledge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import com.soultechnologies.souledge.ui.theme.Warn

/** One line of the shape menu: what it says, and what it does when he taps it. */
data class ShapeMenuItem(
    val labelAr: String,
    val labelEn: String,
    val noteAr: String = "",
    val noteEn: String = "",
    val color: Color = TextHi,
    val onPick: () -> Unit
)

/**
 * Everything about one shape, in one place, opened by a long press on the shape.
 *
 * It is a list and not a grid of icons on purpose: each line says what it does in his
 * own words, because a row of symbols is a puzzle and he asked for the opposite of a
 * puzzle. Every line is his order - nothing here runs by itself, and closing the menu
 * without picking anything changes nothing.
 */
@Composable
fun ShapeMenu(
    room: Room,
    items: List<ShapeMenuItem>,
    onClose: () -> Unit
) {
    val ar = LocalLang.current == Lang.AR
    val name = room.name.ifBlank { if (ar) "شكل" else "Shape" }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onClose() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            color = Surface1,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, color = TextHi)
                        Text(
                            if (ar) {
                                "${Fmt.n0(room.lengthCm.toDouble())} × ${Fmt.n0(room.widthCm.toDouble())} سم"
                            } else {
                                "${Fmt.n0(room.lengthCm.toDouble())} × ${Fmt.n0(room.widthCm.toDouble())} cm"
                            } + (if (room.locked) (if (ar) " · مقفول" else " · locked") else ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (room.locked) Warn else TextLow
                        )
                    }
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClose() },
                        color = Surface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (ar) "اقفل" else "Close",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMid
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(if (items.size > 6) 360.dp else 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items.forEach { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Ink)
                                .clickable {
                                    onClose()
                                    item.onPick()
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .background(item.color, RoundedCornerShape(50))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (ar) item.labelAr else item.labelEn,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = item.color
                                )
                                val note = if (ar) item.noteAr else item.noteEn
                                if (note.isNotBlank()) {
                                    Text(
                                        note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextLow
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The list of orders for one shape, built where the screen knows what it can do. */
object ShapeMenuBuilder {
    fun forPlan(
        room: Room,
        hasParent: Boolean,
        isOutline: Boolean,
        onDuplicate: () -> Unit,
        onDelete: () -> Unit,
        onEdit: () -> Unit,
        onRename: () -> Unit,
        onDetails: () -> Unit,
        onNote: () -> Unit,
        onLock: () -> Unit,
        onFlip: () -> Unit,
        onSplitLength: () -> Unit,
        onSplitWidth: () -> Unit,
        onFront: () -> Unit,
        onNest: () -> Unit,
        onUnnest: (() -> Unit)?,
        onCorners: (() -> Unit)?
    ): List<ShapeMenuItem> {
        val out = mutableListOf<ShapeMenuItem>()
        out.add(
            ShapeMenuItem(
                "افتح تفاصيله", "Open its details",
                "الكوفة والوسط والديكور اللي على الشكل ده",
                "The cove, the stretch and the decor on this shape",
                Mint
            ) { onEdit() }
        )
        out.add(
            ShapeMenuItem("نسخة منه", "Duplicate it", "نسخة تانية بنفس المقاس", "A second copy at the same size", Blue) { onDuplicate() }
        )
        out.add(
            ShapeMenuItem("سمّيه", "Name it", "اسم يبان على الرسمة", "A name that shows on the plan", TextHi) { onRename() }
        )
        out.add(
            ShapeMenuItem("مقاساته", "Its sizes", "الطول والعرض والارتفاع", "Length, width and height", TextHi) { onDetails() }
        )
        out.add(
            ShapeMenuItem("ملاحظة صوتية", "A voice note", "كلامك عن القطعة دي يتسجل معاها", "Your words about this piece, kept with it", TextHi) { onNote() }
        )
        out.add(
            ShapeMenuItem(
                if (room.locked) "افتح القفل" else "اقفله",
                if (room.locked) "Unlock it" else "Lock it",
                if (room.locked) "يرجع يتحرك بالإيد" else "يتثبّت وميتحركش بالغلط",
                if (room.locked) "It moves with the finger again" else "It stays put, so it cannot be moved by accident",
                if (room.locked) Mint else Warn
            ) { onLock() }
        )
        out.add(
            ShapeMenuItem("اعكسه", "Flip it", "يمين وشمال", "Left to right", TextHi) { onFlip() }
        )
        out.add(
            ShapeMenuItem("اقسمه بالطول", "Split it lengthways", "نصين متساويين", "Two equal halves", TextHi) { onSplitLength() }
        )
        out.add(
            ShapeMenuItem("اقسمه بالعرض", "Split it across", "نصين متساويين", "Two equal halves", TextHi) { onSplitWidth() }
        )
        out.add(
            ShapeMenuItem("قدّمه فوق", "Bring it to the front", "يبان فوق الأشكال التانية", "It draws over the others", TextHi) { onFront() }
        )
        if (!hasParent) {
            out.add(
                ShapeMenuItem("حطّه جوّه اللي تحته", "Put it inside what is under it", "يتحسب جوه الشكل اللي تحته", "It counts as inside the shape beneath it", Blue) { onNest() }
            )
        } else if (onUnnest != null) {
            out.add(
                ShapeMenuItem("طلّعه برّه", "Take it out", "يرجع شكل مستقل", "It goes back to being its own shape", Blue) { onUnnest() }
            )
        }
        if (isOutline && onCorners != null) {
            out.add(
                ShapeMenuItem("عدّل النقط", "Edit its corners", "تشيل نقطة أو تحط نقطة", "Take a corner out, or add one", TextHi) { onCorners() }
            )
        }
        out.add(
            ShapeMenuItem("امسحه", "Delete it", "يمشي من الرسمة خالص", "It leaves the drawing", Bad) { onDelete() }
        )
        return out
    }
}
