package com.arcadehub.app.turbo

import android.app.ActivityManager
import android.app.NotificationManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.Settings
import android.view.Surface
import android.view.WindowManager
import com.arcadehub.app.data.GameOrientation
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.stats.UsageStatsHelper
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale
import kotlin.math.roundToInt

data class DeviceTelemetrySnapshot(
    val temperatureC: Float = 0f,
    val batteryPercent: Int = 0,
    val usedRamGb: Float = 0f,
    val totalRamGb: Float = 1f,
    val freeRamPercent: Int = 0,
    val refreshRateHz: Int = 60,
    val freeStorageGb: Float = 0f,
    val pingMs: Int? = null
)

data class RamBoostResult(
    val freedMb: Int,
    val snapshotAfter: DeviceTelemetrySnapshot
)

data class SystemDisplaySnapshot(
    val brightnessMode: Int,
    val brightness: Int,
    val accelerometerRotation: Int,
    val userRotation: Int
)

data class GameStorageEntry(
    val packageName: String,
    val label: String,
    val sizeBytes: Long,
    val isEstimated: Boolean
) {
    fun formattedSize(): String {
        val gb = sizeBytes / (1024f * 1024f * 1024f)
        return if (gb >= 1f) {
            String.format(Locale.US, "%.2f GB", gb)
        } else {
            val mb = sizeBytes / (1024f * 1024f)
            String.format(Locale.US, "%.0f MB", mb.coerceAtLeast(0f))
        }
    }
}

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

        // Almacenamiento interno libre en GB
        val freeStorageGb = readFreeStorageGb()

        return DeviceTelemetrySnapshot(
            temperatureC = temperatureC,
            batteryPercent = batteryPercent,
            usedRamGb = usedRamGb,
            totalRamGb = totalRamGb,
            freeRamPercent = freeRamPercent,
            refreshRateHz = refreshRateHz,
            freeStorageGb = freeStorageGb
        )
    }

    fun readFreeStorageGb(): Float {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val bytes = stat.availableBytes.coerceAtLeast(0L)
            bytes / (1024f * 1024f * 1024f)
        }.getOrDefault(0f)
    }

    fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Mide la latencia de red en milisegundos con socket TCP ligero (ejecutar fuera del hilo UI).
     */
    fun measurePingMs(context: Context): Int? {
        if (!isNetworkConnected(context)) return null
        val targets = listOf(
            "1.1.1.1" to 443,
            "8.8.8.8" to 53
        )
        for ((host, port) in targets) {
            val result = runCatching {
                val start = System.nanoTime()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 1200)
                }
                val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt()
                elapsedMs.coerceAtLeast(1)
            }.getOrNull()
            if (result != null) return result
        }
        return runCatching {
            val start = System.nanoTime()
            val reachable = InetAddress.getByName("1.1.1.1").isReachable(1000)
            if (reachable) {
                (((System.nanoTime() - start) / 1_000_000L).toInt()).coerceAtLeast(1)
            } else {
                null
            }
        }.getOrNull()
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

    fun canWriteSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun openWriteSettingsPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun captureSystemDisplaySnapshot(context: Context): SystemDisplaySnapshot? {
        if (!Settings.System.canWrite(context)) return null
        val cr = context.contentResolver
        return runCatching {
            SystemDisplaySnapshot(
                brightnessMode = Settings.System.getInt(
                    cr,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                ),
                brightness = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128),
                accelerometerRotation = Settings.System.getInt(
                    cr,
                    Settings.System.ACCELEROMETER_ROTATION,
                    1
                ),
                userRotation = Settings.System.getInt(
                    cr,
                    Settings.System.USER_ROTATION,
                    Surface.ROTATION_0
                )
            )
        }.getOrNull()
    }

    fun lockManualBrightness(context: Context) {
        if (!Settings.System.canWrite(context)) return
        runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
        }
    }

    fun applyPreferredOrientation(context: Context, orientation: GameOrientation) {
        if (orientation == GameOrientation.AUTO || !Settings.System.canWrite(context)) return
        val cr = context.contentResolver
        val rotation = when (orientation) {
            GameOrientation.LANDSCAPE -> Surface.ROTATION_90
            GameOrientation.PORTRAIT -> Surface.ROTATION_0
            GameOrientation.AUTO -> return
        }
        runCatching {
            Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
            Settings.System.putInt(cr, Settings.System.USER_ROTATION, rotation)
        }
    }

    fun restoreSystemDisplaySnapshot(context: Context, snapshot: SystemDisplaySnapshot) {
        if (!Settings.System.canWrite(context)) return
        val cr = context.contentResolver
        runCatching {
            Settings.System.putInt(
                cr,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                snapshot.brightnessMode
            )
            Settings.System.putInt(
                cr,
                Settings.System.SCREEN_BRIGHTNESS,
                snapshot.brightness.coerceIn(1, 255)
            )
            Settings.System.putInt(
                cr,
                Settings.System.ACCELEROMETER_ROTATION,
                snapshot.accelerometerRotation
            )
            Settings.System.putInt(
                cr,
                Settings.System.USER_ROTATION,
                snapshot.userRotation
            )
        }
    }

    fun queryGamesStorageUsage(
        context: Context,
        games: List<InstalledAppItem>
    ): List<GameStorageEntry> {
        val pm = context.packageManager
        val hasUsageStats = UsageStatsHelper.hasUsageStatsPermission(context)
        val statsManager = if (hasUsageStats && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else {
            null
        }
        val user = Process.myUserHandle()

        return games
            .filterNot { it.isRomShortcut }
            .mapNotNull { game ->
                val pkg = game.packageName
                val exactBytes = if (statsManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runCatching {
                        val s = statsManager.queryStatsForPackage(StorageManager.UUID_DEFAULT, pkg, user)
                        s.appBytes + s.dataBytes + s.cacheBytes
                    }.getOrNull()
                } else {
                    null
                }
                if (exactBytes != null && exactBytes > 0L) {
                    GameStorageEntry(
                        packageName = pkg,
                        label = game.label,
                        sizeBytes = exactBytes,
                        isEstimated = false
                    )
                } else {
                    val apkBytes = runCatching {
                        val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getApplicationInfo(pkg, 0)
                        }
                        var total = appInfo.sourceDir?.let { File(it).length() } ?: 0L
                        appInfo.splitSourceDirs?.forEach { splitPath ->
                            total += File(splitPath).length()
                        }
                        total
                    }.getOrDefault(0L)
                    if (apkBytes > 0L) {
                        GameStorageEntry(
                            packageName = pkg,
                            label = game.label,
                            sizeBytes = apkBytes,
                            isEstimated = true
                        )
                    } else {
                        null
                    }
                }
            }
            .sortedByDescending { it.sizeBytes }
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
