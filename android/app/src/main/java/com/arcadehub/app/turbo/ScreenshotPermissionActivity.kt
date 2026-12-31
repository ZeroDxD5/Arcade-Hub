package com.arcadehub.app.turbo

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Toast

/**
 * Actividad transparente auxiliar para solicitar el permiso temporal de MediaProjection
 * y disparar la captura rápida o grabación de clip desde la barra flotante Game Turbo.
 */
class ScreenshotPermissionActivity : Activity() {

    private var requestedMode: String = MODE_SCREENSHOT

    companion object {
        private const val REQ_MEDIA_PROJECTION = 4401
        private const val EXTRA_MODE = "extra_mode"
        private const val MODE_SCREENSHOT = "screenshot"
        private const val MODE_RECORD = "record"

        fun launch(context: Context) {
            launchWithMode(context, MODE_SCREENSHOT)
        }

        fun launchForRecording(context: Context) {
            launchWithMode(context, MODE_RECORD)
        }

        private fun launchWithMode(context: Context, mode: String) {
            val intent = Intent(context, ScreenshotPermissionActivity::class.java).apply {
                putExtra(EXTRA_MODE, mode)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedMode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_SCREENSHOT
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
                if (requestedMode == MODE_RECORD) {
                    GameTurboOverlayService.startScreenRecording(this, resultCode, data)
                } else {
                    GameTurboOverlayService.captureScreenshot(this, resultCode, data)
                }
            } else {
                val msg = if (requestedMode == MODE_RECORD) "Grabación cancelada" else "Captura cancelada"
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
