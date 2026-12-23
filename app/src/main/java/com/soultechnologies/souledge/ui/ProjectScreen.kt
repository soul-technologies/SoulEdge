package com.soultechnologies.souledge.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.TakeoffLine
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import com.soultechnologies.souledge.ui.theme.Warn

@Composable
fun ProjectScreen(
    state: AppState,
    onBack: () -> Unit,
    onOpenRoom: (Int) -> Unit,
    onQuote: () -> Unit = {},
    onEditor: () -> Unit = {},
    onThreeD: () -> Unit = {},
    onClient: () -> Unit = {},
    onCutting: () -> Unit = {}
) {
    val project = state.working ?: return
    val lines = project.lines()
    val cost = project.cost(state.prices)
    val quote = project.quote(state.prices)
    val context = LocalContext.current
    var addingNote by remember { mutableStateOf(false) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val path = JobPhotos.importUri(context, uri)
            if (path != null) state.addPhoto(path)
        }
    }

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
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                // Room for the last card and the last price row to clear the bottom
                // edge: nothing on this screen should end cut off by the glass.
                bottom = 120.dp
            )
        ) {
            item {
                // The 3D editor, right where he opens the job: the first thing he
                // reaches for, not a corner he has to find.
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .clickable { onThreeD() },
                    color = Mint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr("محرر 3D · الشغل مجسّم", "3D editor · the job in 3D"),
                                style = MaterialTheme.typography.titleMedium,
                                color = Mint
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tr(
                                    "شوف الشغل مجسّم، دوس على أي شكل تختاره وتعدّل مقاساته ولونه أو تمسحه.",
                                    "See the job in 3D, tap any shape to change its sizes and colour, or delete it."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMid
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("3D", style = MaterialTheme.typography.titleLarge, color = Mint)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            item {
                WarningsStrip(
                    project = project,
                    prices = state.prices,
                    onDismiss = { state.dismissWarning(it) },
                    onOpenRoom = { onOpenRoom(it) }
                )
                Spacer(Modifier.height(10.dp))
            }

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
                            tr("الرسم والمساحات · 2D", "Drawing and areas · 2D"),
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
                // The customer, kept with the job: the quote can be sent without
                // looking anything up, and the client page fills itself.
                EdgeCard(color = Surface1, padding = 14) {
                    Text(
                        tr("بيانات العميل", "The customer"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextHi
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(
                            "بتتحفظ مع المشروع، وبتظهر في العرض ووضع العميل.",
                            "Saved with the job, and shown on the quote and in the client view."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                    Spacer(Modifier.height(10.dp))
                    TextFieldRow(
                        label = tr("الاسم", "Name"),
                        value = project.customer,
                        placeholder = tr("اسم العميل", "Customer name"),
                        modifier = Modifier.fillMaxWidth()
                    ) { state.setCustomer(name = it) }
                    Spacer(Modifier.height(10.dp))
                    TextFieldRow(
                        label = tr("الموبايل", "Phone"),
                        value = project.customerPhone,
                        placeholder = "01xxxxxxxxx",
                        keyboard = androidx.compose.ui.text.input.KeyboardType.Phone,
                        modifier = Modifier.fillMaxWidth()
                    ) { state.setCustomer(phone = it) }
                    Spacer(Modifier.height(10.dp))
                    TextFieldRow(
                        label = tr("العنوان", "Address"),
                        value = project.customerAddress,
                        placeholder = tr("عنوان الشغل", "The site address"),
                        modifier = Modifier.fillMaxWidth()
                    ) { state.setCustomer(address = it) }
                }
                Spacer(Modifier.height(12.dp))

                EdgeCard(color = Surface1, padding = 14) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("صور وملاحظات", "Photos and notes"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextHi,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = Mint.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable { gallery.launch("image/*") }
                        ) {
                            Text(
                                tr("+ صورة", "+ Photo"),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Mint
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = Blue.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable { addingNote = true }
                        ) {
                            Text(
                                tr("+ ملاحظة", "+ Note"),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Blue
                            )
                        }
                    }
                    if (project.photos.isEmpty() && project.notes.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr(
                                "صوّر الشغل قبل ما تبدأ، واكتب اللي العميل طلبه. كله بيفضل مع المشروع.",
                                "Photograph the job before you start, and write down what the customer asked for. It all stays with the job."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLow
                        )
                    }
                    if (project.photos.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            project.photos.forEach { ph ->
                                Box {
                                    PhotoThumb(ph.path)
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Bad.copy(alpha = 0.85f))
                                            .clickable { state.removePhoto(ph.id) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("×", color = androidx.compose.ui.graphics.Color.White)
                                    }
                                }
                            }
                        }
                    }
                    project.notes.forEach { note ->
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                note.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMid,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                tr("امسح", "remove"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Bad,
                                modifier = Modifier.clickable { state.removeNote(note.id) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onClient() },
                        color = Surface2,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("وضع العميل", "Client view"),
                                color = TextHi,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onCutting() },
                        color = Surface2,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("خطة القص", "Cutting plan"),
                                color = TextHi,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            // Drawings only: the plan, its dimensions and the shape
                            // names. No prices and no quantities on this sheet.
                            val f = DrawingSheet.build(context, project)
                            if (f != null) {
                                Snapshot3D.share(context, f, "application/pdf")
                                state.markGuide(com.soultechnologies.souledge.core.GuideMilestone.EXPORT)
                            }
                        },
                    color = Surface2,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            tr("PDF للرسمة — خطة بالمقاسات", "PDF of the drawing - the plan with its sizes"),
                            color = TextHi,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "الرسمة بس: المقاسات وأسماء الأشكال. مفيش أسعار ولا كميات ولا قايمة مواد.",
                        "The drawing only: sizes and shape names. No prices, no quantities, no material list."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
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
                var editing by remember(line.key) { mutableStateOf(false) }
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
                                (if (LocalLang.current == Lang.AR) line.saleUnitAr else line.saleUnitEn) +
                                if (line.overridden) "  ·  " +
                                    tr(
                                        "رقمك انت (الحساب كان ${line.calculatedPieces})",
                                        "your number (calculated ${line.calculatedPieces})"
                                    )
                                else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (line.overridden) Warn else Mint,
                            modifier = Modifier.clickable { editing = !editing }
                        )
                        if (editing) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.width(150.dp)) {
                                    NumField(
                                        tr("الكمية", "Quantity"),
                                        project.overrides[line.key] ?: line.salePieces,
                                        ""
                                    ) { v -> state.overrideLine(line.key, v) }
                                }
                                Spacer(Modifier.width(10.dp))
                                if (project.overrides.containsKey(line.key)) {
                                    Text(
                                        tr("رجّع الحساب", "Back to calculated"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextLow,
                                        modifier = Modifier.clickable {
                                            state.clearOverride(line.key)
                                            editing = false
                                        }
                                    )
                                }
                            }
                        }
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

            item { ExtraLinesCard(state, project) }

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

    if (addingNote) {
        NoteDialog(
            onDone = { text ->
                addingNote = false
                state.addNote(text)
            },
            onDismiss = { addingNote = false }
        )
    }
}

