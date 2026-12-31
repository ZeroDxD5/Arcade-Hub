package com.arcadehub.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.LibraryViewMode
import com.arcadehub.app.data.ThemeMode
import kotlin.math.absoluteValue

private data class CachedIconAsset(
    val bitmap: ImageBitmap,
    val accent: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeHubApp(viewModel: ArcadeHubViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Estado local inmediato para cambio de vista sin lag
    var instantViewMode by remember { mutableStateOf(state.preferences.viewMode) }
    LaunchedEffect(state.preferences.viewMode) {
        instantViewMode = state.preferences.viewMode
    }

    var showAddGameDialog by remember { mutableStateOf(false) }

    // Caché en memoria de íconos y colores dominantes para evitar recomposiciones pesadas
    val iconCache = remember { mutableMapOf<String, CachedIconAsset>() }
    fun getCachedIcon(item: InstalledAppItem): CachedIconAsset? {
        iconCache[item.packageName]?.let { return it }
        val drawable = item.icon ?: return null
        val asset = buildIconAsset(drawable)
        iconCache[item.packageName] = asset
        return asset
    }

    val filteredGames = remember(
        state.allApps,
        state.searchQuery,
        state.favoritesOnly,
        state.selectedCategory
    ) {
        val q = state.searchQuery.trim().lowercase()
        state.allApps.filter { app ->
            if (!app.isInLibrary) return@filter false
            if (state.favoritesOnly && !app.isFavorite) return@filter false
            if (state.selectedCategory != null && app.category != state.selectedCategory) return@filter false
            if (q.isNotEmpty() &&
                !app.label.lowercase().contains(q) &&
                !app.packageName.lowercase().contains(q)
            ) return@filter false
            true
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val isDark = state.preferences.themeMode == ThemeMode.DARK

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            // Cabecera limpia: solo título protagonista + tema + recargar (sin subtítulo ni PDF)
            TopAppBar(
                title = {
                    Text(
                        text = "Arcade Hub",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.cycleThemeMode() }) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Cambiar tema"
                        )
                    }
                    IconButton(onClick = { viewModel.reloadInstalledApps() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Recargar juegos"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Barra de búsqueda y acciones rápidas
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Buscar en tu biblioteca...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = state.favoritesOnly,
                            onClick = viewModel::toggleFavoritesOnly,
                            label = { Text("Favoritos") }
                        )

                        // Botón de cambio de vista instantáneo al lado de Favoritos
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                val next = if (instantViewMode == LibraryViewMode.GRID) {
                                    LibraryViewMode.CAROUSEL
                                } else {
                                    LibraryViewMode.GRID
                                }
                                instantViewMode = next
                                viewModel.setViewMode(next)
                            }
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (instantViewMode == LibraryViewMode.GRID) {
                                        Icons.Default.ViewCarousel
                                    } else {
                                        Icons.Default.GridView
                                    },
                                    contentDescription = "Cambiar vista instantáneamente",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Reemplazo de "Solo juegos" por botón destacado "+ Agregar juego"
                    Button(
                        onClick = { showAddGameDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Agregar juego", maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredGames.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Tu biblioteca está vacía",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Tocá \"+ Agregar juego\" para elegir manualmente tus apps y juegos instalados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (instantViewMode == LibraryViewMode.CAROUSEL) {
                ConsoleCarouselView(
                    games = filteredGames,
                    getIconAsset = ::getCachedIcon,
                    onLaunch = { viewModel.launchApp(it.packageName) },
                    onToggleFavorite = { viewModel.toggleFavorite(it.packageName) }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)
                ) {
                    items(filteredGames, key = { it.packageName }) { item ->
                        ConsolePosterCard(
                            item = item,
                            iconAsset = getCachedIcon(item),
                            onLaunch = { viewModel.launchApp(item.packageName) },
                            onToggleFavorite = { viewModel.toggleFavorite(item.packageName) }
                        )
                    }
                }
            }
        }
    }

    if (showAddGameDialog) {
        AddGamePickerDialog(
            allApps = state.allApps,
            getIconAsset = ::getCachedIcon,
            onToggleInclude = { pkg, include -> viewModel.setPackageInLibrary(pkg, include) },
            onDismiss = { showAddGameDialog = false }
        )
    }
}

