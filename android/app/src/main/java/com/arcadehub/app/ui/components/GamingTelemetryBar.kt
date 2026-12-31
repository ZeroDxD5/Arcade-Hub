package com.arcadehub.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.data.PerformanceProfile
import com.arcadehub.app.turbo.DeviceTelemetrySnapshot
import java.util.Locale

@Composable
fun GamingTelemetryBar(
    snapshot: DeviceTelemetrySnapshot,
    activeProfile: PerformanceProfile,
    autoBoostEnabled: Boolean,
    gameTurboEnabled: Boolean,
    isBoosting: Boolean,
    isCyberStyle: Boolean,
    onBoostRam: () -> Unit,
    onSelectProfile: (PerformanceProfile) -> Unit,
    onToggleAutoBoost: (Boolean) -> Unit,
    onOpenGameProfiles: () -> Unit,
    onOpenStorage: () -> Unit = {},
    onToggleGameTurbo: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val boostScale by animateFloatAsState(
        targetValue = if (isBoosting) 1.08f else 1f,
        label = "boostScale"
    )
    val surfaceColor = if (isCyberStyle) Color(0xFF060C12) else MaterialTheme.colorScheme.surface
    val borderColor = if (isCyberStyle) Color(0x6600F0FF) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val accentColor = if (isCyberStyle) Color(0xFF00F0FF) else MaterialTheme.colorScheme.primary
    val mono = if (isCyberStyle) FontFamily.Monospace else FontFamily.Default

    val tempColor = when {
        snapshot.temperatureC > 42f -> Color(0xFFEF4444)
        snapshot.temperatureC > 39f -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }
    val tempSuffix = when {
        snapshot.temperatureC > 42f -> " ¡ALTA!"
        snapshot.temperatureC > 39f -> " Cálido"
        else -> ""
    }

    val ramText = String.format(Locale.US, "%.1f/%.1f GB", snapshot.usedRamGb, snapshot.totalRamGb)
    val tempText = String.format(Locale.US, "%.1f°C%s", snapshot.temperatureC, tempSuffix)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(if (isCyberStyle) 4.dp else 16.dp),
        color = surfaceColor,
        border = BorderStroke(
            width = if (snapshot.temperatureC > 42f) 1.5.dp else 1.dp,
            color = if (snapshot.temperatureC > 42f) Color(0xFFEF4444) else borderColor
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Fila 1: Telemetría en vivo + botón Liberar RAM
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pingMs = snapshot.pingMs
                val pingColor = when {
                    pingMs == null -> Color(0xFF94A3B8)
                    pingMs < 60 -> Color(0xFF10B981)
                    pingMs <= 120 -> Color(0xFFF59E0B)
                    else -> Color(0xFFEF4444)
                }
                val pingText = if (pingMs != null) "${pingMs} ms" else "-- ms"
                val storageText = String.format(Locale.US, "%.1f GB", snapshot.freeStorageGb)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 8.dp)
                ) {
                    TelemetryChip(
                        icon = Icons.Default.DeviceThermostat,
                        text = tempText,
                        tint = tempColor,
                        textColor = if (snapshot.temperatureC > 39f) tempColor else MaterialTheme.colorScheme.onSurface,
                        fontFamily = mono
                    )
                    TelemetryChip(
                        icon = Icons.Default.Memory,
                        text = ramText,
                        tint = accentColor,
                        fontFamily = mono
                    )
                    TelemetryChip(
                        icon = Icons.Default.Wifi,
                        text = pingText,
                        tint = pingColor,
                        textColor = pingColor,
                        fontFamily = mono
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onOpenStorage)
                    ) {
                        TelemetryChip(
                            icon = Icons.Default.Storage,
                            text = storageText,
                            tint = Color(0xFF38BDF8),
                            fontFamily = mono
                        )
                    }
                    TelemetryChip(
                        icon = Icons.Default.Speed,
                        text = "${snapshot.refreshRateHz} Hz",
                        tint = MaterialTheme.colorScheme.onSurface,
                        fontFamily = mono
                    )
                    TelemetryChip(
                        icon = Icons.Default.BatteryChargingFull,
                        text = "${snapshot.batteryPercent}%",
                        tint = Color(0xFF22C55E),
                        fontFamily = mono
                    )
                }

                Button(
                    onClick = onBoostRam,
                    shape = RoundedCornerShape(if (isCyberStyle) 4.dp else 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = if (isCyberStyle) Color.Black else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .scale(boostScale)
                ) {
                    Icon(
                        imageVector = if (isBoosting) Icons.Default.RocketLaunch else Icons.Default.CleaningServices,
                        contentDescription = "Liberar RAM",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "RAM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = mono
                    )
                }
            }

            // Fila 2: Perfiles de Rendimiento + Auto-Boost al abrir + Interruptor Game Turbo Flotante
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PerformanceProfile.entries.forEach { profile ->
                        val selected = profile == activeProfile
                        val pillColor = when (profile) {
                            PerformanceProfile.BATTERY_SAVER -> Color(0xFF10B981)
                            PerformanceProfile.BALANCED -> Color(0xFF3B82F6)
                            PerformanceProfile.TURBO -> Color(0xFFF97316)
                        }
                        Surface(
                            shape = RoundedCornerShape(if (isCyberStyle) 4.dp else 8.dp),
                            color = if (selected) pillColor.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) pillColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.clickable { onSelectProfile(profile) }
                        ) {
                            Text(
                                text = profile.shortLabel,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = mono,
                                color = if (selected) pillColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Toggle rápido "Auto-Boost" al lanzar cualquier juego
                    val autoColor = Color(0xFF00E5FF)
                    Surface(
                        shape = RoundedCornerShape(if (isCyberStyle) 4.dp else 8.dp),
                        color = if (autoBoostEnabled) autoColor.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (autoBoostEnabled) autoColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.clickable { onToggleAutoBoost(!autoBoostEnabled) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RocketLaunch,
                                contentDescription = "Auto-Boost al abrir juego",
                                tint = if (autoBoostEnabled) autoColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Auto",
                                fontSize = 10.sp,
                                fontWeight = if (autoBoostEnabled) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = mono,
                                color = if (autoBoostEnabled) autoColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(if (isCyberStyle) 4.dp else 8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable(onClick = onOpenGameProfiles)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Perfiles por juego",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(13.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Turbo",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = mono,
                        color = if (gameTurboEnabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(
                        checked = gameTurboEnabled,
                        onCheckedChange = onToggleGameTurbo,
                        modifier = Modifier.scale(0.72f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(
    icon: ImageVector,
    text: String,
    tint: Color,
    fontFamily: FontFamily,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = fontFamily,
            color = textColor,
            maxLines = 1
        )
    }
}