/** A note he types on the job. It stays with the project and off the client page. */
@Composable
private fun NoteDialog(onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Box(
        Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            color = Surface2,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    tr("ملاحظة على المشروع", "A note on the job"),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("بتفضل مع المشروع، ومش بتظهر في وضع العميل.", "It stays with the job, and never shows in the client view."),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(12.dp))
                TextFieldRow(
                    label = tr("الملاحظة", "The note"),
                    value = text,
                    placeholder = tr("مثلاً: العميل عايز البيت نور بطنية ٢٠ سم", "For example: the customer wants a 20 cm cove"),
                    modifier = Modifier.fillMaxWidth()
                ) { text = it }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).clickable { onDismiss() },
                        color = Surface1,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(tr("سيبها", "Cancel"), color = TextHi, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).clickable { onDone(text) },
                        color = Mint,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("ضيفها", "Add it"),
                                color = androidx.compose.ui.graphics.Color(0xFF07130C),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lines he adds to this job by hand, for the things the takeoff cannot know about.
 * His material, his quantity, and the quantity stays his.
 */
@Composable
private fun ExtraLinesCard(state: AppState, project: com.soultechnologies.souledge.core.Project) {
    var open by remember { mutableStateOf(false) }
    var qty by remember { mutableStateOf(1) }
    var picked by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier
            .fillMaxWidth()
            .background(Surface1, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("بنود إضافية", "Extra lines"),
                style = MaterialTheme.typography.titleSmall,
                color = TextHi,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (open) tr("اقفل", "Close") else tr("أضف بند", "Add a line"),
                style = MaterialTheme.typography.labelMedium,
                color = Mint,
                modifier = Modifier.clickable { open = !open }
            )
        }
        if (project.extras.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            project.extras.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        e.nameAr + " × " + e.qty + " " + e.unitAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextHi,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        tr("امسح", "Remove"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Bad,
                        modifier = Modifier.clickable { state.removeExtra(e.id) }
                    )
                }
            }
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            Text(
                tr("اختار الخامة", "Pick the material"),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.materials.forEach { m ->
                    Pill(
                        text = if (LocalLang.current == Lang.AR) m.nameAr else m.nameEn,
                        selected = picked == m.key
                    ) { picked = m.key }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumField(tr("الكمية", "Quantity"), qty, "", Modifier.weight(1f)) { qty = it.coerceAtLeast(1) }
            }
            Spacer(Modifier.height(10.dp))
            val chosen = state.materials.firstOrNull { it.key == picked }
            Pill(text = tr("أضف البند", "Add the line"), selected = false) {
                if (chosen != null) {
                    state.addExtra(
                        chosen.nameAr, chosen.nameEn, chosen.unitAr, chosen.unitEn,
                        qty, chosen.key
                    )
                    picked = null
                    qty = 1
                    open = false
                }
            }
            if (chosen == null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("اختار خامة الأول.", "Pick a material first."),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
        }
    }
}
