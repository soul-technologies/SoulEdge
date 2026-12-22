package com.soultechnologies.souledge.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.core.Fmt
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
import java.io.File
import java.io.FileOutputStream

/** The customer's page: what the job costs, and a way to send it. */
@Composable
fun QuoteScreen(state: AppState, onBack: () -> Unit, onClient: () -> Unit = {}) {
    val project = state.working ?: return
    val prices = state.prices
    val lines = project.lines()
    val cost = project.cost(prices)
    val quote = project.quote(prices)
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(title = tr("عرض السعر", "The quote"), subtitle = project.name, onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            if (prices.starter) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(Warn.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            tr(
                                "الأسعار اللي في العرض دي لسه مبدئية، مش أسعارك. اكتب أسعارك من شاشة الأسعار الأول.",
                                "These are still the starter prices, not yours. Set your own on the prices screen first."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Warn
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Surface1, RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        tr("الإجمالي للعميل", "Total to the customer"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextLow
                    )
                    Spacer(Modifier.height(6.dp))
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
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr(
                            tr("${arShapes(project.rooms.size)} · ${Fmt.n1(project.areaM2)} م² · هامش ${project.marginPercent}%", "${enShapes(project.rooms.size)} · ${Fmt.n1(project.areaM2)} m² · margin ${project.marginPercent}%"),
                            "${project.rooms.size} rooms · ${Fmt.n1(project.areaM2)} m² · ${project.marginPercent}% margin"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextLow
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
            items(lines, key = { it.key }) { line ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (LocalLang.current == Lang.AR) line.nameAr else line.nameEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextHi
                        )
                        Text(
                            "${line.salePieces} × " +
                                (if (LocalLang.current == Lang.AR) line.saleUnitAr else line.saleUnitEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLow
                        )
                    }
                    MonoText(
                        if (prices.has(line.priceKey)) Fmt.egp(line.salePieces * prices.price(line.priceKey)) else "-",
                        size = 14,
                        color = TextMid
                    )
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tr("تكلفة المواد", "Material cost"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextLow,
                        modifier = Modifier.weight(1f)
                    )
                    MonoText(Fmt.egp(cost), size = 14, color = TextMid)
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tr("ربحك", "Your profit"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextLow,
                        modifier = Modifier.weight(1f)
                    )
                    MonoText(Fmt.egp(quote - cost), size = 14, color = Mint)
                }
                Spacer(Modifier.height(18.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { shareQuoteText(context, project.name, lines, quote) },
                    color = Mint,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            tr("شارك كنص", "Share as text"),
                            color = androidx.compose.ui.graphics.Color(0xFF07130C),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val f = shareQuoteImage(context, project.name, lines, quote)
                            if (f != null) shareFile(context, f)
                        },
                    color = Surface2,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            tr("شارك كصورة", "Share as image"),
                            color = TextHi,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            // The model, drawn into a picture: it goes out with the quote.
                            val f = Snapshot3D.quoteImage(context, project, quote)
                            if (f != null) Snapshot3D.share(context, f)
                        },
                    color = Surface2,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            tr("شارك صورة الـ3D مع العرض", "Share the 3D picture with the quote"),
                            color = TextHi,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onClient() },
                    color = Surface2,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            tr("وضع العميل — العرض بس", "Client view - the offer only"),
                            color = TextHi,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

private fun quoteText(projectName: String, lines: List<com.soultechnologies.souledge.core.TakeoffLine>, total: Double): String {
    val sb = StringBuilder()
    sb.append("عرض سعر - $projectName\n")
    sb.append("SoulEdge\n\n")
    lines.forEach { l ->
        sb.append("- ${l.nameAr}: ${l.salePieces} × ${l.saleUnitAr}\n")
    }
    sb.append("\nالإجمالي: ${Fmt.egp(total)} ج.م\n")
    return sb.toString()
}

private fun shareQuoteText(context: Context, projectName: String, lines: List<com.soultechnologies.souledge.core.TakeoffLine>, total: Double) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, quoteText(projectName, lines, total))
    }
    context.startActivity(Intent.createChooser(intent, null))
}

/** Draws the quote as a plain receipt image, so it can go on WhatsApp as a picture. */
private fun shareQuoteImage(
    context: Context,
    projectName: String,
    lines: List<com.soultechnologies.souledge.core.TakeoffLine>,
    total: Double
): File? {
    return try {
        val w = 900
        val rowH = 46
        val h = 240 + rowH * (lines.size + 2)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(AColor.rgb(14, 15, 18))
        val title = Paint().apply {
            color = AColor.rgb(61, 220, 132)
            textSize = 40f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        val body = Paint().apply {
            color = AColor.rgb(242, 244, 247)
            textSize = 30f
            isAntiAlias = true
        }
        val dim = Paint().apply {
            color = AColor.rgb(160, 167, 180)
            textSize = 26f
            isAntiAlias = true
        }
        c.drawText("SOULEDGE", w - 40f, 70f, title)
        c.drawText(projectName, w - 40f, 122f, body)
        var y = 190f
        lines.forEach { l ->
            c.drawText(l.nameAr, w - 40f, y, body)
            c.drawText(l.salePieces.toString() + " x " + l.saleUnitAr, 40f, y, dim)
            y += rowH
        }
        y += 24f
        c.drawText("الإجمالي", w - 40f, y, body)
        c.drawText(Fmt.egp(total) + " ج.م", 40f, y, title)
        val dir = File(context.cacheDir, "quotes")
        dir.mkdirs()
        val f = File(dir, "quote.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        f
    } catch (e: Exception) {
        null
    }
}

private fun shareFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    } catch (e: Exception) {
        // nothing to share with; the text option is always there
    }
}
