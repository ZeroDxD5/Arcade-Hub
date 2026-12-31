package com.arcadehub.app.turbo

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import kotlin.math.roundToInt

data class DeviceTelemetrySnapshot(
    val temperatureC: Float = 0f,
    val batteryPercent: Int = 0,
    val usedRamGb: Float = 0f,
    val totalRamGb: Float = 1f,
    val freeRamPercent: Int = 0,
    val refreshRateHz: Int = 60
)

data class RamBoostResult(
    val freedMb: Int,
    val snapshotAfter: DeviceTelemetrySnapshot
)

object DeviceTelemetry {

    fun readSnapshot(context: Context): DeviceTelemetrySnapshot {
        // Temperatura y nivel de batería via Intent.ACTION_BATTERY_CHANGED
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val temperatureC = tempTenths / 10f

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
        } else 0

        // Memoria RAM en vivo via ActivityManager.MemoryInfo
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val totalBytes = memInfo.totalMem.coerceAtLeast(1L)
        val availBytes = memInfo.availMem.coerceIn(0L, totalBytes)
        val usedBytes = totalBytes - availBytes
        val bytesPerGb = 1024f * 1024f * 1024f
        val totalRamGb = totalBytes / bytesPerGb
        val usedRamGb = usedBytes / bytesPerGb
        val freeRamPercent = ((availBytes * 100f) / totalBytes).roundToInt().coerceIn(0, 100)

        // Tasa de refresco real de pantalla en Hz
        val refreshRateHz = readRefreshRateHz(context)

        return DeviceTelemetrySnapshot(
            temperatureC = temperatureC,
            batteryPercent = batteryPercent,
            usedRamGb = usedRamGb,
            totalRamGb = totalRamGb,
            freeRamPercent = freeRamPercent,
            refreshRateHz = refreshRateHz
        )
    }

    fun readRefreshRateHz(context: Context): Int {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val rate = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                wm?.currentWindowMetrics?.let {
                    @Suppress("DEPRECATION")
                    wm.defaultDisplay?.refreshRate
                } ?: 60f
            } else {
                @Suppress("DEPRECATION")
                wm?.defaultDisplay?.refreshRate ?: 60f
            }
        }.getOrDefault(60f)
        return rate.roundToInt().coerceAtLeast(30)
    }

    /**
     * Libera procesos en segundo plano y devuelve los MB recuperados junto con la nueva lectura.
     */
    fun boostRam(context: Context, excludePackage: String? = null): RamBoostResult {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val beforeInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(beforeInfo)

        val ownPkg = context.packageName
        runCatching {
            val running = am?.runningAppProcesses.orEmpty()
            running.forEach { proc ->
                proc.pkgList.orEmpty().forEach { pkg ->
                    if (pkg != ownPkg && pkg != excludePackage && pkg != "com.android.systemui") {
                        am?.killBackgroundProcesses(pkg)
                    }
                }
            }
        }

        // También limpia paquetes lanzables en segundo plano no activos
        runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            resolved.forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (pkg != ownPkg && pkg != excludePackage) {
                    am?.killBackgroundProcesses(pkg)
                }
            }
        }

        System.gc()

        val afterInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(afterInfo)
        val freedBytes = (afterInfo.availMem - beforeInfo.availMem).coerceAtLeast(0L)
        val freedMb = (freedBytes / (1024L * 1024L)).toInt()

        return RamBoostResult(
            freedMb = freedMb,
            snapshotAfter = readSnapshot(context)
        )
    }

    fun isDndActive(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun hasDndPermission(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun setDndEnabled(context: Context, enable: Boolean): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        return runCatching {
            val filter = if (enable) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(filter)
            true
        }.getOrDefault(false)
    }

    fun openDndPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun applySystemBrightnessIfAllowed(context: Context, normalized: Float) {
        if (!Settings.System.canWrite(context)) return
        val value = (normalized.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(10, 255)
        runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
        }
    }
}
