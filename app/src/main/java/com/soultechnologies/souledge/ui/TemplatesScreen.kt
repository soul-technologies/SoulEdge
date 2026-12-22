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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.Template
import com.soultechnologies.souledge.core.Templates
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import kotlin.math.min

/**
 * Ready layouts. He picks one and it opens as a normal job - every shape editable,
 * every number his. Nothing is applied on its own: the screen only offers.
 */
@Composable
fun TemplatesScreen(
    state: AppState,
    onBack: () -> Unit,
    onStarted: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("قوالب جاهزة", "Ready layouts"),
            subtitle = tr("ابدأ من شقة نموذجية بدل ما ترسم من الصفر", "Start from a typical flat instead of drawing from zero"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)
        ) {
            item {
                Text(
                    tr(
                        "القالب بيفتح كمشروع عادي: عدّل أي شكل، امسح، زوّد، وغيّر أي رقم. القالب مش قيد.",
                        "A template opens as an ordinary job: edit any shape, delete, add, change any number. It is not locked."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(12.dp))
            }
            items(Templates.all, key = { it.id }) { t ->
                TemplateCard(t) {
                    state.newProjectFromTemplate(t)
                    onStarted()
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun TemplateCard(t: Template, onStart: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Surface1)
            .padding(14.dp)
    ) {
        Text(
            if (LocalLang.current == Lang.AR) t.nameAr else t.nameEn,
            style = MaterialTheme.typography.titleMedium,
            color = TextHi
        )
        Spacer(Modifier.height(4.dp))
        Text(
            tr(
                "${t.shapes} أشكال · ${Fmt.n1(t.areaM2)} م²",
                "${t.shapes} shapes · ${Fmt.n1(t.areaM2)} m²"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = Mint
        )
        Spacer(Modifier.height(10.dp))
        TemplatePlan(t.rooms, Modifier.fillMaxWidth().height(150.dp))
        Spacer(Modifier.height(10.dp))
        Text(
            if (LocalLang.current == Lang.AR) t.noteAr else t.noteEn,
            style = MaterialTheme.typography.bodySmall,
            color = TextMid
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onStart() },
                color = Mint,
                shape = RoundedCornerShape(14.dp)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        tr("ابدأ من القالب", "Start from this"),
                        color = Color(0xFF07130C),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
            Surface(
                color = Surface2,
                shape = RoundedCornerShape(14.dp)
            ) {
                Box(Modifier.height(48.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        tr("مش هيبدأ لوحده", "Nothing starts by itself"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                }
            }
        }
    }
}

/** The template's shapes drawn small, so he sees the layout before he picks it. */
@Composable
fun TemplatePlan(rooms: List<Room>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (rooms.isEmpty()) return@Canvas
        val b = Layout.bounds(rooms)
        val pad = 10f
        val s = min(
            (size.width - 2 * pad) / b.wCm.toFloat().coerceAtLeast(1f),
            (size.height - 2 * pad) / b.hCm.toFloat().coerceAtLeast(1f)
        )
        val ox = (size.width - b.wCm.toFloat() * s) / 2f - b.minX.toFloat() * s
        val oy = (size.height - b.hCm.toFloat() * s) / 2f - b.minY.toFloat() * s
        rooms.forEach { room ->
            val poly = Layout.footprint(room)
            val path = Path()
            poly.forEachIndexed { k, p ->
                val x = ox + p.xCm.toFloat() * s
                val y = oy + p.yCm.toFloat() * s
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            val c = shapeColor(room.type)
            drawPath(path, color = c.copy(alpha = 0.18f))
            drawPath(path, color = c.copy(alpha = 0.9f), style = Stroke(width = 1.6.dp.toPx()))
        }
        // A one metre bar, so the drawing has a scale he can read.
        val barCm = 100f
        val barPx = barCm * s
        if (barPx > 12f && barPx < size.width - 2 * pad) {
            val y = size.height - 8f
            drawLine(Line, Offset(size.width - pad - barPx, y), Offset(size.width - pad, y), strokeWidth = 2f)
        }
    }
}
