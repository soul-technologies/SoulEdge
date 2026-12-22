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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import java.util.Calendar

/**
 * The page the customer is handed the phone with. It shows the offer and nothing
 * else: no cost, no margin, no profit, no editing. His own notes stay off it,
 * because they are for him.
 */
@Composable
fun ClientScreen(state: AppState, onBack: () -> Unit) {
    val project = state.working ?: return
    val prices = state.prices
    val quote = project.quote(prices)
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("وضع العميل", "Client view"),
            subtitle = tr("العميل بيشوف العرض بس", "The customer sees the offer only"),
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
                        .clip(RoundedCornerShape(22.dp))
                        .background(Surface1)
                        .padding(20.dp)
                ) {
                    MonoText("SOULEDGE", size = 13, color = Mint)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        project.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextHi
                    )
                    if (project.customer.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(project.customer, style = MaterialTheme.typography.titleMedium, color = TextMid)
                    }
                    if (project.customerPhone.isNotBlank()) {
                        Text(project.customerPhone, style = MaterialTheme.typography.bodyMedium, color = TextLow)
                    }
                    if (project.customerAddress.isNotBlank()) {
                        Text(project.customerAddress, style = MaterialTheme.typography.bodyMedium, color = TextLow)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(dateAr(project.dateMs), style = MaterialTheme.typography.labelSmall, color = TextLow)
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.6f)))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        tr("الإجمالي", "Total"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextLow
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            Fmt.egp(quote),
                            color = Mint,
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = Mono)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tr("ج.م", "EGP"),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextMid,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    tr("الشغل", "The work"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi
                )
                Spacer(Modifier.height(8.dp))
            }

            items(project.rooms, key = { it.id }) { room: Room ->
                val area = Calc.netArea(room, project.rooms)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            room.name.ifBlank { typeName(room.type) },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextHi
                        )
                        Text(
                            if (LocalLang.current == Lang.AR) typeName(room.type) else typeNameEn(room.type),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLow
                        )
                    }
                    MonoText("${Fmt.n1(area)} م²", size = 14, color = TextMid)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.4f)))
            }

            item {
                Spacer(Modifier.height(18.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Surface1)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("مساحة الشغل", "Area of work"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextLow,
                            modifier = Modifier.weight(1f)
                        )
                        MonoText("${Fmt.n1(project.areaM2)} م²", size = 15, color = TextHi)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("المدفوع", "Paid"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextLow,
                            modifier = Modifier.weight(1f)
                        )
                        MonoText(Fmt.egp(project.paid) + " ج.م", size = 15, color = TextMid)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("الباقي", "Balance"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextLow,
                            modifier = Modifier.weight(1f)
                        )
                        MonoText(
                            Fmt.egp(project.balance(prices)) + " ج.م",
                            size = 15,
                            color = if (project.balance(prices) > 0) Mint else TextLow,
                            weight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Surface2)
                        .clickable {
                            val f = Snapshot3D.quoteImage(context, project, quote)
                            if (f != null) Snapshot3D.share(context, f)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        tr("شارك العرض بصورة الـ3D", "Share the offer with the 3D picture"),
                        color = TextHi,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    tr(
                        "الصفحة دي مبينة للعميل الشغل والإجمالي بس. التكلفة والربح مش ظاهرين عليها.",
                        "This page shows the customer the work and the total only. Cost and profit are not on it."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
        }
    }
}

/** The date as he reads it: Latin digits, Arabic month name. */
fun dateAr(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    return "${c.get(Calendar.DAY_OF_MONTH)} ${months[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR)}"
}
