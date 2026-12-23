package com.soultechnologies.souledge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.MaterialInfo
import com.soultechnologies.souledge.core.Materials
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid

@Composable
fun PricesScreen(state: AppState, onBack: () -> Unit) {
    val prices = state.prices
    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("أسعارك", "Your prices"),
            subtitle = tr("تدخلها مرة واحدة، وكل شغل بعدها بيتحسب لوحده", "Enter once; every job after that is costed"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                // Room for the last card and the last price row to clear the bottom
                // edge: nothing on this screen should end cut off by the glass.
                bottom = 120.dp
            )
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Mint.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    if (prices.starter) {
                        Text(
                            tr("دي أسعار بداية لمصر (${com.soultechnologies.souledge.core.StarterPrices.MONTH})", "Starter prices for Egypt (${com.soultechnologies.souledge.core.StarterPrices.MONTH})"),
                            style = MaterialTheme.typography.titleSmall,
                            color = Mint
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr(
                                "مش عرض سعر ومش من مورد. عدّلها بأسعارك اللي بتشتري بيها، أو امسحها وابدأ فاضي.",
                                "Not a quote and not from a supplier. Edit them to what you actually pay, or clear them and start blank."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMid
                        )
                        Spacer(Modifier.height(10.dp))
                        Pill(text = tr("امسح الأسعار الجاهزة", "Clear the starter prices"), selected = false) {
                            state.clearStarterPrices()
                        }
                    } else {
                        Text(
                            tr("الأسعار اللي بتشتري بيها أنت", "The prices you actually pay"),
                            style = MaterialTheme.typography.titleSmall,
                            color = Mint
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr(
                                "التطبيق مش بيجيب أسعار من النت ولا من مورد. اللي مكتوب هنا هو اللي بيتحسب.",
                                "The app does not fetch prices from the web or a supplier. What is here is what gets costed."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMid
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Surface1, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        tr("نسبة الربح", "Margin"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMid
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 20, 25, 30, 40).forEach { m ->
                            Pill(text = "$m%", selected = prices.marginPercent == m) {
                                state.updatePrices(prices.copy(marginPercent = m))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            item { CustomMaterialsCard(state) }
            item {
                // The list had no heading: a column of numbers with nothing over it
                // makes him work out what he is looking at. The heading says it.
                Text(
                    tr("أسعار الخامات", "Material prices"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi,
                    modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)
                )
            }
            items(state.materials, key = { it.key }) { m: MaterialInfo ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (LocalLang.current == Lang.AR) m.nameAr else m.nameEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextHi
                        )
                        Text(
                            (if (LocalLang.current == Lang.AR) m.unitAr else m.unitEn) +
                                " · " + (if (LocalLang.current == Lang.AR) m.groupAr else m.groupEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLow
                        )
                    }
                    Column(Modifier.padding(start = 10.dp)) {
                        PriceField(
                            value = prices.price(m.key),
                            modifier = Modifier.width(150.dp)
                        ) { v ->
                            state.updatePrices(prices.with(m.key, v))
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(18.dp))
                Text(
                    tr(
                        "الحبايد محسوبة على شريط 3 م. لو بتشتري 4 م عدّلها من صفحة الغرفة.",
                        "Profiles are priced per 3 m length by default. If you buy 4 m, change it on the room screen."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
        }
    }
}

@Composable
fun AboutScreen(
    state: AppState,
    onBack: () -> Unit,
    onDiagnostics: () -> Unit = {}
) {
    Column(Modifier.fillMaxSize().background(Ink)) {
        val version = com.soultechnologies.souledge.BuildConfig.VERSION_NAME
        TopBar(title = "SoulEdge", subtitle = tr("الإصدار $version", "Version $version"), onBack = onBack)
        Column(Modifier.padding(horizontal = 18.dp)) {
            // The guide lives here: it opens itself once in the app's life, and after
            // that this is where he finds it, starts it again, or mutes its voice.
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Surface1, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text(
                    tr("الدليل التفاعلي", "The interactive guide"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "بيمشي معاك خطوة بخطوة على شغل تجريبي، ومش بيفتح لوحده تاني.",
                        "It walks you through a sample job step by step, and never opens by itself again."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMid
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                Text(
                    tr(
                        "خلصت ${com.soultechnologies.souledge.core.Guide.done(state.guideDone).size} من ${com.soultechnologies.souledge.core.Guide.steps.size} خطوة",
                        "${com.soultechnologies.souledge.core.Guide.done(state.guideDone).size} of ${com.soultechnologies.souledge.core.Guide.steps.size} steps done"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = Mint
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Pill(text = tr("آخر عطل", "Last fault"), selected = false) { onDiagnostics() }
                    Pill(
                        text = if (state.guideOn) tr("وقّف الدليل", "Stop the guide")
                        else tr("ابدأ الدليل", "Start the guide"),
                        selected = state.guideOn
                    ) {
                        if (state.guideOn) state.stopGuide() else state.startGuide()
                    }
                    Pill(text = tr("من الأول", "From the start"), selected = false) {
                        state.restartGuide()
                    }
                    Pill(
                        text = if (state.guideSound) tr("صوته شغال", "Sound on")
                        else tr("صوته مقفول", "Sound off"),
                        selected = state.guideSound
                    ) {
                        state.turnGuideSound(!state.guideSound)
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Surface1, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Text(
                    tr("حاسبة مقاسات الجبس بورد", "Gypsum board takeoff"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextHi
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(
                        "بتطلعلك كل الخامات اللي هتشتريها بالترتيب، بالكمية المحسوبة والوحدة اللي بتتباع بيها.",
                        "Every material you need, in buying order, with the calculated quantity and the sale unit."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMid
                )
            }
            Spacer(Modifier.height(14.dp))
            FactCard(
                tr("مسافة الأوميجا", "Omega spacing"),
                tr(
                    "كناوف بتقول 40–50 سم. السوق المصري بيعمل 60 سم، ومع الوقت السقف بيهبط. اختر 50 سم للشغل اللي هتسلمه.",
                    "Knauf specifies 40-50 cm. The Egyptian market often runs 60 cm, and the ceiling sags. Pick 50 cm for work you will hand over."
                )
            )
            Spacer(Modifier.height(10.dp))
            FactCard(
                tr("نظام التعليق", "Suspension"),
                tr(
                    "الجنش قطعة واحدة لكل نقطة. التيش نظام مختلف: أكمون + تيش + عصفورة + 2 صامولة لكل نقطة. متخلطهمش.",
                    "Jansh is one piece per point. A tish set is different parts: anchor + rod + clevis + 2 nuts per point. Never mix them."
                )
            )
            Spacer(Modifier.height(14.dp))
            FactCard(
                tr("الحساب مش التسعير", "It calculates, it does not price"),
                tr(
                    "التطبيق بيطلع الكميات اللي هتشتريها بالظبط، بس هو مش عارف أسعار السوق. كل سعر جوه التطبيق هو رقمك أنت، وبيتحسب على طول وقت ما تكتبه.",
                    "The app works out exactly what you will buy. It does not know market prices. Every price in it is your own number, used as soon as you type it."
                )
            )
            Spacer(Modifier.height(22.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("AHMED ADEL", color = TextHi, style = MaterialTheme.typography.titleSmall)
                Text("Soul Technologies", color = TextLow, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun FactCard(title: String, body: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Surface2, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = Mint)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodySmall, color = TextMid)
    }
}

/**
 * The materials the app does not know about. He types the name, the unit he buys
 * it in and the price; it stays in his own storage, so an update never loses it.
 */
@Composable
private fun CustomMaterialsCard(state: AppState) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var price by remember { mutableStateOf(0.0) }
    Column(
        Modifier
            .fillMaxWidth()
            .background(Surface1, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(
            tr("خاماتك انت", "Your own materials"),
            style = MaterialTheme.typography.titleSmall,
            color = Mint
        )
        Spacer(Modifier.height(4.dp))
        Text(
            tr(
                "أي خامة بتشتريها ومش موجودة في القايمة، اكتبها هنا بالسعر والوحدة، وهتفضل محفوظة بعد أي تحديث.",
                "Anything you buy that is not in the list: type it here with its unit and price, and it stays after any update."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = TextLow
        )
        if (state.customMaterials.isNotEmpty()) {
            state.customMaterials.forEach { c ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        c.nameAr + " · " + c.unitAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextHi,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        tr("امسح", "Remove"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Bad,
                        modifier = Modifier.clickable { state.removeCustomMaterial(c.key) }
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        TextFieldRow(tr("اسم الخامة", "Material name"), name, Modifier.fillMaxWidth()) { name = it }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextFieldRow(tr("الوحدة", "Unit"), unit, Modifier.weight(1f), placeholder = tr("قطعة، متر، لفة", "pc, m, roll")) { unit = it }
            Column(Modifier.weight(1f)) {
                Text(tr("السعر", "Price"), style = MaterialTheme.typography.labelMedium, color = TextMid)
                Spacer(Modifier.height(6.dp))
                PriceField(value = price, modifier = Modifier.fillMaxWidth()) { price = it }
            }
        }
        Spacer(Modifier.height(10.dp))
        Pill(text = tr("أضف الخامة", "Add the material"), selected = false) {
            if (name.isNotBlank()) {
                state.addCustomMaterial(name, unit, price)
                name = ""
                unit = ""
                price = 0.0
            }
        }
    }
}
