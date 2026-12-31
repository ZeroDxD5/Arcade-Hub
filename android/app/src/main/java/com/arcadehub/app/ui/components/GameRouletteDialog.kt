package com.arcadehub.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.data.GameProgressStatus
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.ui.layouts.AppIconImage
import com.arcadehub.app.ui.layouts.CachedIconAsset
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class RoulettePool(val label: String) {
    ALL("Todos"),
    FAVORITES("Solo favoritos"),
    BACKLOG("Pendientes")
}

@Composable
fun GameRouletteDialog(
    games: List<InstalledAppItem>,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onLaunch: (InstalledAppItem) -> Unit,
    onDismiss: () -> Unit
) {
    var pool by remember { mutableStateOf(RoulettePool.ALL) }
    var isSpinning by remember { mutableStateOf(false) }
    var spinSeed by remember { mutableIntStateOf(0) }
    var currentGame by remember { mutableStateOf<InstalledAppItem?>(null) }

    val candidates = remember(games, pool) {
        when (pool) {
            RoulettePool.ALL -> games
            RoulettePool.FAVORITES -> games.filter { it.isFavorite }
            RoulettePool.BACKLOG -> games.filter { it.progressStatus == GameProgressStatus.BACKLOG }
        }
    }

    LaunchedEffect(candidates) {
        if (!isSpinning) {
            currentGame = candidates.firstOrNull()
        }
    }

    LaunchedEffect(spinSeed) {
        if (spinSeed == 0 || candidates.isEmpty()) return@LaunchedEffect
        isSpinning = true
        val steps = 14
        for (i in 0 until steps) {
            currentGame = candidates[Random.nextInt(candidates.size)]
            val waitMs = 55L + (i * i * 1.4f).toLong()
            delay(waitMs)
        }
        currentGame = candidates[Random.nextInt(candidates.size)]
        isSpinning = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = null,
                    tint = Color(0xFF00E5FF)
                )
                Text("¿Qué juego hoy?", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoulettePool.entries.forEach { option ->
                        FilterChip(
                            selected = pool == option,
                            enabled = !isSpinning,
                            onClick = { pool = option },
                            label = {
                                Text(
                                    text = option.label,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                if (candidates.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No hay juegos en este filtro todavía.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    val displayed = currentGame ?: candidates.first()
                    val asset = getIconAsset(displayed)
                    val accent = asset?.accent ?: Color(0xFF00E5FF)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(
                            width = if (isSpinning) 1.5.dp else 2.dp,
                            color = if (isSpinning) accent else Color(0xFF00E5FF)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AppIconImage(
                                    label = displayed.label,
                                    iconAsset = asset,
                                    fallbackFontSize = 26.sp,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                )
                            }
                            Text(
                                text = displayed.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSpinning) "Eligiendo..." else displayed.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSpinning) Color(0xFF00E5FF) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { spinSeed++ },
                            enabled = !isSpinning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (spinSeed == 0) "Girar" else "Otra vez",
                                fontSize = 12.sp
                            )
                        }

                        Button(
                            onClick = { onLaunch(displayed) },
                            enabled = !isSpinning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("¡Jugar!", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
