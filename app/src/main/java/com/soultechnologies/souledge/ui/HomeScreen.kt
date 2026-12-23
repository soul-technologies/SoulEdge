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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid

@Composable
fun HomeScreen(
    state: AppState,
    onNewProject: () -> Unit,
    onOpenProject: (Project) -> Unit,
    onProjects: () -> Unit,
    onPrices: () -> Unit,
    onAbout: () -> Unit,
    onTemplates: () -> Unit = {}
) {
    val last = state.projects.firstOrNull()
    val totalArea = state.projects.sumOf { p -> p.rooms.sumOf { Calc.area(it) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Mint.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(size.width * 0.5f, -size.height * 0.1f),
                            radius = size.width * 0.75f
                        )
                    )
                }
        ) {
            Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 56.dp, bottom = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SOULEDGE",
                        color = Mint,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = Mono,
                            letterSpacing = 7.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    )
                    Spacer(Modifier.weight(1f))
                    val learn = LocalLearn.current
                    if (learn != null) LearnChip(onClick = learn)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    tr("حاسبة مقاسات الجبس بورد", "Gypsum board takeoff"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextHi
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "سقف فلات · بيت نور · حيطة تبطين · قاطع",
                        "Flat ceiling · Light cove · Lining · Partition"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMid
                )
            }
        }

        Column(Modifier.padding(horizontal = 18.dp)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onNewProject() },
                color = Mint,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Add, null, tint = Color(0xFF07130C), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        tr("مشروع جديد", "New job"),
                        color = Color(0xFF07130C),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        tr("ابدأ بالقياس", "Start measuring"),
                        color = Color(0xFF07130C).copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniStat(Modifier.weight(1f), tr("مساحة اتقاست", "Area measured"), Fmt.n1(totalArea), "م²")
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onProjects() },
                    color = Surface1,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(tr("مشاريعي", "My jobs"), style = MaterialTheme.typography.labelSmall, color = TextLow)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            MonoText(state.projects.size.toString(), size = 22, color = TextHi, weight = FontWeight.SemiBold)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                tr("افتح القائمة", "open the list"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Mint
                            )
                        }
                    }
                }
            }

            if (last != null) {
                Spacer(Modifier.height(18.dp))
                SectionLabel(tr("آخر شغل", "Recent job"))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenProject(last) },
                    color = Surface1,
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(last.name, style = MaterialTheme.typography.titleMedium, color = TextHi)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tr(
                                    tr("${arShapes(last.rooms.size)} · ${Fmt.n1(last.areaM2)} م²", "${enShapes(last.rooms.size)} · ${Fmt.n1(last.areaM2)} m²"),
                                    "${last.rooms.size} rooms · ${Fmt.n1(last.areaM2)} m²"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextLow
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            MonoText(Fmt.egp(last.cost(state.prices)), size = 16, color = Mint)
                            Text(
                                tr("تكلفة", "cost"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextLow
                            )
                        }
                        Icon(Icons.Filled.ChevronLeft, null, tint = TextLow, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(tr("أدوات", "Tools"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolCard(
                    Modifier.weight(1f),
                    tr("الأسعار", "Prices"),
                    tr("أسعارك مرة واحدة", "Your prices, once"),
                    Icons.Filled.Payments,
                    onPrices
                )
                ToolCard(
                    Modifier.weight(1f),
                    tr("عن التطبيق", "About"),
                    "SoulEdge " + com.soultechnologies.souledge.BuildConfig.VERSION_NAME,
                    Icons.Filled.Info,
                    onAbout
                )
            }

            Spacer(Modifier.height(12.dp))
            ToolCard(
                Modifier.fillMaxWidth(),
                tr("قوالب جاهزة", "Ready layouts"),
                tr("ابدأ من شقة نموذجية بدل ما ترسم من الصفر", "Start from a typical flat instead of drawing from zero"),
                Icons.Filled.Add,
                onTemplates
            )

            Spacer(Modifier.height(12.dp))
            // Site mode: one switch for a phone held in the sun, at arm's length.
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { state.turnSiteMode(!state.siteMode) },
                color = if (state.siteMode) Mint.copy(alpha = 0.12f) else Surface1,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("وضع الموقع", "Site mode"),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.siteMode) Mint else TextHi
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tr(
                                "كل حاجة أكبر، تقراها من بعيد والشمس عليك.",
                                "Everything bigger, readable at arm's length in the sun."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLow
                        )
                    }
                    Pill(
                        text = if (state.siteMode) tr("شغّال", "On") else tr("مقفول", "Off"),
                        selected = state.siteMode
                    ) { state.turnSiteMode(!state.siteMode) }
                }
            }

            Spacer(Modifier.height(30.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "AHMED ADEL",
                    color = TextMid,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = Mono,
                        letterSpacing = 3.sp,
                        fontSize = 11.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Soul Technologies",
                    color = TextLow,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun MiniStat(modifier: Modifier, label: String, value: String, unit: String) {
    Surface(
        modifier = modifier,
        color = Surface1,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextLow)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                MonoText(value, size = 22, color = TextHi, weight = FontWeight.SemiBold)
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(unit, style = MaterialTheme.typography.labelSmall, color = TextMid)
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable { onClick() },
        color = Surface2,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, null, tint = Mint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextHi)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextLow)
        }
    }
}
