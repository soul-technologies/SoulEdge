package com.soultechnologies.souledge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.core.Prices
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Sanity
import com.soultechnologies.souledge.ui.theme.Lang
import com.soultechnologies.souledge.ui.theme.Surface1
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import com.soultechnologies.souledge.ui.theme.Warn

/**
 * The things that look wrong, said once, in his own face.
 *
 * Nothing here blocks anything: he can read it, jump to the shape, or put it away.
 * A warning he dismissed stays away for this job, because he already looked.
 */
@Composable
fun WarningsStrip(
    project: Project,
    prices: Prices,
    onDismiss: (String) -> Unit,
    onOpenRoom: (Int) -> Unit = {}
) {
    val warnings = Sanity.warnings(project, prices).filter { it.id !in project.dismissedWarnings }
    if (warnings.isEmpty()) return
    Column(
        Modifier
            .fillMaxWidth()
            .background(Warn.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(
            tr("قبل ما تبعت، دي حاجات شكلها غلط", "Before you send, these look wrong"),
            style = MaterialTheme.typography.titleSmall,
            color = Warn
        )
        Spacer(Modifier.height(2.dp))
        Text(
            tr(
                "التطبيق مش بيمنعك ومش بيصلّح حاجة. بص عليها، أو اقفلها لو انت صح.",
                "The app does not block you and does not change anything. Look, or put it away if you are right."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = TextLow
        )
        warnings.forEach { w ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (LocalLang.current == Lang.AR) w.textAr else w.textEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextHi,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            val i = project.rooms.indexOfFirst { it.id == w.roomId }
                            if (i >= 0) onOpenRoom(i)
                        }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    tr("تمام", "Got it"),
                    style = MaterialTheme.typography.labelMedium,
                    color = Warn,
                    modifier = Modifier.clickable { onDismiss(w.id) }
                )
            }
        }
    }
}
