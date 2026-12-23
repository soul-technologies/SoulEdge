package com.soultechnologies.souledge.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.BoardSize
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.DetailKind
import com.soultechnologies.souledge.core.Details
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.MaterialKeys
import com.soultechnologies.souledge.core.Opening
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.Suspension
import com.soultechnologies.souledge.core.Takeoff
import com.soultechnologies.souledge.core.TakeoffLine
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Blue
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Line
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid
import com.soultechnologies.souledge.ui.theme.Warn
import kotlinx.coroutines.launch

@Composable
fun RoomScreen(
    state: AppState,
    index: Int,
    onBack: () -> Unit,
    onProject: () -> Unit,
    onDraw: () -> Unit = {},
    autoSheet: Boolean = false,
    slowMotion: Boolean = false
) {
    val project = state.working ?: return
    val room = project.rooms.getOrNull(index) ?: return
    // The same takeoff the project uses: a shape with something nested inside it
    // bills its own area minus what he asked to deduct, here too.
    val takeoff = remember(room, project.rooms) {
        val off = Calc.deduction(room, project.rooms)
        val label = Calc.children(project.rooms, room).filter { it.deductFromParent }
            .joinToString("، ") { it.name.ifBlank { "شكل" } }
        Calc.takeoff(room, Calc.netArea(room, project.rooms), off, label.ifBlank { null })
    }
    var expanded by remember { mutableStateOf(false) }
    val build = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var animateToken by remember { mutableStateOf(0) }
    var sheet by remember { mutableStateOf<TakeoffLine?>(null) }
    var opened by remember { mutableStateOf(false) }

    fun update(r: Room) {
        state.updateRoom(index, r)
        if (r.type == room.type) {
            scope.launch { build.snapTo(1f) }
        } else {
            animateToken++
        }
    }

    LaunchedEffect(animateToken) {
        build.snapTo(0f)
        if (slowMotion) {
            // Screenshot build only: loop the build slowly so a screen recorder
            // always catches it mid-draw.
            while (true) {
                build.snapTo(0f)
                build.animateTo(1f, tween(durationMillis = 6000, easing = FastOutSlowInEasing))
                kotlinx.coroutines.delay(500)
            }
        } else {
            build.animateTo(1f, tween(durationMillis = 1150, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(autoSheet) {
        if (autoSheet && !opened) {
            opened = true
            sheet = takeoff.lines.firstOrNull { it.key == "omega" } ?: takeoff.lines.firstOrNull()
        }
    }

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = room.name.ifBlank { typeName(room.type) },
            subtitle = tr("${project.name} · ${typeName(room.type)}", "${project.name} · ${typeNameEn(room.type)}"),
            onBack = onBack,
            action = {
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onProject() },
                    color = Surface2,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tr("المشروع", "Job"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Mint
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                // Room to clear the cost bar, so the last card is not cut by it.
                bottom = 120.dp
            )
        ) {
            item {
                // His own name for the shape, so the workshop reads "بيت نور الصالة"
                // on the sheet instead of a type name that fits every room alike.
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Surface1,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    TextFieldRow(
                        label = tr("اسم الشكل", "Shape name"),
                        value = room.name,
                        placeholder = typeName(room.type),
                        modifier = Modifier.padding(16.dp),
                        onChange = { update(room.copy(name = it)) }
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkType.values().forEach { t ->
                        Pill(
                            text = if (LocalLang.current == Lang.AR) typeName(t) else typeNameEn(t),
                            selected = room.type == t,
                            modifier = Modifier.weight(1f)
                        ) {
                            update(
                                room.copy(
                                    type = t,
                                    wastePercent = Room.defaultWaste(t)
                                )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            item {
                DetailsCard(room = room, onChange = { update(it) })
                Spacer(Modifier.height(14.dp))
            }

            item {
                ShapeCard(room = room, onChange = { update(it) })
                Spacer(Modifier.height(14.dp))
            }

            item {
                ShapeToolsCard(
                    room = room,
                    onChange = { update(it) },
                    onSplit = { vertical -> state.splitRoom(index, vertical) },
                    onSaveTemplate = { state.saveShapeAsTemplate(room) }
                )
                Spacer(Modifier.height(14.dp))
            }

            item {
                DimensionsCard(
                    room = room,
                    expanded = expanded,
                    onToggle = { expanded = !expanded },
                    onChange = { update(it) }
                )
                Spacer(Modifier.height(14.dp))
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Surface1,
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tr("الرسمة", "Plan"),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextMid,
                                modifier = Modifier.weight(1f)
                            )
                            LegendDot(tr("أوميجا", "Omega"), Mint)
                            Spacer(Modifier.width(10.dp))
                            LegendDot(tr("سي", "CD"), Blue)
                            Spacer(Modifier.width(10.dp))
                            LegendDot(tr("تعليق", "Hangers"), Mint)
                        }
                        PlanView(room = room, height = 196.dp, progress = { build.value })
                        if (room.type == WorkType.CURVE) {
                            Text(
                                tr(
                                    "الرسمة توضيحية. الكميات محسوبة على طول القوس اللي كتبته، مش على الوتر.",
                                    "The plan is only a sketch. Quantities use the arc length you typed, not the chord."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextLow,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tr(
                                    "${Fmt.n1(takeoff.hangerPoints)} نقطة تعليق · أوميجا كل ${room.omegaSpacingCm} سم",
                                    "${Fmt.n1(takeoff.hangerPoints)} hanger points · omega every ${room.omegaSpacingCm} cm"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextLow,
                                modifier = Modifier.weight(1f)
                            )
                            Pill(text = tr("ارسم بإيدك", "Draw it"), selected = room.outline != null) {
                                onDraw()
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            item {
                ObstaclesCard(
                    room = room,
                    onChange = { update(it) },
                    onDeduct = { id, on -> state.setObstacleDeduct(index, id, on) },
                    onRemove = { id -> state.removeObstacle(index, id) }
                )
                Spacer(Modifier.height(14.dp))
            }

            if (room.type == WorkType.LIGHT_COVE) {
                item {
                    LedCard(
                        room = room,
                        onLed = { state.setLed(index, it) }
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }

            item {
                HeroRow(takeoff = takeoff, cost = takeoff.cost(state.prices), progress = { build.value })
                Spacer(Modifier.height(18.dp))
            }

            item {
                Text(
                    tr("القرار قبل الشراء", "Decide before you buy"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi
                )
                Spacer(Modifier.height(8.dp))
                val decisions = remember(room, state.prices) {
                    com.soultechnologies.souledge.core.Decisions.forRoom(room, state.prices)
                }
                decisions.forEach { d ->
                    DecisionCard(d) {
                        when (d.id) {
                            "omega" -> update(
                                room.copy(omegaSpacingCm = if (room.omegaSpacingCm == 60) 50 else 60)
                            )
                            "suspension" -> update(
                                room.copy(
                                    suspension = if (room.suspension == Suspension.JANSH) Suspension.TISH_SET
                                    else Suspension.JANSH
                                )
                            )
                            "thickness" -> update(
                                room.copy(boardThicknessMm = if (room.boardThicknessMm <= 10.0) 12.5 else 9.5)
                            )
                            "layers" -> update(room.copy(layers = if (room.layers == 1) 2 else 1))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(10.dp))
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("قائمة المشتريات", "Buy list"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextHi,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = Mint.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            tr("هدر ${room.wastePercent}%", "${room.wastePercent}% waste"),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Mint
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            items(takeoff.lines, key = { it.key }) { line ->
                ResultRow(
                    line = line,
                    price = state.prices.price(line.priceKey),
                    hasPrice = state.prices.has(line.priceKey),
                    pieces = project.overrides[line.key] ?: line.salePieces,
                    overridden = project.overrides.containsKey(line.key),
                    progress = { build.value }
                ) { sheet = line }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }

        BottomBar(
            starter = state.prices.starter,
            cost = takeoff.cost(state.prices),
            margin = project.marginPercent,
            onClick = onProject
        )
    }

    val current = sheet
    if (current != null) {
        val mine = project.overrides[current.key]
        FormulaSheet(
            line = current,
            price = state.prices.price(current.priceKey),
            pieces = mine ?: current.salePieces,
            calculated = current.salePieces,
            overridden = mine != null,
            onOverride = { state.setOverride(current.key, it) },
            onPrice = { v -> state.updatePrices(state.prices.with(current.priceKey, v)) },
            onDismiss = { sheet = null }
        )
    }
}

fun typeName(t: WorkType): String = when (t) {
    WorkType.FLAT_CEILING -> "سقف فلات"
    WorkType.LIGHT_COVE -> "بيت نور"
    WorkType.LINING_WALL -> "حيطة تبطين"
    WorkType.PARTITION -> "قاطع"
    WorkType.CURVE -> "منحني / ديكور"
}

fun typeNameEn(t: WorkType): String = when (t) {
    WorkType.FLAT_CEILING -> "Flat ceiling"
    WorkType.LIGHT_COVE -> "Light cove"
    WorkType.LINING_WALL -> "Lining wall"
    WorkType.PARTITION -> "Partition"
    WorkType.CURVE -> "Curve / decorative"
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextLow)
    }
}

@Composable
private fun DimensionsCard(
    room: Room,
    expanded: Boolean,
    onToggle: () -> Unit,
    onChange: (Room) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { onToggle() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Tune, null, tint = Mint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (room.type.isCeiling) {
                            tr(
                                "${Fmt.n2(room.lengthCm / 100.0)} × ${Fmt.n2(room.widthCm / 100.0)} م",
                                "${Fmt.n2(room.lengthCm / 100.0)} × ${Fmt.n2(room.widthCm / 100.0)} m"
                            )
                        } else {
                            tr(
                                "${Fmt.n2(room.lengthCm / 100.0)} م × ارتفاع ${Fmt.n2(room.heightCm / 100.0)} م",
                                "${Fmt.n2(room.lengthCm / 100.0)} m × ${Fmt.n2(room.heightCm / 100.0)} m high"
                            )
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextHi
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tr(
                            "أوميجا ${room.omegaSpacingCm} · سي ${room.cdSpacingCm} · " +
                                (if (room.type.isCeiling) "سقوط ${room.dropCm}" else "خشن ${room.studSpacingCm}"),
                            "omega ${room.omegaSpacingCm} · cd ${room.cdSpacingCm} · " +
                                (if (room.type.isCeiling) "drop ${room.dropCm}" else "stud ${room.studSpacingCm}")
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                }
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    null,
                    tint = TextMid,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (expanded) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(
                        label = tr("الطول", "Length"),
                        value = room.lengthCm,
                        suffix = "سم",
                        modifier = Modifier.weight(1f)
                    ) { onChange(room.copy(lengthCm = it)) }
                    NumField(
                        label = if (room.type.isCeiling) tr("العرض", "Width") else tr("الارتفاع", "Height"),
                        value = if (room.type.isCeiling) room.widthCm else room.heightCm,
                        suffix = "سم",
                        modifier = Modifier.weight(1f)
                    ) {
                        if (room.type.isCeiling) onChange(room.copy(widthCm = it))
                        else onChange(room.copy(heightCm = it))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (room.type.isCeiling) {
                        NumField(
                            label = tr("السقوط", "Drop"),
                            value = room.dropCm,
                            suffix = "سم",
                            modifier = Modifier.weight(1f)
                        ) { onChange(room.copy(dropCm = it)) }
                        NumField(
                            label = tr("هدر", "Waste"),
                            value = room.wastePercent,
                            suffix = "%",
                            modifier = Modifier.weight(1f)
                        ) { onChange(room.copy(wastePercent = it)) }
                    } else {
                        NumField(
                            label = tr("الارتفاع", "Height"),
                            value = room.heightCm,
                            suffix = "سم",
                            modifier = Modifier.weight(1f)
                        ) { onChange(room.copy(heightCm = it)) }
                        NumField(
                            label = tr("هدر", "Waste"),
                            value = room.wastePercent,
                            suffix = "%",
                            modifier = Modifier.weight(1f)
                        ) { onChange(room.copy(wastePercent = it)) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OptionRow(
                    label = tr("مقاس اللوح", "Board size"),
                    options = listOf(
                        BoardSize.B120x300.name to "120×300",
                        BoardSize.B120x240.name to "120×240"
                    ),
                    selected = room.boardSize.name
                ) { onChange(room.copy(boardSize = BoardSize.valueOf(it))) }
                Spacer(Modifier.height(12.dp))
                OptionRow(
                    label = tr("الأوميجا كل", "Omega spacing"),
                    options = listOf("40" to "40 سم", "50" to "50 سم", "60" to "60 سم"),
                    selected = room.omegaSpacingCm.toString()
                ) { onChange(room.copy(omegaSpacingCm = it.toInt())) }
                Spacer(Modifier.height(12.dp))
                OptionRow(
                    label = tr("السي CD كل", "CD spacing"),
                    options = listOf("60" to "60 سم", "80" to "80 سم", "100" to "100 سم"),
                    selected = room.cdSpacingCm.toString()
                ) { onChange(room.copy(cdSpacingCm = it.toInt())) }
                Spacer(Modifier.height(12.dp))
                if (room.type.isCeiling) {
                    OptionRow(
                        label = tr("نظام التعليق", "Suspension"),
                        options = listOf(
                            Suspension.JANSH.name to tr("جنش", "Jansh"),
                            Suspension.TISH_SET.name to tr("تيش + أكمون", "Tish set")
                        ),
                        selected = room.suspension.name
                    ) { onChange(room.copy(suspension = Suspension.valueOf(it))) }
                } else {
                    OptionRow(
                        label = tr("الخشن C كل", "Stud spacing"),
                        options = listOf("40" to "40 سم", "50" to "50 سم", "60" to "60 سم"),
                        selected = room.studSpacingCm.toString()
                    ) { onChange(room.copy(studSpacingCm = it.toInt())) }
                }
                Spacer(Modifier.height(12.dp))
                OptionRow(
                    label = tr("عدد الطبقات", "Layers"),
                    options = listOf("1" to tr("طبقة", "1 layer"), "2" to tr("طبقتين", "2 layers")),
                    selected = room.layers.toString()
                ) { onChange(room.copy(layers = it.toInt())) }

                if (room.type == WorkType.CURVE) {
                    Spacer(Modifier.height(14.dp))
                    NumField(
                        label = tr("طول القوس (سم)", "Length along the arc (cm)"),
                        value = room.arcLengthCm,
                        suffix = "سم",
                        modifier = Modifier.fillMaxWidth(),
                        hint = tr(
                            "اكتب طول المنحنى نفسه مش الوتر. التطبيق مش عارف يحسب إطار المنحنى، فالتعليق والحدايد جوه القوس محتاجة تقديرك.",
                            "Type the length along the curve, not the chord. The app cannot derive a curved frame, so the hangers and steel inside the arc need your judgement."
                        )
                    ) { onChange(room.copy(arcLengthCm = it)) }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("الفتحات", "Openings"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMid,
                        modifier = Modifier.weight(1f)
                    )
                    Pill(text = tr("+ باب", "+ Door"), selected = false) {
                        onChange(
                            room.copy(
                                openings = room.openings + Opening(
                                    id = "o" + System.currentTimeMillis(),
                                    widthCm = 90,
                                    heightCm = 210,
                                    door = true
                                )
                            )
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Pill(text = tr("+ شباك", "+ Window"), selected = false) {
                        onChange(
                            room.copy(
                                openings = room.openings + Opening(
                                    id = "o" + System.currentTimeMillis(),
                                    widthCm = 120,
                                    heightCm = 120,
                                    door = false
                                )
                            )
                        )
                    }
                }
                room.openings.forEach { op ->
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (op.door) tr("باب", "Door") else tr("شباك", "Window"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextHi,
                            modifier = Modifier.width(54.dp)
                        )
                        MonoText("${op.widthCm}×${op.heightCm}", size = 13, color = TextMid)
                        Spacer(Modifier.weight(1f))
                        Text(
                            tr("امسح", "remove"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Bad,
                            modifier = Modifier.clickable {
                                onChange(room.copy(openings = room.openings.filterNot { it.id == op.id }))
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField(
                            tr("العرض", "Width"),
                            op.widthCm,
                            "سم",
                            Modifier.weight(1f)
                        ) { w ->
                            onChange(
                                room.copy(
                                    openings = room.openings.map { if (it.id == op.id) op.copy(widthCm = w) else it }
                                )
                            )
                        }
                        NumField(
                            tr("من أول الحيطة", "From the corner"),
                            op.offsetCm,
                            "سم",
                            Modifier.weight(1f),
                            hint = tr("مكانها على الحيطة في الرسمة", "Where it sits on the wall in the drawing")
                        ) { off ->
                            onChange(
                                room.copy(
                                    openings = room.openings.map { if (it.id == op.id) op.copy(offsetCm = off) else it }
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroRow(takeoff: Takeoff, cost: Double, progress: () -> Float) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedStat(
                label = tr("المساحة", "Area"),
                value = takeoff.areaM2,
                decimals = 2,
                unit = "م²",
                progress = progress,
                modifier = Modifier.weight(1f)
            )
            Box(Modifier.width(1.dp).height(36.dp).background(Line))
            AnimatedStat(
                label = tr("التكلفة", "Cost"),
                value = if (cost > 0) cost else 0.0,
                decimals = 0,
                unit = if (cost > 0) "ج.م" else "",
                color = Mint,
                group = true,
                progress = progress,
                modifier = Modifier.weight(1f).padding(start = 14.dp)
            )
            Box(Modifier.width(1.dp).height(36.dp).background(Line))
            AnimatedStat(
                label = tr("الألواح", "Boards"),
                value = (takeoff.line("boards")?.salePieces ?: 0).toDouble(),
                decimals = 0,
                unit = tr("لوح", "pcs"),
                progress = progress,
                modifier = Modifier.weight(1f).padding(start = 14.dp)
            )
        }
    }
}

@Composable
private fun AnimatedStat(
    label: String,
    value: Double,
    decimals: Int,
    unit: String,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = TextHi,
    group: Boolean = false
) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextLow)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            CountUp(
                value = value,
                decimals = decimals,
                progress = progress,
                size = 25,
                color = color,
                weight = FontWeight.SemiBold,
                group = group
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(unit, style = MaterialTheme.typography.labelSmall, color = TextMid)
            }
        }
    }
}

@Composable
private fun ResultRow(
    line: TakeoffLine,
    price: Double,
    hasPrice: Boolean,
    pieces: Int,
    overridden: Boolean,
    progress: () -> Float,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (LocalLang.current == Lang.AR) line.nameAr else line.nameEn,
                style = MaterialTheme.typography.titleSmall,
                color = TextHi
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "$pieces × " +
                    (if (LocalLang.current == Lang.AR) line.saleUnitAr else line.saleUnitEn) +
                    (if (overridden) "  ·  " + tr("رقمك", "yours") else ""),
                style = MaterialTheme.typography.labelSmall,
                color = if (overridden) Warn else Mint
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            CountUp(
                value = line.exact,
                decimals = 2,
                suffix = " " + (if (LocalLang.current == Lang.AR) line.unitAr else line.unitEn),
                progress = progress,
                size = 15,
                color = TextHi
            )
            Spacer(Modifier.height(2.dp))
            MonoText(
                if (hasPrice) Fmt.egp(pieces * price) else "—",
                size = 12,
                color = if (hasPrice) TextLow else Warn
            )
        }
        Spacer(Modifier.width(6.dp))
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.5f)))
}

@Composable
private fun BottomBar(cost: Double, margin: Int, starter: Boolean, onClick: () -> Unit) {
    Surface(
        color = Surface1,
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (starter) tr("تكلفة المواد · أسعار مبدئية", "Material cost · starter prices") else tr("تكلفة المواد", "Material cost"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    MonoText(
                        if (cost > 0) Fmt.egp(cost) else "-",
                        size = 22,
                        color = TextHi,
                        weight = FontWeight.SemiBold
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onClick() },
                color = Mint,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tr("المشروع", "The job"),
                        color = androidx.compose.ui.graphics.Color(0xFF07130C),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun DecisionCard(d: com.soultechnologies.souledge.core.Decision, onApply: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (LocalLang.current == Lang.AR) d.titleAr else d.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextHi,
                    modifier = Modifier.weight(1f)
                )
                Surface(color = Mint.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        if (LocalLang.current == Lang.AR) d.recommendedAr else d.recommendedEn,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Mint
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoText(
                    if (LocalLang.current == Lang.AR) d.alternativeAr else d.alternativeEn,
                    size = 13,
                    color = TextHi
                )
                Text(
                    tr("  بدل  ", "  instead of  "),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextLow
                )
                MonoText(
                    if (LocalLang.current == Lang.AR) d.currentAr else d.currentEn,
                    size = 13,
                    color = TextMid
                )
                Spacer(Modifier.weight(1f))
                if (!d.priced) {
                    Text(
                        tr("دخل السعر", "add the price"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Warn
                    )
                } else {
                    Text(
                        (if (d.deltaMoney >= 0) tr("يزود ", "adds ") else tr("يوفر ", "saves ")) +
                            Fmt.egp(Math.abs(d.deltaMoney)) + " " + tr("ج.م", "EGP"),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = Mono),
                        color = if (d.deltaMoney >= 0) Warn else Mint
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (LocalLang.current == Lang.AR) d.consequenceAr else d.consequenceEn,
                style = MaterialTheme.typography.bodySmall,
                color = TextMid
            )
            Spacer(Modifier.height(10.dp))
            Pill(text = tr("طبّق", "Apply"), selected = false) { onApply() }
        }
    }
}

/**
 * Columns and obstacles inside the shape. Every one of them is drawn on the plan
 * and takes its area off the ceiling only when its own switch is on.
 */
@Composable
private fun ObstaclesCard(
    room: Room,
    onChange: (Room) -> Unit,
    onDeduct: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("عوائق جوّه الشكل", "Columns inside the shape"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi,
                    modifier = Modifier.weight(1f)
                )
                Pill(text = tr("+ عمود", "+ Column"), selected = false) {
                    onChange(
                        room.copy(
                            obstacles = room.obstacles + com.soultechnologies.souledge.core.Obstacle(
                                id = "ob" + System.currentTimeMillis(),
                                name = "عمود",
                                xCm = room.xCm + room.lengthCm / 2 - 20,
                                yCm = room.yCm + room.widthCm / 2 - 20,
                                wCm = 40,
                                hCm = 40,
                                deduct = false,
                                column = true
                            )
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                Pill(text = tr("+ عائق", "+ Obstacle"), selected = false) {
                    onChange(
                        room.copy(
                            obstacles = room.obstacles + com.soultechnologies.souledge.core.Obstacle(
                                id = "ob" + System.currentTimeMillis(),
                                name = "عائق",
                                xCm = room.xCm + room.lengthCm / 2 - 20,
                                yCm = room.yCm + room.widthCm / 2 - 10,
                                wCm = 40,
                                hCm = 20,
                                deduct = false,
                                column = false
                            )
                        )
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                tr(
                    "العمود بيتحسب من السقف بس لما تشغّل مفتاحه. من غير ما تشغّله بيتقرا في الرسمة وخلاص.",
                    "A column comes off the ceiling only when you switch it on. Switched off, it is only drawn."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
            if (room.obstacles.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("مفيش عوائق في الشكل ده.", "No columns in this shape."),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMid
                )
            }
            room.obstacles.forEach { ob ->
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ob.name.ifBlank { if (ob.column) "عمود" else "عائق" },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextHi,
                        modifier = Modifier.weight(1f)
                    )
                    Pill(
                        text = if (ob.deduct) tr("بينزل من السقف", "Comes off") else tr("رسم بس", "Drawn only"),
                        selected = ob.deduct
                    ) { onDeduct(ob.id, !ob.deduct) }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr("امسح", "remove"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Bad,
                        modifier = Modifier.clickable { onRemove(ob.id) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(tr("العرض", "Width"), ob.wCm, "سم", Modifier.weight(1f)) { w ->
                        onChange(room.copy(obstacles = room.obstacles.map { if (it.id == ob.id) ob.copy(wCm = w) else it }))
                    }
                    NumField(tr("العمق", "Depth"), ob.hCm, "سم", Modifier.weight(1f)) { h ->
                        onChange(room.copy(obstacles = room.obstacles.map { if (it.id == ob.id) ob.copy(hCm = h) else it }))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(tr("من أول الشكل أفقياً", "From the corner across"), ob.xCm - room.xCm, "سم", Modifier.weight(1f)) { x ->
                        onChange(room.copy(obstacles = room.obstacles.map { if (it.id == ob.id) ob.copy(xCm = room.xCm + x) else it }))
                    }
                    NumField(tr("من أول الشكل رأسياً", "From the corner down"), ob.yCm - room.yCm, "سم", Modifier.weight(1f)) { y ->
                        onChange(room.copy(obstacles = room.obstacles.map { if (it.id == ob.id) ob.copy(yCm = room.yCm + y) else it }))
                    }
                }
                if (ob.deduct) {
                    Spacer(Modifier.height(4.dp))
                    MonoText(
                        tr("بينزل ${Fmt.n2(ob.areaM2)} م² من السقف", "Takes ${Fmt.n2(ob.areaM2)} m² off the ceiling"),
                        size = 11,
                        color = Warn
                    )
                }
            }
        }
    }
}

/**
 * The light cove's LED. Off until he turns it on, and every number is his: the app
 * multiplies, it never decides what strip or driver he buys.
 */
@Composable
private fun LedCard(room: Room, onLed: (com.soultechnologies.souledge.core.LedSpec) -> Unit) {
    val led = room.led
    val perim = Calc.perimeter(room)
    val spare = 1.0 + led.sparePercent / 100.0
    val stripM = perim * spare
    val totalW = perim * led.stripWPerM
    val drivers = if (led.driverW > 0.0) Math.ceil(totalW / led.driverW).toInt() else 0
    val rolls = if (led.rollM > 0.0) Math.ceil(stripM / led.rollM).toInt() else 0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        tr("شريط الليد والمحول", "LED strip and drivers"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextHi
                    )
                    Text(
                        tr("بيتحسب بس لما تشغّله", "Counted only when you switch it on"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                }
                Pill(
                    text = if (led.enabled) tr("شغّال", "On") else tr("مقفول", "Off"),
                    selected = led.enabled
                ) { onLed(led.copy(enabled = !led.enabled)) }
            }
            if (led.enabled) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DecField(
                        tr("قدرة المتر", "Watts per metre"),
                        led.stripWPerM,
                        "وات/م",
                        Modifier.weight(1f)
                    ) { onLed(led.copy(stripWPerM = it)) }
                    DecField(
                        tr("قدرة المحول", "One driver carries"),
                        led.driverW,
                        "وات",
                        Modifier.weight(1f)
                    ) { onLed(led.copy(driverW = it)) }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DecField(
                        tr("طول اللفة", "Roll length"),
                        led.rollM,
                        "م",
                        Modifier.weight(1f)
                    ) { onLed(led.copy(rollM = it)) }
                    NumField(
                        tr("زيادة", "Extra"),
                        led.sparePercent,
                        "%",
                        Modifier.weight(1f)
                    ) { onLed(led.copy(sparePercent = it)) }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    StatBlock(tr("طول الشريط", "Strip"), Fmt.n1(stripM), "م", modifier = Modifier.weight(1f))
                    StatBlock(tr("لفات", "Rolls"), "$rolls", "لفة", modifier = Modifier.weight(1f))
                    StatBlock(tr("محولات", "Drivers"), "$drivers", "قطعة", color = Mint, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "المحيط ${Fmt.n1(perim)} م × ${Fmt.n1(spare * 100)}% = ${Fmt.n1(stripM)} م · ${Fmt.n1(perim)} م × ${Fmt.n2(led.stripWPerM)} وات = ${Fmt.n1(totalW)} وات",
                        "Perimeter ${Fmt.n1(perim)} m x ${Fmt.n1(spare * 100)}% = ${Fmt.n1(stripM)} m - ${Fmt.n1(perim)} m x ${Fmt.n2(led.stripWPerM)} W = ${Fmt.n1(totalW)} W"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
        }
    }
}

/**
 * The geometry of this shape and the numbers that drive it. Every field here is
 * his, and the area and the perimeter under them are what the takeoff bills.
 */
@Composable
private fun ShapeCard(room: Room, onChange: (Room) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                tr("الشكل والمقاسات", "Shape and sizes"),
                style = MaterialTheme.typography.titleMedium,
                color = TextHi
            )
            Spacer(Modifier.height(4.dp))
            Text(
                tr(
                    "المقاسات كلها برقمك أنت، والمساحة والمحيط بيتحسبوا منها.",
                    "Every size here is your number, and the area and the perimeter are billed from them."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
            Spacer(Modifier.height(10.dp))
            Text(
                tr("نوع الشكل", "Shape type"),
                style = MaterialTheme.typography.labelSmall,
                color = TextMid
            )
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShapeKind.entries.forEach { k ->
                    Pill(text = shapeKindName(k), selected = room.shape == k) {
                        onChange(room.copy(shape = k))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            when (room.shape) {
                ShapeKind.RECT -> Text(
                    tr(
                        "الطول والعرض في كارت المقاسات تحت. المستطيل هو الأصل.",
                        "The length and the width are in the size card below. A rectangle is the default."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
                ShapeKind.CIRCLE -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField(
                            tr("نصف القطر", "Radius"),
                            room.radiusCm,
                            "سم",
                            Modifier.weight(1f),
                            hint = tr("القطر ${room.radiusCm * 2} سم", "Diameter ${room.radiusCm * 2} cm")
                        ) { onChange(room.copy(radiusCm = it)) }
                        NumField(
                            tr("القطر", "Diameter"),
                            room.radiusCm * 2,
                            "سم",
                            Modifier.weight(1f),
                            hint = tr("بينقسم على ٢ لوحده", "Halved for the radius")
                        ) { d -> onChange(room.copy(radiusCm = d / 2)) }
                    }
                }
                ShapeKind.TRIANGLE -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(tr("القاعدة", "Base"), room.lengthCm, "سم", Modifier.weight(1f)) {
                        onChange(room.copy(lengthCm = it))
                    }
                    NumField(tr("الارتفاع", "Height"), room.widthCm, "سم", Modifier.weight(1f)) {
                        onChange(room.copy(widthCm = it))
                    }
                }
                ShapeKind.STEPPED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField(tr("عدد الدرجات", "Steps"), room.stepCount, "درجة", Modifier.weight(1f)) {
                            onChange(room.copy(stepCount = it.coerceIn(1, 20)))
                        }
                        NumField(tr("عرض الدرجة", "Step width"), room.stepWidthCm, "سم", Modifier.weight(1f)) {
                            onChange(room.copy(stepWidthCm = it))
                        }
                        NumField(tr("فرق العمق", "Step depth"), room.stepDepthCm, "سم", Modifier.weight(1f)) {
                            onChange(room.copy(stepDepthCm = it))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(text = tr("+ درجة", "+ A step"), selected = false) {
                            onChange(room.copy(stepCount = (room.stepCount + 1).coerceAtMost(20)))
                        }
                        Pill(text = tr("− درجة", "- A step"), selected = false) {
                            onChange(room.copy(stepCount = (room.stepCount - 1).coerceAtLeast(1)))
                        }
                    }
                }
                ShapeKind.ARC -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumField(tr("نصف القطر", "Radius"), room.radiusCm, "سم", Modifier.weight(1f)) {
                        onChange(room.copy(radiusCm = it))
                    }
                    NumField(tr("الزاوية", "Sweep"), room.sweepDeg, "°", Modifier.weight(1f)) {
                        onChange(room.copy(sweepDeg = it.coerceIn(1, 359)))
                    }
                    NumField(tr("عرض الشريط", "Band width"), room.widthCm, "سم", Modifier.weight(1f)) {
                        onChange(room.copy(widthCm = it))
                    }
                }
                ShapeKind.POLY -> Column {
                    Text(
                        tr(
                            "المضلع الحر بيتعمل بالصبع من كارت الرسمة تحت. على الرسمة: دوس على النقطة تشيلها، دوس على الضلع تضيف نقطة، واسحب أي نقطة تحركها.",
                            "A free polygon is drawn with a finger from the plan card below. On the plan: tap a point to take it out, tap an edge to add one, and pull any point to move it."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                    if (room.outline != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            tr("امسح النقط", "Clear the points"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Bad,
                            modifier = Modifier.clickable {
                                onChange(room.copy(outline = null, shape = ShapeKind.RECT))
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                StatBlock(
                    tr("المساحة", "Area"),
                    Fmt.n2(Calc.area(room)),
                    "م²",
                    modifier = Modifier.weight(1f)
                )
                StatBlock(
                    tr("المحيط", "Perimeter"),
                    Fmt.n2(Calc.perimeter(room)),
                    "م",
                    color = Mint,
                    modifier = Modifier.weight(1f)
                )
            }
            if (room.shape != ShapeKind.RECT) {
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "الأرقام دي محسوبة من مقاساتك انت، مش من المستطيل اللي حواليها.",
                        "These come from your own sizes, not from the box around the shape."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
        }
    }
}

/**
 * The shape tools: his own outline, changed by arithmetic and nothing else.
 *
 * Every button works on the points he drew, so the area and the quantities follow
 * the new outline straight away. Nothing is a preset and nothing snaps him back to
 * a box.
 */
@Composable
private fun ShapeToolsCard(
    room: Room,
    onChange: (Room) -> Unit,
    onSplit: (Boolean) -> Unit = {},
    onSaveTemplate: () -> Unit = {}
) {
    var radius by remember { mutableStateOf(20) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                tr("أدوات الشكل", "Shape tools"),
                style = MaterialTheme.typography.titleMedium,
                color = TextHi
            )
            Spacer(Modifier.height(4.dp))
            Text(
                tr(
                    "كل أداة هنا بتشتغل على النقط اللي رسمتها، والمساحة بتتغير معاها.",
                    "Every tool works on the points you drew, and the area follows them."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumField(
                    tr("نصف قطر الكور", "Corner radius"),
                    radius,
                    "سم",
                    Modifier.weight(1f),
                    hint = tr("بينقص من غير ما يزوّد", "It only cuts, never adds")
                ) { radius = it }
                Pill(text = tr("نوّر الحواف", "Round the corners"), selected = false) {
                    val pts = com.soultechnologies.souledge.core.Shapes.outline(room)
                    val round = com.soultechnologies.souledge.core.ShapeOps.rounded(pts, radius.toDouble())
                    if (round.size >= 3) onChange(room.copy(outline = round))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill(text = tr("اعكس يمين/شمال", "Flip left to right"), selected = false) {
                    val pts = com.soultechnologies.souledge.core.Shapes.outline(room)
                    onChange(
                        room.copy(
                            outline = com.soultechnologies.souledge.core.ShapeOps
                                .mirror(pts, com.soultechnologies.souledge.core.ShapeOps.Axis.VERTICAL)
                        )
                    )
                }
                Pill(text = tr("اعكس فوق/تحت", "Flip top to bottom"), selected = false) {
                    val pts = com.soultechnologies.souledge.core.Shapes.outline(room)
                    onChange(
                        room.copy(
                            outline = com.soultechnologies.souledge.core.ShapeOps
                                .mirror(pts, com.soultechnologies.souledge.core.ShapeOps.Axis.HORIZONTAL)
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                tr(
                    "القسم بيقسّم الشكل نصين، ومساحة النصين بتساوي الشكل الأصلي.",
                    "A split makes two pieces whose areas add back to the original shape."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill(text = tr("اقسم بالطول", "Split lengthways"), selected = false) { onSplit(true) }
                Pill(text = tr("اقسم بالعرض", "Split across"), selected = false) { onSplit(false) }
            }
            Spacer(Modifier.height(10.dp))
            VoiceNoteRow(room = room, onChange = { onChange(it) })
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill(text = tr("احفظه كقالب", "Save as a template"), selected = false) { onSaveTemplate() }
                Text(
                    tr(
                        "يبقى جاهز تستخدمه في أي شغل تاني.",
                        "Ready to use again in any other job."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
        }
    }
}

/**
 * The detail pieces on this shape: a cove on an edge, a tightened centre, stacked
 * steps, or a partition with a door. Each one adds its own line to the takeoff,
 * and every number in it is his.
 */
@Composable
private fun DetailsCard(room: Room, onChange: (Room) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface1,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                tr("تفاصيل الشكل", "Details on this shape"),
                style = MaterialTheme.typography.titleMedium,
                color = TextHi
            )
            Spacer(Modifier.height(4.dp))
            Text(
                tr(
                    "كل تفصيلة بتزيد سطر في الحصر بحسابها، والمقاسات كلها برقمك.",
                    "Each detail adds its own takeoff line, and every size in it is your number."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextLow
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailKind.entries.forEach { k ->
                    Pill(text = "+ " + detailName(k), selected = false) {
                        onChange(room.copy(details = room.details + Details.fresh(k, room.details.size)))
                    }
                }
            }
            if (room.details.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("مفيش تفاصيل على الشكل ده.", "No details on this shape."),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
            room.details.forEachIndexed { i, d ->
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        detailName(d.kind),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextHi,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        Fmt.n2(Details.areaM2(room, d)) + " م²",
                        style = MaterialTheme.typography.labelMedium,
                        color = Mint
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        tr("امسح", "Remove"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Bad,
                        modifier = Modifier.clickable {
                            onChange(room.copy(details = room.details.filterIndexed { j, _ -> j != i }))
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (d.kind) {
                        DetailKind.COVE, DetailKind.PARTITION_DOOR -> {
                            NumField(
                                tr("الحرف", "Edge"),
                                d.edge,
                                "",
                                Modifier.weight(1f),
                                hint = tr("٠ أعلى، ١ يمين، ٢ تحت، ٣ شمال", "0 top, 1 right, 2 bottom, 3 left")
                            ) { v ->
                                val next = room.details.toMutableList()
                                next[i] = d.copy(edge = v.coerceIn(0, 11))
                                onChange(room.copy(details = next))
                            }
                            NumField(
                                tr(
                                    if (d.kind == DetailKind.PARTITION_DOOR) "ارتفاع الفاصل" else "عرض الكوفة",
                                    if (d.kind == DetailKind.PARTITION_DOOR) "Partition height" else "Cove width"
                                ),
                                d.widthCm,
                                "سم",
                                Modifier.weight(1f)
                            ) { v ->
                                val next = room.details.toMutableList()
                                next[i] = d.copy(widthCm = v.coerceAtLeast(1))
                                onChange(room.copy(details = next))
                            }
                            if (d.kind == DetailKind.PARTITION_DOOR) {
                                NumField(tr("عرض الباب", "Door width"), d.doorCm, "سم", Modifier.weight(1f)) { v ->
                                    val next = room.details.toMutableList()
                                    next[i] = d.copy(doorCm = v.coerceAtLeast(0))
                                    onChange(room.copy(details = next))
                                }
                            }
                        }
                        DetailKind.TIGHT_CENTRE -> NumField(
                            tr("التضييق من كل ناحية", "Pulled in on each side"),
                            d.widthCm,
                            "سم",
                            Modifier.weight(1f)
                        ) { v ->
                            val next = room.details.toMutableList()
                            next[i] = d.copy(widthCm = v.coerceAtLeast(1))
                            onChange(room.copy(details = next))
                        }
                        DetailKind.STEPPED_DECOR -> {
                            NumField(tr("عدد الدرجات", "Steps"), d.levels, "درجة", Modifier.weight(1f)) { v ->
                                val next = room.details.toMutableList()
                                next[i] = d.copy(levels = v.coerceIn(1, 10))
                                onChange(room.copy(details = next))
                            }
                            NumField(tr("ارتفاع الدرجة", "Step drop"), d.dropCm, "سم", Modifier.weight(1f)) { v ->
                                val next = room.details.toMutableList()
                                next[i] = d.copy(dropCm = v.coerceAtLeast(1))
                                onChange(room.copy(details = next))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The detail's name in the app's language, read where the language lives. */
@Composable
private fun detailName(k: DetailKind): String = tr(Details.nameAr(k), Details.nameEn(k))
