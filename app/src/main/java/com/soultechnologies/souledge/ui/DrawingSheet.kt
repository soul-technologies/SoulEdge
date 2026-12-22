package com.soultechnologies.souledge.ui

import android.content.Context
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Project
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * The project as a drawing sheet: the plan, its dimensions and the shape names, on
 * a page anybody can open or print without SoulEdge.
 *
 * Drawings only. No prices, no quantities, no material list, no cost page - his
 * words. A sheet that carries money is a different document and a different
 * decision, and this one is not it.
 */
object DrawingSheet {

    // A4 landscape in points (72 per inch).
    private const val PAGE_W = 842
    private const val PAGE_H = 595
    private const val MARGIN = 28f

    fun build(context: Context, project: Project): File? {
        return try {
            val doc = PdfDocument()
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
            val page = doc.startPage(info)
            val c = page.canvas
            c.drawColor(AColor.WHITE)

            val ink = Paint().apply {
                color = AColor.rgb(24, 26, 30)
                isAntiAlias = true
            }
            val title = Paint(ink).apply {
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val small = Paint(ink).apply {
                textSize = 11f
                color = AColor.rgb(90, 94, 102)
                textAlign = Paint.Align.RIGHT
            }
            val credit = Paint(ink).apply {
                textSize = 9f
                color = AColor.rgb(120, 124, 132)
                textAlign = Paint.Align.LEFT
            }
            val shapeName = Paint(ink).apply {
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val dims = Paint(ink).apply {
                textSize = 9f
                color = AColor.rgb(80, 84, 92)
                textAlign = Paint.Align.CENTER
            }
            val fill = Paint().apply {
                color = AColor.rgb(238, 240, 243)
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val edge = Paint().apply {
                color = AColor.rgb(30, 34, 40)
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                isAntiAlias = true
            }
            val opening = Paint().apply {
                color = AColor.WHITE
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val obstacle = Paint().apply {
                color = AColor.rgb(200, 205, 212)
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            // The sheet: a border, the job's name, and the date.
            val frame = Paint().apply {
                color = AColor.rgb(150, 155, 165)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }
            c.drawRect(MARGIN, MARGIN, PAGE_W - MARGIN, PAGE_H - MARGIN, frame)
            c.drawText(project.name, PAGE_W - MARGIN - 12f, MARGIN + 26f, title)
            c.drawText(dateAr(project.dateMs), PAGE_W - MARGIN - 12f, MARGIN + 44f, small)
            if (project.customer.isNotBlank()) {
                c.drawText(project.customer, PAGE_W - MARGIN - 12f, MARGIN + 60f, small)
            }

            // The plan, fitted to the sheet with room for the title block.
            val top = MARGIN + 74f
            val bottom = PAGE_H - MARGIN - 26f
            val availW = PAGE_W - 2 * MARGIN - 24f
            val availH = bottom - top
            val b = Layout.bounds(project.rooms, Layout.photoBox(project.backdrop))
            val scale = min(
                availW / b.wCm.toFloat().coerceAtLeast(1f),
                availH / b.hCm.toFloat().coerceAtLeast(1f)
            )
            val ox = MARGIN + 12f + (availW - b.wCm.toFloat() * scale) / 2f - b.minX.toFloat() * scale
            val oy = top + (availH - b.hCm.toFloat() * scale) / 2f - b.minY.toFloat() * scale

            project.rooms.forEach { room ->
                val poly = Layout.footprint(room)
                val path = Path()
                poly.forEachIndexed { i, p ->
                    val x = ox + p.xCm.toFloat() * scale
                    val y = oy + p.yCm.toFloat() * scale
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                c.drawPath(path, fill)
                c.drawPath(path, edge)

                // The columns he drew, so the sheet matches the plan on his phone.
                room.obstacles.forEach { ob ->
                    c.drawRect(
                        ox + ob.xCm.toFloat() * scale,
                        oy + ob.yCm.toFloat() * scale,
                        ox + (ob.xCm + ob.wCm).toFloat() * scale,
                        oy + (ob.yCm + ob.hCm).toFloat() * scale,
                        obstacle
                    )
                }

                // The openings, drawn where they sit on the wall.
                room.openings.forEach { op ->
                    if (!room.type.isCeiling) {
                        val x0 = ox + (room.xCm + op.offsetCm).toFloat() * scale
                        val x1 = ox + (room.xCm + op.offsetCm + op.widthCm).toFloat() * scale
                        val y = oy + (room.yCm + 6f) * scale
                        c.drawLine(x0, y, x1, y, opening)
                        c.drawLine(x0, y, x1, y, edge)
                    }
                }

                val box = Layout.box(room)
                val cx = ox + box.centerX.toFloat() * scale
                val cy = oy + box.centerY.toFloat() * scale
                val label = room.name.ifBlank { room.type.name }
                c.drawText(label, cx, cy - 2f, shapeName)
                // The dimensions: the plan's two sides, in metres, as he reads them.
                val w = Fmt.n2(Layout.localSize(room).first / 100.0)
                val h = Fmt.n2(Layout.localSize(room).second / 100.0)
                c.drawText("$w × $h م", cx, cy + 11f, dims)
            }

            // A one metre bar, so the sheet carries its own scale.
            val bar = 100f * scale
            if (bar > 12f) {
                val y = PAGE_H - MARGIN - 14f
                c.drawLine(MARGIN + 16f, y, MARGIN + 16f + bar, y, edge)
                c.drawLine(MARGIN + 16f, y - 4f, MARGIN + 16f, y + 4f, edge)
                c.drawLine(MARGIN + 16f + bar, y - 4f, MARGIN + 16f + bar, y + 4f, edge)
                val barPaint = Paint(credit).apply { textAlign = Paint.Align.CENTER }
                c.drawText("١ م", MARGIN + 16f + bar / 2f, y - 6f, barPaint)
            }

            c.drawText("AHMED ADEL · SoulEdge", MARGIN + 16f, PAGE_H - MARGIN - 6f, credit)

            doc.finishPage(page)
            val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
            val f = File(dir, "drawing.pdf")
            FileOutputStream(f).use { doc.writeTo(it) }
            doc.close()
            f
        } catch (e: Exception) {
            null
        }
    }
}
