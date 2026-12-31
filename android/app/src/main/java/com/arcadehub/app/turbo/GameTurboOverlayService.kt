package com.arcadehub.app.turbo

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class GameTurboOverlayService : Service() {

    companion object {
        const val EXTRA_GAME_PACKAGE = "extra_game_package"
        const val EXTRA_GAME_LABEL = "extra_game_label"
        const val EXTRA_INITIAL_BRIGHTNESS = "extra_initial_brightness"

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

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, GameTurboOverlayService::class.java))
            }
        }
    }

    private var windowManager: WindowManager? = null
    private var edgeTabView: View? = null
    private var panelView: View? = null
    private var lockScreenView: View? = null

    private var edgeTabParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var activeGamePackage: String? = null
    private var activeGameLabel: String = "Game Turbo"
    private var currentBrightness: Float = 0.7f
    private var lastUnlockTapMillis: Long = 0L

    // Referencias de telemetría del panel
    private var fpsText: TextView? = null
    private var tempText: TextView? = null
    private var ramText: TextView? = null
    private var clockText: TextView? = null
    private var boostStatusText: TextView? = null
    private var dndButton: Button? = null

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

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        activeGamePackage = intent?.getStringExtra(EXTRA_GAME_PACKAGE)
        activeGameLabel = intent?.getStringExtra(EXTRA_GAME_LABEL)?.takeIf { it.isNotBlank() }
            ?: "Game Turbo"
        val requestedBrightness = intent?.getFloatExtra(EXTRA_INITIAL_BRIGHTNESS, -1f) ?: -1f
        if (requestedBrightness in 0.05f..1f) {
            currentBrightness = requestedBrightness
        }

        if (edgeTabView == null) {
            showEdgeTab()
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
                cornerRadii = floatArrayOf(dp(14).toFloat(), dp(14).toFloat(), 0f, 0f, 0f, 0f, dp(14).toFloat(), dp(14).toFloat())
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
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#EB080C17"))
                setStroke(dp(1), Color.parseColor("#AA00E5FF"))
            }
            setPadding(dp(14), dp(14), dp(14), dp(14))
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
            clockText = TextView(this@GameTurboOverlayService).apply {
                text = clockFormat.format(Date())
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.MONOSPACE
            }
            addView(clockText)
        }
        root.addView(headerRow)
        root.addView(spacer(dp(10)))

        // Fila de telemetría en vivo: FPS/Hz · Temp · RAM libre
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

        val (tempCard, tempTv) = makeMetricView("TEMP", "--")
        metricsRow.addView(tempCard)
        tempText = tempTv

        val (ramCard, ramTv) = makeMetricView("RAM LIBRE", "--")
        metricsRow.addView(ramCard)
        ramText = ramTv
        root.addView(metricsRow)
        root.addView(spacer(dp(10)))

        // Feedback animado de limpieza de RAM
        boostStatusText = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#00FF9C"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        root.addView(boostStatusText)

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
            LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(6) }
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
            LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(6) }
        )
        root.addView(actionsRow)
        root.addView(spacer(dp(10)))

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
                        runCatching { wm.updateViewLayout(root, p) }
                    }
                    DeviceTelemetry.applySystemBrightnessIfAllowed(this@GameTurboOverlayService, currentBrightness)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        root.addView(brightnessSeek)
        root.addView(spacer(dp(8)))

        // Fila inferior: Bloqueo táctil / Ahorro + Minimizar + Cerrar
        val footerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val lockBtn = makeHudButton("Bloqueo táctil", "#1E293B", Color.WHITE) {
            hidePanel()
            showTouchLockShield()
        }
        footerRow.addView(
            lockBtn,
            LinearLayout.LayoutParams(0, dp(38), 1.25f).apply { marginEnd = dp(6) }
        )

        val closeBtn = makeHudButton("Cerrar Game Turbo", "#7F1D1D", Color.WHITE) {
            stopSelf()
        }
        footerRow.addView(
            closeBtn,
            LinearLayout.LayoutParams(0, dp(38), 1.25f).apply { marginStart = dp(6) }
        )
        root.addView(footerRow)

        val params = WindowManager.LayoutParams(
            dp(296),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(24)
            y = edgeTabParams?.y ?: dp(140)
            screenBrightness = currentBrightness
        }

        panelView = root
        panelParams = params
        runCatching { wm.addView(root, params) }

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
        ramText = null
        clockText = null
        boostStatusText = null
        dndButton = null
    }

    private fun showTouchLockShield() {
        val wm = windowManager ?: return
        if (lockScreenView != null) return

        val shield = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F5000000"))
            addView(
                TextView(this@GameTurboOverlayService).apply {
                    text = "Modo Ahorro / Bloqueo táctil activo"
                    setTextColor(Color.parseColor("#94A3B8"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    gravity = Gravity.CENTER
                }
            )
            addView(spacer(dp(10)))
            addView(
                TextView(this@GameTurboOverlayService).apply {
                    text = "Tocá dos veces para desbloquear"
                    setTextColor(Color.parseColor("#00E5FF"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    typeface = Typeface.MONOSPACE
                    background = roundedBg("#2600E5FF", dp(18))
                    setPadding(dp(18), dp(10), dp(18), dp(10))
                }
            )
            setOnClickListener {
                val now = System.currentTimeMillis()
                if (now - lastUnlockTapMillis < 450L) {
                    hideTouchLockShield()
                }
                lastUnlockTapMillis = now
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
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
        tempText?.text = String.format(Locale.US, "%.1f °C", snap.temperatureC)
        ramText?.text = "${snap.freeRamPercent}%"
        clockText?.text = clockFormat.format(Date())
        dndButton?.let { btn ->
            val on = DeviceTelemetry.isDndActive(this)
            btn.text = if (on) "DND: ON" else "No Molestar"
            btn.background = roundedBg(if (on) "#A855F7" else "#1E2638", dp(10))
        }
    }

    private fun makeMetricView(label: String, initialValue: String): Pair<LinearLayout, TextView> {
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
        return container to valueTv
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
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.DEFAULT_BOLD
        background = roundedBg(hexColor, dp(10))
        setPadding(dp(6), dp(4), dp(6), dp(4))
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
        hideTouchLockShield()
        hidePanel()
        edgeTabView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        edgeTabView = null
        edgeTabParams = null
        super.onDestroy()
    }
}
