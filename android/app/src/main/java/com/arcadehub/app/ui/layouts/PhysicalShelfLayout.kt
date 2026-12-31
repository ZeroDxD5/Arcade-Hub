package com.arcadehub.app.ui.layouts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.data.GameProgressStatus
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.ui.components.ProgressStatusBadge

/**
 * DISEÑO 4: ESTANTERÍA DE CAJAS FÍSICAS (Estilo Colección Retro / Emuladores)
 * - Repisas visibles de madera oscura o metal donde apoyan cajas verticales (3:4).
 * - Se adapta automáticamente a 5 columnas en horizontal y 3 columnas en vertical.
 * - Soporta carátulas personalizadas a caja completa y long-press contextual.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhysicalShelfLayout(
    games: List<InstalledAppItem>,
    favoritesOnly: Boolean,
    isDark: Boolean,
    isLandscape: Boolean = false,
    hasCustomBackdrop: Boolean = false,
    headerContent: (@Composable () -> Unit)? = null,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onLaunch: (InstalledAppItem) -> Unit,
    onLongPress: (InstalledAppItem) -> Unit = {},
    onSelectAll: () -> Unit,
    onSelectFavorites: () -> Unit,
    onAddGame: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val columns = if (isLandscape) 5 else 3
    val rows = remember(games, columns) { games.chunked(columns) }
    val rawWallColor = if (isDark) Color(0xFF14110F) else Color(0xFFDCD8D2)
    val wallColor = if (hasCustomBackdrop) rawWallColor.copy(alpha = 0.36f) else rawWallColor
    val shelfTopColor = if (isDark) Color(0xFF473326) else Color(0xFF9EA5B0)
    val shelfFrontColor = if (isDark) Color(0xFF2B1D15) else Color(0xFF6B7280)
    val shelfHighlight = if (isDark) Color(0xFF6C4F3B) else Color(0xFFC5CBD4)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallColor)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp)
        ) {
            if (headerContent != null) {
                item(key = "shelf_header") {
                    headerContent()
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            items(rows) { shelfItems ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        shelfItems.forEach { item ->
                            PhysicalGameBox(
                                item = item,
                                iconAsset = getIconAsset(item),
                                hasCustomCover = !item.customCoverPath.isNullOrBlank(),
                                onClick = { onLaunch(item) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPress(item)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - shelfItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(shelfTopColor, shelfHighlight)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .shadow(10.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(shelfFrontColor, Color.Black.copy(alpha = 0.65f))
                                )
                            )
                    )

                    Spacer(modifier = Modifier.height(22.dp))
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            shape = RoundedCornerShape(28.dp),
            color = if (isDark) Color(0xFF1F1B19).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f),
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockActionPill(
                    label = "Todos",
                    selected = !favoritesOnly,
                    onClick = onSelectAll
                )
                DockActionPill(
                    label = "Favoritos",
                    selected = favoritesOnly,
                    showStar = true,
                    onClick = onSelectFavorites
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF00B8D4),
                    modifier = Modifier.clickable(onClick = onAddGame)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Agregar",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhysicalGameBox(
    item: InstalledAppItem,
    iconAsset: CachedIconAsset?,
    hasCustomCover: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = iconAsset?.accent ?: Color(0xFF3B82F6)

    Box(
        modifier = modifier
            .aspectRatio(0.75f)
            .shadow(10.dp, RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
            .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 6.dp, bottomEnd = 6.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                accent.copy(alpha = 0.65f),
                                Color.White.copy(alpha = 0.25f)
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.85f),
                                accent.copy(alpha = 0.35f),
                                Color(0xFF0D0F14)
                            )
                        )
                    )
            ) {
                AppIconImage(
                    label = item.label,
                    iconAsset = iconAsset,
                    fallbackFontSize = 18.sp,
                    modifier = if (hasCustomCover) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 14.dp)
                            .size(52.dp)
                            .shadow(8.dp, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.66f))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.label,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        lineHeight = 11.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.formattedPlayStats(),
                        color = Color(0xFFCBD5E1),
                        fontSize = 7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.progressStatus != GameProgressStatus.NONE) {
                    ProgressStatusBadge(
                        status = item.progressStatus,
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 5.dp, start = 4.dp)
                    )
                }

                if (item.isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 5.dp, end = 5.dp)
                            .size(13.dp)
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val glossPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width * 0.65f, 0f)
                        lineTo(size.width * 0.15f, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(
                        path = glossPath,
                        color = Color.White.copy(alpha = 0.11f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.28f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.5f
                    )
                }
            }
        }
    }
}

@Composable
private fun DockActionPill(
    label: String,
    selected: Boolean,
    showStar: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showStar) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = if (selected) Color.White else Color(0xFFF59E0B),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp
            )
        }
    }
}
