package com.arcadehub.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object CoverStorageHelper {

    /**
     * Copia y redimensiona una imagen elegida desde la galería al almacenamiento interno privado
     * de la app (`filesDir/custom_covers/<package>.jpg`) para acceso instantáneo 100% offline.
     */
    suspend fun saveCustomCover(
        context: Context,
        packageName: String,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "custom_covers").apply { mkdirs() }
            val safeName = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val target = File(dir, "$safeName-${System.currentTimeMillis()}.jpg")

            // Limpiar carátulas previas de este mismo juego
            dir.listFiles { file -> file.name.startsWith("$safeName-") }?.forEach { it.delete() }

            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val maxSide = 720
            val ratio = minOf(
                maxSide.toFloat() / decoded.width.coerceAtLeast(1),
                maxSide.toFloat() / decoded.height.coerceAtLeast(1),
                1f
            )
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            FileOutputStream(target).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }

            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            target.absolutePath
        }.getOrNull()
    }

    suspend fun saveCustomWallpaper(
        context: Context,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "custom_covers").apply { mkdirs() }
            dir.listFiles { file -> file.name.startsWith("wallpaper-") }?.forEach { it.delete() }
            val target = File(dir, "wallpaper-${System.currentTimeMillis()}.jpg")

            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val maxSide = 1280
            val ratio = minOf(
                maxSide.toFloat() / decoded.width.coerceAtLeast(1),
                maxSide.toFloat() / decoded.height.coerceAtLeast(1),
                1f
            )
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            FileOutputStream(target).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                out.flush()
            }

            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            target.absolutePath
        }.getOrNull()
    }

    suspend fun saveBitmapCover(
        context: Context,
        packageName: String,
        source: Bitmap
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "custom_covers").apply { mkdirs() }
            val safeName = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val target = File(dir, "$safeName-${System.currentTimeMillis()}.jpg")
            dir.listFiles { file -> file.name.startsWith("$safeName-") }?.forEach { it.delete() }

            val maxSide = 720
            val ratio = minOf(
                maxSide.toFloat() / source.width.coerceAtLeast(1),
                maxSide.toFloat() / source.height.coerceAtLeast(1),
                1f
            )
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * ratio).toInt().coerceAtLeast(1),
                    (source.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                source
            }

            FileOutputStream(target).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }

            if (scaled !== source) scaled.recycle()
            target.absolutePath
        }.getOrNull()
    }

    fun deleteCoverFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }
}
