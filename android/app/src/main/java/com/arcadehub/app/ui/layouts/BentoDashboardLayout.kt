package com.arcadehub.app.ui.layouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.data.GameProgressStatus
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.ui.components.ProgressStatusBadge

/**
 * DISEÑO 3: PANEL BENTO / DASHBOARD ASIMÉTRICO (Estilo Xbox / Steam Big Picture)
 * - En horizontal: incluye headerContent dentro del scroll vertical y muestra la colección en 4 columnas.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BentoDashboardLayout(
    games: List<InstalledAppItem>,
    isLandscape: Boolean = false,
    headerContent: (@Composable () -> Unit)? = null,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onLaunch: (InstalledAppItem) -> Unit,
    onLongPress: (InstalledAppItem) -> Unit = {}
) {
    if (games.isEmpty()) {
        if (headerContent != null) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                headerContent()
            }
        }
        return
    }

    val haptics = LocalHapticFeedback.current
    val lastPlayed = games.maxByOrNull { it.lastLaunchedMillis ?: 0L } ?: games.first()
    val mostPlayed = games
        .filter { it.packageName != lastPlayed.packageName }
        .sortedByDescending { it.launchCount }
        .take(2)
    val usedPackages = buildSet {
        add(lastPlayed.packageName)
        mostPlayed.forEach { add(it.packageName) }
    }
    val collection = games.filterNot { it.packageName in usedPackages }
    val rowItems = if (collection.isNotEmpty()) collection else games
    val landscapeRows = remember(rowItems) { rowItems.chunked(4) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        headerContent?.invoke()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(if (isLandscape) 204.dp else 280.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val lastAsset = getIconAsset(lastPlayed)
            val lastAccent = lastAsset?.accent ?: MaterialTheme.colorScheme.primary
            Surface(
                modifier = Modifier
                    .weight(if (isLandscape) 1.55f else 1.32f)
                    .fillMaxHeight()
                    .combinedClickable(
                        onClick = { onLaunch(lastPlayed) },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPress(lastPlayed)
                        }
                    ),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, lastAccent.copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    lastAccent.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Text(
                        text = "ÚLTIMO JUGADO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(Color.Black.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    if (lastPlayed.progressStatus != GameProgressStatus.NONE) {
                        ProgressStatusBadge(
                            status = lastPlayed.progressStatus,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }

                    AppIconImage(
                        label = lastPlayed.label,
                        iconAsset = lastAsset,
                        fallbackFontSize = 36.sp,
                        modifier = Modifier
                            .size(if (isLandscape) 72.dp else 92.dp)
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(22.dp))
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = lastPlayed.label,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = lastAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = lastPlayed.formattedPlayStats(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                mostPlayed.forEachIndexed { idx, item ->
                    val asset = getIconAsset(item)
                    val accent = asset?.accent ?: MaterialTheme.colorScheme.primary
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .combinedClickable(
                                onClick = { onLaunch(item) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPress(item)
                                }
                            ),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
                        shadowElevation = 4.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.42f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "TOP #${idx + 1}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppIconImage(
                                    label = item.label,
                                    iconAsset = asset,
                                    fallbackFontSize = 18.sp,
                                    modifier = Modifier
                                        .size(if (isLandscape) 34.dp else 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.formattedPlayStats(),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (collection.isNotEmpty()) "Tu colección" else "Todos tus títulos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${rowItems.size} juegos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isLandscape) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    landscapeRows.forEach { itemsInRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsInRow.forEach { item ->
                                BentoSmallCard(
                                    item = item,
                                    asset = getIconAsset(item),
                                    onLaunch = { onLaunch(item) },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPress(item)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(132.dp)
                                )
                            }
                            repeat(4 - itemsInRow.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(rowItems, key = { it.packageName }) { item ->
                        BentoSmallCard(
                            item = item,
                            asset = getIconAsset(item),
                            onLaunch = { onLaunch(item) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress(item)
                            },
                            modifier = Modifier
                                .width(204.dp)
                                .height(144.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BentoSmallCard(
    item: InstalledAppItem,
    asset: CachedIconAsset?,
    onLaunch: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = asset?.accent ?: MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.combinedClickable(onClick = onLaunch, onLongClick = onLongClick),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        shadowElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.36f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(12.dp)
        ) {
            if (item.progressStatus != GameProgressStatus.NONE) {
                ProgressStatusBadge(
                    status = item.progressStatus,
                    compact = true,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            }
            if (item.isFavorite) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorito",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.TopEnd)
                )
            }
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppIconImage(
                    label = item.label,
                    iconAsset = asset,
                    fallbackFontSize = 18.sp,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.formattedPlayStats(),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
