package com.soultechnologies.souledge.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.TakeoffLine
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid

@Composable
fun ProjectScreen(
    state: AppState,
    onBack: () -> Unit,
    onOpenRoom: (Int) -> Unit,
    onQuote: () -> Unit = {},
    onEditor: () -> Unit = {}
) {
    val project = state.working ?: return
    val lines = project.lines()
    val cost = project.cost(state.prices)
    val quote = project.quote(state.prices)

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = project.name,
            subtitle = tr(
                tr("${arShapes(project.rooms.size)} · ${Fmt.n1(project.areaM2)} م²", "${enShapes(project.rooms.size)} · ${Fmt.n1(project.areaM2)} m²"),
                "${project.rooms.size} rooms · ${Fmt.n1(project.areaM2)} m²"
            ),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Surface1, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatBlock(
                            tr("التكلفة", "Cost"),
                            if (cost > 0) Fmt.egp(cost) else "-",
                            if (cost > 0) "ج.م" else "",
                            modifier = Modifier.weight(1f)
                        )
                        StatBlock(
                            tr("البيع +${project.marginPercent}%", "Quote +${project.marginPercent}%"),
                            if (quote > 0) Fmt.egp(quote) else "-",
                            if (quote > 0) "ج.م" else "",
                            color = Mint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("الربح", "Profit"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextLow,
                            modifier = Modifier.weight(1f)
                        )
                        MonoText(
                            if (cost > 0) Fmt.egp(quote - cost) + " ج.م" else "-",
                            size = 15,
                            color = Mint
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onEditor() },
                    color = Surface2,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            tr("محرر المشروع والرسم", "Project editor and drawing"),
                            color = TextHi,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onQuote() },
                    color = Mint,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            tr("عرض السعر للعميل", "Quote for the customer"),
                            color = androidx.compose.ui.graphics.Color(0xFF07130C),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("أشكال المشروع", "Shapes in the job"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextHi,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Mint.copy(alpha = 0.14f))
                            .clickable { state.addRoom() }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Add, null, tint = Mint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            tr("شكل", "Shape"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Mint
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            items(project.rooms.size) { i ->
                val room = project.rooms[i]
                val t = Calc.takeoff(room)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Surface1)
                        .clickable { onOpenRoom(i) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            room.name.ifBlank { typeName(room.type) },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextHi
                        )
                        Text(
                            typeName(room.type) + " · " + Fmt.n1(t.areaM2) + " م²",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLow
                        )
                    }
                    MonoText(
                        if (t.cost(state.prices) > 0) Fmt.egp(t.cost(state.prices)) else "-",
                        size = 14,
                        color = TextMid
                    )
                    Icon(
                        Icons.Filled.ChevronLeft,
                        null,
                        tint = TextLow,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { state.removeRoom(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Delete, null, tint = Bad.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    tr("قائمة الشراء للمشروع كله", "Buy list for the whole job"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "الكميات اتجمعت الأول وبعدين اتقرّبت، مش شكل شكل.",
                        "Quantities are summed first, then rounded once, not room by room."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(10.dp))
            }

            items(lines, key = { it.key }) { line: TakeoffLine ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (LocalLang.current == Lang.AR) line.nameAr else line.nameEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextHi
                        )
                        Text(
                            "${line.salePieces} × " +
                                (if (LocalLang.current == Lang.AR) line.saleUnitAr else line.saleUnitEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = Mint
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        MonoText(
                            Fmt.n2(line.exact) + " " +
                                (if (LocalLang.current == Lang.AR) line.unitAr else line.unitEn),
                            size = 14,
                            color = TextHi
                        )
                        MonoText(
                            if (state.prices.has(line.priceKey)) {
                                Fmt.egp(line.salePieces * state.prices.price(line.priceKey))
                            } else "-",
                            size = 11,
                            color = TextLow
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.5f)))
            }

            item {
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        tr("المدفوع من العميل", "Paid by the customer"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMid,
                        modifier = Modifier.weight(1f)
                    )
                    Column(Modifier.width(170.dp)) {
                        PriceField(value = project.paid) { v ->
                            state.setProject(project.copy(paid = v))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("الباقي", "Balance"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMid,
                        modifier = Modifier.weight(1f)
                    )
                    MonoText(
                        if (quote > 0) Fmt.egp(quote - project.paid) + " ج.م" else "-",
                        size = 15,
                        color = if (quote - project.paid > 0) Mint else TextLow,
                        weight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
