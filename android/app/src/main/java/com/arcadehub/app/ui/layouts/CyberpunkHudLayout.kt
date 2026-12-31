package com.arcadehub.app.ui.layouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.data.GameProgressStatus
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.ui.components.ProgressStatusBadge

/**
 * DISEÑO 2: MODO TERMINAL / CYBERPUNK HUD (Estilo Hacker / Retro Futurista)
 * - Fondo negro puro (#000000), cuadrícula sutil, bordes angulares cortados y tipografía monoespaciada.
 * - En horizontal: un único LazyColumn fluido con cabecera integrada, visor superior y cuadrícula táctica de 4 columnas.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CyberpunkHudLayout(
    games: List<InstalledAppItem>,
    isLandscape: Boolean = false,
    focusedIndex: Int = 0,
    hasCustomBackdrop: Boolean = false,
    headerContent: (@Composable () -> Unit)? = null,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onLaunch: (InstalledAppItem) -> Unit,
    onLongPress: (InstalledAppItem) -> Unit = {},
    onFocusedIndexChanged: (Int) -> Unit = {}
) {
    if (games.isEmpty()) {
        if (headerContent != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (hasCustomBackdrop) Color.Black.copy(alpha = 0.42f) else Color.Black)
            ) {
                item { headerContent() }
            }
        }
        return
    }

    val haptics = LocalHapticFeedback.current
    var selectedPkg by remember(games) {
        mutableStateOf(games.getOrElse(focusedIndex.coerceIn(0, games.lastIndex)) { games.first() }.packageName)
    }

    LaunchedEffect(focusedIndex, games.size) {
        val target = games.getOrNull(focusedIndex.coerceIn(0, games.lastIndex))
        if (target != null) {
            selectedPkg = target.packageName
        }
    }

    val activeGame = games.firstOrNull { it.packageName == selectedPkg } ?: games.first()
    val activeAsset = getIconAsset(activeGame)

    val hudCyan = Color(0xFF00F0FF)
    val hudViolet = Color(0xFFB026FF)
    val hudGreen = Color(0xFF00FF9C)
    val cutShape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
    val cutSmall = CutCornerShape(topEnd = 8.dp, bottomStart = 8.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (hasCustomBackdrop) Color.Black.copy(alpha = 0.42f) else Color(0xFF000000))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 34.dp.toPx()
            val lineColor = hudCyan.copy(alpha = 0.08f)
            var x = 0f
            while (x < size.width) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        if (isLandscape) {
            val chunkedGames = remember(games) { games.chunked(4) }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (headerContent != null) {
                    item(key = "cyber_header") {
                        headerContent()
                    }
                }

                item(key = "cyber_visor") {
                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                        CyberVisorPanel(
                            activeGame = activeGame,
                            activeAsset = activeAsset,
                            hudCyan = hudCyan,
                            hudViolet = hudViolet,
                            hudGreen = hudGreen,
                            cutShape = cutShape,
                            cutSmall = cutSmall,
                            onLaunch = { onLaunch(activeGame) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress(activeGame)
                            }
                        )
                    }
                }

                item(key = "cyber_table_header") {
                    Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                        CyberTableHeader(hudCyan, cutSmall, title = "MÓDULOS::GRID_4X (${games.size})")
                    }
                }

                items(chunkedGames) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            val isSelected = item.packageName == activeGame.packageName
                            val borderColor = if (isSelected) hudGreen else hudCyan.copy(alpha = 0.3f)
                            val bgColor = if (isSelected) Color(0xFF082018) else Color(0xFF04080C)
                            val asset = getIconAsset(item)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(cutSmall)
                                    .background(bgColor)
                                    .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor), cutSmall)
                                    .combinedClickable(
                                        onClick = {
                                            if (isSelected) {
                                                onLaunch(item)
                                            } else {
                                                selectedPkg = item.packageName
                                                onFocusedIndexChanged(games.indexOf(item).coerceAtLeast(0))
                                            }
                                        },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onLongPress(item)
                                        }
                                    )
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppIconImage(
                                    label = item.label,
                                    iconAsset = asset,
                                    fallbackFontSize = 12.sp,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(cutSmall)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label.uppercase(),
                                        color = if (isSelected) hudGreen else Color(0xFFE2E8F0),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "[${item.launchCount.toString().padStart(2, '0')}]",
                                        color = if (isSelected) hudCyan else hudGreen.copy(alpha = 0.78f),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.progressStatus != GameProgressStatus.NONE) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        ProgressStatusBadge(status = item.progressStatus, compact = true)
                                    }
                                }
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CyberVisorPanel(
                    activeGame = activeGame,
                    activeAsset = activeAsset,
                    hudCyan = hudCyan,
                    hudViolet = hudViolet,
                    hudGreen = hudGreen,
                    cutShape = cutShape,
                    cutSmall = cutSmall,
                    onLaunch = { onLaunch(activeGame) },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress(activeGame)
                    }
                )

                CyberTableHeader(hudCyan, cutSmall, title = "ID  PAQUETE / MÓDULO")

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    itemsIndexed(games, key = { _, item -> item.packageName }) { index, item ->
                        CyberGameRow(
                            index = index,
                            item = item,
                            isSelected = item.packageName == activeGame.packageName,
                            hudCyan = hudCyan,
                            hudViolet = hudViolet,
                            hudGreen = hudGreen,
                            cutSmall = cutSmall,
                            onClick = {
                                if (item.packageName == activeGame.packageName) {
                                    onLaunch(item)
                                } else {
                                    selectedPkg = item.packageName
                                    onFocusedIndexChanged(index)
                                }
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CyberVisorPanel(
    activeGame: InstalledAppItem,
    activeAsset: CachedIconAsset?,
    hudCyan: Color,
    hudViolet: Color,
    hudGreen: Color,
    cutShape: Shape,
    cutSmall: Shape,
    onLaunch: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onLaunch, onLongClick = onLongClick),
        shape = cutShape,
        color = Color(0xFF050A0F),
        border = BorderStroke(1.2.dp, hudCyan.copy(alpha = 0.72f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "HUD::VISOR_ACTIVO",
                    color = hudCyan,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = activeGame.formattedPlayStats().uppercase(),
                    color = hudGreen,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = hudCyan.copy(alpha = 0.55f),
                            style = Stroke(width = 1.5f)
                        )
                        drawCircle(
                            color = hudViolet.copy(alpha = 0.65f),
                            radius = size.minDimension * 0.39f,
                            style = Stroke(width = 1f)
                        )
                        val c = center
                        drawLine(hudCyan, Offset(c.x, 0f), Offset(c.x, 12f), 2f)
                        drawLine(hudCyan, Offset(c.x, size.height - 12f), Offset(c.x, size.height), 2f)
                        drawLine(hudCyan, Offset(0f, c.y), Offset(12f, c.y), 2f)
                        drawLine(hudCyan, Offset(size.width - 12f, c.y), Offset(size.width, c.y), 2f)
                    }
                    AppIconImage(
                        label = activeGame.label,
                        iconAsset = activeAsset,
                        fallbackFontSize = 20.sp,
                        fallbackColor = Color(0xFF101824),
                        modifier = Modifier
                            .size(50.dp)
                            .clip(cutSmall)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeGame.label.uppercase(),
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "PKG> ${activeGame.packageName}",
                        color = hudCyan.copy(alpha = 0.8f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "VER> ${activeGame.versionName} | CAT> ${activeGame.category.label.uppercase()}",
                        color = hudViolet.copy(alpha = 0.9f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onLaunch,
                        shape = cutSmall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = hudCyan,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "EJECUTAR",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            letterSpacing = 1.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CyberTableHeader(hudCyan: Color, cutSmall: Shape, title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, hudCyan.copy(alpha = 0.35f)), cutSmall)
            .background(Color(0xFF071117))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = hudCyan,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "USO",
            color = hudCyan,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CyberGameRow(
    index: Int,
    item: InstalledAppItem,
    isSelected: Boolean,
    hudCyan: Color,
    hudViolet: Color,
    hudGreen: Color,
    cutSmall: Shape,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val borderColor = if (isSelected) hudGreen else hudCyan.copy(alpha = 0.25f)
    val bgColor = if (isSelected) Color(0xFF082018) else Color(0xFF04080C)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cutSmall)
            .background(bgColor)
            .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor), cutSmall)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                color = if (isSelected) hudGreen else hudViolet,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label.uppercase(),
                    color = if (isSelected) hudGreen else Color(0xFFE2E8F0),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.packageName,
                    color = Color(0xFF64748B),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (item.progressStatus != GameProgressStatus.NONE) {
            ProgressStatusBadge(status = item.progressStatus, compact = true)
            Spacer(modifier = Modifier.width(6.dp))
        }

        Text(
            text = "[${item.launchCount.toString().padStart(2, '0')}]",
            color = if (isSelected) hudCyan else hudGreen.copy(alpha = 0.85f),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
