package com.soultechnologies.souledge.ui

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.BuildConfig
import com.soultechnologies.souledge.data.LastFault
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.Mono
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.Surface2
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.TextMid

/**
 * «آخر عطل»: the last thing that went wrong, in plain words, ready to send.
 *
 * He should never have to dig for a log. If the app crashed or froze, this screen
 * says what happened, where, on which phone, and gives it to him to share with one
 * tap. If nothing went wrong it says so, and it still tells him what the app is
 * running on, which is the first thing anyone needs when something does go wrong.
 */
@Composable
fun DiagnosticsScreen(state: com.soultechnologies.souledge.AppState, onBack: () -> Unit) {
    val context = LocalContext.current
    var fault by remember { mutableStateOf(LastFault.read(context)) }
    var refresh by remember { mutableIntStateOf(0) }
    val version = BuildConfig.VERSION_NAME

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = tr("آخر عطل", "Last fault"),
            subtitle = tr("اللي حصل آخر مرة، جاهز تبعته", "What happened last, ready to send"),
            onBack = onBack
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (fault == null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Surface1, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        tr("مفيش عطل مسجل", "Nothing recorded"),
                        style = MaterialTheme.typography.titleMedium,
                        color = Mint
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr(
                            "التطبيق مش سجل عطل ولا تجميد من آخر مرة اتمسح فيها. لو حصل حاجة، هتلاقيها هنا مكتوبة بالسبب والشاشة.",
                            "No crash and no freeze recorded since the last time this was cleared. If something happens, its reason and screen land here."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMid
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Surface1, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        tr("آخر حاجة حصلت", "The last thing that happened"),
                        style = MaterialTheme.typography.titleMedium,
                        color = Bad
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        fault ?: "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = Mono),
                        color = TextHi
                    )
                }
                Spacer(Modifier.height(10.dp))
                val chooserTitle = tr("ابعته فين؟", "Send it with")
                Row {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "SoulEdge $version\n\n" + (fault ?: "")
                                    )
                                }
                                context.startActivity(
                                    Intent.createChooser(send, chooserTitle)
                                )
                            },
                        color = Mint,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            tr("ابعته", "Send it"),
                            modifier = Modifier.padding(vertical = 14.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                LastFault.clear(context)
                                fault = null
                                refresh++
                            },
                        color = Surface2,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            tr("امسحه", "Clear"),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextMid
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Surface1, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text(
                    tr("التطبيق شغال على", "The app is running on"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextHi
                )
                Spacer(Modifier.height(6.dp))
                val facts = buildString {
                    appendLine("SoulEdge $version")
                    appendLine("${Build.MANUFACTURER} ${Build.MODEL}")
                    appendLine("أندرويد ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    appendLine(
                        if (state.guideOn) {
                            "الدليل شغال · خطوة ${state.guideNumber}"
                        } else {
                            "الدليل واقف"
                        }
                    )
                    val runtime = Runtime.getRuntime()
                    val usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
                    val totalMb = runtime.totalMemory() / (1024 * 1024)
                    append("ذاكرة التطبيق: $usedMb ميجا مستخدمة من $totalMb")
                }
                Text(
                    facts,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = Mono),
                    color = TextMid
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                fault = LastFault.read(context)
                                refresh++
                            },
                        color = Surface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            tr("اقرأ تاني", "Read again"),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextHi
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        tr("لو التطبيق قفل فجأة، افتحه وارجع هنا.", "If it closed suddenly, open it and come back here."),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