@Composable
private fun ConsolePosterCard(
    item: InstalledAppItem,
    iconAsset: CachedIconAsset?,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val accent = iconAsset?.accent ?: MaterialTheme.colorScheme.primary
    val surfaceBg = MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.84f)
            .clickable(onClick = onLaunch),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.48f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.34f),
                            surfaceBg,
                            surfaceBg
                        )
                    )
                )
                .padding(14.dp)
        ) {
            // Badge discreto de veces jugado + favorito
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.38f)
                ) {
                    Text(
                        text = "${item.launchCount}x",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = if (item.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Ícono centrado en alta calidad
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .align(Alignment.Center)
                    .shadow(14.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (iconAsset != null) {
                    Image(
                        bitmap = iconAsset.bitmap,
                        contentDescription = item.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = item.label.take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                }
            }

            // Título y categoría al pie de la carátula
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ConsoleCarouselView(
    games: List<InstalledAppItem>,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onLaunch: (InstalledAppItem) -> Unit,
    onToggleFavorite: (InstalledAppItem) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { games.size })
    val activeGame = games.getOrNull(pagerState.currentPage) ?: return
    val activeAsset = getIconAsset(activeGame)
    val accent = activeAsset?.accent ?: MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize()) {
        // Fondo difuminado dinámico según el juego enfocado
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.42f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )
        if (activeAsset != null) {
            Image(
                bitmap = activeAsset.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(48.dp)
                    .graphicsLayer { alpha = 0.24f }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 56.dp),
                pageSpacing = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val item = games[page]
                val asset = getIconAsset(item)
                val pageOffset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    ).absoluteValue
                val scale = lerp(0.84f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
                val alpha = lerp(0.58f, 1f, 1f - pageOffset.coerceIn(0f, 1f))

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
                        iconAsset = asset,
                        onLaunch = { onLaunch(item) },
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = activeGame.label,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activeGame.category.label} · ${activeGame.launchCount} partidas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onLaunch(activeGame) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "JUGAR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AddGamePickerDialog(
    allApps: List<InstalledAppItem>,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onToggleInclude: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        val q = query.trim().lowercase()
        allApps.filter {
            q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar juego", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Buscar app instalada...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val asset = getCachedDrawableQuick(getIconAsset, app)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleInclude(app.packageName, !app.isInLibrary) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.isInLibrary,
                                onCheckedChange = { checked -> onToggleInclude(app.packageName, checked) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (asset != null) {
                                    Image(
                                        bitmap = asset.bitmap,
                                        contentDescription = app.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Listo") }
        }
    )
}

private fun getCachedDrawableQuick(
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    app: InstalledAppItem
): CachedIconAsset? = getIconAsset(app)

private fun buildIconAsset(drawable: Drawable): CachedIconAsset {
    val size = 192
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)

    // Muestreo rápido para obtener color dominante del ícono sin dependencias pesadas
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0L
    val step = 12
    for (x in step until size step step) {
        for (y in step until size step step) {
            val pixel = bmp.getPixel(x, y)
            val a = (pixel ushr 24) and 0xFF
            if (a > 128) {
                rSum += (pixel shr 16) and 0xFF
                gSum += (pixel shr 8) and 0xFF
                bSum += pixel and 0xFF
                count++
            }
        }
    }
    val accent = if (count > 0) {
        Color(
            red = (rSum / count).toInt(),
            green = (gSum / count).toInt(),
            blue = (bSum / count).toInt()
        )
    } else {
        Color(0xFF3B82F6)
    }

    return CachedIconAsset(bitmap = bmp.asImageBitmap(), accent = accent)
}
