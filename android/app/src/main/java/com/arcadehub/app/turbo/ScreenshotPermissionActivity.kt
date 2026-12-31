package com.arcadehub.app.turbo

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Toast

/**
 * Actividad transparente auxiliar para solicitar el permiso temporal de MediaProjection
 * y disparar la captura rápida desde la barra flotante Game Turbo.
 */
class ScreenshotPermissionActivity : Activity() {

    companion object {
        private const val REQ_MEDIA_PROJECTION = 4401

        fun launch(context: Context) {
            val intent = Intent(context, ScreenshotPermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (manager == null) {
            Toast.makeText(this, "Captura no disponible en este dispositivo", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        runCatching {
            @Suppress("DEPRECATION")
            startActivityForResult(manager.createScreenCaptureIntent(), REQ_MEDIA_PROJECTION)
        }.onFailure {
            Toast.makeText(this, "No se pudo solicitar permiso de captura", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_MEDIA_PROJECTION) {
            if (resultCode == RESULT_OK && data != null) {
                GameTurboOverlayService.captureScreenshot(this, resultCode, data)
            } else {
                Toast.makeText(this, "Captura cancelada", Toast.LENGTH_SHORT).show()
            }
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
