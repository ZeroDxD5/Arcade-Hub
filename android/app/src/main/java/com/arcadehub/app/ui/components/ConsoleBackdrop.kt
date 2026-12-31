package com.arcadehub.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.WallpaperMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ConsoleBackdrop(
    mode: WallpaperMode,
    customWallpaperPath: String?,
    opacity: Float,
    blurDp: Float,
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (mode == WallpaperMode.DEFAULT) return

    val baseBg = if (isDark) Color(0xFF060913) else Color(0xFFEEF2F8)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        when (mode) {
            WallpaperMode.PSP_WAVES -> {
                PspWavesLayer(
                    isDark = isDark,
                    accentColor = accentColor,
                    opacity = opacity.coerceIn(0.15f, 1f),
                    blurDp = blurDp
                )
            }
            WallpaperMode.NEON_PARTICLES -> {
                NeonParticlesLayer(
                    isDark = isDark,
                    accentColor = accentColor,
                    opacity = opacity.coerceIn(0.15f, 1f),
                    blurDp = blurDp
                )
            }
            WallpaperMode.CUSTOM_IMAGE -> {
                val bitmap by produceState<Bitmap?>(initialValue = null, customWallpaperPath) {
                    value = withContext(Dispatchers.IO) {
                        val path = customWallpaperPath ?: return@withContext null
                        val file = File(path)
                        if (!file.exists()) return@withContext null
                        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                    }
                }
                val loaded = bitmap
                if (loaded != null) {
                    Image(
                        bitmap = loaded.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .let { m -> if (blurDp > 0.5f) m.blur(blurDp.dp) else m }
                            .alpha(opacity.coerceIn(0.1f, 1f))
                    )
                    // Velo sutil para mantener legibilidad de carátulas y texto
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        baseBg.copy(alpha = 0.25f),
                                        baseBg.copy(alpha = 0.52f)
                                    )
                                )
                            )
                    )
                } else {
                    PspWavesLayer(
                        isDark = isDark,
                        accentColor = accentColor,
                        opacity = opacity.coerceIn(0.15f, 1f),
                        blurDp = blurDp
                    )
                }
            }
            WallpaperMode.DEFAULT -> Unit
        }
    }
}

@Composable
private fun PspWavesLayer(
    isDark: Boolean,
    accentColor: Color,
    opacity: Float,
    blurDp: Float
) {
    val transition = rememberInfiniteTransition(label = "psp_waves")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val secondary = if (isDark) Color(0xFFA855F7) else Color(0xFF6366F1)
    val waveColorA = accentColor.copy(alpha = if (isDark) 0.34f * opacity else 0.24f * opacity)
    val waveColorB = secondary.copy(alpha = if (isDark) 0.28f * opacity else 0.18f * opacity)
    val ribbonColor = Color.White.copy(alpha = if (isDark) 0.14f * opacity else 0.28f * opacity)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .let { m -> if (blurDp > 0.5f) m.blur(blurDp.dp) else m }
    ) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = (if (isDark) 0.22f else 0.12f) * opacity),
                    Color.Transparent,
                    secondary.copy(alpha = (if (isDark) 0.24f else 0.14f) * opacity)
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )

        val steps = 40
        fun drawWaveRibbon(baseY: Float, amplitude: Float, freq: Float, shift: Float, fillColor: Color, strokeWidth: Float) {
            val fillPath = Path()
            val strokePath = Path()
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = w * t
                val y = baseY +
                    sin((t * freq * 2.0 * PI + phase + shift).toDouble()).toFloat() * amplitude +
                    cos((t * 1.3 * PI - phase * 0.7 + shift).toDouble()).toFloat() * (amplitude * 0.38f)
                if (i == 0) {
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                    strokePath.moveTo(x, y)
                } else {
                    fillPath.lineTo(x, y)
                    strokePath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()
            drawPath(path = fillPath, color = fillColor)
            drawPath(
                path = strokePath,
                color = ribbonColor,
                style = Stroke(width = strokeWidth)
            )
        }

        drawWaveRibbon(h * 0.42f, h * 0.085f, 1.15f, 0f, waveColorA, 2.2f)
        drawWaveRibbon(h * 0.56f, h * 0.075f, 0.95f, 1.7f, waveColorB, 1.8f)
        drawWaveRibbon(h * 0.72f, h * 0.06f, 1.35f, 3.1f, waveColorA.copy(alpha = waveColorA.alpha * 0.85f), 1.4f)
    }
}

private data class ParticleSpec(
    val xRatio: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val drift: Float,
    val useSecondary: Boolean
)

