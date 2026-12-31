package com.arcadehub.app.ui.components

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.utils.GamepadEventBus
import java.util.Locale
import kotlin.math.abs

private data class ConnectedControllerInfo(
    val id: Int,
    val name: String,
    val batteryPercent: Int?,
    val isBatteryPresent: Boolean
)

private fun readConnectedControllers(inputManager: InputManager?): List<ConnectedControllerInfo> {
    if (inputManager == null) return emptyList()
    return inputManager.inputDeviceIds.toList().mapNotNull { devId: Int ->
        val device = InputDevice.getDevice(devId) ?: return@mapNotNull null
        if (device.isVirtual) return@mapNotNull null
        val sources = device.sources
        val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!isGamepad && !isJoystick) return@mapNotNull null

        var pct: Int? = null
        var present = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val battery = device.batteryState
                present = battery.isPresent
                if (battery.isPresent && !battery.capacity.isNaN() && battery.capacity >= 0f) {
                    pct = (battery.capacity * 100f).toInt().coerceIn(0, 100)
                }
            }
        }
        ConnectedControllerInfo(
            id = device.id,
            name = device.name.ifBlank { "Mando #$devId" },
            batteryPercent = pct,
            isBatteryPresent = present
        )
    }
}

private fun applyDeadzone(value: Float, threshold: Float = 0.08f): Float {
    return if (abs(value) < threshold) 0f else value.coerceIn(-1f, 1f)
}

