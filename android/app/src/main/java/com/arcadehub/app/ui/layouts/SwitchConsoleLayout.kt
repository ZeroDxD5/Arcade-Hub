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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.arcadehub.app.data.GameProgressStatus
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.ui.components.ProgressStatusBadge
import kotlin.math.absoluteValue

/**
 * DISEÑO 1: CONSOLA HORIZONTAL (Estilo Nintendo Switch / Steam Deck)
 * - En vertical: carrusel gigante centrado + título y botón JUGAR.
 * - En horizontal: pantalla 100% desplazable con cabecera integrada, héroe compacto y cuadrícula de 5 columnas.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwitchConsoleLayout(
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
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                headerContent()
            }
        }
        return
    }

    val haptics = LocalHapticFeedback.current
    val pagerState = rememberPagerState(
        initialPage = focusedIndex.coerceIn(0, games.lastIndex),
        pageCount = { games.size }
    )

    LaunchedEffect(focusedIndex, games.size) {
        val target = focusedIndex.coerceIn(0, games.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onFocusedIndexChanged(pagerState.currentPage)
    }

    val safePage = pagerState.currentPage.coerceIn(0, games.lastIndex)
    val activeGame = games[safePage]
    val activeAsset = getIconAsset(activeGame)
    val dominant = activeAsset?.accent ?: Color(0xFF00E5FF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (hasCustomBackdrop) {
                        listOf(
                            dominant.copy(alpha = 0.24f),
                            dominant.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.35f)
                        )
                    } else {
                        listOf(
                            dominant.copy(alpha = 0.56f),
                            dominant.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.background
                        )
                    }
                )
            )
    ) {
        if (isLandscape) {
            val gridRows = remember(games) { games.chunked(5) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                headerContent?.invoke()

                // Hero horizontal compacto (carrusel + info + JUGAR)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 46.dp),
                        pageSpacing = 16.dp,
                        modifier = Modifier
                            .weight(1.1f)
                            .height(224.dp)
                    ) { page ->
                        val item = games[page]
                        val asset = getIconAsset(item)
                        val accent = asset?.accent ?: Color(0xFF3B82F6)
                        val pageOffset = (
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            ).absoluteValue
                        val scale = lerp(0.76f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                        val alpha = lerp(0.55f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ConsolePosterCard(
                                item = item,
                                asset = asset,
                                accent = accent,
                                isFocused = pageOffset < 0.25f,
                                hasCustomCover = !item.customCoverPath.isNullOrBlank(),
                                onClick = { onLaunch(item) },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPress(item)
                                },
                                modifier = Modifier
                                    .size(198.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(0.9f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = activeGame.label,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activeGame.formattedPlayStats(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onLaunch(activeGame) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = dominant,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "JUGAR",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }

                // Cuadrícula rápida de 5 columnas aprovechando todo el ancho horizontal
                Text(
                    text = "Biblioteca completa (${games.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    gridRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                val asset = getIconAsset(item)
                                val accent = asset?.accent ?: Color(0xFF3B82F6)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.9f)
                                        .combinedClickable(
                                            onClick = { onLaunch(item) },
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onLongPress(item)
                                            }
                                        ),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                    color = accent.copy(alpha = 0.16f)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            AppIconImage(
                                                label = item.label,
                                                iconAsset = asset,
                                                fallbackFontSize = 18.sp,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = item.label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        if (item.progressStatus != GameProgressStatus.NONE) {
                                            ProgressStatusBadge(
                                                status = item.progressStatus,
                                                compact = true,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(5 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 52.dp),
                    pageSpacing = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    val item = games[page]
                    val asset = getIconAsset(item)
                    val accent = asset?.accent ?: Color(0xFF3B82F6)
                    val pageOffset = (
                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue
                    val scale = lerp(0.76f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                    val alpha = lerp(0.55f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ConsolePosterCard(
                            item = item,
                            asset = asset,
                            accent = accent,
                            isFocused = pageOffset < 0.25f,
                            hasCustomCover = !item.customCoverPath.isNullOrBlank(),
                            onClick = { onLaunch(item) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress(item)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = activeGame.label,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeGame.formattedPlayStats(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = { onLaunch(activeGame) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = dominant,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "JUGAR",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsolePosterCard(
    item: InstalledAppItem,
    asset: CachedIconAsset?,
    accent: Color,
    isFocused: Boolean,
    hasCustomCover: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isFocused) 24.dp else 6.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = accent,
                spotColor = accent
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(
            width = if (isFocused) 4.dp else 1.5.dp,
            color = if (isFocused) Color.White else accent.copy(alpha = 0.45f)
        ),
        color = accent.copy(alpha = 0.22f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.55f),
                            Color(0xFF0A0D18)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            AppIconImage(
                label = item.label,
                iconAsset = asset,
                fallbackFontSize = 48.sp,
                modifier = if (hasCustomCover) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize(0.72f)
                        .clip(RoundedCornerShape(26.dp))
                }
            )
            if (item.progressStatus != GameProgressStatus.NONE) {
                ProgressStatusBadge(
                    status = item.progressStatus,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
            }
        }
    }
}
