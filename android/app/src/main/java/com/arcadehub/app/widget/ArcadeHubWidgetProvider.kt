package com.arcadehub.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.BatteryManager
import android.view.View
import android.widget.RemoteViews
import com.arcadehub.app.MainActivity
import com.arcadehub.app.R
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.InstalledGamesManager
import com.arcadehub.app.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class ArcadeHubWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        scope.launch {
            runCatching {
                appWidgetIds.forEach { widgetId ->
                    val views = buildRemoteViews(context, widgetId)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            }
            pending.finish()
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pending = goAsync()
            scope.launch {
                runCatching { updateAllWidgetsNow(context) }
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.arcadehub.app.action.REFRESH_WIDGET"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val SLOT_IDS = intArrayOf(R.id.slot_0, R.id.slot_1, R.id.slot_2, R.id.slot_3)
        private val ICON_IDS = intArrayOf(R.id.slot_icon_0, R.id.slot_icon_1, R.id.slot_icon_2, R.id.slot_icon_3)
        private val LABEL_IDS = intArrayOf(R.id.slot_label_0, R.id.slot_label_1, R.id.slot_label_2, R.id.slot_label_3)

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            scope.launch {
                runCatching { updateAllWidgetsNow(appContext) }
            }
        }

        private suspend fun updateAllWidgetsNow(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ArcadeHubWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            ids.forEach { id ->
                val views = buildRemoteViews(context, id)
                manager.updateAppWidget(id, views)
            }
        }

        private suspend fun buildRemoteViews(context: Context, widgetId: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_arcade_hub)

            val openHubIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openHubPending = PendingIntent.getActivity(
                context,
                widgetId * 10 + 9,
                openHubIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, openHubPending)

            val refreshIntent = Intent(context, ArcadeHubWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                widgetId * 10 + 8,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            val tempC = readBatteryTempC(context)
            val tempText = if (tempC > 0f) String.format(Locale.US, "%.1f°C", tempC) else "--°C"
            val tempColor = when {
                tempC > 42f -> Color.parseColor("#FB7185")
                tempC > 39f -> Color.parseColor("#FBBF24")
                else -> Color.parseColor("#34D399")
            }
            views.setTextViewText(R.id.widget_temp_badge, tempText)
            views.setTextColor(R.id.widget_temp_badge, tempColor)

            val prefs = PreferencesRepository(context).preferencesFlow.first()
            val allApps = InstalledGamesManager(context).loadInstalledApps(prefs)
            val recentGames = allApps
                .filter { it.isInLibrary }
                .sortedWith(
                    compareByDescending<InstalledAppItem> { it.lastLaunchedMillis ?: 0L }
                        .thenByDescending { it.isFavorite }
                        .thenByDescending { it.launchCount }
                        .thenBy { it.label.lowercase() }
                )
                .take(4)

            for (i in 0 until 4) {
                val game = recentGames.getOrNull(i)
                if (game != null) {
                    views.setViewVisibility(SLOT_IDS[i], View.VISIBLE)
                    views.setTextViewText(LABEL_IDS[i], game.label)
                    val bmp = renderRoundedIcon(game.customCoverPath, game.icon, 96)
                    if (bmp != null) {
                        views.setImageViewBitmap(ICON_IDS[i], bmp)
                    } else {
                        views.setImageViewResource(ICON_IDS[i], R.mipmap.ic_launcher)
                    }

                    val launchIntent = buildLaunchIntent(context, game)
                    val pi = PendingIntent.getActivity(
                        context,
                        widgetId * 10 + i,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(SLOT_IDS[i], pi)
                } else {
                    views.setViewVisibility(SLOT_IDS[i], View.INVISIBLE)
                }
            }

            return views
        }

        private fun buildLaunchIntent(context: Context, game: InstalledAppItem): Intent {
            if (game.isRomShortcut && !game.romUri.isNullOrBlank() && !game.emulatorPackage.isNullOrBlank()) {
                val uri = runCatching { Uri.parse(game.romUri) }.getOrNull()
                if (uri != null) {
                    return Intent(Intent.ACTION_VIEW).apply {
                        setData(uri)
                        setPackage(game.emulatorPackage)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
            }
            val direct = context.packageManager.getLaunchIntentForPackage(game.packageName)
            return if (direct != null) {
                direct.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }
        }

        private fun readBatteryTempC(context: Context): Float {
            return runCatching {
                val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val tenths = status?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
                tenths / 10f
            }.getOrDefault(0f)
        }

        private fun renderRoundedIcon(
            customCoverPath: String?,
            drawable: Drawable?,
            sizePx: Int
        ): Bitmap? {
            val raw: Bitmap = run {
                if (!customCoverPath.isNullOrBlank() && File(customCoverPath).exists()) {
                    BitmapFactory.decodeFile(customCoverPath)
                } else null
            } ?: drawableToBitmap(drawable, sizePx) ?: return null

            return runCatching {
                val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
                val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(output)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
                val radius = sizePx * 0.22f
                canvas.drawRoundRect(rect, radius, radius, paint)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                canvas.drawBitmap(scaled, 0f, 0f, paint)
                if (scaled !== raw) scaled.recycle()
                raw.recycle()
                output
            }.getOrNull()
        }

        private fun drawableToBitmap(drawable: Drawable?, sizePx: Int): Bitmap? {
            if (drawable == null) return null
            return runCatching {
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                bmp
            }.getOrNull()
        }
    }
}
