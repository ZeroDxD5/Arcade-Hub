package com.arcadehub.app.ui.layouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.arcadehub.app.data.InstalledAppItem
import kotlin.math.absoluteValue

/**
 * DISEÑO 1: CONSOLA HORIZONTAL (Estilo Nintendo Switch)
 * - Un único carrusel horizontal gigante de tarjetas cuadradas grandes.
 * - El juego seleccionado se agranda y tiñe todo el fondo con su color dominante.
 * - Debajo únicamente el título gigante y un botón enorme "JUGAR". Sin listas ni cuadrículas.
 */
@Composable
fun SwitchConsoleLayout(
    games: List<InstalledAppItem>,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onLaunch: (InstalledAppItem) -> Unit
) {
    if (games.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { games.size })
    val safePage = pagerState.currentPage.coerceIn(0, games.lastIndex)
    val activeGame = games[safePage]
    val activeAsset = getIconAsset(activeGame)
    val dominant = activeAsset?.accent ?: Color(0xFF00E5FF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        dominant.copy(alpha = 0.62f),
                        dominant.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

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
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(
                                elevation = if (pageOffset < 0.2f) 24.dp else 6.dp,
                                shape = RoundedCornerShape(28.dp),
                                ambientColor = accent,
                                spotColor = accent
                            )
                            .clickable { onLaunch(item) },
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(
                            width = if (pageOffset < 0.25f) 4.dp else 1.5.dp,
                            color = if (pageOffset < 0.25f) Color.White else accent.copy(alpha = 0.45f)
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
                                modifier = Modifier
                                    .fillMaxSize(0.72f)
                                    .clip(RoundedCornerShape(26.dp))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = activeGame.label,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onLaunch(activeGame) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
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
