package com.arcadehub.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.BuildConfig
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.LayoutStyle
import com.arcadehub.app.data.PerformanceProfile
import com.arcadehub.app.data.ThemeMode
import com.arcadehub.app.ui.components.GamingTelemetryBar
import com.arcadehub.app.ui.layouts.AppIconImage
import com.arcadehub.app.ui.layouts.BentoDashboardLayout
import com.arcadehub.app.ui.layouts.CachedIconAsset
import com.arcadehub.app.ui.layouts.CyberpunkHudLayout
import com.arcadehub.app.ui.layouts.PhysicalShelfLayout
import com.arcadehub.app.ui.layouts.SwitchConsoleLayout
import com.arcadehub.app.ui.layouts.buildIconAsset
import com.arcadehub.app.updater.UpdateCheckResult
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeHubApp(viewModel: ArcadeHubViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Estado inmediato en memoria para cambio instantáneo entre los 4 diseños sin lag
    var instantLayoutStyle by remember { mutableStateOf(state.preferences.layoutStyle) }
    LaunchedEffect(state.preferences.layoutStyle) {
        instantLayoutStyle = state.preferences.layoutStyle
    }

    // Actualización de telemetría real en vivo cada 2 segundos
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.refreshTelemetry()
            delay(2000L)
        }
    }

    var showStylePicker by remember { mutableStateOf(false) }
    var showAddGameDialog by remember { mutableStateOf(false) }
    var showProfilesDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    val availableUpdate = state.updateCheckResult as? UpdateCheckResult.Available

    // Caché en memoria de íconos + color dominante
    val iconCache = remember { mutableMapOf<String, CachedIconAsset>() }
    fun getCachedIcon(item: InstalledAppItem): CachedIconAsset? {
        iconCache[item.packageName]?.let { return it }
        val drawable = item.icon ?: return null
        val asset = buildIconAsset(drawable)
        iconCache[item.packageName] = asset
        return asset
    }

    val libraryGames = remember(state.allApps) {
        state.allApps.filter { it.isInLibrary }
    }

    val filteredGames = remember(
        libraryGames,
        state.searchQuery,
        state.favoritesOnly,
        state.selectedCategory
    ) {
        val q = state.searchQuery.trim().lowercase()
        libraryGames.filter { app ->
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
    val isCyber = instantLayoutStyle == LayoutStyle.CYBERPUNK_HUD

    val topBarContainerColor = when {
        isCyber -> Color(0xFF000000)
        instantLayoutStyle == LayoutStyle.PHYSICAL_SHELF -> {
            if (isDark) Color(0xFF14110F) else Color(0xFFDCD8D2)
        }
        else -> MaterialTheme.colorScheme.background
    }
    val topBarContentColor = if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.onBackground

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = if (isCyber) Color.Black else MaterialTheme.colorScheme.background,
        topBar = {
            // Cabecera limpia: solo título "Arcade Hub" + Cambiar Diseño + Tema + Recargar (sin subtítulo ni PDF)
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = topBarContainerColor,
                    titleContentColor = topBarContentColor,
                    actionIconContentColor = topBarContentColor
                ),
                title = {
                    Text(
                        text = if (isCyber) "ARCADE HUB" else "Arcade Hub",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default
                    )
                },
                actions = {
                    IconButton(onClick = {
                        showUpdateDialog = true
                        viewModel.checkForUpdates(silent = false)
                    }) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "Buscar actualizaciones",
                            tint = if (availableUpdate != null) Color(0xFF00E5FF) else topBarContentColor
                        )
                    }
                    IconButton(onClick = { showStylePicker = true }) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Cambiar diseño"
                        )
                    }
                    IconButton(onClick = { viewModel.cycleThemeMode() }) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Cambiar tema"
                        )
                    }
                    IconButton(onClick = { viewModel.reloadInstalledApps() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Recargar"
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
            // Banner visible cuando existe una versión más nueva en GitHub Releases
            if (availableUpdate != null && !state.updateBannerDismissed) {
                UpdateAvailableBanner(
                    tagName = availableUpdate.release.tagName,
                    downloadUrl = availableUpdate.release.downloadUrl,
                    downloadProgress = state.downloadProgress,
                    onUpdateNow = {
                        val url = availableUpdate.release.downloadUrl
                        if (url != null) {
                            viewModel.downloadAndInstallUpdate(url)
                        } else {
                            showUpdateDialog = true
                        }
                    },
                    onOpenDetails = { showUpdateDialog = true },
                    onDismiss = viewModel::dismissUpdateBanner
                )
            }

            // Barra compacta de telemetría en vivo estilo Samsung Gaming Hub
            GamingTelemetryBar(
                snapshot = state.telemetry,
                activeProfile = state.preferences.defaultProfile,
                gameTurboEnabled = state.preferences.gameTurboEnabled,
                isBoosting = state.isBoostingRam,
                isCyberStyle = isCyber,
                onBoostRam = viewModel::boostRamNow,
                onSelectProfile = viewModel::setDefaultProfile,
                onOpenGameProfiles = { showProfilesDialog = true },
                onToggleGameTurbo = viewModel::setGameTurboEnabled
            )

            // Barra de acciones rápidas (en Estantería vive en su dock flotante inferior)
            if (instantLayoutStyle != LayoutStyle.PHYSICAL_SHELF) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.favoritesOnly,
                        onClick = viewModel::toggleFavoritesOnly,
                        leadingIcon = if (state.favoritesOnly) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = "Favoritos",
                                fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default
                            )
                        }
                    )

                    Button(
                        onClick = { showAddGameDialog = true },
                        shape = RoundedCornerShape(if (isCyber) 4.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Agregar juego",
                            maxLines = 1,
                            fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default
                        )
                    }
                }
            }

            // Contenido principal según el diseño seleccionado
            if (filteredGames.isEmpty() && instantLayoutStyle != LayoutStyle.PHYSICAL_SHELF) {
                EmptyLibraryState(
                    onAddGame = { showAddGameDialog = true },
                    isCyber = isCyber
                )
            } else {
                when (instantLayoutStyle) {
                    LayoutStyle.SWITCH_CONSOLE -> {
                        SwitchConsoleLayout(
                            games = filteredGames,
                            getIconAsset = ::getCachedIcon,
                            onLaunch = { viewModel.launchApp(it.packageName) }
                        )
                    }
                    LayoutStyle.CYBERPUNK_HUD -> {
                        CyberpunkHudLayout(
                            games = filteredGames,
                            getIconAsset = ::getCachedIcon,
                            onLaunch = { viewModel.launchApp(it.packageName) }
                        )
                    }
                    LayoutStyle.BENTO_DASHBOARD -> {
                        BentoDashboardLayout(
                            games = filteredGames,
                            getIconAsset = ::getCachedIcon,
                            onLaunch = { viewModel.launchApp(it.packageName) }
                        )
                    }
                    LayoutStyle.PHYSICAL_SHELF -> {
                        PhysicalShelfLayout(
                            games = filteredGames,
                            favoritesOnly = state.favoritesOnly,
                            isDark = isDark,
                            getIconAsset = ::getCachedIcon,
                            onLaunch = { viewModel.launchApp(it.packageName) },
                            onSelectAll = { viewModel.setFavoritesOnly(false) },
                            onSelectFavorites = { viewModel.setFavoritesOnly(true) },
                            onAddGame = { showAddGameDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showStylePicker) {
        LayoutStylePickerDialog(
            currentStyle = instantLayoutStyle,
            onSelect = { style ->
                instantLayoutStyle = style
                viewModel.setLayoutStyle(style)
                showStylePicker = false
            },
            onDismiss = { showStylePicker = false }
        )
    }

    if (showProfilesDialog) {
        GameProfilesDialog(
            games = libraryGames,
            getIconAsset = ::getCachedIcon,
            onSetProfile = { pkg, profile -> viewModel.setGameProfile(pkg, profile) },
            onDismiss = { showProfilesDialog = false }
        )
    }

    if (showAddGameDialog) {
        AddGamePickerDialog(
            allApps = state.allApps,
            getIconAsset = ::getCachedIcon,
            onToggleInclude = { pkg, include -> viewModel.setPackageInLibrary(pkg, include) },
            onDismiss = { showAddGameDialog = false }
        )
    }

    if (showUpdateDialog) {
        UpdateDialog(
            isChecking = state.isCheckingUpdate,
            result = state.updateCheckResult,
            downloadProgress = state.downloadProgress,
            onCheckAgain = { viewModel.checkForUpdates(silent = false) },
            onDownloadAndInstall = { url -> viewModel.downloadAndInstallUpdate(url) },
            onDismiss = { showUpdateDialog = false }
        )
    }
}

@Composable
private fun UpdateAvailableBanner(
    tagName: String,
    downloadUrl: String?,
    downloadProgress: Float?,
    onUpdateNow: () -> Unit,
    onOpenDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clickable(onClick = onOpenDetails),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E2233),
        border = BorderStroke(1.dp, Color(0xFF00E5FF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Nueva versión $tagName",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Actual: v${BuildConfig.APP_VERSION_NAME}",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (downloadProgress == null) {
                        Button(
                            onClick = onUpdateNow,
                            enabled = downloadUrl != null,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Actualizar ahora", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Luego", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                    }
                }
            }

            if (downloadProgress != null) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF00E5FF)
                )
            }
        }
    }
}

