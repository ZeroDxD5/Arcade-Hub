package com.arcadehub.app.ui.layouts

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.io.File

data class CachedIconAsset(
    val bitmap: ImageBitmap,
    val accent: Color
)

fun buildIconAsset(drawable: Drawable?, customCoverPath: String? = null): CachedIconAsset? {
    if (!customCoverPath.isNullOrBlank()) {
        val file = File(customCoverPath)
        if (file.exists()) {
            val coverBmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (coverBmp != null) {
                return buildIconAssetFromBitmap(coverBmp)
            }
        }
    }

    val safeDrawable = drawable ?: return null
    val size = 192
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    safeDrawable.setBounds(0, 0, size, size)
    safeDrawable.draw(canvas)
    return buildIconAssetFromBitmap(bmp)
}

private fun buildIconAssetFromBitmap(bmp: Bitmap): CachedIconAsset {
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0L
    val w = bmp.width.coerceAtLeast(1)
    val h = bmp.height.coerceAtLeast(1)
    val stepX = (w / 14).coerceAtLeast(1)
    val stepY = (h / 14).coerceAtLeast(1)
    for (x in stepX until w step stepX) {
        for (y in stepY until h step stepY) {
            val pixel = bmp.getPixel(x, y)
            val a = (pixel ushr 24) and 0xFF
            if (a > 128) {
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val maxC = maxOf(r, maxOf(g, b))
                val minC = minOf(r, minOf(g, b))
                if (maxC - minC > 20 || (r + g + b) in 90..650) {
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                }
            }
        }
    }

    val accent = if (count > 0) {
        Color(
            red = (rSum / count).toInt().coerceIn(28, 240),
            green = (gSum / count).toInt().coerceIn(28, 240),
            blue = (bSum / count).toInt().coerceIn(48, 250)
        )
    } else {
        Color(0xFF00E5FF)
    }

    return CachedIconAsset(bitmap = bmp.asImageBitmap(), accent = accent)
}

@Composable
fun AppIconImage(
    label: String,
    iconAsset: CachedIconAsset?,
    modifier: Modifier = Modifier,
    fallbackFontSize: TextUnit = 26.sp,
    fallbackColor: Color = Color(0xFF1F2937)
) {
    if (iconAsset != null) {
        Image(
            bitmap = iconAsset.bitmap,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(fallbackColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.take(2).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = fallbackFontSize
            )
        }
    }
}
