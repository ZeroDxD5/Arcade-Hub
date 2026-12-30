package com.arcadehub.app.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.net.URLEncoder

object WhatsAppShareHelper {

    /**
     * Normaliza un número móvil de Argentina al formato internacional de WhatsApp: `549` + área + número.
     * Ejemplos válidos de entrada:
     *  - "11 5555-1234"       -> "5491155551234"
     *  - "011 15-5555-1234"   -> "5491155551234"
     *  - "+54 9 351 555-1234" -> "5493515551234"
     *  - "54351155551234"     -> "5493515551234"
     */
    fun formatArgentinaMobile(rawPhone: String): String {
        var digits = rawPhone.replace(Regex("[^0-9]"), "")
        if (digits.isEmpty()) return ""

        // Quitar prefijo internacional 00 si fue ingresado
        if (digits.startsWith("00")) {
            digits = digits.removePrefix("00")
        }

        // Quitar código país 54 y eventual 9 para normalizar limpio
        if (digits.startsWith("549")) {
            digits = digits.removePrefix("549")
        } else if (digits.startsWith("54")) {
            digits = digits.removePrefix("54")
        }

        // Quitar 0 inicial de discado nacional argentino
        if (digits.startsWith("0")) {
            digits = digits.removePrefix("0")
        }

        // Quitar "15" móvil intercalado en números de 11-12 dígitos (ej: 1115XXXXXXXX, 35115XXXXXXX)
        if (digits.length >= 12) {
            digits = when {
                digits.startsWith("1115") -> "11" + digits.removePrefix("1115")
                digits.substring(3, 5) == "15" -> digits.substring(0, 3) + digits.substring(5)
                digits.length >= 13 && digits.substring(4, 6) == "15" -> digits.substring(0, 4) + digits.substring(6)
                else -> digits
            }
        }

        return "549$digits"
    }

    /**
     * Comparte el archivo PDF generado directamente por WhatsApp usando FileProvider.
     * Si se indica un teléfono, primero abre el chat directo con formato 549 o adjunta vía jid.
     */
    fun sharePdfViaWhatsApp(
        context: Context,
        pdfFile: File,
        rawPhone: String = "",
        message: String = "Te comparto mi catálogo de juegos de Arcade Hub."
    ): Boolean {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val formattedPhone = formatArgentinaMobile(rawPhone)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            if (formattedPhone.length >= 12) {
                putExtra("jid", "$formattedPhone@s.whatsapp.net")
            }
        }

        val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        val targetPackage = whatsAppPackages.firstOrNull { pkg ->
            runCatching {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }

        if (targetPackage != null) {
            intent.setPackage(targetPackage)
            return runCatching {
                context.startActivity(intent)
                true
            }.getOrElse {
                openChooser(context, intent)
            }
        }

        return openChooser(context, intent)
    }

    /**
     * Abre un chat directo en WhatsApp con el resumen de texto y el número formateado con 549.
     */
    fun openDirectChat(context: Context, rawPhone: String, message: String): Boolean {
        val formatted = formatArgentinaMobile(rawPhone)
        if (formatted.isEmpty()) return false
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$formatted?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun openChooser(context: Context, intent: Intent): Boolean {
        val chooser = Intent.createChooser(intent, "Compartir catálogo PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