@Composable
private fun UpdateDialog(
    isChecking: Boolean,
    result: UpdateCheckResult?,
    downloadProgress: Float?,
    onCheckAgain: () -> Unit,
    onDownloadAndInstall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Actualizaciones", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Versión instalada: v${BuildConfig.APP_VERSION_NAME} (build ${BuildConfig.APP_VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isChecking) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Consultando GitHub Releases...",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    when (result) {
                        is UpdateCheckResult.Available -> {
                            Text(
                                text = "Disponible: ${result.release.tagName}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = result.release.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis
                            )
                            val url = result.release.downloadUrl
                            if (downloadProgress != null) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Descargando APK... ${(downloadProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            } else if (url == null) {
                                Text(
                                    text = "La release no tiene un archivo APK en assets[0].",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        is UpdateCheckResult.UpToDate -> {
                            Text("Estás al día con la última versión (${result.latestTag}).")
                        }
                        is UpdateCheckResult.Error -> {
                            Text(
                                text = result.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        null -> {
                            Text(
                                text = "Presioná \"Buscar\" para comprobar nuevas versiones.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val available = result as? UpdateCheckResult.Available
            val url = available?.release?.downloadUrl
            if (available != null && url != null && downloadProgress == null) {
                Button(onClick = { onDownloadAndInstall(url) }) {
                    Text("Actualizar ahora")
                }
            } else {
                Button(onClick = onCheckAgain, enabled = !isChecking && downloadProgress == null) {
                    Text("Buscar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun EmptyLibraryState(
    onAddGame: () -> Unit,
    isCyber: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Tu biblioteca está vacía",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default,
                color = if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tocá \"+ Agregar juego\" para elegir manualmente tus apps y juegos instalados.",
                style = MaterialTheme.typography.bodySmall,
                color = if (isCyber) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(onClick = onAddGame) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Agregar juego")
            }
        }
    }
}

@Composable
private fun GameProfilesDialog(
    games: List<InstalledAppItem>,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onSetProfile: (String, PerformanceProfile) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Perfiles por juego", fontWeight = FontWeight.Bold) },
        text = {
            if (games.isEmpty()) {
                Text(
                    "Agregá juegos a tu biblioteca para asignarles un perfil de rendimiento individual.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(games, key = { it.packageName }) { app ->
                        val asset = getIconAsset(app)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppIconImage(
                                    label = app.label,
                                    iconAsset = asset,
                                    fallbackFontSize = 12.sp,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PerformanceProfile.entries.forEach { profile ->
                                    val selected = app.performanceProfile == profile
                                    val color = when (profile) {
                                        PerformanceProfile.BATTERY_SAVER -> Color(0xFF10B981)
                                        PerformanceProfile.BALANCED -> Color(0xFF3B82F6)
                                        PerformanceProfile.TURBO -> Color(0xFFF97316)
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSetProfile(app.packageName, profile) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) color.copy(alpha = 0.22f) else Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Text(
                                            text = profile.shortLabel,
                                            textAlign = TextAlign.Center,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )
                                    }
                                }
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

@Composable
private fun LayoutStylePickerDialog(
    currentStyle: LayoutStyle,
    onSelect: (LayoutStyle) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegir diseño visual", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LayoutStyle.entries.forEach { style ->
                    val selected = style == currentStyle
                    val accent = when (style) {
                        LayoutStyle.SWITCH_CONSOLE -> Color(0xFFE11D48)
                        LayoutStyle.CYBERPUNK_HUD -> Color(0xFF00F0FF)
                        LayoutStyle.BENTO_DASHBOARD -> Color(0xFF10B981)
                        LayoutStyle.PHYSICAL_SHELF -> Color(0xFFD97706)
                    }
                    val icon: ImageVector = when (style) {
                        LayoutStyle.SWITCH_CONSOLE -> Icons.Default.ViewCarousel
                        LayoutStyle.CYBERPUNK_HUD -> Icons.Default.Terminal
                        LayoutStyle.BENTO_DASHBOARD -> Icons.Default.AutoAwesomeMosaic
                        LayoutStyle.PHYSICAL_SHELF -> Icons.Default.Layers
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(style) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) accent else Color.Transparent
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = style.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }

                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Seleccionado",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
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
                        val asset = getIconAsset(app)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleInclude(app.packageName, !app.isInLibrary) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.isInLibrary,
                                onCheckedChange = { checked -> onToggleInclude(app.packageName, checked) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AppIconImage(
                                label = app.label,
                                iconAsset = asset,
                                fallbackFontSize = 13.sp,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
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
