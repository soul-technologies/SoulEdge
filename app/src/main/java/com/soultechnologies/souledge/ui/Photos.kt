package com.soultechnologies.souledge.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soultechnologies.souledge.ui.theme.Surface2
import java.io.File
import java.io.FileOutputStream

/**
 * The photos of a job live in the app's own folder, not in the gallery's cache:
 * a quote from three weeks ago still has its pictures.
 */
object JobPhotos {

    fun dir(context: Context): File = File(context.filesDir, "photos").apply { mkdirs() }

    /** Where the camera writes before the file is taken into the job. */
    fun captureFile(context: Context): File {
        val d = File(context.cacheDir, "capture").apply { mkdirs() }
        return File(d, "shot-" + System.currentTimeMillis() + ".jpg")
    }

    /** Copies a picked picture into the job's folder and returns its path. */
    fun importUri(context: Context, uri: Uri): String? {
        return try {
            val target = File(dir(context), "photo-" + System.currentTimeMillis() + ".jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { out -> input.copyTo(out) }
            } ?: return null
            target.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    /** Takes a file the camera wrote into the job's folder. */
    fun importFile(context: Context, file: File): String? {
        return try {
            if (!file.exists()) return null
            val target = File(dir(context), "photo-" + System.currentTimeMillis() + ".jpg")
            file.copyTo(target, overwrite = true)
            file.delete()
            target.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    /** The photo's real pixel size, without decoding the pixels. */
    fun pixelSize(path: String): Pair<Int, Int> {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) bounds.outWidth to bounds.outHeight else 0 to 0
        } catch (e: Exception) {
            0 to 0
        }
    }

    /**
     * Decodes a photo at a size that fits the phone: a 12 megapixel picture decoded
     * whole would take 48 MB and the app would be killed on a 4 GB device.
     */
    fun load(path: String, maxPx: Int = 1600): Bitmap? {
        return try {
            val f = File(path)
            if (!f.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            var w = bounds.outWidth
            var h = bounds.outHeight
            while (w / (sample * 2) >= maxPx && h / (sample * 2) >= maxPx) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (e: Exception) {
            null
        }
    }
}

/** One photo of the job, drawn small enough to line up a row of them. */
@Composable
fun PhotoThumb(
    path: String,
    size: Dp = 84.dp,
    onClick: (() -> Unit)? = null
) {
    val bmp = remember(path) { JobPhotos.load(path, 480) }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp))
            )
        }
    }
}
