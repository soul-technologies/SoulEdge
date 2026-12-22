package com.soultechnologies.souledge.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Project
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 22 Dec 2026, the way a contractor writes a date on a job. */
private fun jobDate(ms: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale("ar", "EG")).format(Date(ms))

/**
 * Every job he has saved: its name, its shapes, its area and its quote.
 *
 * Tapping a row opens the job in the editor. The three dots hold the actions on
 * the job itself - rename, duplicate, delete - so nothing is done by accident.
 */
@Composable
fun ProjectsScreen(
    state: AppState,
    onBack: () -> Unit,
    onOpen: (Project) -> Unit,
    onNew: () -> Unit
) {
    var menuFor by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<Project?>(null) }
    var deleting by remember { mutableStateOf<Project?>(null) }

    var search by remember { mutableStateOf("") }
    val allProjects = state.projects
    // He looks for a job by the customer's name as often as by the job's name.
    val projects = if (search.isBlank()) allProjects else allProjects.filter {
        it.name.contains(search, ignoreCase = true) ||
            it.customer.contains(search, ignoreCase = true) ||
            it.customerPhone.contains(search)
    }

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("مشاريعي", "My jobs"),
            subtitle = if (projects.isEmpty()) {
                tr("مفيش شغل محفوظ لسه", "Nothing saved yet")
            } else {
                tr(
                    "${arShapes(projects.size)} محفوظة · ${Fmt.n1(projects.sumOf { it.areaM2 })} م²",
                    "${enShapes(projects.size)} saved · ${Fmt.n1(projects.sumOf { it.areaM2 })} m²"
                )
            },
            onBack = onBack,
            action = {
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onNew() },
                    color = Mint,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Add, null, tint = Color(0xFF07130C), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            tr("جديد", "New"),
                            color = Color(0xFF07130C),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        )

        if (projects.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    tr(
                        "كل شغل تحفظه هيظهر هنا: الاسم، المساحة، والسعر. من هنا تفتحه أو تحذفه.",
                        "Every job you save shows up here: name, area and quote. Open it or delete it from here."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLow,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            if (allProjects.size > 1) {
                TextFieldRow(
                    label = tr("دوّر على شغل", "Find a job"),
                    value = search,
                    placeholder = tr("اسم العميل أو اسم الشغل", "Customer or job name"),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    onChange = { search = it }
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(projects, key = { it.id }) { p ->
                    JobRow(
                        project = p,
                        prices = state.prices,
                        onOpen = { onOpen(p) },
                        onMenu = { menuFor = p.id }
                    )
                }
                // The copies the phone keeps by itself. He never has to remember to
                // save: the last twelve hours of work are always on disk.
                item {
                    val copies = remember(state.projects.size) { state.backups() }
                    if (copies.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Surface1,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    tr("نسخ محفوظة تلقائيًا", "Automatic copies"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextHi
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    tr(
                                        "نسخة كل ساعة، وآخر ١٢ نسخة محفوظة. دوس على أي نسخة ترجّع شغلك زي ما كان.",
                                        "One copy an hour, the last twelve kept. Tap a copy to bring your work back as it was."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextLow
                                )
                                Spacer(Modifier.height(10.dp))
                                copies.take(5).forEach { (ms, path) ->
                                    val when_ = android.text.format.DateFormat
                                        .format("d MMM · h:mm a", ms).toString()
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            when_,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextMid,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Pill(text = tr("رجّعها", "Restore"), selected = false) {
                                            state.restoreBackup(path)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // The actions on one job.
    val menuProject = projects.firstOrNull { it.id == menuFor }
    if (menuProject != null) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { menuFor = null },
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                color = Surface3,
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        menuProject.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextHi,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                    MenuRow(tr("افتح المشروع", "Open the job"), Mint, Icons.Filled.Edit) {
                        menuFor = null
                        onOpen(menuProject)
                    }
                    MenuRow(tr("إعادة تسمية", "Rename"), Blue, Icons.Filled.Edit) {
                        menuFor = null
                        renaming = menuProject
                    }
                    MenuRow(tr("نسخة من المشروع", "Duplicate"), Blue, Icons.Filled.ContentCopy) {
                        menuFor = null
                        state.duplicateProject(menuProject.id)?.let { onOpen(it) }
                    }
                    MenuRow(tr("حذف المشروع", "Delete the job"), Bad, Icons.Filled.Delete) {
                        menuFor = null
                        deleting = menuProject
                    }
                }
            }
        }
    }

    renaming?.let { p ->
        NameDialog(
            title = tr("اسم المشروع", "Job name"),
            initial = p.name,
            onDone = { name ->
                state.renameProject(p.id, name)
                renaming = null
            },
            onDismiss = { renaming = null }
        )
    }

    deleting?.let { p ->
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable { deleting = null },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                color = Surface3,
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(tr("حذف المشروع؟", "Delete this job?"), style = MaterialTheme.typography.titleLarge, color = TextHi)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr(
                            "«${p.name}» هيتشال بكل أشكاله. مش هينفع ترجعه.",
                            "\"${p.name}\" goes away with all its shapes. This cannot be undone."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMid
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable { deleting = null },
                            color = Surface2,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(tr("سيبها", "Keep it"), color = TextHi, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable {
                                state.deleteProject(p.id)
                                deleting = null
                            },
                            color = Bad.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(tr("احذف", "Delete"), color = Bad, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JobRow(project: Project, prices: com.soultechnologies.souledge.core.Prices, onOpen: () -> Unit, onMenu: () -> Unit) {
    val area = project.areaM2
    val quote = project.quote(prices)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { onOpen() },
        color = Surface1,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    project.name.ifBlank { tr("بدون اسم", "Untitled") },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi
                )
                if (project.customer.isNotBlank()) {
                    Text(
                        project.customer,
                        style = MaterialTheme.typography.labelMedium,
                        color = Mint
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    tr(
                        "${arShapes(project.rooms.size)} · ${Fmt.n1(area)} م² · ${jobDate(project.dateMs)}",
                        "${enShapes(project.rooms.size)} · ${Fmt.n1(area)} m² · ${jobDate(project.dateMs)}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLow
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                MonoText(Fmt.egp(quote), size = 15, color = Mint)
                Text(tr("سعر", "quote"), style = MaterialTheme.typography.labelSmall, color = TextLow)
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Surface2).clickable { onMenu() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.MoreVert, null, tint = TextMid, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    tint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 13.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = TextHi)
    }
}

/** One small dialog for typing a name, used for the job and for a shape. */
@Composable
fun NameDialog(
    title: String,
    initial: String,
    onDone: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initial) }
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
                Text(title, style = MaterialTheme.typography.titleLarge, color = TextHi)
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Surface2)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it.take(60) },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = Mono,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextHi,
                            textAlign = TextAlign.End
                        ),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable { onDismiss() },
                        color = Surface2,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(tr("إلغاء", "Cancel"), color = TextMid, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).clickable {
                            onDone(text)
                        },
                        color = Mint,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                tr("تمام", "Done"),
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
