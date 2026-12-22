package com.soultechnologies.souledge.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.soultechnologies.souledge.AppState
import com.soultechnologies.souledge.ui.theme.Ink
import com.soultechnologies.souledge.ui.theme.TextMid
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Project
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * A picture of the job in 3D, drawn into a bitmap instead of a GL surface.
 *
 * The quote goes out on WhatsApp, and a picture of the model is what makes the
 * offer read. A GL surface cannot be grabbed reliably at the moment the button is
 * pressed, so the same triangles the 3D view draws are rasterised here on the CPU:
 * same shapes, same colours, same camera, and it works with no screen at all.
 */
object Snapshot3D {

    private const val BG = 0xFF0E0F12.toInt()

    /** The job as a bitmap, seen from [yawDeg] and [pitchDeg]. */
    fun render(project: Project, w: Int, h: Int, yawDeg: Float = 40f, pitchDeg: Float = 28f): Bitmap {
        val bmp = Bitmap.createBitmap(max(1, w), max(1, h), Bitmap.Config.ARGB_8888)
        val scene = SceneBuilder.build(project)
        val data = scene.data
        if (data.isEmpty()) {
            bmp.eraseColor(BG)
            return bmp
        }
        val count = data.size / 6
        val yaw = Math.toRadians(yawDeg.toDouble())
        val pitch = Math.toRadians(pitchDeg.toDouble())
        val dist = scene.radius * 3.4f
        val ex = scene.centerX + (dist * cos(pitch) * cos(yaw)).toFloat()
        val ey = scene.centerY + (dist * cos(pitch) * sin(yaw)).toFloat()
        val ez = scene.centerZ + (dist * sin(pitch)).toFloat()

        // Camera basis: forward at the centre, right across it, up out of the floor.
        var fx = scene.centerX - ex
        var fy = scene.centerY - ey
        var fz = scene.centerZ - ez
        val fl = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-4f)
        fx /= fl; fy /= fl; fz /= fl
        // right = forward x worldUp(0,0,1)
        var rx = fy * 1f - fz * 0f
        var ry = fz * 0f - fx * 1f
        var rz = fx * 0f - fy * 0f
        val rl = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(1e-4f)
        rx /= rl; ry /= rl; rz /= rl
        // up = right x forward
        val ux = ry * fz - rz * fy
        val uy = rz * fx - rx * fz
        val uz = rx * fy - ry * fx

        val aspect = w.toFloat() / h.toFloat()
        val halfFov = Math.toRadians(21.0) // the GL view uses a 42 degree field
        val tanHalf = tan(halfFov).toFloat()
        val near = max(10f, dist * 0.05f)

        val sx = FloatArray(count)
        val sy = FloatArray(count)
        val sz = FloatArray(count)
        val ok = BooleanArray(count)
        var i = 0
        while (i < count) {
            val px = data[i * 6] - ex
            val py = data[i * 6 + 1] - ey
            val pz = data[i * 6 + 2] - ez
            val cx = px * rx + py * ry + pz * rz
            val cy = px * ux + py * uy + pz * uz
            val cz = px * fx + py * fy + pz * fz
            if (cz > near) {
                ok[i] = true
                val ndcX = (cx / cz) / (tanHalf * aspect)
                val ndcY = (cy / cz) / tanHalf
                sx[i] = (ndcX * 0.5f + 0.5f) * w
                sy[i] = (1f - (ndcY * 0.5f + 0.5f)) * h
                sz[i] = 1f / cz
            }
            i++
        }

        val pixels = IntArray(w * h)
        java.util.Arrays.fill(pixels, BG)
        val depth = FloatArray(w * h)