@Composable
private fun NeonParticlesLayer(
    isDark: Boolean,
    accentColor: Color,
    opacity: Float,
    blurDp: Float
) {
    val particles = remember {
        List(28) { idx ->
            ParticleSpec(
                xRatio = ((idx * 37) % 100) / 100f,
                yOffset = ((idx * 53) % 100) / 100f,
                speed = 0.25f + ((idx * 17) % 10) * 0.06f,
                radius = 3.5f + ((idx * 13) % 9) * 1.4f,
                drift = 0.015f + ((idx * 7) % 5) * 0.008f,
                useSecondary = idx % 2 == 1
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "neon_particles")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particles_progress"
    )
    val secondary = if (isDark) Color(0xFFA855F7) else Color(0xFF06B6D4)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .let { m -> if (blurDp > 0.5f) m.blur(blurDp.dp) else m }
    ) {
        val w = size.width
        val h = size.height
        val glowAlpha = (if (isDark) 0.22f else 0.14f) * opacity
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(w * 0.2f, h * 0.25f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.2f, h * 0.25f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.78f),
                radius = w * 0.6f
            ),
            radius = w * 0.6f,
            center = Offset(w * 0.85f, h * 0.78f)
        )

        particles.forEach { p ->
            val yRatio = (1f - ((p.yOffset + progress * p.speed) % 1f))
            val xRatio = p.xRatio + sin((progress * 2.0 * PI + p.yOffset * 10.0)).toFloat() * p.drift
            val cx = xRatio.coerceIn(0f, 1f) * w
            val cy = yRatio * h
            val color = if (p.useSecondary) secondary else accentColor
            drawCircle(
                color = color.copy(alpha = 0.22f * opacity),
                radius = p.radius * 3.2f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = color.copy(alpha = 0.85f * opacity),
                radius = p.radius,
                center = Offset(cx, cy)
            )
        }
    }
}

@Composable
fun AmbilightBorderOverlay(
    enabled: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val animPrimary by animateColorAsState(
        targetValue = primaryColor,
        animationSpec = tween(durationMillis = 550),
        label = "ambilight_primary"
    )
    val animSecondary by animateColorAsState(
        targetValue = secondaryColor,
        animationSpec = tween(durationMillis = 550),
        label = "ambilight_secondary"
    )
    val pulse by rememberInfiniteTransition(label = "ambilight_pulse").animateFloat(
        initialValue = 0.34f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambilight_alpha"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val thickness = size.minDimension * 0.085f
        // Borde superior
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(animPrimary.copy(alpha = pulse), Color.Transparent),
                startY = 0f,
                endY = thickness
            ),
            size = size.copy(height = thickness)
        )
        // Borde inferior
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, animSecondary.copy(alpha = pulse)),
                startY = size.height - thickness,
                endY = size.height
            ),
            topLeft = Offset(0f, size.height - thickness),
            size = size.copy(height = thickness)
        )
        // Borde izquierdo
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(animSecondary.copy(alpha = pulse * 0.85f), Color.Transparent),
                startX = 0f,
                endX = thickness
            ),
            size = size.copy(width = thickness)
        )
        // Borde derecho
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, animPrimary.copy(alpha = pulse * 0.85f)),
                startX = size.width - thickness,
                endX = size.width
            ),
            topLeft = Offset(size.width - thickness, 0f),
            size = size.copy(width = thickness)
        )
    }
}

suspend fun extractGameAmbientColors(item: InstalledAppItem?): Pair<Color, Color> =
    withContext(Dispatchers.IO) {
        val fallbackA = Color(0xFF38BDF8)
        val fallbackB = Color(0xFFA855F7)
        if (item == null) return@withContext fallbackA to fallbackB

        val bmp: Bitmap = runCatching {
            val path = item.customCoverPath
            if (!path.isNullOrBlank() && File(path).exists()) {
                BitmapFactory.decodeFile(path)
            } else {
                drawableToSampleBitmap(item.icon)
            }
        }.getOrNull() ?: return@withContext fallbackA to fallbackB

        runCatching {
            val small = Bitmap.createScaledBitmap(bmp, 12, 12, true)
            val hsv = FloatArray(3)
            var bestSatA = -1f
            var bestSatB = -1f
            var colorA = fallbackA.toArgb()
            var colorB = fallbackB.toArgb()

            for (y in 1 until 11) {
                for (x in 1 until 11) {
                    val pixel = small.getPixel(x, y)
                    android.graphics.Color.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (value < 0.2f || sat < 0.18f) continue
                    val boosted = run {
                        val b = hsv.clone()
                        b[1] = (b[1] * 1.15f).coerceIn(0.45f, 1f)
                        b[2] = b[2].coerceIn(0.65f, 1f)
                        android.graphics.Color.HSVToColor(b)
                    }
                    if (x < 6 && sat > bestSatA) {
                        bestSatA = sat
                        colorA = boosted
                    } else if (x >= 6 && sat > bestSatB) {
                        bestSatB = sat
                        colorB = boosted
                    }
                }
            }
            if (small !== bmp) small.recycle()
            bmp.recycle()
            Color(colorA) to Color(colorB)
        }.getOrDefault(fallbackA to fallbackB)
    }

private fun drawableToSampleBitmap(drawable: Drawable?): Bitmap? {
    if (drawable == null) return null
    return runCatching {
        val bmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        drawable.setBounds(0, 0, 24, 24)
        drawable.draw(canvas)
        bmp
    }.getOrNull()
}
