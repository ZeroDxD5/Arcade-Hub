package com.arcadehub.app.turbo

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.arcadehub.app.R
import com.arcadehub.app.utils.ConsoleAudioHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class GameTurboOverlayService : Service() {

    companion object {
        const val EXTRA_GAME_PACKAGE = "extra_game_package"
        const val EXTRA_GAME_LABEL = "extra_game_label"
        const val EXTRA_INITIAL_BRIGHTNESS = "extra_initial_brightness"

        private const val ACTION_CAPTURE_SCREENSHOT = "com.arcadehub.app.action.CAPTURE_SCREENSHOT"
        private const val EXTRA_PROJECTION_CODE = "extra_projection_code"
        private const val EXTRA_PROJECTION_DATA = "extra_projection_data"

        private const val CHANNEL_SCREENSHOTS = "arcade_hub_screenshots"
        private const val NOTIF_ID_CAPTURE = 4402
        private const val NOTIF_ID_SAVED = 4403

        fun start(
            context: Context,
            gamePackage: String,
            gameLabel: String,
            initialBrightness: Float = -1f
        ) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, GameTurboOverlayService::class.java).apply {
                putExtra(EXTRA_GAME_PACKAGE, gamePackage)
                putExtra(EXTRA_GAME_LABEL, gameLabel)
                putExtra(EXTRA_INITIAL_BRIGHTNESS, initialBrightness)
            }
            runCatching { context.startService(intent) }
        }

        fun captureScreenshot(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, GameTurboOverlayService::class.java).apply {
                action = ACTION_CAPTURE_SCREENSHOT
                putExtra(EXTRA_PROJECTION_CODE, resultCode)
                putExtra(EXTRA_PROJECTION_DATA, data)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, GameTurboOverlayService::class.java))
            }
        }
    }

    private enum class CrosshairSize(val label: String, val radiusDp: Int) {
        SMALL("Chico", 10),
        MEDIUM("Medio", 15),
        LARGE("Grande", 22)
    }

    private enum class CrosshairColor(val label: String, val hex: String) {
        GREEN("Verde", "#00FF66"),
        RED("Rojo", "#FF2A4D"),
        CYAN("Cian", "#00E5FF")
    }

    private var windowManager: WindowManager? = null
    private var edgeTabView: View? = null
    private var panelView: View? = null
    private var lockScreenView: View? = null
    private var crosshairView: CrosshairView? = null

    private var edgeTabParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var activeGamePackage: String? = null
    private var activeGameLabel: String = "Game Turbo"
    private var currentBrightness: Float = 0.7f
    private var lastUnlockTapMillis: Long = 0L

    // Estado de herramientas gamer avanzadas
    private var crosshairEnabled: Boolean = false
    private var crosshairColor: CrosshairColor = CrosshairColor.GREEN
    private var crosshairSize: CrosshairSize = CrosshairSize.MEDIUM

    private var sessionStartMillis: Long = 0L
    private var sessionAlarmMinutes: Int = 0 // 0 = Off, 30, 60
    private var alarmTriggered: Boolean = false

    // MediaProjection temporal para captura rápida
    private var activeProjection: MediaProjection? = null
    private var activeVirtualDisplay: VirtualDisplay? = null
    private var activeImageReader: ImageReader? = null

    // Referencias de telemetría del panel
    private var fpsText: TextView? = null
    private var tempText: TextView? = null
    private var tempLabelText: TextView? = null
    private var ramText: TextView? = null
    private var clockText: TextView? = null
    private var timerText: TextView? = null
    private var boostStatusText: TextView? = null
    private var dndButton: Button? = null
    private var crosshairToggleBtn: Button? = null
    private val alarmButtons = mutableMapOf<Int, Button>()
    private val colorButtons = mutableMapOf<CrosshairColor, Button>()
    private val sizeButtons = mutableMapOf<CrosshairSize, Button>()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    // Medición de FPS con Choreographer.FrameCallback
    private var frameCount = 0
    private var lastFpsSampleNanos = 0L
    private var measuredFps = 0
    private var isTrackingFps = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isTrackingFps) return
            if (lastFpsSampleNanos == 0L) {
                lastFpsSampleNanos = frameTimeNanos
            }
            frameCount++
            val elapsedNanos = frameTimeNanos - lastFpsSampleNanos
            if (elapsedNanos >= 1_000_000_000L) {
                measuredFps = ((frameCount * 1_000_000_000L) / elapsedNanos).toInt()
                frameCount = 0
                lastFpsSampleNanos = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val telemetryRunnable = object : Runnable {
        override fun run() {
            if (panelView != null) {
                refreshPanelTelemetry()
                mainHandler.postDelayed(this, 1000L)
            }
        }
    }

    private val sessionAlarmRunnable = object : Runnable {
        override fun run() {
            checkSessionAlarm()
            if (edgeTabView != null || panelView != null) {
                mainHandler.postDelayed(this, 5000L)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        sessionStartMillis = System.currentTimeMillis()
        ensureScreenshotChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CAPTURE_SCREENSHOT) {
            val code = intent.getIntExtra(EXTRA_PROJECTION_CODE, 0)
            @Suppress("DEPRECATION")
            val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
            } else {
                intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
            }
            if (data != null && code != 0) {
                performScreenshotCapture(code, data)
            } else {
                Toast.makeText(this, "No se recibió permiso de captura", Toast.LENGTH_SHORT).show()
            }
            return START_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val incomingPkg = intent?.getStringExtra(EXTRA_GAME_PACKAGE)
        if (incomingPkg != null && incomingPkg != activeGamePackage) {
            sessionStartMillis = System.currentTimeMillis()
            alarmTriggered = false
        }
        activeGamePackage = incomingPkg ?: activeGamePackage
        activeGameLabel = intent?.getStringExtra(EXTRA_GAME_LABEL)?.takeIf { it.isNotBlank() }
            ?: activeGameLabel
        val requestedBrightness = intent?.getFloatExtra(EXTRA_INITIAL_BRIGHTNESS, -1f) ?: -1f
        if (requestedBrightness in 0.05f..1f) {
            currentBrightness = requestedBrightness
        }

        if (edgeTabView == null) {
            showEdgeTab()
            mainHandler.removeCallbacks(sessionAlarmRunnable)
            mainHandler.postDelayed(sessionAlarmRunnable, 5000L)
        }
        return START_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showEdgeTab() {
        val wm = windowManager ?: return
        val tab = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(
                    dp(14).toFloat(), dp(14).toFloat(), 0f, 0f,
                    0f, 0f, dp(14).toFloat(), dp(14).toFloat()
                )
                setColor(Color.parseColor("#B30A0F1C"))
                setStroke(dp(1), Color.parseColor("#CC00E5FF"))
            }
            setPadding(dp(7), dp(16), dp(5), dp(16))
            addView(
                View(this@GameTurboOverlayService).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(4).toFloat()
                        setColor(Color.parseColor("#00E5FF"))
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(4), dp(34))
                }
            )
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 0
            y = dp(180)
        }

        var initialY = 0
        var initialTouchY = 0f
        var moved = false

        tab.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = params.y
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaY = (event.rawY - initialTouchY).toInt()
                    if (abs(deltaY) > 10) moved = true
                    params.y = (initialY + deltaY).coerceAtLeast(dp(40))
                    runCatching { wm.updateViewLayout(tab, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel()
                    true
                }
                else -> false
            }
        }

        edgeTabView = tab
        edgeTabParams = params
        runCatching { wm.addView(tab, params) }
    }

    private fun togglePanel() {
        if (panelView != null) {
            hidePanel()
        } else {
            showPanel()
        }
    }

    private fun showPanel() {
        val wm = windowManager ?: return
        alarmButtons.clear()
        colorButtons.clear()
        sizeButtons.clear()

        val outerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#EC080C17"))
                setStroke(dp(1), Color.parseColor("#AA00E5FF"))
            }
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Encabezado del panel con título y reloj
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                TextView(this@GameTurboOverlayService).apply {
                    text = "GAME TURBO · $activeGameLabel"
                    setTextColor(Color.parseColor("#00E5FF"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    typeface = Typeface.MONOSPACE
                    isSingleLine = true
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
            )
            val clockTv = TextView(this@GameTurboOverlayService).apply {
                text = clockFormat.format(Date())
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.MONOSPACE
            }
            clockText = clockTv
            addView(clockTv)
        }
        root.addView(headerRow)
        root.addView(spacer(dp(8)))

        // Fila de telemetría en vivo: FPS/Hz · Temp (con alerta) · RAM libre
        val metricsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val (fpsCard, fpsTv) = makeMetricView("FPS/Hz", "--")
        metricsRow.addView(fpsCard)
        fpsText = fpsTv

        val (tempCard, tempTv, tempLbl) = makeMetricViewWithLabel("TEMP", "--")
        metricsRow.addView(tempCard)
        tempText = tempTv
        tempLabelText = tempLbl

        val (ramCard, ramTv) = makeMetricView("RAM LIBRE", "--")
        metricsRow.addView(ramCard)
        ramText = ramTv
        root.addView(metricsRow)
        root.addView(spacer(dp(8)))

        // Temporizador de sesión + alarma rápida (Off / 30m / 60m)
        val timerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg("#11192A", dp(10))
            setPadding(dp(10), dp(6), dp(6), dp(6))
        }
        val timerTv = TextView(this).apply {
            text = "SESIÓN 00:00"
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        timerText = timerTv
        timerRow.addView(timerTv)

        listOf(0 to "Off", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
            val btn = makeHudButton(
                label,
                if (sessionAlarmMinutes == mins) "#00B8D4" else "#1E293B",
                if (sessionAlarmMinutes == mins) Color.BLACK else Color.WHITE
            ) {
                sessionAlarmMinutes = mins
                alarmTriggered = false
                updateAlarmButtonStyles()
                if (mins > 0) {
                    Toast.makeText(
                        this@GameTurboOverlayService,
                        "Alarma de sesión fijada en ${mins} min",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            alarmButtons[mins] = btn
            timerRow.addView(
                btn,
                LinearLayout.LayoutParams(dp(42), dp(28)).apply { marginStart = dp(4) }
            )
        }
        root.addView(timerRow)
        root.addView(spacer(dp(8)))

        // Feedback animado de limpieza de RAM
        val statusTv = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#00FF9C"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        boostStatusText = statusTv
        root.addView(statusTv)

        // Fila de botones principales: Limpiar RAM + No Molestar
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val cleanBtn = makeHudButton("Limpiar RAM", "#00B8D4", Color.BLACK) { btn ->
            btn.isEnabled = false
            btn.text = "Optimizando..."
            Thread {
                val res = DeviceTelemetry.boostRam(this@GameTurboOverlayService, activeGamePackage)
                mainHandler.post {
                    if (panelView == null) return@post
                    btn.isEnabled = true
                    btn.text = "Limpiar RAM"
                    refreshPanelTelemetry()
                    btn.animate().scaleX(1.06f).scaleY(1.06f).setDuration(110).withEndAction {
                        btn.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
                    }.start()
                    boostStatusText?.apply {
                        text = if (res.freedMb > 0) {
                            "RAM optimizada · +${res.freedMb} MB liberados"
                        } else {
                            "RAM optimizada · ${res.snapshotAfter.freeRamPercent}% libre"
                        }
                        visibility = View.VISIBLE
                    }
                }
            }.start()
        }
        actionsRow.addView(
            cleanBtn,
            LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(4) }
        )

        val dndActive = DeviceTelemetry.isDndActive(this)
        val dndBtn = makeHudButton(
            if (dndActive) "DND: ON" else "No Molestar",
            if (dndActive) "#A855F7" else "#1E2638",
            Color.WHITE
        ) { btn ->
            if (!DeviceTelemetry.hasDndPermission(this@GameTurboOverlayService)) {
                Toast.makeText(
                    this@GameTurboOverlayService,
                    "Activá el permiso No Molestar para Arcade Hub",
                    Toast.LENGTH_SHORT
                ).show()
                DeviceTelemetry.openDndPermissionSettings(this@GameTurboOverlayService)
                hidePanel()
            } else {
                val target = !DeviceTelemetry.isDndActive(this@GameTurboOverlayService)
                DeviceTelemetry.setDndEnabled(this@GameTurboOverlayService, target)
                btn.text = if (target) "DND: ON" else "No Molestar"
                btn.background = roundedBg(if (target) "#A855F7" else "#1E2638", dp(10))
            }
        }
        dndButton = dndBtn
        actionsRow.addView(
            dndBtn,
            LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(4) }
        )
        root.addView(actionsRow)
        root.addView(spacer(dp(8)))

        // Mirilla / Retícula en pantalla (toggle + color + tamaño)
        val crosshairBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#11192A", dp(10))
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val crosshairTopRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                TextView(this@GameTurboOverlayService).apply {
                    text = "Mirilla en pantalla"
                    setTextColor(Color.parseColor("#CBD5E1"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
            )
        }
        val crossBtn = makeHudButton(
            if (crosshairEnabled) "ON" else "OFF",
            if (crosshairEnabled) "#10B981" else "#334155",
            if (crosshairEnabled) Color.BLACK else Color.WHITE
        ) {
            crosshairEnabled = !crosshairEnabled
            updateCrosshairOverlay()
            updateCrosshairButtonStyles()
        }
        crosshairToggleBtn = crossBtn
        crosshairTopRow.addView(crossBtn, LinearLayout.LayoutParams(dp(56), dp(28)))
        crosshairBox.addView(crosshairTopRow)
        crosshairBox.addView(spacer(dp(6)))

        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        CrosshairColor.entries.forEach { color ->
            val btn = makeHudButton(
                color.label,
                if (crosshairColor == color) color.hex else "#1E293B",
                if (crosshairColor == color) Color.BLACK else Color.WHITE
            ) {
                crosshairColor = color
                crosshairView?.updateStyle(crosshairColor.hex, dp(crosshairSize.radiusDp).toFloat())
                updateCrosshairButtonStyles()
            }
            colorButtons[color] = btn
            colorRow.addView(
                btn,
                LinearLayout.LayoutParams(0, dp(26), 1f).apply { marginEnd = dp(3) }
            )
        }
        crosshairBox.addView(colorRow)
        crosshairBox.addView(spacer(dp(4)))

        val sizeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        CrosshairSize.entries.forEach { size ->
            val btn = makeHudButton(
                size.label,
                if (crosshairSize == size) "#00E5FF" else "#1E293B",
                if (crosshairSize == size) Color.BLACK else Color.WHITE
            ) {
                crosshairSize = size
                crosshairView?.updateStyle(crosshairColor.hex, dp(crosshairSize.radiusDp).toFloat())
                updateCrosshairButtonStyles()
            }
            sizeButtons[size] = btn
            sizeRow.addView(
                btn,
                LinearLayout.LayoutParams(0, dp(26), 1f).apply { marginEnd = dp(3) }
            )
        }
        crosshairBox.addView(sizeRow)
        root.addView(crosshairBox)
        root.addView(spacer(dp(8)))

        // Captura de pantalla rápida + Atajos a apps flotantes (Discord, WhatsApp, Navegador)
        val toolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val screenshotBtn = makeHudButton("Captura rápida", "#2563EB", Color.WHITE) {
            hidePanel()
            mainHandler.postDelayed({
                ScreenshotPermissionActivity.launch(this@GameTurboOverlayService)
            }, 180L)
        }
        toolsRow.addView(
            screenshotBtn,
            LinearLayout.LayoutParams(0, dp(34), 1f)
        )
        root.addView(toolsRow)
        root.addView(spacer(dp(6)))

        val appsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        appsRow.addView(
            makeHudButton("Discord", "#5865F2", Color.WHITE) {
                launchAdjacentPackage("com.discord", "Discord")
            },
            LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginEnd = dp(3) }
        )
        appsRow.addView(
            makeHudButton("WhatsApp", "#16A34A", Color.WHITE) {
                launchWhatsAppAdjacent()
            },
            LinearLayout.LayoutParams(0, dp(32), 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
        )
        appsRow.addView(
            makeHudButton("Navegador", "#475569", Color.WHITE) {
                launchAdjacentBrowser()
            },
            LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginStart = dp(3) }
        )
        root.addView(appsRow)
        root.addView(spacer(dp(8)))

        // Control deslizante rápido de Brillo
        root.addView(
            TextView(this).apply {
                text = "Brillo rápido"
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            }
        )
        val brightnessSeek = SeekBar(this).apply {
            max = 100
            progress = (currentBrightness * 100f).toInt().coerceIn(5, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    currentBrightness = (progress / 100f).coerceIn(0.05f, 1f)
                    panelParams?.let { p ->
                        p.screenBrightness = currentBrightness
                        runCatching { wm.updateViewLayout(outerCard, p) }
                    }
                    DeviceTelemetry.applySystemBrightnessIfAllowed(
                        this@GameTurboOverlayService,
                        currentBrightness
                    )
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        root.addView(brightnessSeek)
        root.addView(spacer(dp(8)))

        // Fila inferior: Pantalla Apagada / Bolsillo + Cerrar
        val footerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val lockBtn = makeHudButton("Pantalla Apagada", "#1E293B", Color.WHITE) {
            hidePanel()
            showTouchLockShield()
        }
        footerRow.addView(
            lockBtn,
            LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(4) }
        )
        val closeBtn = makeHudButton("Cerrar Turbo", "#7F1D1D", Color.WHITE) {
            stopSelf()
        }
        footerRow.addView(
            closeBtn,
            LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(4) }
        )
        root.addView(footerRow)

        scroll.addView(root)
        outerCard.addView(scroll)

        val maxPanelHeight = (resources.displayMetrics.heightPixels * 0.84f).toInt()
        val params = WindowManager.LayoutParams(
            dp(304),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(20)
            y = (edgeTabParams?.y ?: dp(120)).coerceAtMost(
                (resources.displayMetrics.heightPixels - maxPanelHeight).coerceAtLeast(dp(24))
            )
            screenBrightness = currentBrightness
        }

        panelView = outerCard
        panelParams = params
        runCatching { wm.addView(outerCard, params) }

        startFpsTracking()
        refreshPanelTelemetry()
        mainHandler.postDelayed(telemetryRunnable, 1000L)
    }

    private fun hidePanel() {
        stopFpsTracking()
        mainHandler.removeCallbacks(telemetryRunnable)
        panelView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        panelView = null
        panelParams = null
        fpsText = null
        tempText = null
        tempLabelText = null
        ramText = null
        clockText = null
        timerText = null
        boostStatusText = null
        dndButton = null
        crosshairToggleBtn = null
        alarmButtons.clear()
        colorButtons.clear()
        sizeButtons.clear()
    }

    private fun updateCrosshairOverlay() {
        val wm = windowManager ?: return
        if (!crosshairEnabled) {
            crosshairView?.let { view -> runCatching { wm.removeView(view) } }
            crosshairView = null
            return
        }

        val existing = crosshairView
        if (existing != null) {
            existing.updateStyle(crosshairColor.hex, dp(crosshairSize.radiusDp).toFloat())
            return
        }

        val view = CrosshairView(this, crosshairColor.hex, dp(crosshairSize.radiusDp).toFloat())
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            width = dp(64)
            height = dp(64)
        }
        crosshairView = view
        runCatching { wm.addView(view, params) }
    }

    private fun updateCrosshairButtonStyles() {
        crosshairToggleBtn?.apply {
            text = if (crosshairEnabled) "ON" else "OFF"
            background = roundedBg(if (crosshairEnabled) "#10B981" else "#334155", dp(8))
            setTextColor(if (crosshairEnabled) Color.BLACK else Color.WHITE)
        }
        colorButtons.forEach { (color, btn) ->
            val selected = color == crosshairColor
            btn.background = roundedBg(if (selected) color.hex else "#1E293B", dp(8))
            btn.setTextColor(if (selected) Color.BLACK else Color.WHITE)
        }
        sizeButtons.forEach { (size, btn) ->
            val selected = size == crosshairSize
            btn.background = roundedBg(if (selected) "#00E5FF" else "#1E293B", dp(8))
            btn.setTextColor(if (selected) Color.BLACK else Color.WHITE)
        }
    }

    private fun updateAlarmButtonStyles() {
        alarmButtons.forEach { (mins, btn) ->
            val selected = mins == sessionAlarmMinutes
            btn.background = roundedBg(if (selected) "#00B8D4" else "#1E293B", dp(8))
            btn.setTextColor(if (selected) Color.BLACK else Color.WHITE)
        }
    }

    private fun formatSessionElapsed(): String {
        val elapsedSec = ((System.currentTimeMillis() - sessionStartMillis) / 1000L).coerceAtLeast(0L)
        val hours = elapsedSec / 3600L
        val mins = (elapsedSec % 3600L) / 60L
        val secs = elapsedSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    private fun checkSessionAlarm() {
        if (sessionAlarmMinutes <= 0 || alarmTriggered) return
        val elapsedMins = (System.currentTimeMillis() - sessionStartMillis) / 60_000L
        if (elapsedMins >= sessionAlarmMinutes) {
            alarmTriggered = true
            ConsoleAudioHelper.playAlert()
            Toast.makeText(
                this,
                "¡Tiempo cumplido! Llevás ${sessionAlarmMinutes} min en $activeGameLabel",
                Toast.LENGTH_LONG
            ).show()
            timerText?.setTextColor(Color.parseColor("#FACC15"))
        }
    }

    private fun launchAdjacentPackage(packageName: String, displayName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            Toast.makeText(this, "$displayName no está instalado", Toast.LENGTH_SHORT).show()
            return
        }
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        runCatching { startActivity(launchIntent) }
            .onFailure {
                Toast.makeText(this, "No se pudo abrir $displayName", Toast.LENGTH_SHORT).show()
            }
        hidePanel()
    }

    private fun launchWhatsAppAdjacent() {
        val intent = packageManager.getLaunchIntentForPackage("com.whatsapp")
            ?: packageManager.getLaunchIntentForPackage("com.whatsapp.w4b")
        if (intent == null) {
            Toast.makeText(this, "WhatsApp no está instalado", Toast.LENGTH_SHORT).show()
            return
        }
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        runCatching { startActivity(intent) }
        hidePanel()
    }

    private fun launchAdjacentBrowser() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://")).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )
        }
        runCatching { startActivity(intent) }
            .onFailure {
                Toast.makeText(this, "No se encontró navegador", Toast.LENGTH_SHORT).show()
            }
        hidePanel()
    }

    private fun performScreenshotCapture(resultCode: Int, data: Intent) {
        val notif = buildForegroundCaptureNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID_CAPTURE,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(NOTIF_ID_CAPTURE, notif)
            }
        }.onFailure {
            Toast.makeText(this, "No se pudo iniciar la captura de pantalla", Toast.LENGTH_SHORT).show()
            return
        }

        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        val projection = runCatching { manager?.getMediaProjection(resultCode, data) }.getOrNull()
        if (projection == null) {
            stopForegroundSafely()
            Toast.makeText(this, "Permiso de captura no disponible", Toast.LENGTH_SHORT).show()
            return
        }
        releaseProjection()
        activeProjection = projection
        projection.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    mainHandler.post { releaseProjection() }
                }
            },
            mainHandler
        )

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager?.defaultDisplay?.getRealMetrics(metrics)
        val width = metrics.widthPixels.coerceAtLeast(320)
        val height = metrics.heightPixels.coerceAtLeast(320)
        val density = metrics.densityDpi.coerceAtLeast(160)

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        activeImageReader = reader

        activeVirtualDisplay = projection.createVirtualDisplay(
            "ArcadeHubScreenshot",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            mainHandler
        )

        var captured = false
        mainHandler.postDelayed({
            if (captured) return@postDelayed
            captured = true
            val image = runCatching { reader.acquireLatestImage() }.getOrNull()
            if (image != null) {
                try {
                    val plane = image.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * width
                    val paddedWidth = width + rowPadding / pixelStride
                    val paddedBitmap = Bitmap.createBitmap(
                        paddedWidth,
                        height,
                        Bitmap.Config.ARGB_8888
                    )
                    paddedBitmap.copyPixelsFromBuffer(buffer)
                    val cropped = Bitmap.createBitmap(paddedBitmap, 0, 0, width, height)
                    if (cropped !== paddedBitmap) paddedBitmap.recycle()

                    val savedUri = saveBitmapToGallery(cropped)
                    cropped.recycle()
                    if (savedUri != null) {
                        postScreenshotSavedNotification()
                        Toast.makeText(this, "Captura guardada en Pictures/ArcadeHub", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Error al guardar la captura", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    image.close()
                }
            } else {
                Toast.makeText(this, "No se pudo capturar el fotograma", Toast.LENGTH_SHORT).show()
            }
            releaseProjection()
            stopForegroundSafely()
        }, 260L)
    }

    private fun saveBitmapToGallery(bitmap: Bitmap): Uri? {
        val filename = "ArcadeHub_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ArcadeHub")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        return runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                out.flush()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                contentResolver.update(uri, done, null, null)
            }
            uri
        }.getOrNull()
    }

    private fun ensureScreenshotChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_SCREENSHOTS,
                "Capturas Game Turbo",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundCaptureNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_SCREENSHOTS)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Game Turbo")
            .setContentText("Guardando captura de pantalla...")
            .setOngoing(true)
            .build()
    }

    private fun postScreenshotSavedNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_SCREENSHOTS)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notif = builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Captura guardada")
            .setContentText("Guardada en Pictures/ArcadeHub")
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(NOTIF_ID_SAVED, notif) }
    }

    private fun stopForegroundSafely() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun releaseProjection() {
        runCatching { activeVirtualDisplay?.release() }
        activeVirtualDisplay = null
        runCatching { activeImageReader?.close() }
        activeImageReader = null
        runCatching { activeProjection?.stop() }
        activeProjection = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showTouchLockShield() {
        val wm = windowManager ?: return
        if (lockScreenView != null) return

        val trackWidthPx = dp(260)
        val trackHeightPx = dp(56)
        val thumbSizePx = dp(48)
        val paddingPx = dp(4)
        val maxSlidePx = (trackWidthPx - thumbSizePx - paddingPx * 2).toFloat().coerceAtLeast(1f)

        val shield = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            // Negro puro para ahorrar batería en pantallas OLED/AMOLED
            setBackgroundColor(Color.BLACK)
            addView(
                TextView(this@GameTurboOverlayService).apply {
                    text = "MODO BOLSILLO · $activeGameLabel"
                    setTextColor(Color.parseColor("#6694A3B8"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                }
            )
            addView(spacer(dp(6)))
            addView(
                TextView(this@GameTurboOverlayService).apply {
                    text = "El juego sigue activo en segundo plano"
                    setTextColor(Color.parseColor("#4D64748B"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    gravity = Gravity.CENTER
                }
            )
            addView(spacer(dp(26)))

            val track = FrameLayout(this@GameTurboOverlayService).apply {
                layoutParams = LinearLayout.LayoutParams(trackWidthPx, trackHeightPx)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = (trackHeightPx / 2f)
                    setColor(Color.parseColor("#141922"))
                    setStroke(dp(1), Color.parseColor("#4400E5FF"))
                }
            }

            val hintText = TextView(this@GameTurboOverlayService).apply {
                text = "Deslizá para desbloquear ››"
                setTextColor(Color.parseColor("#8000E5FF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                ).apply {
                    marginStart = dp(46)
                    marginEnd = dp(12)
                }
            }
            track.addView(hintText)

            val thumb = TextView(this@GameTurboOverlayService).apply {
                text = "🔒"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#3300E5FF"))
                    setStroke(dp(1), Color.parseColor("#CC00E5FF"))
                }
                layoutParams = FrameLayout.LayoutParams(thumbSizePx, thumbSizePx, Gravity.CENTER_VERTICAL or Gravity.START).apply {
                    marginStart = paddingPx
                }
            }
            track.addView(thumb)

            var startRawX = 0f
            thumb.setOnTouchListener { view, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startRawX = event.rawX - view.translationX
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val nextX = (event.rawX - startRawX).coerceIn(0f, maxSlidePx)
                        view.translationX = nextX
                        val ratio = nextX / maxSlidePx
                        hintText.alpha = (1f - ratio * 1.15f).coerceIn(0f, 1f)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val ratio = view.translationX / maxSlidePx
                        if (ratio >= 0.78f) {
                            hideTouchLockShield()
                        } else {
                            view.animate().translationX(0f).setDuration(180L).start()
                            hintText.animate().alpha(1f).setDuration(180L).start()
                        }
                        true
                    }
                    else -> false
                }
            }

            addView(track)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            screenBrightness = 0.01f
        }

        lockScreenView = shield
        runCatching { wm.addView(shield, params) }
    }

    private fun hideTouchLockShield() {
        lockScreenView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        lockScreenView = null
    }

    private fun startFpsTracking() {
        if (isTrackingFps) return
        isTrackingFps = true
        frameCount = 0
        lastFpsSampleNanos = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopFpsTracking() {
        isTrackingFps = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    private fun refreshPanelTelemetry() {
        val snap = DeviceTelemetry.readSnapshot(this)
        val fpsDisplay = if (measuredFps > 0) "$measuredFps/${snap.refreshRateHz}" else "${snap.refreshRateHz} Hz"
        fpsText?.text = fpsDisplay

        val temp = snap.temperatureC
        val tempColorHex = when {
            temp > 42f -> "#EF4444"
            temp > 39f -> "#F59E0B"
            else -> "#10B981"
        }
        val tempCaption = when {
            temp > 42f -> "¡ALTA!"
            temp > 39f -> "Cálido"
            else -> "TEMP"
        }
        tempText?.text = String.format(Locale.US, "%.1f °C", temp)
        tempText?.setTextColor(Color.parseColor(tempColorHex))
        tempLabelText?.text = tempCaption
        tempLabelText?.setTextColor(Color.parseColor(tempColorHex))

        ramText?.text = "${snap.freeRamPercent}%"
        clockText?.text = clockFormat.format(Date())
        timerText?.text = "SESIÓN ${formatSessionElapsed()}"
        timerText?.setTextColor(
            Color.parseColor(if (alarmTriggered) "#FACC15" else "#E2E8F0")
        )
        dndButton?.let { btn ->
            val on = DeviceTelemetry.isDndActive(this)
            btn.text = if (on) "DND: ON" else "No Molestar"
            btn.background = roundedBg(if (on) "#A855F7" else "#1E2638", dp(10))
        }
    }

    private fun makeMetricView(label: String, initialValue: String): Pair<LinearLayout, TextView> {
        val (container, valueTv, _) = makeMetricViewWithLabel(label, initialValue)
        return container to valueTv
    }

    private fun makeMetricViewWithLabel(
        label: String,
        initialValue: String
    ): Triple<LinearLayout, TextView, TextView> {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = roundedBg("#131A2B", dp(10))
            setPadding(dp(6), dp(8), dp(6), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
        }
        val valueTv = TextView(this).apply {
            text = initialValue
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        val labelTv = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            gravity = Gravity.CENTER
        }
        container.addView(valueTv)
        container.addView(labelTv)
        return Triple(container, valueTv, labelTv)
    }

    private fun makeHudButton(
        textLabel: String,
        hexColor: String,
        textColor: Int,
        onClick: (Button) -> Unit
    ): Button = Button(this).apply {
        text = textLabel
        isAllCaps = false
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        typeface = Typeface.DEFAULT_BOLD
        background = roundedBg(hexColor, dp(8))
        setPadding(dp(4), dp(2), dp(4), dp(2))
        minimumHeight = 0
        minimumWidth = 0
        setOnClickListener { onClick(this) }
    }

    private fun roundedBg(hexColor: String, radiusPx: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx.toFloat()
            setColor(Color.parseColor(hexColor))
        }

    private fun spacer(heightPx: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, heightPx)
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    override fun onDestroy() {
        mainHandler.removeCallbacks(sessionAlarmRunnable)
        releaseProjection()
        hideTouchLockShield()
        hidePanel()
        crosshairView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        crosshairView = null
        edgeTabView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        edgeTabView = null
        edgeTabParams = null
        super.onDestroy()
    }

    private class CrosshairView(
        context: Context,
        colorHex: String,
        private var radiusPx: Float
    ) : View(context) {

        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(colorHex)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }

        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(colorHex)
            style = Paint.Style.FILL
        }

        fun updateStyle(colorHex: String, newRadiusPx: Float) {
            val parsed = Color.parseColor(colorHex)
            strokePaint.color = parsed
            dotPaint.color = parsed
            radiusPx = newRadiusPx
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val gap = (radiusPx * 0.35f).coerceAtLeast(4f)
            canvas.drawCircle(cx, cy, radiusPx * 0.72f, strokePaint)
            canvas.drawLine(cx - radiusPx, cy, cx - gap, cy, strokePaint)
            canvas.drawLine(cx + gap, cy, cx + radiusPx, cy, strokePaint)
            canvas.drawLine(cx, cy - radiusPx, cx, cy - gap, strokePaint)
            canvas.drawLine(cx, cy + gap, cx, cy + radiusPx, strokePaint)
            canvas.drawCircle(cx, cy, 3.2f, dotPaint)
        }
    }
}
