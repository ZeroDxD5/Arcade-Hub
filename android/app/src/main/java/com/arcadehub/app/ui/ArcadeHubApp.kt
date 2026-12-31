package com.arcadehub.app.ui

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.material3.Slider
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
import com.arcadehub.app.data.GameOrientation
import com.arcadehub.app.data.GameProgressStatus
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.LayoutStyle
import com.arcadehub.app.data.PerformanceProfile
import com.arcadehub.app.data.SortOrder
import com.arcadehub.app.data.ThemeMode
import com.arcadehub.app.data.WallpaperMode
import com.arcadehub.app.stats.UsageStatsHelper
import com.arcadehub.app.turbo.DeviceTelemetry
import com.arcadehub.app.ui.components.AmbilightBorderOverlay
import com.arcadehub.app.ui.components.ConsoleBackdrop
import com.arcadehub.app.ui.components.CoverSearchDialog
import com.arcadehub.app.ui.components.GameRouletteDialog
import com.arcadehub.app.ui.components.GamepadTesterOverlay
import com.arcadehub.app.ui.components.GamingTelemetryBar
import com.arcadehub.app.ui.components.StorageMonitorDialog
import com.arcadehub.app.ui.components.extractGameAmbientColors
import com.arcadehub.app.ui.components.progressStatusColor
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

    // Actualización de telemetría real en vivo cada 2 segundos y ping cada 4 segundos
    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
        var tick = 0
        while (true) {
            viewModel.refreshTelemetry()
            if (tick % 2 == 0) {
                viewModel.refreshPing()
            }
            tick++
            delay(2000L)
        }
    }

    var showStylePicker by remember { mutableStateOf(false) }
    var showAddGameDialog by remember { mutableStateOf(false) }
    var showAddRomDialog by remember { mutableStateOf(false) }
    var showProfilesDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showVisualSettingsDialog by remember { mutableStateOf(false) }
    var showGamepadTester by remember { mutableStateOf(false) }
    var showRouletteDialog by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var contextMenuPackage by remember { mutableStateOf<String?>(null) }
    var notesTargetPackage by remember { mutableStateOf<String?>(null) }
    var coverTargetPackage by remember { mutableStateOf<String?>(null) }
    var coverSearchTargetPackage by remember { mutableStateOf<String?>(null) }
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

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaper(uri)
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
        state.selectedProgressFilter,
        state.preferences.sortOrder
    ) {
        val q = state.searchQuery.trim().lowercase()
        val matched = libraryGames.filter { app ->
            if (state.favoritesOnly && !app.isFavorite) return@filter false
            if (state.selectedFolder != "Todos" && state.selectedFolder !in app.folders) {
                return@filter false
            }
            if (state.selectedCategory != null && app.category != state.selectedCategory) return@filter false
            if (state.selectedProgressFilter != null && app.progressStatus != state.selectedProgressFilter) {
                return@filter false
            }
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
    val hasCustomBackdrop = state.preferences.wallpaperMode != WallpaperMode.DEFAULT

    val activeGameForAmbient = filteredGames.getOrNull(focusedGameIndex)
    var ambientColors by remember { mutableStateOf(Color(0xFF38BDF8) to Color(0xFFA855F7)) }
    LaunchedEffect(activeGameForAmbient?.packageName, activeGameForAmbient?.customCoverPath) {
        ambientColors = extractGameAmbientColors(activeGameForAmbient)
    }

    val baseTopBarColor = when {
        isCyber -> Color(0xFF000000)
        instantLayoutStyle == LayoutStyle.PHYSICAL_SHELF -> {
            if (isDark) Color(0xFF14110F) else Color(0xFFDCD8D2)
        }
        else -> MaterialTheme.colorScheme.background
    }
    val topBarContainerColor = if (hasCustomBackdrop) baseTopBarColor.copy(alpha = 0.56f) else baseTopBarColor
    val topBarContentColor = if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.onBackground

    val anyDialogOpen = showStylePicker || showAddGameDialog || showAddRomDialog || showProfilesDialog ||
        showSettingsDialog || showVisualSettingsDialog || showGamepadTester ||
        showRouletteDialog || showStorageDialog ||
        showNewFolderDialog || showUpdateDialog ||
        contextMenuPackage != null || notesTargetPackage != null || coverSearchTargetPackage != null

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
                onOpenStorage = {
                    viewModel.loadStorageUsage()
                    showStorageDialog = true
                },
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

                    // Botón rápido de Ruleta / Dado "¿Qué juego hoy?"
                    IconButton(onClick = { showRouletteDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Casino,
                            contentDescription = "¿Qué juego hoy?",
                            tint = if (isCyber) Color(0xFF00F0FF) else MaterialTheme.colorScheme.primary
                        )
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

                Spacer(modifier = Modifier.width(4.dp))

                // Filtro rápido por estado de progreso
                listOf(
                    GameProgressStatus.PLAYING,
                    GameProgressStatus.BACKLOG,
                    GameProgressStatus.COMPLETED,
                    GameProgressStatus.PAUSED
                ).forEach { status ->
                    val selected = state.selectedProgressFilter == status
                    val statusColor = progressStatusColor(status)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) statusColor.copy(alpha = 0.25f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (selected) statusColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectProgressFilter(if (selected) null else status)
                        }
                    ) {
                        Text(
                            text = status.shortLabel,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = if (isCyber) FontFamily.Monospace else FontFamily.Default,
                            color = if (selected) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ConsoleBackdrop(
            mode = state.preferences.wallpaperMode,
            customWallpaperPath = state.preferences.customWallpaperPath,
            opacity = state.preferences.wallpaperOpacity,
            blurDp = state.preferences.wallpaperBlurDp,
            isDark = isDark,
            accentColor = ambientColors.first
        )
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
            containerColor = if (hasCustomBackdrop) {
                Color.Transparent
            } else if (isCyber) {
                Color.Black
            } else {
                MaterialTheme.colorScheme.background
            },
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
                                hasCustomBackdrop = hasCustomBackdrop,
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
                                hasCustomBackdrop = hasCustomBackdrop,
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
                                hasCustomBackdrop = hasCustomBackdrop,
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

        // Borde Ambilight sutil que toma los colores dominantes del juego seleccionado
        AmbilightBorderOverlay(
            enabled = state.preferences.ambilightEnabled,
            primaryColor = ambientColors.first,
            secondaryColor = ambientColors.second
        )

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

        if (showGamepadTester) {
            GamepadTesterOverlay(
                onClose = { showGamepadTester = false }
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
            allApps = state.allApps.filterNot { it.isRomShortcut },
            getIconAsset = ::getCachedIcon,
            onToggleInclude = { pkg, include -> viewModel.setPackageInLibrary(pkg, include) },
            onAddRomClick = {
                showAddGameDialog = false
                showAddRomDialog = true
            },
            onDismiss = { showAddGameDialog = false }
        )
    }

    if (showAddRomDialog) {
        AddRomDialog(
            allApps = state.allApps.filterNot { it.isRomShortcut },
            isEmulator = viewModel::isEmulatorApp,
            getIconAsset = ::getCachedIcon,
            onSave = { name, romUri, emulatorPkg, coverUri ->
                viewModel.addRomShortcut(name, romUri, emulatorPkg, coverUri)
                showAddRomDialog = false
            },
            onScanFolder = { treeUri, emulatorPkg ->
                viewModel.scanAndImportRomFolder(treeUri, emulatorPkg)
                showAddRomDialog = false
            },
            onDismiss = { showAddRomDialog = false }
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
        val canWriteSettings = remember(showSettingsDialog) {
            DeviceTelemetry.canWriteSettings(context)
        }
        QuickSettingsDialog(
            hasUsageStatsPermission = hasUsageStats,
            hasWriteSettingsPermission = canWriteSettings,
            autoBoostEnabled = state.preferences.autoBoostOnLaunch,
            keepScreenOn = state.preferences.keepScreenOn,
            breakReminderMinutes = state.preferences.breakReminderMinutes,
            wallpaperLabel = state.preferences.wallpaperMode.label,
            ambilightEnabled = state.preferences.ambilightEnabled,
            onToggleAutoBoost = viewModel::setAutoBoostOnLaunch,
            onToggleKeepScreenOn = viewModel::setKeepScreenOn,
            onSelectBreakReminder = viewModel::setBreakReminderMinutes,
            onOpenWriteSettingsPermission = { DeviceTelemetry.openWriteSettingsPermission(context) },
            onOpenVisualSettings = {
                showSettingsDialog = false
                showVisualSettingsDialog = true
            },
            onOpenGamepadTester = {
                showSettingsDialog = false
                showGamepadTester = true
            },
            onSetAsHomeLauncher = { UsageStatsHelper.openHomeLauncherSettings(context) },
            onOpenUsageStatsPermission = { UsageStatsHelper.openUsageStatsSettings(context) },
            onOpenGameProfiles = {
                showSettingsDialog = false
                showProfilesDialog = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showRouletteDialog) {
        GameRouletteDialog(
            games = libraryGames,
            getIconAsset = ::getCachedIcon,
            onLaunch = { chosen ->
                showRouletteDialog = false
                viewModel.launchApp(chosen.packageName)
            },
            onDismiss = { showRouletteDialog = false }
        )
    }

    if (showStorageDialog) {
        val hasUsageStats = remember(showStorageDialog) {
            UsageStatsHelper.hasUsageStatsPermission(context)
        }
        StorageMonitorDialog(
            freeStorageGb = state.telemetry.freeStorageGb,
            entries = state.storageEntries,
            isLoading = state.isLoadingStorage,
            hasUsageStatsPermission = hasUsageStats,
            onRequestUsageStats = { UsageStatsHelper.openUsageStatsSettings(context) },
            onOpenAppSettings = { pkg -> UsageStatsHelper.openAppInfoSettings(context, pkg) },
            onDismiss = { showStorageDialog = false }
        )
    }

    if (showVisualSettingsDialog) {
        VisualSettingsDialog(
            wallpaperMode = state.preferences.wallpaperMode,
            hasCustomImage = !state.preferences.customWallpaperPath.isNullOrBlank(),
            opacity = state.preferences.wallpaperOpacity,
            blurDp = state.preferences.wallpaperBlurDp,
            ambilightEnabled = state.preferences.ambilightEnabled,
            onSelectMode = viewModel::setWallpaperMode,
            onPickImage = { wallpaperPickerLauncher.launch("image/*") },
            onClearImage = viewModel::clearCustomWallpaper,
            onOpacityChange = viewModel::setWallpaperOpacity,
            onBlurChange = viewModel::setWallpaperBlurDp,
            onToggleAmbilight = viewModel::setAmbilightEnabled,
            onDismiss = { showVisualSettingsDialog = false }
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
            onSearchCoverOnline = {
                coverSearchTargetPackage = contextGame.packageName
                contextMenuPackage = null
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
            onSetProgress = { status ->
                viewModel.setGameProgress(contextGame.packageName, status)
            },
            onSetOrientation = { orientation ->
                viewModel.setGameOrientation(contextGame.packageName, orientation)
            },
            onRemoveFromLibrary = {
                if (contextGame.isRomShortcut) {
                    viewModel.removeRomShortcut(contextGame.packageName)
                } else {
                    viewModel.setPackageInLibrary(contextGame.packageName, false)
                }
                contextMenuPackage = null
            },
            onDismiss = { contextMenuPackage = null }
        )
    }

    val coverSearchGame = coverSearchTargetPackage?.let { pkg ->
        state.allApps.firstOrNull { it.packageName == pkg }
    }
    if (coverSearchGame != null) {
        CoverSearchDialog(
            initialQuery = coverSearchGame.label,
            onSelectCover = { result ->
                viewModel.downloadAndSaveOnlineCover(coverSearchGame.packageName, result)
                coverSearchTargetPackage = null
            },
            onDismiss = { coverSearchTargetPackage = null }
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
    hasWriteSettingsPermission: Boolean,
    autoBoostEnabled: Boolean,
    keepScreenOn: Boolean,
    breakReminderMinutes: Int,
    wallpaperLabel: String,
    ambilightEnabled: Boolean,
    onToggleAutoBoost: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onSelectBreakReminder: (Int) -> Unit,
    onOpenWriteSettingsPermission: () -> Unit,
    onOpenVisualSettings: () -> Unit,
    onOpenGamepadTester: () -> Unit,
    onSetAsHomeLauncher: () -> Unit,
    onOpenUsageStatsPermission: () -> Unit,
    onOpenGameProfiles: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes de consola", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenGamepadTester)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.SportsEsports, contentDescription = null, tint = Color(0xFF10B981))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Probar Mando", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = "Detecta controles BT/USB, batería y botones en vivo.",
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
                        .clickable(onClick = onOpenVisualSettings)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Wallpaper, contentDescription = null, tint = Color(0xFF00E5FF))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fondo personalizado y Ambilight", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = "$wallpaperLabel · Ambilight: ${if (ambilightEnabled) "ON" else "OFF"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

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
                                Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = if (keepScreenOn) Color(0xFF00E5FF) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text("Pantalla siempre activa", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "Evita que la pantalla se apague mientras jugás.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = onToggleKeepScreenOn
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Recordatorio de descanso (20-20-20)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "Off", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                                val selected = breakReminderMinutes == mins
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectBreakReminder(mins) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) Color(0x3300E5FF) else Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) Color(0xFF00E5FF) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        textAlign = TextAlign.Center,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color(0xFF00E5FF) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenWriteSettingsPermission)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.BrightnessAuto,
                            contentDescription = null,
                            tint = if (hasWriteSettingsPermission) Color(0xFF10B981) else Color(0xFFF59E0B)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasWriteSettingsPermission) {
                                    "Bloqueo de brillo y rotación activo"
                                } else {
                                    "Permitir bloqueo de brillo y rotación"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Fija brillo manual y orientación al abrir un juego.",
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
    onSearchCoverOnline: () -> Unit,
    onRestoreIcon: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onSetProfile: (PerformanceProfile) -> Unit,
    onSetProgress: (GameProgressStatus) -> Unit,
    onSetOrientation: (GameOrientation) -> Unit,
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Text("Galería", fontSize = 11.sp, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = onSearchCoverOnline,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buscar portada", fontSize = 11.sp, maxLines = 1)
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
                        if (!game.isRomShortcut) {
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
                    Text("Estado de progreso", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameProgressStatus.entries.forEach { status ->
                            val selected = game.progressStatus == status
                            val color = if (status == GameProgressStatus.NONE) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                progressStatusColor(status)
                            }
                            Surface(
                                modifier = Modifier.clickable { onSetProgress(status) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) color.copy(alpha = 0.24f) else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = status.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Orientación preferida", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameOrientation.entries.forEach { orientation ->
                            val selected = game.preferredOrientation == orientation
                            val color = Color(0xFF00E5FF)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetOrientation(orientation) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) color.copy(alpha = 0.22f) else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = orientation.shortLabel,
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
                            text = if (game.isRomShortcut) "Eliminar acceso directo ROM" else "Quitar de Arcade Hub",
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
    onAddRomClick: () -> Unit,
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
                Button(
                    onClick = onAddRomClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Agregar ROM / ISO de Emulador", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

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
                        .heightIn(max = 330.dp),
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

@Composable
private fun AddRomDialog(
    allApps: List<InstalledAppItem>,
    isEmulator: (InstalledAppItem) -> Boolean,
    getIconAsset: (InstalledAppItem) -> CachedIconAsset?,
    onSave: (name: String, romUri: Uri, emulatorPackage: String, coverUri: Uri?) -> Unit,
    onScanFolder: (treeUri: Uri, emulatorPackage: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedRomUri by remember { mutableStateOf<Uri?>(null) }
    var selectedRomFileName by remember { mutableStateOf<String?>(null) }
    var romName by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var showAllApps by remember { mutableStateOf(false) }

    val detectedEmulators = remember(allApps) { allApps.filter(isEmulator) }
    val emulatorList = remember(allApps, detectedEmulators, showAllApps) {
        if (showAllApps || detectedEmulators.isEmpty()) allApps else detectedEmulators
    }
    var selectedEmulatorPkg by remember(emulatorList) {
        mutableStateOf(emulatorList.firstOrNull()?.packageName)
    }

    val romDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedRomUri = uri
            val fileName = queryDisplayName(context, uri)
            selectedRomFileName = fileName
            if (romName.isBlank() && !fileName.isNullOrBlank()) {
                romName = fileName.substringBeforeLast('.').ifBlank { fileName }
            }
        }
    }

    val folderTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val emuPkg = selectedEmulatorPkg
        if (treeUri != null && !emuPkg.isNullOrBlank()) {
            onScanFolder(treeUri, emuPkg)
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) coverUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Agregar ROM / ISO", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(
                        enabled = selectedEmulatorPkg != null,
                        onClick = { folderTreePicker.launch(null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Escanear carpeta completa", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    Text(
                        text = "Importa en lote .iso, .chd, .cso, .bin, .cue, .nsp, .xci, .gba, .nds, .3ds, .zip y .7z vinculadas al emulador elegido abajo.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { romDocPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedRomFileName ?: "Seleccionar archivo individual",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 12.sp
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = romName,
                        onValueChange = { romName = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Nombre del juego") },
                        placeholder = { Text("Ej: God of War II") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { coverPicker.launch("image/*") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (coverUri != null) "Carátula seleccionada ✓" else "Elegir carátula (opcional)",
                            fontSize = 12.sp
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (detectedEmulators.isEmpty() || showAllApps) {
                                "Elegir app / emulador"
                            } else {
                                "Emuladores detectados (${detectedEmulators.size})"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        if (detectedEmulators.isNotEmpty()) {
                            TextButton(onClick = { showAllApps = !showAllApps }) {
                                Text(
                                    text = if (showAllApps) "Solo emuladores" else "Ver todas",
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                items(emulatorList, key = { it.packageName }) { emu ->
                    val selected = emu.packageName == selectedEmulatorPkg
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedEmulatorPkg = emu.packageName },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppIconImage(
                                label = emu.label,
                                iconAsset = getIconAsset(emu),
                                fallbackFontSize = 11.sp,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = emu.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = emu.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedRomUri != null && selectedEmulatorPkg != null && romName.trim().isNotEmpty(),
                onClick = {
                    val uri = selectedRomUri ?: return@Button
                    val emu = selectedEmulatorPkg ?: return@Button
                    onSave(romName.trim(), uri, emu, coverUri)
                }
            ) {
                Text("Guardar ROM")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun VisualSettingsDialog(
    wallpaperMode: WallpaperMode,
    hasCustomImage: Boolean,
    opacity: Float,
    blurDp: Float,
    ambilightEnabled: Boolean,
    onSelectMode: (WallpaperMode) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit,
    onToggleAmbilight: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Wallpaper, contentDescription = null, tint = Color(0xFF00E5FF))
                Text("Fondo y Ambilight", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Estilo de fondo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WallpaperMode.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { mode ->
                                val selected = wallpaperMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            if (mode == WallpaperMode.CUSTOM_IMAGE && !hasCustomImage) {
                                                onPickImage()
                                            } else {
                                                onSelectMode(mode)
                                            }
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0x3300E5FF) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) Color(0xFF00E5FF) else Color.Transparent
                                    )
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickImage,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Elegir imagen", fontSize = 11.sp)
                    }
                    if (hasCustomImage) {
                        TextButton(onClick = onClearImage) {
                            Text("Quitar", fontSize = 11.sp)
                        }
                    }
                }

                if (wallpaperMode != WallpaperMode.DEFAULT) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Opacidad: ${(opacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Slider(
                            value = opacity,
                            onValueChange = onOpacityChange,
                            valueRange = 0.1f..1f
                        )
                        Text(
                            text = "Desenfoque: ${blurDp.toInt()} dp",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Slider(
                            value = blurDp,
                            onValueChange = onBlurChange,
                            valueRange = 0f..24f
                        )
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (ambilightEnabled) Color(0xFF00E5FF) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text("Borde Ambilight", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "Ilumina los bordes según el juego elegido.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = ambilightEnabled,
                        onCheckedChange = onToggleAmbilight
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Listo") }
        }
    )
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
}
