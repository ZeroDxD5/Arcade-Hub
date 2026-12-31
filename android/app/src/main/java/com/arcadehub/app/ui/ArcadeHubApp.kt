package com.arcadehub.app.ui

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenLockLandscape
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.BuildConfig
import com.arcadehub.app.data.DEFAULT_CONSOLE_FOLDERS
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.LayoutStyle
import com.arcadehub.app.data.PerformanceProfile
import com.arcadehub.app.data.SortOrder
import com.arcadehub.app.data.ThemeMode
import com.arcadehub.app.stats.UsageStatsHelper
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
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val haptics = LocalHapticFeedback.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val snackbarHostState = remember { SnackbarHostState() }
    val rootFocusRequester = remember { FocusRequester() }
    val topBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // Estado inmediato en memoria para cambio instantáneo entre los 4 diseños sin lag
    var instantLayoutStyle by remember { mutableStateOf(state.preferences.layoutStyle) }
    LaunchedEffect(state.preferences.layoutStyle) {
        instantLayoutStyle = state.preferences.layoutStyle
    }

    // Actualización de telemetría real en vivo cada 2 segundos
    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
        while (true) {
            viewModel.refreshTelemetry()
            delay(2000L)
        }
    }

    var showStylePicker by remember { mutableStateOf(false) }
    var showAddGameDialog by remember { mutableStateOf(false) }
    var showProfilesDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var contextMenuPackage by remember { mutableStateOf<String?>(null) }
    var notesTargetPackage by remember { mutableStateOf<String?>(null) }
    var coverTargetPackage by remember { mutableStateOf<String?>(null) }
    var focusedGameIndex by remember { mutableIntStateOf(0) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        val targetPkg = coverTargetPackage
        coverTargetPackage = null
        if (uri != null && targetPkg != null) {
            viewModel.setCustomCover(targetPkg, uri)
        }
    }

    val availableUpdate = state.updateCheckResult as? UpdateCheckResult.Available

    // Caché en memoria de íconos/carátulas + color dominante
    val iconCache = remember { mutableMapOf<String, CachedIconAsset>() }
    fun getCachedIcon(item: InstalledAppItem): CachedIconAsset? {
        val cacheKey = "${item.packageName}|${item.customCoverPath.orEmpty()}"
        iconCache[cacheKey]?.let { return it }
        val asset = buildIconAsset(item.icon, item.customCoverPath) ?: return null
        iconCache[cacheKey] = asset
        return asset
    }

    val allFolders = remember(state.preferences.customFolders) {
        DEFAULT_CONSOLE_FOLDERS + state.preferences.customFolders.sorted()
    }

    val libraryGames = remember(state.allApps) {
        state.allApps.filter { it.isInLibrary }
    }

    val filteredGames = remember(
        libraryGames,
        state.searchQuery,
        state.favoritesOnly,
        state.selectedFolder,
        state.selectedCategory,
        state.preferences.sortOrder
    ) {
        val q = state.searchQuery.trim().lowercase()
        val matched = libraryGames.filter { app ->
            if (state.favoritesOnly && !app.isFavorite) return@filter false
            if (state.selectedFolder != "Todos" && state.selectedFolder !in app.folders) {
                return@filter false
            }
            if (state.selectedCategory != null && app.category != state.selectedCategory) return@filter false
            if (q.isNotEmpty() &&
                !app.label.lowercase().contains(q) &&
                !app.packageName.lowercase().contains(q)
            ) return@filter false
            true
        }
        when (state.preferences.sortOrder) {
            SortOrder.RECENT -> matched.sortedByDescending { it.lastLaunchedMillis ?: 0L }
            SortOrder.MOST_PLAYED -> matched.sortedWith(
                compareByDescending<InstalledAppItem> { it.totalMinutesPlayed }
                    .thenByDescending { it.launchCount }
            )
            SortOrder.ALPHABETICAL -> matched.sortedBy { it.label.lowercase() }
            SortOrder.FAVORITES_FIRST -> matched.sortedWith(
                compareByDescending<InstalledAppItem> { it.isFavorite }
                    .thenByDescending { it.launchCount }
                    .thenBy { it.label.lowercase() }
            )
        }
    }

    LaunchedEffect(filteredGames.size) {
        if (filteredGames.isEmpty()) {
            focusedGameIndex = 0
        } else if (focusedGameIndex > filteredGames.lastIndex) {
            focusedGameIndex = filteredGames.lastIndex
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

    val anyDialogOpen = showStylePicker || showAddGameDialog || showProfilesDialog ||
        showSettingsDialog || showNewFolderDialog || showUpdateDialog ||
        contextMenuPackage != null || notesTargetPackage != null

    // Bloque unificado de controles (en Landscape vive DENTRO del contenedor desplazable)
    val headerChrome: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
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

            GamingTelemetryBar(
                snapshot = state.telemetry,
                activeProfile = state.preferences.defaultProfile,
                autoBoostEnabled = state.preferences.autoBoostOnLaunch,
                gameTurboEnabled = state.preferences.gameTurboEnabled,
                isBoosting = state.isBoostingRam,
                isCyberStyle = isCyber,
                onBoostRam = viewModel::boostRamNow,
                onSelectProfile = viewModel::setDefaultProfile,
                onToggleAutoBoost = viewModel::setAutoBoostOnLaunch,
                onOpenGameProfiles = { showProfilesDialog = true },
                onToggleGameTurbo = viewModel::setGameTurboEnabled
            )

            // Controles rápidos de consola (Favoritos, Ordenamiento, Sonido, Rotación horizontal, Ajustes, + Agregar juego)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (instantLayoutStyle != LayoutStyle.PHYSICAL_SHELF) {
                        FilterChip(
                            selected = state.favoritesOnly,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleFavoritesOnly()
                            },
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
                                    fontSize = 12.sp,
                                    fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default
                                )
                            }
                        )
                    }

                    // Botón rápido de Ordenamiento inteligente
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = "Ordenar biblioteca",
                                tint = if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            SortOrder.entries.forEach { order ->
                                val selected = state.preferences.sortOrder == order
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = order.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (selected) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        viewModel.setSortOrder(order)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(onClick = viewModel::toggleSoundEffects) {
                        Icon(
                            imageVector = if (state.preferences.soundEffectsEnabled) {
                                Icons.Default.VolumeUp
                            } else {
                                Icons.Default.VolumeOff
                            },
                            contentDescription = "Sonidos de consola",
                            tint = if (state.preferences.soundEffectsEnabled) {
                                if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    IconButton(onClick = viewModel::toggleLandscapeLock) {
                        Icon(
                            imageVector = if (state.preferences.landscapeLocked) {
                                Icons.Default.ScreenLockLandscape
                            } else {
                                Icons.Default.ScreenRotation
                            },
                            contentDescription = "Bloqueo horizontal",
                            tint = if (state.preferences.landscapeLocked) {
                                if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes rápidos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (instantLayoutStyle != LayoutStyle.PHYSICAL_SHELF) {
                    Button(
                        onClick = { showAddGameDialog = true },
                        shape = RoundedCornerShape(if (isCyber) 4.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Agregar juego",
                            maxLines = 1,
                            fontSize = 12.sp,
                            fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default
                        )
                    }
                }
            }

            // Pestañas rápidas horizontales de carpetas / género + botón "+" para crear carpeta
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allFolders.forEach { folder ->
                    val selected = state.selectedFolder == folder
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectFolder(folder)
                        },
                        label = {
                            Text(
                                text = folder,
                                fontSize = 11.sp,
                                fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default
                            )
                        }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCyber) Color(0xFF0A1B26) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isCyber) Color(0x6600F0FF) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.clickable { showNewFolderDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = "Nueva carpeta",
                        tint = if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .size(18.dp)
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isLandscape) {
                        Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection)
                    } else {
                        Modifier
                    }
                )
                .focusRequester(rootFocusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (anyDialogOpen || event.type != KeyEventType.KeyDown || filteredGames.isEmpty()) {
                        return@onPreviewKeyEvent false
                    }
                    when (event.key) {
                        Key.DirectionRight, Key.DirectionDown -> {
                            focusedGameIndex = (focusedGameIndex + 1).coerceAtMost(filteredGames.lastIndex)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.playNavSound()
                            true
                        }
                        Key.DirectionLeft, Key.DirectionUp -> {
                            focusedGameIndex = (focusedGameIndex - 1).coerceAtLeast(0)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.playNavSound()
                            true
                        }
                        Key.ButtonA, Key.Enter, Key.DirectionCenter -> {
                            val selected = filteredGames.getOrNull(focusedGameIndex) ?: return@onPreviewKeyEvent false
                            viewModel.launchApp(selected.packageName)
                            true
                        }
                        Key.ButtonB -> {
                            if (state.favoritesOnly) {
                                viewModel.setFavoritesOnly(false)
                                true
                            } else if (state.selectedFolder != "Todos") {
                                viewModel.selectFolder("Todos")
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = if (isCyber) Color.Black else MaterialTheme.colorScheme.background,
            topBar = {
                // Cabecera limpia: solo título "Arcade Hub" + Actualizaciones + Diseño + Tema + Recargar (se oculta al deslizar en horizontal)
                TopAppBar(
                    scrollBehavior = if (isLandscape) topBarScrollBehavior else null,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarContainerColor,
                        scrolledContainerColor = topBarContainerColor,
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
                // En vertical mantenemos los controles fijos arriba; en horizontal se integran dentro del scroll
                if (!isLandscape) {
                    headerChrome()
                }

                if (filteredGames.isEmpty() && instantLayoutStyle != LayoutStyle.PHYSICAL_SHELF) {
                    if (isLandscape) {
                        headerChrome()
                    }
                    EmptyLibraryState(
                        onAddGame = { showAddGameDialog = true },
                        isCyber = isCyber
                    )
                } else {
                    val embeddedHeader: (@Composable () -> Unit)? = if (isLandscape) headerChrome else null
                    when (instantLayoutStyle) {
                        LayoutStyle.SWITCH_CONSOLE -> {
                            SwitchConsoleLayout(
                                games = filteredGames,
                                isLandscape = isLandscape,
                                focusedIndex = focusedGameIndex,
                                headerContent = embeddedHeader,
                                getIconAsset = ::getCachedIcon,
                                onLaunch = { viewModel.launchApp(it.packageName) },
                                onLongPress = { contextMenuPackage = it.packageName },
                                onFocusedIndexChanged = { focusedGameIndex = it }
                            )
                        }
                        LayoutStyle.CYBERPUNK_HUD -> {
                            CyberpunkHudLayout(
                                games = filteredGames,
                                isLandscape = isLandscape,
                                focusedIndex = focusedGameIndex,
                                headerContent = embeddedHeader,
                                getIconAsset = ::getCachedIcon,
                                onLaunch = { viewModel.launchApp(it.packageName) },
                                onLongPress = { contextMenuPackage = it.packageName },
                                onFocusedIndexChanged = { focusedGameIndex = it }
                            )
                        }
                        LayoutStyle.BENTO_DASHBOARD -> {
                            BentoDashboardLayout(
                                games = filteredGames,
                                isLandscape = isLandscape,
                                headerContent = embeddedHeader,
                                getIconAsset = ::getCachedIcon,
                                onLaunch = { viewModel.launchApp(it.packageName) },
                                onLongPress = { contextMenuPackage = it.packageName }
                            )
                        }
                        LayoutStyle.PHYSICAL_SHELF -> {
                            PhysicalShelfLayout(
                                games = filteredGames,
                                favoritesOnly = state.favoritesOnly,
                                isDark = isDark,
                                isLandscape = isLandscape,
                                headerContent = embeddedHeader,
                                getIconAsset = ::getCachedIcon,
                                onLaunch = { viewModel.launchApp(it.packageName) },
                                onLongPress = { contextMenuPackage = it.packageName },
                                onSelectAll = { viewModel.setFavoritesOnly(false) },
                                onSelectFavorites = { viewModel.setFavoritesOnly(true) },
                                onAddGame = { showAddGameDialog = true }
                            )
                        }
                    }
                }
            }
        }

        // HUD animado de "Optimizando..." cuando se activa Auto-Boost o Modo Turbo al lanzar
        AnimatedVisibility(
            visible = state.optimizingGameLabel != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(200))
        ) {
            OptimizingLaunchHud(
                gameLabel = state.optimizingGameLabel.orEmpty(),
                profileLabel = state.optimizingProfileLabel.orEmpty()
            )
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

    if (showNewFolderDialog) {
        CreateFolderDialog(
            onCreate = { name ->
                viewModel.createCustomFolder(name)
                showNewFolderDialog = false
            },
            onDismiss = { showNewFolderDialog = false }
        )
    }

    if (showSettingsDialog) {
        val hasUsageStats = remember(showSettingsDialog) {
            UsageStatsHelper.hasUsageStatsPermission(context)
        }
        QuickSettingsDialog(
            hasUsageStatsPermission = hasUsageStats,
            autoBoostEnabled = state.preferences.autoBoostOnLaunch,
            onToggleAutoBoost = viewModel::setAutoBoostOnLaunch,
            onSetAsHomeLauncher = { UsageStatsHelper.openHomeLauncherSettings(context) },
            onOpenUsageStatsPermission = { UsageStatsHelper.openUsageStatsSettings(context) },
            onOpenGameProfiles = {
                showSettingsDialog = false
                showProfilesDialog = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    val contextGame = contextMenuPackage?.let { pkg ->
        state.allApps.firstOrNull { it.packageName == pkg }
    }
    if (contextGame != null) {
        GameContextMenuDialog(
            game = contextGame,
            availableFolders = allFolders.filter { it != "Todos" },
            iconAsset = getCachedIcon(contextGame),
            onChangeCover = {
                coverTargetPackage = contextGame.packageName
                contextMenuPackage = null
                coverPickerLauncher.launch("image/*")
            },
            onRestoreIcon = {
                viewModel.clearCustomCover(contextGame.packageName)
            },
            onOpenNotes = {
                notesTargetPackage = contextGame.packageName
                contextMenuPackage = null
            },
            onOpenAppInfo = {
                UsageStatsHelper.openAppInfoSettings(context, contextGame.packageName)
            },
            onToggleFavorite = {
                viewModel.toggleFavorite(contextGame.packageName)
            },
            onToggleFolder = { folder ->
                viewModel.toggleGameFolder(contextGame.packageName, folder)
            },
            onSetProfile = { profile ->
                viewModel.setGameProfile(contextGame.packageName, profile)
            },
            onRemoveFromLibrary = {
                viewModel.setPackageInLibrary(contextGame.packageName, false)
                contextMenuPackage = null
            },
            onDismiss = { contextMenuPackage = null }
        )
    }

    val notesGame = notesTargetPackage?.let { pkg ->
        state.allApps.firstOrNull { it.packageName == pkg }
    }
    if (notesGame != null) {
        GameNotesDialog(
            gameLabel = notesGame.label,
            initialNote = notesGame.notes,
            onSave = { updated ->
                viewModel.setGameNote(notesGame.packageName, updated)
                notesTargetPackage = null
            },
            onDismiss = { notesTargetPackage = null }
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
private fun OptimizingLaunchHud(
    gameLabel: String,
    profileLabel: String
) {
    val transition = rememberInfiniteTransition(label = "optPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(420),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0A1222),
            border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
            shadowElevation = 18.dp,
            modifier = Modifier.padding(horizontal = 36.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RocketLaunch,
                    contentDescription = null,
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier
                        .size(40.dp)
                        .scale(pulse)
                )
                Text(
                    text = "Optimizando...",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "$gameLabel · Perfil $profileLabel",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(180.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF00E5FF),
                    trackColor = Color(0xFF1E293B)
                )
            }
        }
    }
}

@Composable
private fun GameNotesDialog(
    gameLabel: String,
    initialNote: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialNote) { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Notas / Trucos",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = gameLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp),
                    placeholder = {
                        Text("Ej: Resolución 2x en ARMSX2, combo especial, contraseña o ajuste recomendado...")
                    },
                    shape = RoundedCornerShape(12.dp)
                )
                Text(
                    text = "Se guarda 100% local en este dispositivo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CreateFolderDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var folderName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva carpeta", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = folderName,
                onValueChange = { folderName = it },
                singleLine = true,
                placeholder = { Text("Ej: Retro, Cooperativo, Carreras...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(folderName) },
                enabled = folderName.trim().isNotEmpty()
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun QuickSettingsDialog(
    hasUsageStatsPermission: Boolean,
    autoBoostEnabled: Boolean,
    onToggleAutoBoost: (Boolean) -> Unit,
    onSetAsHomeLauncher: () -> Unit,
    onOpenUsageStatsPermission: () -> Unit,
    onOpenGameProfiles: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes de consola", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.RocketLaunch,
                                contentDescription = null,
                                tint = if (autoBoostEnabled) Color(0xFF00E5FF) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text("Auto-Boost al abrir juego", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "Libera RAM y aplica perfil automáticamente.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = autoBoostEnabled,
                            onCheckedChange = onToggleAutoBoost
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSetAsHomeLauncher)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Establecer como Launcher principal", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "Usa Arcade Hub como pantalla de inicio.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenUsageStatsPermission)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = null,
                            tint = if (hasUsageStatsPermission) Color(0xFF10B981) else Color(0xFFF59E0B)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasUsageStatsPermission) {
                                    "Tiempo de uso real activo"
                                } else {
                                    "Activar tiempo de uso real"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Combina horas del sistema con tus inicios.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenGameProfiles,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Perfiles por juego")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Listo") }
        }
    )
}

@Composable
private fun GameContextMenuDialog(
    game: InstalledAppItem,
    availableFolders: List<String>,
    iconAsset: CachedIconAsset?,
    onChangeCover: () -> Unit,
    onRestoreIcon: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onSetProfile: (PerformanceProfile) -> Unit,
    onRemoveFromLibrary: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppIconImage(
                    label = game.label,
                    iconAsset = iconAsset,
                    fallbackFontSize = 14.sp,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = game.formattedPlayStats(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onChangeCover,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cambiar carátula", fontSize = 11.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onToggleFavorite,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (game.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = if (game.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Notas / Trucos + Info de la app (Android Settings)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenNotes,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Notas / Trucos", fontSize = 11.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenAppInfo,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Info de la app", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }

                if (game.notes.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenNotes)
                        ) {
                            Text(
                                text = game.notes,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                if (!game.customCoverPath.isNullOrBlank()) {
                    item {
                        TextButton(
                            onClick = onRestoreIcon,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar ícono original", fontSize = 12.sp)
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Perfil de rendimiento", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PerformanceProfile.entries.forEach { profile ->
                            val selected = game.performanceProfile == profile
                            val color = when (profile) {
                                PerformanceProfile.BATTERY_SAVER -> Color(0xFF10B981)
                                PerformanceProfile.BALANCED -> Color(0xFF3B82F6)
                                PerformanceProfile.TURBO -> Color(0xFFF97316)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetProfile(profile) },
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

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Carpetas / Géneros", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                items(availableFolders, key = { it }) { folder ->
                    val checked = folder in game.folders
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleFolder(folder) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleFolder(folder) }
                        )
                        Text(text = folder, fontSize = 13.sp)
                    }
                }

                item {
                    HorizontalDivider()
                    TextButton(
                        onClick = onRemoveFromLibrary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Quitar de Arcade Hub",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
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
                text = "Sin juegos en esta vista",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default,
                color = if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tocá \"+ Agregar juego\" o cambiá de carpeta para ver tus títulos.",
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
