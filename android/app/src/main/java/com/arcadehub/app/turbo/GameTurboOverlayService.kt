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
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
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
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class GameTurboOverlayService : Service() {

    companion object {
        const val EXTRA_GAME_PACKAGE = "extra_game_package"
        const val EXTRA_GAME_LABEL = "extra_game_label"
        const val EXTRA_INITIAL_BRIGHTNESS = "extra_initial_brightness"
        const val EXTRA_KEEP_SCREEN_ON = "extra_keep_screen_on"
        const val EXTRA_BREAK_REMINDER_MINUTES = "extra_break_reminder_minutes"

        private const val PREFS_NAME = "arcade_hub_turbo"
        private const val KEY_BEST_CPS = "best_cps"

        private const val ACTION_CAPTURE_SCREENSHOT = "com.arcadehub.app.action.CAPTURE_SCREENSHOT"
        private const val ACTION_START_RECORDING = "com.arcadehub.app.action.START_RECORDING"
        private const val EXTRA_PROJECTION_CODE = "extra_projection_code"
        private const val EXTRA_PROJECTION_DATA = "extra_projection_data"

        private const val CHANNEL_SCREENSHOTS = "arcade_hub_screenshots"
        private const val NOTIF_ID_CAPTURE = 4402
        private const val NOTIF_ID_SAVED = 4403
        private const val NOTIF_ID_CLIP_SAVED = 4404

        fun start(
            context: Context,
            gamePackage: String,
            gameLabel: String,
            initialBrightness: Float = -1f,
            keepScreenOn: Boolean = false,
            breakReminderMinutes: Int = 0
        ) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, GameTurboOverlayService::class.java).apply {
                putExtra(EXTRA_GAME_PACKAGE, gamePackage)
                putExtra(EXTRA_GAME_LABEL, gameLabel)
                putExtra(EXTRA_INITIAL_BRIGHTNESS, initialBrightness)
                putExtra(EXTRA_KEEP_SCREEN_ON, keepScreenOn)
                putExtra(EXTRA_BREAK_REMINDER_MINUTES, breakReminderMinutes)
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

        fun startScreenRecording(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, GameTurboOverlayService::class.java).apply {
                action = ACTION_START_RECORDING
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

    // MediaProjection temporal para captura rápida y grabación de clip
    private var activeProjection: MediaProjection? = null
    private var activeVirtualDisplay: VirtualDisplay? = null
    private var activeImageReader: ImageReader? = null

    private var isRecording: Boolean = false
    private var recordingStartMillis: Long = 0L
    private var recordingTempFile: File? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recordProjection: MediaProjection? = null
    private var recordVirtualDisplay: VirtualDisplay? = null
    private var recordingBadgeView: TextView? = null
    private var recordBlinkOn: Boolean = true

    // Refuerzo de audio nativo (sesión global 0)
    private var gamerAudioEnabled: Boolean = false
    private var bassBoost: BassBoost? = null
    private var equalizer: Equalizer? = null

    // Historial de los últimos 30 segundos, Filtro Nocturno, Visión Nocturna, Pantalla Encendida, Ping, CPS y Descanso 20-20-20
    private val fpsHistory = ArrayDeque<Float>()
    private val tempHistory = ArrayDeque<Float>()
    private var maxChartFps: Float = 60f
    private var nightFilterEnabled: Boolean = false
    private var nightFilterIntensity: Float = 0.28f
    private var nightFilterView: View? = null
    private var nightVisionEnabled: Boolean = false
    private var nightVisionView: View? = null
    private var keepScreenOnEnabled: Boolean = false
    private var breakReminderMinutes: Int = 0
    private var lastBreakNotifiedBlock: Int = 0
    private var breakPillView: View? = null
    private val dismissBreakPillRunnable = Runnable { hideBreakReminderPill() }

    private var lastPingMs: Int? = null
    private var pingInFlight: Boolean = false
    private var pingTickCounter: Int = 0

    // Estado del test CPS (5 segundos)
    private var cpsRunning: Boolean = false
    private var cpsStartMillis: Long = 0L
    private var cpsTapCount: Int = 0
    private var bestCpsRecord: Float = 0f

    // Referencias de telemetría del panel
    private var fpsText: TextView? = null
    private var tempText: TextView? = null
    private var tempLabelText: TextView? = null
    private var ramText: TextView? = null
    private var pingText: TextView? = null
    private var telemetryGraphView: TelemetryGraphView? = null
    private var nightFilterBtn: Button? = null
    private var nightFilterSeek: SeekBar? = null
    private var nightVisionBtn: Button? = null
    private var keepScreenOnBtn: Button? = null
    private var cpsStatusText: TextView? = null
    private var cpsTapBtn: Button? = null
    private var clockText: TextView? = null
    private var timerText: TextView? = null
    private var boostStatusText: TextView? = null
    private var dndButton: Button? = null
    private var crosshairToggleBtn: Button? = null
    private var recordBtn: Button? = null
    private var audioBoostBtn: Button? = null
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

    private val cpsTickRunnable = object : Runnable {
        override fun run() {
            if (!cpsRunning) return
            val elapsedMs = (System.currentTimeMillis() - cpsStartMillis).coerceAtLeast(1L)
            if (elapsedMs >= 5000L) {
                finishCpsTest()
            } else {
                val liveCps = cpsTapCount / (elapsedMs / 1000f)
                val remainingSec = ((5000L - elapsedMs) / 1000f).coerceAtLeast(0f)
                cpsStatusText?.text = String.format(
                    Locale.US,
                    "%.1f CPS · %.1fs · Récord: %.1f",
                    liveCps,
                    remainingSec,
                    bestCpsRecord
                )
                mainHandler.postDelayed(this, 150L)
            }
        }
    }

    private val sessionAlarmRunnable = object : Runnable {
        override fun run() {
            checkSessionAlarm()
            checkBreakReminder()
            if (edgeTabView != null || panelView != null) {
                mainHandler.postDelayed(this, 5000L)
            }
        }
    }

    private val recordingTimerRunnable = object : Runnable {
        override fun run() {
            if (!isRecording) return
            recordBlinkOn = !recordBlinkOn
            val sec = ((System.currentTimeMillis() - recordingStartMillis) / 1000L).coerceAtLeast(0L)
            val mins = sec / 60L
            val remSec = sec % 60L
            val dot = if (recordBlinkOn) "●" else "○"
            val label = String.format(Locale.US, "%s REC %02d:%02d", dot, mins, remSec)
            recordingBadgeView?.text = label
            mainHandler.postDelayed(this, 500L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        sessionStartMillis = System.currentTimeMillis()
        bestCpsRecord = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_BEST_CPS, 0f)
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

        if (intent?.action == ACTION_START_RECORDING) {
            val code = intent.getIntExtra(EXTRA_PROJECTION_CODE, 0)
            @Suppress("DEPRECATION")
            val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
            } else {
                intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
            }
            if (data != null && code != 0) {
                performStartRecording(code, data)
            } else {
                Toast.makeText(this, "No se recibió permiso de grabación", Toast.LENGTH_SHORT).show()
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
            lastBreakNotifiedBlock = 0
        }
        activeGamePackage = incomingPkg ?: activeGamePackage
        activeGameLabel = intent?.getStringExtra(EXTRA_GAME_LABEL)?.takeIf { it.isNotBlank() }
            ?: activeGameLabel
        val requestedBrightness = intent?.getFloatExtra(EXTRA_INITIAL_BRIGHTNESS, -1f) ?: -1f
        if (requestedBrightness in 0.05f..1f) {
            currentBrightness = requestedBrightness
        }
        if (intent?.hasExtra(EXTRA_KEEP_SCREEN_ON) == true) {
            keepScreenOnEnabled = intent.getBooleanExtra(EXTRA_KEEP_SCREEN_ON, false)
        }
        if (intent?.hasExtra(EXTRA_BREAK_REMINDER_MINUTES) == true) {
            breakReminderMinutes = intent.getIntExtra(EXTRA_BREAK_REMINDER_MINUTES, 0).coerceAtLeast(0)
        }

        if (edgeTabView == null) {
            showEdgeTab()
            mainHandler.removeCallbacks(sessionAlarmRunnable)
            mainHandler.postDelayed(sessionAlarmRunnable, 5000L)
        } else {
            applyKeepScreenOnFlag()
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
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (keepScreenOnEnabled) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0),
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

        val (pingCard, pingTv) = makeMetricView("PING", "--")
        metricsRow.addView(pingCard)
        pingText = pingTv
        root.addView(metricsRow)
        root.addView(spacer(dp(6)))

        // Mini-gráfica lineal en vivo (últimos 30 segundos de FPS y Temperatura)
        val graphView = TelemetryGraphView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(62)
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#0B1324"))
                setStroke(dp(1), Color.parseColor("#3300E5FF"))
            }
        }
        telemetryGraphView = graphView
        graphView.updateData(fpsHistory.toList(), tempHistory.toList(), maxChartFps)
        root.addView(graphView)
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

        // Captura rápida + Grabador de clips (video MP4 H.264) + Audio Gamer (Bass Boost)
        val toolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val screenshotBtn = makeHudButton("Captura", "#2563EB", Color.WHITE) {
            hidePanel()
            mainHandler.postDelayed({
                ScreenshotPermissionActivity.launch(this@GameTurboOverlayService)
            }, 180L)
        }
        toolsRow.addView(
            screenshotBtn,
            LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginEnd = dp(4) }
        )

        val clipBtn = makeHudButton(
            if (isRecording) "Detener REC" else "Grabar clip",
            if (isRecording) "#DC2626" else "#E11D48",
            Color.WHITE
        ) {
            if (isRecording) {
                stopScreenRecording(saveClip = true)
            } else {
                hidePanel()
                mainHandler.postDelayed({
                    ScreenshotPermissionActivity.launchForRecording(this@GameTurboOverlayService)
                }, 180L)
            }
        }
        recordBtn = clipBtn
        toolsRow.addView(
            clipBtn,
            LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginStart = dp(4) }
        )
        root.addView(toolsRow)
        root.addView(spacer(dp(6)))

        val audioBtn = makeHudButton(
            if (gamerAudioEnabled) "Audio Gamer (Bass Boost): ON" else "Audio Gamer (Bass Boost): OFF",
            if (gamerAudioEnabled) "#059669" else "#1E293B",
            Color.WHITE
        ) {
            toggleGamerAudio()
        }
        audioBoostBtn = audioBtn
        root.addView(
            audioBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(32))
        )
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
        root.addView(spacer(dp(6)))

        // Filtro Nocturno (capa ámbar cálida regulable sin bloquear toques)
        val nightBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#11192A", dp(10))
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        val nightRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                TextView(this@GameTurboOverlayService).apply {
                    text = "Filtro Nocturno (luz azul)"
                    setTextColor(Color.parseColor("#FDE68A"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
            )
        }
        val nBtn = makeHudButton(
            if (nightFilterEnabled) "ON" else "OFF",
            if (nightFilterEnabled) "#F59E0B" else "#334155",
            if (nightFilterEnabled) Color.BLACK else Color.WHITE
        ) {
            nightFilterEnabled = !nightFilterEnabled
            updateNightFilterOverlay()
            nightFilterBtn?.apply {
                text = if (nightFilterEnabled) "ON" else "OFF"
                background = roundedBg(if (nightFilterEnabled) "#F59E0B" else "#334155", dp(8))
                setTextColor(if (nightFilterEnabled) Color.BLACK else Color.WHITE)
            }
            nightFilterSeek?.isEnabled = nightFilterEnabled
        }
        nightFilterBtn = nBtn
        nightRow.addView(nBtn, LinearLayout.LayoutParams(dp(56), dp(26)))
        nightBox.addView(nightRow)

        val nSeek = SeekBar(this).apply {
            max = 45 // mapea 10%..55% de opacidad cálida
            progress = ((nightFilterIntensity - 0.10f) * 100f).toInt().coerceIn(0, 45)
            isEnabled = nightFilterEnabled
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    nightFilterIntensity = (0.10f + progress / 100f).coerceIn(0.10f, 0.55f)
                    if (nightFilterEnabled) updateNightFilterOverlay()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        nightFilterSeek = nSeek
        nightBox.addView(nSeek)
        root.addView(nightBox)
        root.addView(spacer(dp(6)))

        // Fila rápida: Visión Nocturna (alto contraste) + Pantalla siempre activa
        val extraTogglesRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val nvBtn = makeHudButton(
            if (nightVisionEnabled) "Visión Noc.: ON" else "Visión Nocturna",
            if (nightVisionEnabled) "#10B981" else "#1E293B",
            if (nightVisionEnabled) Color.BLACK else Color.WHITE
        ) { btn ->
            nightVisionEnabled = !nightVisionEnabled
            updateNightVisionOverlay()
            btn.text = if (nightVisionEnabled) "Visión Noc.: ON" else "Visión Nocturna"
            btn.background = roundedBg(if (nightVisionEnabled) "#10B981" else "#1E293B", dp(8))
            btn.setTextColor(if (nightVisionEnabled) Color.BLACK else Color.WHITE)
        }
        nightVisionBtn = nvBtn
        extraTogglesRow.addView(
            nvBtn,
            LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginEnd = dp(3) }
        )

        val keepBtn = makeHudButton(
            if (keepScreenOnEnabled) "Pantalla ON: SÍ" else "Pantalla activa",
            if (keepScreenOnEnabled) "#0EA5E9" else "#1E293B",
            if (keepScreenOnEnabled) Color.BLACK else Color.WHITE
        ) { btn ->
            keepScreenOnEnabled = !keepScreenOnEnabled
            applyKeepScreenOnFlag()
            btn.text = if (keepScreenOnEnabled) "Pantalla ON: SÍ" else "Pantalla activa"
            btn.background = roundedBg(if (keepScreenOnEnabled) "#0EA5E9" else "#1E293B", dp(8))
            btn.setTextColor(if (keepScreenOnEnabled) Color.BLACK else Color.WHITE)
        }
        keepScreenOnBtn = keepBtn
        extraTogglesRow.addView(
            keepBtn,
            LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginStart = dp(3) }
        )
        root.addView(extraTogglesRow)
        root.addView(spacer(dp(6)))

        // Mini-panel: Test CPS (5 segundos) con récord guardado localmente
        val cpsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#11192A", dp(10))
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        val cpsLabel = TextView(this).apply {
            text = String.format(Locale.US, "Test CPS (5s) · Récord: %.1f CPS", bestCpsRecord)
            setTextColor(Color.parseColor("#93C5FD"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
        }
        cpsStatusText = cpsLabel
        cpsBox.addView(cpsLabel)
        cpsBox.addView(spacer(dp(4)))
        val cpsButton = makeHudButton("Tocá rápido para medir CPS", "#1E3A8A", Color.WHITE) {
            onCpsTap()
        }
        cpsTapBtn = cpsButton
        cpsBox.addView(
            cpsButton,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38))
        )
        root.addView(cpsBox)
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
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (keepScreenOnEnabled) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0),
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
        pingTickCounter = 0
        refreshPanelTelemetry()
        mainHandler.postDelayed(telemetryRunnable, 1000L)
    }

    private fun hidePanel() {
        stopFpsTracking()
        mainHandler.removeCallbacks(telemetryRunnable)
        mainHandler.removeCallbacks(cpsTickRunnable)
        cpsRunning = false
        panelView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        panelView = null
        panelParams = null
        fpsText = null
        tempText = null
        tempLabelText = null
        ramText = null
        pingText = null
        telemetryGraphView = null
        nightFilterBtn = null
        nightFilterSeek = null
        nightVisionBtn = null
        keepScreenOnBtn = null
        cpsStatusText = null
        cpsTapBtn = null
        clockText = null
        timerText = null
        boostStatusText = null
        dndButton = null
        crosshairToggleBtn = null
        recordBtn = null
        audioBoostBtn = null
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

    private fun checkBreakReminder() {
        if (breakReminderMinutes <= 0) return
        val elapsedMins = ((System.currentTimeMillis() - sessionStartMillis) / 60_000L).toInt()
        val block = elapsedMins / breakReminderMinutes
        if (block >= 1 && block > lastBreakNotifiedBlock) {
            lastBreakNotifiedBlock = block
            showBreakReminderPill(elapsedMins)
        }
    }

    private fun showBreakReminderPill(elapsedMins: Int) {
        val wm = windowManager ?: return
        hideBreakReminderPill()
        val pill = TextView(this).apply {
            text = "👀 ${elapsedMins} min · Descanso 20-20-20: mirá lejos 20s o hidratate"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#E60F172A"))
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            setOnClickListener { hideBreakReminderPill() }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(26)
        }
        breakPillView = pill
        runCatching { wm.addView(pill, params) }
        mainHandler.removeCallbacks(dismissBreakPillRunnable)
        mainHandler.postDelayed(dismissBreakPillRunnable, 12_000L)
    }

    private fun hideBreakReminderPill() {
        mainHandler.removeCallbacks(dismissBreakPillRunnable)
        breakPillView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        breakPillView = null
    }

    private fun applyKeepScreenOnFlag() {
        val wm = windowManager ?: return
        edgeTabParams?.let { p ->
            p.flags = if (keepScreenOnEnabled) {
                p.flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            } else {
                p.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.inv()
            }
            edgeTabView?.let { v -> runCatching { wm.updateViewLayout(v, p) } }
        }
        panelParams?.let { p ->
            p.flags = if (keepScreenOnEnabled) {
                p.flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            } else {
                p.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.inv()
            }
            panelView?.let { v -> runCatching { wm.updateViewLayout(v, p) } }
        }
    }

    private fun onCpsTap() {
        val now = System.currentTimeMillis()
        if (!cpsRunning) {
            cpsRunning = true
            cpsStartMillis = now
            cpsTapCount = 1
            cpsTapBtn?.text = "¡TAP! (1)"
            cpsTapBtn?.background = roundedBg("#0284C7", dp(8))
            mainHandler.removeCallbacks(cpsTickRunnable)
            mainHandler.postDelayed(cpsTickRunnable, 150L)
        } else {
            cpsTapCount++
            cpsTapBtn?.text = "¡TAP! ($cpsTapCount)"
        }
    }

    private fun finishCpsTest() {
        cpsRunning = false
        mainHandler.removeCallbacks(cpsTickRunnable)
        val resultCps = cpsTapCount / 5f
        if (resultCps > bestCpsRecord) {
            bestCpsRecord = resultCps
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_BEST_CPS, bestCpsRecord)
                .apply()
        }
        cpsStatusText?.text = String.format(
            Locale.US,
            "Resultado: %.1f CPS · Récord: %.1f",
            resultCps,
            bestCpsRecord
        )
        cpsTapBtn?.text = "Reintentar Test CPS (5s)"
        cpsTapBtn?.background = roundedBg("#1E3A8A", dp(8))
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

    private fun performStartRecording(resultCode: Int, data: Intent) {
        if (isRecording) {
            stopScreenRecording(saveClip = true)
            return
        }
        val notif = buildForegroundNotification("Grabando clip de partida...")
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
            Toast.makeText(this, "No se pudo iniciar la grabación", Toast.LENGTH_SHORT).show()
            return
        }

        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        val projection = runCatching { manager?.getMediaProjection(resultCode, data) }.getOrNull()
        if (projection == null) {
            stopForegroundSafely()
            Toast.makeText(this, "Permiso de grabación no disponible", Toast.LENGTH_SHORT).show()
            return
        }

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager?.defaultDisplay?.getRealMetrics(metrics)
        val rawW = metrics.widthPixels.coerceAtLeast(320)
        val rawH = metrics.heightPixels.coerceAtLeast(320)
        val maxEdge = 1280f
        val scale = minOf(maxEdge / maxOf(rawW, rawH).toFloat(), 1f)
        val width = ((rawW * scale).toInt() / 2) * 2
        val height = ((rawH * scale).toInt() / 2) * 2
        val density = metrics.densityDpi.coerceAtLeast(160)

        val tempFile = File(cacheDir, "clip_${System.currentTimeMillis()}.mp4")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        val started = runCatching {
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            recorder.setVideoEncodingBitRate(5_000_000)
            recorder.setVideoFrameRate(30)
            recorder.setVideoSize(width.coerceAtLeast(320), height.coerceAtLeast(320))
            recorder.setOutputFile(tempFile.absolutePath)
            recorder.prepare()

            recordProjection = projection
            projection.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        mainHandler.post {
                            if (isRecording) stopScreenRecording(saveClip = true)
                        }
                    }
                },
                mainHandler
            )

            recordVirtualDisplay = projection.createVirtualDisplay(
                "ArcadeHubRecorder",
                width.coerceAtLeast(320),
                height.coerceAtLeast(320),
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                mainHandler
            )

            recorder.start()
            true
        }.getOrElse {
            runCatching { recorder.release() }
            runCatching { projection.stop() }
            runCatching { tempFile.delete() }
            recordProjection = null
            recordVirtualDisplay = null
            stopForegroundSafely()
            Toast.makeText(this, "No se pudo iniciar el grabador H.264", Toast.LENGTH_SHORT).show()
            false
        }

        if (!started) return
        mediaRecorder = recorder
        recordingTempFile = tempFile
        recordingStartMillis = System.currentTimeMillis()
        isRecording = true
        recordBlinkOn = true
        showRecordingBadge()
        mainHandler.removeCallbacks(recordingTimerRunnable)
        mainHandler.postDelayed(recordingTimerRunnable, 500L)
        updateRecordButtonStyle()
        Toast.makeText(this, "Grabando clip (tocá el indicador para detener)", Toast.LENGTH_SHORT).show()
    }

    private fun stopScreenRecording(saveClip: Boolean) {
        if (!isRecording && mediaRecorder == null && recordProjection == null) return
        isRecording = false
        mainHandler.removeCallbacks(recordingTimerRunnable)
        hideRecordingBadge()
        updateRecordButtonStyle()

        val recorder = mediaRecorder
        mediaRecorder = null
        val display = recordVirtualDisplay
        recordVirtualDisplay = null
        val projection = recordProjection
        recordProjection = null
        val tempFile = recordingTempFile
        recordingTempFile = null

        val stopOk = runCatching {
            recorder?.stop()
            true
        }.getOrDefault(false)
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        runCatching { display?.release() }
        runCatching { projection?.stop() }
        stopForegroundSafely()

        if (saveClip && stopOk && tempFile != null && tempFile.exists() && tempFile.length() > 1024L) {
            Thread {
                val savedUri = saveVideoToGallery(tempFile)
                runCatching { tempFile.delete() }
                mainHandler.post {
                    if (savedUri != null) {
                        postClipSavedNotification()
                        Toast.makeText(
                            this@GameTurboOverlayService,
                            "Clip guardado en Movies/ArcadeHub",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            this@GameTurboOverlayService,
                            "No se pudo guardar el clip",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }.start()
        } else {
            runCatching { tempFile?.delete() }
            if (saveClip) {
                Toast.makeText(this, "Clip muy corto o sin video", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveVideoToGallery(tempFile: File): Uri? {
        val filename = "ArcadeHub_Clip_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, filename)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ArcadeHub")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        return runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(out)
                }
                out.flush()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                contentResolver.update(uri, done, null, null)
            }
            uri
        }.getOrNull()
    }

    private fun showRecordingBadge() {
        val wm = windowManager ?: return
        if (recordingBadgeView != null) return
        val badge = TextView(this).apply {
            text = "● REC 00:00"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#DC2626"))
                setStroke(dp(1), Color.parseColor("#FCA5A5"))
            }
            setOnClickListener { stopScreenRecording(saveClip = true) }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(42)
        }
        recordingBadgeView = badge
        runCatching { wm.addView(badge, params) }
    }

    private fun hideRecordingBadge() {
        recordingBadgeView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        recordingBadgeView = null
    }

    private fun updateRecordButtonStyle() {
        recordBtn?.apply {
            text = if (isRecording) "Detener REC" else "Grabar clip"
            background = roundedBg(if (isRecording) "#DC2626" else "#E11D48", dp(8))
        }
    }

    private fun toggleGamerAudio() {
        if (gamerAudioEnabled) {
            releaseAudioEffects()
            gamerAudioEnabled = false
            Toast.makeText(this, "Audio Gamer desactivado", Toast.LENGTH_SHORT).show()
        } else {
            val applied = runCatching {
                val bb = BassBoost(0, 0).apply {
                    if (strengthSupported) setStrength(850.toShort())
                    enabled = true
                }
                val eq = Equalizer(0, 0).apply {
                    val range = bandLevelRange
                    val minLv = range[0].toInt()
                    val maxLv = range[1].toInt()
                    val bands = numberOfBands.toInt()
                    for (i in 0 until bands) {
                        val target = when {
                            i == 0 -> (maxLv * 0.65f).toInt()
                            i == 1 -> (maxLv * 0.35f).toInt()
                            i == bands - 1 -> (maxLv * 0.55f).toInt()
                            else -> 0
                        }.coerceIn(minLv, maxLv)
                        setBandLevel(i.toShort(), target.toShort())
                    }
                    enabled = true
                }
                bassBoost = bb
                equalizer = eq
                true
            }.getOrElse {
                releaseAudioEffects()
                Toast.makeText(
                    this,
                    "Audio global no disponible en este dispositivo",
                    Toast.LENGTH_SHORT
                ).show()
                false
            }
            gamerAudioEnabled = applied
            if (applied) {
                Toast.makeText(this, "Audio Gamer (Bass Boost) activo", Toast.LENGTH_SHORT).show()
            }
        }
        audioBoostBtn?.apply {
            text = if (gamerAudioEnabled) "Audio Gamer (Bass Boost): ON" else "Audio Gamer (Bass Boost): OFF"
            background = roundedBg(if (gamerAudioEnabled) "#059669" else "#1E293B", dp(8))
        }
    }

    private fun releaseAudioEffects() {
        runCatching { bassBoost?.enabled = false }
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { equalizer?.enabled = false }
        runCatching { equalizer?.release() }
        equalizer = null
    }

    private fun buildForegroundNotification(text: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_SCREENSHOTS)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Game Turbo")
            .setContentText(text)
            .setOngoing(true)
            .build()
    }

    private fun postClipSavedNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_SCREENSHOTS)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notif = builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Clip guardado")
            .setContentText("Guardado en Movies/ArcadeHub")
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(NOTIF_ID_CLIP_SAVED, notif) }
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
        val sampleFps = if (measuredFps > 0) measuredFps.toFloat() else snap.refreshRateHz.toFloat()
        maxChartFps = maxOf(60f, snap.refreshRateHz.toFloat(), sampleFps)
        if (fpsHistory.size >= 30) fpsHistory.removeFirst()
        fpsHistory.addLast(sampleFps)
        if (tempHistory.size >= 30) tempHistory.removeFirst()
        tempHistory.addLast(temp)
        telemetryGraphView?.updateData(fpsHistory.toList(), tempHistory.toList(), maxChartFps)

        dndButton?.let { btn ->
            val on = DeviceTelemetry.isDndActive(this)
            btn.text = if (on) "DND: ON" else "No Molestar"
            btn.background = roundedBg(if (on) "#A855F7" else "#1E2638", dp(10))
        }

        // Actualiza Ping (ms) de forma asíncrona cada 3 segundos
        updatePingDisplay(lastPingMs)
        if (!pingInFlight && pingTickCounter % 3 == 0) {
            pingInFlight = true
            Thread {
                val measured = DeviceTelemetry.measurePingMs(this@GameTurboOverlayService)
                mainHandler.post {
                    lastPingMs = measured
                    pingInFlight = false
                    updatePingDisplay(measured)
                }
            }.start()
        }
        pingTickCounter++
    }

    private fun updatePingDisplay(pingMs: Int?) {
        val tv = pingText ?: return
        when {
            pingMs == null -> {
                tv.text = "-- ms"
                tv.setTextColor(Color.parseColor("#94A3B8"))
            }
            pingMs < 60 -> {
                tv.text = "${pingMs}ms"
                tv.setTextColor(Color.parseColor("#10B981"))
            }
            pingMs <= 120 -> {
                tv.text = "${pingMs}ms"
                tv.setTextColor(Color.parseColor("#F59E0B"))
            }
            else -> {
                tv.text = "${pingMs}ms"
                tv.setTextColor(Color.parseColor("#EF4444"))
            }
        }
    }

    private fun updateNightVisionOverlay() {
        val wm = windowManager ?: return
        if (!nightVisionEnabled) {
            nightVisionView?.let { view -> runCatching { wm.removeView(view) } }
            nightVisionView = null
            return
        }
        if (nightVisionView != null) return
        val overlay = View(this).apply {
            setBackgroundColor(Color.argb(42, 220, 255, 232))
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        nightVisionView = overlay
        runCatching { wm.addView(overlay, params) }
    }

    private fun updateNightFilterOverlay() {
        val wm = windowManager ?: return
        if (!nightFilterEnabled) {
            nightFilterView?.let { view -> runCatching { wm.removeView(view) } }
            nightFilterView = null
            return
        }
        val alpha = (nightFilterIntensity * 255f).toInt().coerceIn(20, 145)
        val tintColor = Color.argb(alpha, 255, 138, 0)
        val existing = nightFilterView
        if (existing != null) {
            existing.setBackgroundColor(tintColor)
            return
        }
        val overlay = View(this).apply {
            setBackgroundColor(tintColor)
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        nightFilterView = overlay
        runCatching { wm.addView(overlay, params) }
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
        mainHandler.removeCallbacks(recordingTimerRunnable)
        mainHandler.removeCallbacks(cpsTickRunnable)
        hideBreakReminderPill()
        stopScreenRecording(saveClip = false)
        releaseAudioEffects()
        releaseProjection()
        hideTouchLockShield()
        hidePanel()
        nightVisionView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        nightVisionView = null
        nightFilterView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        nightFilterView = null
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

    private class TelemetryGraphView(context: Context) : View(context) {
        private var fpsSamples: List<Float> = emptyList()
        private var tempSamples: List<Float> = emptyList()
        private var maxFps: Float = 60f

        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22334155")
            strokeWidth = 1.5f
        }
        private val fpsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        private val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F97316")
            style = Paint.Style.STROKE
            strokeWidth = 2.8f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        private val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                8.5f,
                resources.displayMetrics
            )
            typeface = Typeface.MONOSPACE
        }
        private val fpsPath = Path()
        private val tempPath = Path()

        fun updateData(fps: List<Float>, temps: List<Float>, fpsCap: Float) {
            fpsSamples = fps
            tempSamples = temps
            maxFps = fpsCap.coerceAtLeast(30f)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val padH = 14f
            val padTop = 28f
            val padBottom = 10f
            val drawW = (width - padH * 2f).coerceAtLeast(1f)
            val drawH = (height - padTop - padBottom).coerceAtLeast(1f)

            // Líneas horizontales suaves de referencia
            canvas.drawLine(padH, padTop, width - padH, padTop, gridPaint)
            canvas.drawLine(padH, padTop + drawH / 2f, width - padH, padTop + drawH / 2f, gridPaint)
            canvas.drawLine(padH, padTop + drawH, width - padH, padTop + drawH, gridPaint)

            // Leyenda compacta superior
            legendPaint.color = Color.parseColor("#00E5FF")
            canvas.drawText("— FPS", padH, 20f, legendPaint)
            legendPaint.color = Color.parseColor("#F97316")
            canvas.drawText("— °C", padH + 92f, 20f, legendPaint)
            legendPaint.color = Color.parseColor("#64748B")
            canvas.drawText("30s", width - padH - 36f, 20f, legendPaint)

            if (fpsSamples.size >= 2) {
                fpsPath.reset()
                val step = drawW / (maxOf(fpsSamples.size - 1, 1)).toFloat()
                fpsSamples.forEachIndexed { idx, value ->
                    val x = padH + idx * step
                    val norm = (value / maxFps).coerceIn(0f, 1f)
                    val y = padTop + drawH * (1f - norm)
                    if (idx == 0) fpsPath.moveTo(x, y) else fpsPath.lineTo(x, y)
                }
                canvas.drawPath(fpsPath, fpsPaint)
            }

            if (tempSamples.size >= 2) {
                tempPath.reset()
                val minT = 24f
                val maxT = 48f
                val step = drawW / (maxOf(tempSamples.size - 1, 1)).toFloat()
                tempSamples.forEachIndexed { idx, value ->
                    val x = padH + idx * step
                    val norm = ((value - minT) / (maxT - minT)).coerceIn(0f, 1f)
                    val y = padTop + drawH * (1f - norm)
                    if (idx == 0) tempPath.moveTo(x, y) else tempPath.lineTo(x, y)
                }
                canvas.drawPath(tempPath, tempPaint)
            }
        }
    }
}
