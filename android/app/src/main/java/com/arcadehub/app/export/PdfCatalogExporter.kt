package com.arcadehub.app.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.arcadehub.app.data.InstalledAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfCatalogExporter(private val context: Context) {

    suspend fun generateCatalogPdf(
        items: List<InstalledAppItem>,
        title: String = "Catálogo de Juegos — Arcade Hub"
    ): File = withContext(Dispatchers.IO) {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4
        val pageHeight = 842
        val margin = 40f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 20, 30)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 100, 117)
            textSize = 11f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(37, 99, 235)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 30, 42)
            textSize = 10f
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(220, 225, 235)
            strokeWidth = 1f
        }

        val dateLabel = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "AR")).format(Date())
        val totalHours = items.sumOf { it.totalMinutesPlayed } / 60f
        val totalLaunches = items.sumOf { it.launchCount }
        val favoritesCount = items.count { it.isFavorite }

        var pageNumber = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 20f

        fun drawHeader() {
            canvas.drawText(title, margin, y, titlePaint)
            y += 18f
            canvas.drawText(
                "Generado: $dateLabel  ·  Total: ${items.size} títulos  ·  Favoritos: $favoritesCount  ·  Inicios: $totalLaunches  ·  Horas: ${"%.1f".format(totalHours)} h",
                margin,
                y,
                subtitlePaint
            )
            y += 18f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 22f

            canvas.drawText("JUEGO", margin, y, headerPaint)
            canvas.drawText("CATEGORÍA", 250f, y, headerPaint)
            canvas.drawText("INICIOS", 370f, y, headerPaint)
            canvas.drawText("TIEMPO", 435f, y, headerPaint)
            canvas.drawText("FAV.", 505f, y, headerPaint)
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 18f
        }

        drawHeader()

        items.forEach { item ->
            if (y > pageHeight - 60f) {
                pdfDocument.finishPage(page)
                pageNumber += 1
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin + 20f
                drawHeader()
            }

            val hoursStr = "${"%.1f".format(item.totalMinutesPlayed / 60f)} h"
            canvas.drawText(item.label.take(32), margin, y, rowPaint)
            canvas.drawText(item.category.label, 250f, y, rowPaint)
            canvas.drawText(item.launchCount.toString(), 375f, y, rowPaint)
            canvas.drawText(hoursStr, 435f, y, rowPaint)
            canvas.drawText(if (item.isFavorite) "Sí" else "—", 510f, y, rowPaint)
            y += 20f
            canvas.drawLine(margin, y - 10f, pageWidth - margin, y - 10f, dividerPaint)
        }

        pdfDocument.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "arcade-hub-catalogo-${System.currentTimeMillis()}.pdf"
        val outputFile = File(exportsDir, fileName)
        FileOutputStream(outputFile).use { stream ->
            pdfDocument.writeTo(stream)
        }
        pdfDocument.close()
        outputFile
    }
}