        var t = 0
        while (t + 2 < count) {
            val a = t
            val b = t + 1
            val c = t + 2
            t += 3
            if (!ok[a] || !ok[b] || !ok[c]) continue
            val ax = sx[a]; val ay = sy[a]
            val bx = sx[b]; val by = sy[b]
            val cx2 = sx[c]; val cy2 = sy[c]
            val minX = max(0, min(ax, min(bx, cx2)).toInt())
            val maxX = min(w - 1, max(ax, max(bx, cx2)).toInt() + 1)
            val minY = max(0, min(ay, min(by, cy2)).toInt())
            val maxY = min(h - 1, max(ay, max(by, cy2)).toInt() + 1)
            if (minX > maxX || minY > maxY) continue
            val area = (bx - ax) * (cy2 - ay) - (cx2 - ax) * (by - ay)
            if (area == 0f) continue
            val base = (t - 3) * 6
            val col = rgb(data[base + 3], data[base + 4], data[base + 5])
            var y = minY
            while (y <= maxY) {
                var x = minX
                while (x <= maxX) {
                    val pxf = x + 0.5f
                    val pyf = y + 0.5f
                    val w0 = ((bx - pxf) * (cy2 - pyf) - (cx2 - pxf) * (by - pyf)) / area
                    val w1 = ((cx2 - pxf) * (ay - pyf) - (ax - pxf) * (cy2 - pyf)) / area
                    val w2 = 1f - w0 - w1
                    if (w0 >= 0f && w1 >= 0f && w2 >= 0f) {
                        val d = w0 * sz[a] + w1 * sz[b] + w2 * sz[c]
                        val idx = y * w + x
                        if (d > depth[idx]) {
                            depth[idx] = d
                            pixels[idx] = col
                        }
                    }
                    x++
                }
                y++
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    private fun rgb(r: Float, g: Float, b: Float): Int {
        val ri = (r.coerceIn(0f, 1f) * 255).toInt()
        val gi = (g.coerceIn(0f, 1f) * 255).toInt()
        val bi = (b.coerceIn(0f, 1f) * 255).toInt()
        return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
    }

    /**
     * The picture that goes out with the quote: the job's name, the customer, the
     * model, and the total. No cost, no margin - it is the customer's page.
     */
    fun quoteImage(context: Context, project: Project, total: Double): File? {
        return try {
            val w = 1080
            val head = 300
            val foot = 220
            val modelH = 760
            val h = head + modelH + foot
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(BG)

            val brand = Paint().apply {
                color = AColor.rgb(61, 220, 132)
                textSize = 44f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            val title = Paint().apply {
                color = AColor.rgb(242, 244, 247)
                textSize = 52f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            val body = Paint().apply {
                color = AColor.rgb(190, 196, 208)
                textSize = 34f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            val totalPaint = Paint().apply {
                color = AColor.rgb(61, 220, 132)
                textSize = 64f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            c.drawText("SOULEDGE", w - 44f, 76f, brand)
            c.drawText(project.name, w - 44f, 148f, title)
            if (project.customerLine.isNotBlank()) {
                c.drawText(project.customerLine, w - 44f, 202f, body)
            }
            c.drawText(
                "${Fmt.n1(project.areaM2)} م² · ${project.rooms.size} أشكال",
                w - 44f,
                258f,
                body
            )

            val model = render(project, w - 88, modelH - 40)
            c.drawBitmap(model, 44f, head.toFloat(), null)

            val fy = head + modelH + 40f
            c.drawText("الإجمالي", w - 44f, fy + 40f, body)
            c.drawText(Fmt.egp(total) + " ج.م", w - 44f, fy + 118f, totalPaint)
            c.drawText("AHMED ADEL · Soul Technologies", 44f, h - 40f, body.also { it.textAlign = Paint.Align.LEFT })

            val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
            val f = File(dir, "job-3d.png")
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            f
        } catch (e: Exception) {
            null
        }
    }

    fun share(context: Context, file: File, type: String = "image/png") {
        try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                this.type = type
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, null))
        } catch (e: Exception) {
            // nothing to share with; the quote is still on screen
        }
    }
}

/**
 * The picture the quote button produces, shown on its own. The emulator screenshot
 * of this screen is the proof that the 3D picture really comes out with the job's
 * name, the customer and the total on it - not a claim in a report.
 */
@Composable
fun SnapshotProof(state: AppState) {
    val project = state.working ?: return
    val context = LocalContext.current
    val file = remember(project) {
        Snapshot3D.quoteImage(context, project, project.quote(state.prices))
    }
    val image = remember(file?.absolutePath) {
        file?.let { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() }
    }
    Column(Modifier.fillMaxSize().background(Ink)) {
        TopBar(
            title = "صورة الـ3D مع العرض",
            subtitle = "اللي بتتبعت مع العرض على واتساب"
        )
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                "الصورة مطلعتش",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMid,
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}