@Composable
fun GamepadTesterOverlay(
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val inputManager = remember {
        context.getSystemService(Context.INPUT_SERVICE) as? InputManager
    }

    var controllers by remember { mutableStateOf(readConnectedControllers(inputManager)) }
    var pressedKeys by remember { mutableStateOf(emptySet<Int>()) }
    var lastInputLabel by remember { mutableStateOf("Presioná cualquier botón o mové un stick") }

    var leftX by remember { mutableFloatStateOf(0f) }
    var leftY by remember { mutableFloatStateOf(0f) }
    var rightX by remember { mutableFloatStateOf(0f) }
    var rightY by remember { mutableFloatStateOf(0f) }
    var hatX by remember { mutableFloatStateOf(0f) }
    var hatY by remember { mutableFloatStateOf(0f) }
    var leftTrigger by remember { mutableFloatStateOf(0f) }
    var rightTrigger by remember { mutableFloatStateOf(0f) }

    DisposableEffect(inputManager) {
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                controllers = readConnectedControllers(inputManager)
            }

            override fun onInputDeviceRemoved(deviceId: Int) {
                controllers = readConnectedControllers(inputManager)
            }

            override fun onInputDeviceChanged(deviceId: Int) {
                controllers = readConnectedControllers(inputManager)
            }
        }
        inputManager?.registerInputDeviceListener(listener, Handler(Looper.getMainLooper()))

        GamepadEventBus.isTesterActive = true
        GamepadEventBus.onKeyEvent = { event ->
            val keyCode = event.keyCode
            val isBackOrEsc = keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE
            if (isBackOrEsc) {
                false
            } else {
                val src = event.source
                val fromPad = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                    (src and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD ||
                    (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                if (!fromPad) {
                    false
                } else {
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        pressedKeys = pressedKeys + keyCode
                        lastInputLabel = "${KeyEvent.keyCodeToString(keyCode)} (DOWN)"
                    } else if (event.action == KeyEvent.ACTION_UP) {
                        pressedKeys = pressedKeys - keyCode
                        lastInputLabel = "${KeyEvent.keyCodeToString(keyCode)} (UP)"
                    }
                    true
                }
            }
        }
        GamepadEventBus.onMotionEvent = { ev ->
            val fromStick = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            if (!fromStick) {
                false
            } else {
                leftX = applyDeadzone(ev.getAxisValue(MotionEvent.AXIS_X))
                leftY = applyDeadzone(ev.getAxisValue(MotionEvent.AXIS_Y))
                rightX = applyDeadzone(ev.getAxisValue(MotionEvent.AXIS_Z))
                rightY = applyDeadzone(ev.getAxisValue(MotionEvent.AXIS_RZ))
                hatX = applyDeadzone(ev.getAxisValue(MotionEvent.AXIS_HAT_X), 0.2f)
                hatY = applyDeadzone(ev.getAxisValue(MotionEvent.AXIS_HAT_Y), 0.2f)

                val ltA = ev.getAxisValue(MotionEvent.AXIS_LTRIGGER)
                val ltB = ev.getAxisValue(MotionEvent.AXIS_BRAKE)
                leftTrigger = maxOf(ltA, ltB).coerceIn(0f, 1f)

                val rtA = ev.getAxisValue(MotionEvent.AXIS_RTRIGGER)
                val rtB = ev.getAxisValue(MotionEvent.AXIS_GAS)
                rightTrigger = maxOf(rtA, rtB).coerceIn(0f, 1f)

                lastInputLabel = String.format(
                    Locale.US,
                    "L(%.2f, %.2f)  R(%.2f, %.2f)  LT %.0f%%  RT %.0f%%",
                    leftX, leftY, rightX, rightY, leftTrigger * 100f, rightTrigger * 100f
                )
                true
            }
        }

        onDispose {
            GamepadEventBus.isTesterActive = false
            GamepadEventBus.onKeyEvent = null
            GamepadEventBus.onMotionEvent = null
            inputManager?.unregisterInputDeviceListener(listener)
        }
    }

    val dpadUp = KeyEvent.KEYCODE_DPAD_UP in pressedKeys || hatY < -0.5f
    val dpadDown = KeyEvent.KEYCODE_DPAD_DOWN in pressedKeys || hatY > 0.5f
    val dpadLeft = KeyEvent.KEYCODE_DPAD_LEFT in pressedKeys || hatX < -0.5f
    val dpadRight = KeyEvent.KEYCODE_DPAD_RIGHT in pressedKeys || hatX > 0.5f

    val btnA = KeyEvent.KEYCODE_BUTTON_A in pressedKeys
    val btnB = KeyEvent.KEYCODE_BUTTON_B in pressedKeys
    val btnX = KeyEvent.KEYCODE_BUTTON_X in pressedKeys
    val btnY = KeyEvent.KEYCODE_BUTTON_Y in pressedKeys
    val btnL1 = KeyEvent.KEYCODE_BUTTON_L1 in pressedKeys
    val btnR1 = KeyEvent.KEYCODE_BUTTON_R1 in pressedKeys
    val btnL2 = KeyEvent.KEYCODE_BUTTON_L2 in pressedKeys || leftTrigger > 0.25f
    val btnR2 = KeyEvent.KEYCODE_BUTTON_R2 in pressedKeys || rightTrigger > 0.25f
    val btnL3 = KeyEvent.KEYCODE_BUTTON_THUMBL in pressedKeys
    val btnR3 = KeyEvent.KEYCODE_BUTTON_THUMBR in pressedKeys
    val btnSelect = KeyEvent.KEYCODE_BUTTON_SELECT in pressedKeys
    val btnStart = KeyEvent.KEYCODE_BUTTON_START in pressedKeys

    val primaryController = controllers.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE060A14))
            .padding(16.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0B1222),
            border = BorderStroke(1.dp, Color(0x6600E5FF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "Probador de Mandos",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "${controllers.size} conectado(s) · Tiempo real",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = Color.White
                        )
                    }
                }

                // Lista de dispositivos conectados y nivel de batería
                if (controllers.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF131D33),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No se detectaron mandos Bluetooth/USB. Conectá un control y se mostrará automáticamente aquí.",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    controllers.forEach { ctrl ->
                        val bat = ctrl.batteryPercent
                        val batColor = when {
                            bat == null -> Color(0xFF94A3B8)
                            bat >= 50 -> Color(0xFF10B981)
                            bat >= 20 -> Color(0xFFF59E0B)
                            else -> Color(0xFFEF4444)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF131D33),
                            border = BorderStroke(1.dp, Color(0x3300E5FF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ctrl.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BatteryChargingFull,
                                            contentDescription = null,
                                            tint = batColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (bat != null) "$bat%" else "N/D",
                                            color = batColor,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                if (bat != null) {
                                    LinearProgressIndicator(
                                        progress = { bat / 100f },
                                        color = batColor,
                                        trackColor = Color(0xFF1E293B),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Barras analógicas de gatillos L2 / R2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TriggerMeter("L2 / LT", leftTrigger, btnL2, Modifier.weight(1f))
                    TriggerMeter("R2 / RT", rightTrigger, btnR2, Modifier.weight(1f))
                }

                // Esquema visual interactivo del mando
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF070C18),
                    border = BorderStroke(1.dp, Color(0x3338BDF8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        val w = size.width
                        val h = size.height
                        val activeCyan = Color(0xFF00E5FF)
                        val activeGreen = Color(0xFF10B981)
                        val activePink = Color(0xFFF43F5E)
                        val activeAmber = Color(0xFFF59E0B)
                        val idleFill = Color(0xFF1E293B)
                        val idleStroke = Color(0xFF475569)

                        // Contorno general del mando
                        drawRoundRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset(w * 0.08f, h * 0.16f),
                            size = Size(w * 0.84f, h * 0.72f),
                            cornerRadius = CornerRadius(42f, 42f)
                        )
                        drawRoundRect(
                            color = activeCyan.copy(alpha = 0.45f),
                            topLeft = Offset(w * 0.08f, h * 0.16f),
                            size = Size(w * 0.84f, h * 0.72f),
                            cornerRadius = CornerRadius(42f, 42f),
                            style = Stroke(width = 3f)
                        )

                        // Bumpers superiores L1 y R1
                        drawRoundRect(
                            color = if (btnL1) activeCyan else idleFill,
                            topLeft = Offset(w * 0.14f, h * 0.04f),
                            size = Size(w * 0.22f, h * 0.10f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        drawRoundRect(
                            color = if (btnR1) activeCyan else idleFill,
                            topLeft = Offset(w * 0.64f, h * 0.04f),
                            size = Size(w * 0.22f, h * 0.10f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )

                        // Cruceta direccional (D-Pad)
                        val dCx = w * 0.24f
                        val dCy = h * 0.43f
                        val padSize = minOf(w, h) * 0.11f
                        drawRoundRect(
                            color = if (dpadUp) activeCyan else idleFill,
                            topLeft = Offset(dCx - padSize / 2f, dCy - padSize * 1.45f),
                            size = Size(padSize, padSize * 0.95f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = if (dpadDown) activeCyan else idleFill,
                            topLeft = Offset(dCx - padSize / 2f, dCy + padSize * 0.5f),
                            size = Size(padSize, padSize * 0.95f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = if (dpadLeft) activeCyan else idleFill,
                            topLeft = Offset(dCx - padSize * 1.45f, dCy - padSize / 2f),
                            size = Size(padSize * 0.95f, padSize),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = if (dpadRight) activeCyan else idleFill,
                            topLeft = Offset(dCx + padSize * 0.5f, dCy - padSize / 2f),
                            size = Size(padSize * 0.95f, padSize),
                            cornerRadius = CornerRadius(6f, 6f)
                        )

                        // Botones centrales Select y Start
                        drawRoundRect(
                            color = if (btnSelect) activeAmber else idleFill,
                            topLeft = Offset(w * 0.42f, h * 0.34f),
                            size = Size(w * 0.06f, h * 0.06f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = if (btnStart) activeAmber else idleFill,
                            topLeft = Offset(w * 0.52f, h * 0.34f),
                            size = Size(w * 0.06f, h * 0.06f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )

                        // Botones frontales derechos (A, B, X, Y)
                        val fCx = w * 0.76f
                        val fCy = h * 0.43f
                        val fSpread = minOf(w, h) * 0.135f
                        val fRadius = minOf(w, h) * 0.062f

                        drawCircle(
                            color = if (btnY) activeAmber else idleFill,
                            radius = fRadius,
                            center = Offset(fCx, fCy - fSpread)
                        )
                        drawCircle(
                            color = if (btnA) activeGreen else idleFill,
                            radius = fRadius,
                            center = Offset(fCx, fCy + fSpread)
                        )
                        drawCircle(
                            color = if (btnX) activeCyan else idleFill,
                            radius = fRadius,
                            center = Offset(fCx - fSpread, fCy)
                        )
                        drawCircle(
                            color = if (btnB) activePink else idleFill,
                            radius = fRadius,
                            center = Offset(fCx + fSpread, fCy)
                        )

                        // Stick izquierdo
                        val lsCx = w * 0.39f
                        val lsCy = h * 0.67f
                        val stickBaseR = minOf(w, h) * 0.13f
                        drawCircle(color = idleFill, radius = stickBaseR, center = Offset(lsCx, lsCy))
                        drawCircle(
                            color = if (btnL3) activeCyan else idleStroke,
                            radius = stickBaseR,
                            center = Offset(lsCx, lsCy),
                            style = Stroke(width = if (btnL3) 4f else 2f)
                        )
                        drawCircle(
                            color = if (leftX != 0f || leftY != 0f || btnL3) activeCyan else Color(0xFF94A3B8),
                            radius = stickBaseR * 0.46f,
                            center = Offset(
                                lsCx + leftX * stickBaseR * 0.52f,
                                lsCy + leftY * stickBaseR * 0.52f
                            )
                        )

                        // Stick derecho
                        val rsCx = w * 0.61f
                        val rsCy = h * 0.67f
                        drawCircle(color = idleFill, radius = stickBaseR, center = Offset(rsCx, rsCy))
                        drawCircle(
                            color = if (btnR3) activeCyan else idleStroke,
                            radius = stickBaseR,
                            center = Offset(rsCx, rsCy),
                            style = Stroke(width = if (btnR3) 4f else 2f)
                        )
                        drawCircle(
                            color = if (rightX != 0f || rightY != 0f || btnR3) activeCyan else Color(0xFF94A3B8),
                            radius = stickBaseR * 0.46f,
                            center = Offset(
                                rsCx + rightX * stickBaseR * 0.52f,
                                rsCy + rightY * stickBaseR * 0.52f
                            )
                        )
                    }
                }

                // Lectura en vivo del último evento detectado
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF131D33),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lastInputLabel,
                        color = Color(0xFF00E5FF),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (primaryController != null) {
                        OutlinedButton(
                            onClick = {
                                val dev = InputDevice.getDevice(primaryController.id) ?: return@OutlinedButton
                                runCatching {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        dev.vibratorManager.defaultVibrator.vibrate(
                                            VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE)
                                        )
                                    } else {
                                        @Suppress("DEPRECATION")
                                        dev.vibrator.vibrate(180L)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Vibrar", fontSize = 12.sp)
                        }
                    }

                    Button(
                        onClick = onClose,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Listo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TriggerMeter(
    label: String,
    value: Float,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = if (active) Color(0xFF00E5FF) else Color(0xFFCBD5E1),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "${(value * 100f).toInt()}%",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            color = if (active) Color(0xFF00E5FF) else Color(0xFF334155),
            trackColor = Color(0xFF1E293B),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}
