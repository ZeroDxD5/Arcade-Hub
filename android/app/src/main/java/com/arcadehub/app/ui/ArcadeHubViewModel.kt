package com.arcadehub.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arcadehub.app.data.ArcadePreferences
import com.arcadehub.app.data.DEFAULT_CONSOLE_FOLDERS
import com.arcadehub.app.data.GameCategory
import com.arcadehub.app.data.GameOrientation
import com.arcadehub.app.data.GameProgressStatus
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.InstalledGamesManager
import com.arcadehub.app.data.LayoutStyle
import com.arcadehub.app.data.PerformanceProfile
import com.arcadehub.app.data.PreferencesRepository
import com.arcadehub.app.data.RomShortcut
import com.arcadehub.app.data.SortOrder
import com.arcadehub.app.data.ThemeMode
import com.arcadehub.app.data.WallpaperMode
import com.arcadehub.app.export.PdfCatalogExporter
import com.arcadehub.app.export.WhatsAppShareHelper
import com.arcadehub.app.turbo.DeviceTelemetry
import com.arcadehub.app.turbo.DeviceTelemetrySnapshot
import com.arcadehub.app.turbo.GameStorageEntry
import com.arcadehub.app.turbo.GameTurboOverlayService
import com.arcadehub.app.turbo.SystemDisplaySnapshot
import com.arcadehub.app.updater.AppUpdater
import com.arcadehub.app.updater.UpdateCheckResult
import com.arcadehub.app.utils.ConsoleAudioHelper
import com.arcadehub.app.utils.CoverSearchHelper
import com.arcadehub.app.utils.CoverSearchResult
import com.arcadehub.app.utils.CoverStorageHelper
import com.arcadehub.app.utils.RomFolderScanner
import com.arcadehub.app.widget.ArcadeHubWidgetProvider
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ArcadeUiState(
    val allApps: List<InstalledAppItem> = emptyList(),
    val preferences: ArcadePreferences = ArcadePreferences(),
    val telemetry: DeviceTelemetrySnapshot = DeviceTelemetrySnapshot(),
    val isBoostingRam: Boolean = false,
    val optimizingGameLabel: String? = null,
    val optimizingProfileLabel: String? = null,
    val searchQuery: String = "",
    val favoritesOnly: Boolean = false,
    val selectedFolder: String = "Todos",
    val selectedCategory: GameCategory? = null,
    val selectedProgressFilter: GameProgressStatus? = null,
    val storageEntries: List<GameStorageEntry> = emptyList(),
    val isLoadingStorage: Boolean = false,
    val isLoading: Boolean = true,
    val updateCheckResult: UpdateCheckResult? = null,
    val isCheckingUpdate: Boolean = false,
    val updateBannerDismissed: Boolean = false,
    val downloadProgress: Float? = null,
    val statusMessage: String? = null
)

class ArcadeHubViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val gamesManager = InstalledGamesManager(application)
    private val pdfExporter = PdfCatalogExporter(application)

    private var pendingLaunchPackage: String? = null
    private var pendingLaunchTimeMillis: Long = 0L
    private var pendingDisplaySnapshot: SystemDisplaySnapshot? = null
    private var pingCheckInFlight: Boolean = false

    private val _uiState = MutableStateFlow(
        ArcadeUiState(telemetry = DeviceTelemetry.readSnapshot(application))
    )
    val uiState: StateFlow<ArcadeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collectLatest { prefs ->
                val loaded = gamesManager.loadInstalledApps(prefs)
                _uiState.value = _uiState.value.copy(
                    allApps = loaded,
                    preferences = prefs,
                    isLoading = false
                )
            }
        }
        // Verificación silenciosa en segundo plano al iniciar la app
        checkForUpdates(silent = true)
    }

    fun refreshTelemetry() {
        val currentPing = _uiState.value.telemetry.pingMs
        val snap = DeviceTelemetry.readSnapshot(getApplication()).copy(pingMs = currentPing)
        _uiState.value = _uiState.value.copy(telemetry = snap)
    }

    fun refreshPing() {
        if (pingCheckInFlight) return
        pingCheckInFlight = true
        viewModelScope.launch {
            val ms = withContext(Dispatchers.IO) {
                DeviceTelemetry.measurePingMs(getApplication())
            }
            _uiState.value = _uiState.value.copy(
                telemetry = _uiState.value.telemetry.copy(pingMs = ms)
            )
            pingCheckInFlight = false
        }
    }

    fun loadStorageUsage() {
        if (_uiState.value.isLoadingStorage) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingStorage = true)
            val library = _uiState.value.allApps.filter { it.isInLibrary }
            val entries = withContext(Dispatchers.IO) {
                DeviceTelemetry.queryGamesStorageUsage(getApplication(), library)
            }
            _uiState.value = _uiState.value.copy(
                storageEntries = entries,
                isLoadingStorage = false,
                telemetry = _uiState.value.telemetry.copy(
                    freeStorageGb = DeviceTelemetry.readFreeStorageGb()
                )
            )
        }
    }

    fun restoreSystemDisplayIfNeeded() {
        val snap = pendingDisplaySnapshot ?: return
        pendingDisplaySnapshot = null
        DeviceTelemetry.restoreSystemDisplaySnapshot(getApplication(), snap)
    }

    fun boostRamNow() {
        if (_uiState.value.isBoostingRam) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBoostingRam = true)
            val result = withContext(Dispatchers.IO) {
                DeviceTelemetry.boostRam(getApplication())
            }
            delay(320L)
            val msg = if (result.freedMb > 0) {
                "RAM optimizada: +${result.freedMb} MB liberados."
            } else {
                "RAM optimizada: ${result.snapshotAfter.freeRamPercent}% disponible."
            }
            _uiState.value = _uiState.value.copy(
                telemetry = result.snapshotAfter,
                isBoostingRam = false,
                statusMessage = msg
            )
        }
    }

    fun setDefaultProfile(profile: PerformanceProfile) {
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(defaultProfile = profile),
            statusMessage = "Perfil activo: ${profile.label}"
        )
        viewModelScope.launch { prefsRepo.setDefaultProfile(profile) }
    }

    fun setGameProfile(packageName: String, profile: PerformanceProfile) {
        _uiState.value = _uiState.value.copy(
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(performanceProfile = profile) else item
            },
            preferences = _uiState.value.preferences.copy(
                gameProfiles = _uiState.value.preferences.gameProfiles + (packageName to profile)
            )
        )
        viewModelScope.launch { prefsRepo.setGameProfile(packageName, profile) }
    }

    fun setGameProgress(packageName: String, status: GameProgressStatus) {
        val updatedMap = if (status == GameProgressStatus.NONE) {
            _uiState.value.preferences.gameProgress - packageName
        } else {
            _uiState.value.preferences.gameProgress + (packageName to status)
        }
        _uiState.value = _uiState.value.copy(
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(progressStatus = status) else item
            },
            preferences = _uiState.value.preferences.copy(gameProgress = updatedMap),
            statusMessage = if (status == GameProgressStatus.NONE) {
                "Etiqueta de progreso quitada."
            } else {
                "Estado: ${status.label}"
            }
        )
        viewModelScope.launch { prefsRepo.setGameProgress(packageName, status) }
    }

    fun setGameOrientation(packageName: String, orientation: GameOrientation) {
        val updatedMap = if (orientation == GameOrientation.AUTO) {
            _uiState.value.preferences.gameOrientations - packageName
        } else {
            _uiState.value.preferences.gameOrientations + (packageName to orientation)
        }
        _uiState.value = _uiState.value.copy(
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(preferredOrientation = orientation) else item
            },
            preferences = _uiState.value.preferences.copy(gameOrientations = updatedMap),
            statusMessage = "Orientación: ${orientation.label}"
        )
        viewModelScope.launch { prefsRepo.setGameOrientation(packageName, orientation) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(keepScreenOn = enabled),
            statusMessage = if (enabled) {
                "Pantalla siempre activa habilitada."
            } else {
                "Pantalla siempre activa deshabilitada."
            }
        )
        ConsoleAudioHelper.playSelect(_uiState.value.preferences.soundEffectsEnabled)
        viewModelScope.launch { prefsRepo.setKeepScreenOn(enabled) }
    }

    fun setBreakReminderMinutes(minutes: Int) {
        val clean = minutes.coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(breakReminderMinutes = clean),
            statusMessage = if (clean > 0) {
                "Descanso visual 20-20-20 cada $clean min."
            } else {
                "Recordatorio de descanso desactivado."
            }
        )
        ConsoleAudioHelper.playSelect(_uiState.value.preferences.soundEffectsEnabled)
        viewModelScope.launch { prefsRepo.setBreakReminderMinutes(clean) }
    }

    fun selectProgressFilter(status: GameProgressStatus?) {
        ConsoleAudioHelper.playNavigate(_uiState.value.preferences.soundEffectsEnabled)
        _uiState.value = _uiState.value.copy(selectedProgressFilter = status)
    }

    fun setGameTurboEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        if (enabled && !DeviceTelemetry.canDrawOverlays(app)) {
            DeviceTelemetry.openOverlayPermissionSettings(app)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Activá el permiso 'Mostrar sobre otras apps' para Game Turbo."
            )
            return
        }
        if (!enabled) {
            GameTurboOverlayService.stop(app)
        }
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(gameTurboEnabled = enabled),
            statusMessage = if (enabled) {
                "Game Turbo flotante activado."
            } else {
                "Game Turbo flotante desactivado."
            }
        )
        viewModelScope.launch { prefsRepo.setGameTurboEnabled(enabled) }
    }

    fun toggleSoundEffects() {
        val next = !_uiState.value.preferences.soundEffectsEnabled
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(soundEffectsEnabled = next),
            statusMessage = if (next) "Sonidos de consola activados." else "Sonidos silenciados."
        )
        if (next) ConsoleAudioHelper.playSelect(true)
        viewModelScope.launch { prefsRepo.setSoundEffectsEnabled(next) }
    }

    fun toggleLandscapeLock() {
        val next = !_uiState.value.preferences.landscapeLocked
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(landscapeLocked = next),
            statusMessage = if (next) "Modo horizontal bloqueado." else "Rotación automática restaurada."
        )
        ConsoleAudioHelper.playSelect(_uiState.value.preferences.soundEffectsEnabled)
        viewModelScope.launch { prefsRepo.setLandscapeLocked(next) }
    }

    fun setAutoBoostOnLaunch(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(autoBoostOnLaunch = enabled),
            statusMessage = if (enabled) {
                "Auto-Boost al abrir juego activado."
            } else {
                "Auto-Boost al abrir juego desactivado."
            }
        )
        ConsoleAudioHelper.playSelect(_uiState.value.preferences.soundEffectsEnabled)
        viewModelScope.launch { prefsRepo.setAutoBoostOnLaunch(enabled) }
    }

    fun setSortOrder(order: SortOrder) {
        ConsoleAudioHelper.playNavigate(_uiState.value.preferences.soundEffectsEnabled)
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(sortOrder = order)
        )
        viewModelScope.launch { prefsRepo.setSortOrder(order) }
    }

    fun setGameNote(packageName: String, note: String) {
        val cleaned = note.trim()
        val updatedNotes = if (cleaned.isEmpty()) {
            _uiState.value.preferences.gameNotes - packageName
        } else {
            _uiState.value.preferences.gameNotes + (packageName to cleaned)
        }
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(gameNotes = updatedNotes),
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(notes = cleaned) else item
            },
            statusMessage = if (cleaned.isEmpty()) "Notas eliminadas." else "Notas guardadas localmente."
        )
        viewModelScope.launch { prefsRepo.setGameNote(packageName, cleaned) }
    }

    fun playNavSound() {
        ConsoleAudioHelper.playNavigate(_uiState.value.preferences.soundEffectsEnabled)
    }

    fun playSelectSound() {
        ConsoleAudioHelper.playSelect(_uiState.value.preferences.soundEffectsEnabled)
    }

    fun selectFolder(folder: String) {
        ConsoleAudioHelper.playNavigate(_uiState.value.preferences.soundEffectsEnabled)
        _uiState.value = _uiState.value.copy(selectedFolder = folder)
    }

    fun createCustomFolder(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        if (DEFAULT_CONSOLE_FOLDERS.any { it.equals(cleaned, ignoreCase = true) }) {
            _uiState.value = _uiState.value.copy(statusMessage = "Esa carpeta ya existe.")
            return
        }
        val updated = _uiState.value.preferences.customFolders + cleaned
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(customFolders = updated),
            selectedFolder = cleaned,
            statusMessage = "Carpeta \"$cleaned\" creada."
        )
        viewModelScope.launch { prefsRepo.addCustomFolder(cleaned) }
    }

    fun toggleGameFolder(packageName: String, folder: String) {
        val currentMap = _uiState.value.preferences.gameFolders.toMutableMap()
        val currentSet = (currentMap[packageName] ?: emptySet()).toMutableSet()
        if (!currentSet.add(folder)) currentSet.remove(folder)
        currentMap[packageName] = currentSet
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(gameFolders = currentMap),
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(folders = currentSet) else item
            }
        )
        viewModelScope.launch { prefsRepo.toggleGameFolder(packageName, folder) }
    }

    fun setCustomCover(packageName: String, uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val savedPath = CoverStorageHelper.saveCustomCover(app, packageName, uri)
            if (savedPath != null) {
                prefsRepo.setCustomCoverPath(packageName, savedPath)
                _uiState.value = _uiState.value.copy(
                    preferences = _uiState.value.preferences.copy(
                        customCoverPaths = _uiState.value.preferences.customCoverPaths + (packageName to savedPath)
                    ),
                    allApps = _uiState.value.allApps.map { item ->
                        if (item.packageName == packageName) item.copy(customCoverPath = savedPath) else item
                    },
                    statusMessage = "Carátula actualizada."
                )
            } else {
                _uiState.value = _uiState.value.copy(statusMessage = "No se pudo cargar la imagen.")
            }
        }
    }

    fun clearCustomCover(packageName: String) {
        val oldPath = _uiState.value.preferences.customCoverPaths[packageName]
            ?: _uiState.value.allApps.firstOrNull { it.packageName == packageName }?.customCoverPath
        CoverStorageHelper.deleteCoverFile(oldPath)
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(
                customCoverPaths = _uiState.value.preferences.customCoverPaths - packageName
            ),
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(customCoverPath = null) else item
            },
            statusMessage = "Ícono original restaurado."
        )
        viewModelScope.launch {
            prefsRepo.setCustomCoverPath(packageName, null)
            if (packageName.startsWith("rom:")) {
                prefsRepo.updateRomShortcutCover(packageName.removePrefix("rom:"), null)
            }
            ArcadeHubWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun isEmulatorApp(item: InstalledAppItem): Boolean =
        !item.isRomShortcut && gamesManager.isEmulatorApp(item.label, item.packageName)

    fun addRomShortcut(
        name: String,
        romUri: Uri,
        emulatorPackage: String,
        coverUri: Uri?
    ) {
        val app = getApplication<Application>()
        val cleanedName = name.trim().ifBlank { "Juego ROM" }
        val id = UUID.randomUUID().toString()
        viewModelScope.launch {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    romUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val coverPath = coverUri?.let {
                CoverStorageHelper.saveCustomCover(app, "rom_$id", it)
            }
            val shortcut = RomShortcut(
                id = id,
                name = cleanedName,
                uriString = romUri.toString(),
                emulatorPackage = emulatorPackage,
                coverPath = coverPath
            )
            prefsRepo.addRomShortcut(shortcut)
            ArcadeHubWidgetProvider.updateAllWidgets(app)
            _uiState.value = _uiState.value.copy(
                statusMessage = "ROM \"$cleanedName\" agregada a Emuladores."
            )
        }
    }

    fun scanAndImportRomFolder(treeUri: Uri, emulatorPackage: String) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    treeUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            _uiState.value = _uiState.value.copy(statusMessage = "Escaneando carpeta de ROMs...")
            val scanned = RomFolderScanner.scanFolder(app, treeUri)
            if (scanned.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    statusMessage = "No se encontraron ROMs compatibles en esa carpeta."
                )
                return@launch
            }
            val shortcuts = scanned.map { item ->
                RomShortcut(
                    id = UUID.randomUUID().toString(),
                    name = item.gameTitle,
                    uriString = item.uri.toString(),
                    emulatorPackage = emulatorPackage,
                    coverPath = null
                )
            }
            val added = prefsRepo.addRomShortcutsBatch(shortcuts)
            ArcadeHubWidgetProvider.updateAllWidgets(app)
            val msg = if (added > 0) {
                "Se importaron $added ROMs nuevas a Emuladores."
            } else {
                "Todas las ${scanned.size} ROMs encontradas ya estaban importadas."
            }
            _uiState.value = _uiState.value.copy(statusMessage = msg)
        }
    }

    fun downloadAndSaveOnlineCover(packageName: String, result: CoverSearchResult) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(statusMessage = "Descargando portada...")
            val bitmap = CoverSearchHelper.downloadCoverBitmap(result)
            if (bitmap == null) {
                _uiState.value = _uiState.value.copy(
                    statusMessage = "No se pudo descargar la portada seleccionada."
                )
                return@launch
            }
            val savedPath = CoverStorageHelper.saveBitmapCover(app, packageName, bitmap)
            bitmap.recycle()
            if (savedPath != null) {
                prefsRepo.setCustomCoverPath(packageName, savedPath)
                _uiState.value = _uiState.value.copy(
                    preferences = _uiState.value.preferences.copy(
                        customCoverPaths = _uiState.value.preferences.customCoverPaths + (packageName to savedPath)
                    ),
                    allApps = _uiState.value.allApps.map { item ->
                        if (item.packageName == packageName) item.copy(customCoverPath = savedPath) else item
                    },
                    statusMessage = "Portada guardada localmente para uso offline."
                )
                ArcadeHubWidgetProvider.updateAllWidgets(app)
            } else {
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Error al guardar la portada en el dispositivo."
                )
            }
        }
    }

    fun removeRomShortcut(packageKey: String) {
        if (!packageKey.startsWith("rom:")) return
        val id = packageKey.removePrefix("rom:")
        val app = getApplication<Application>()
        viewModelScope.launch {
            val removed = prefsRepo.removeRomShortcut(id)
            CoverStorageHelper.deleteCoverFile(removed?.coverPath)
            val customCover = _uiState.value.preferences.customCoverPaths[packageKey]
            CoverStorageHelper.deleteCoverFile(customCover)
            prefsRepo.setCustomCoverPath(packageKey, null)
            ArcadeHubWidgetProvider.updateAllWidgets(app)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Acceso directo ROM eliminado."
            )
        }
    }

    fun setWallpaperMode(mode: WallpaperMode) {
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(wallpaperMode = mode)
        )
        viewModelScope.launch { prefsRepo.setWallpaperMode(mode) }
    }

    fun setCustomWallpaper(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val savedPath = CoverStorageHelper.saveCustomWallpaper(app, uri)
            if (savedPath != null) {
                prefsRepo.setCustomWallpaperPath(savedPath)
                prefsRepo.setWallpaperMode(WallpaperMode.CUSTOM_IMAGE)
                _uiState.value = _uiState.value.copy(
                    preferences = _uiState.value.preferences.copy(
                        customWallpaperPath = savedPath,
                        wallpaperMode = WallpaperMode.CUSTOM_IMAGE
                    ),
                    statusMessage = "Fondo personalizado aplicado."
                )
            } else {
                _uiState.value = _uiState.value.copy(statusMessage = "No se pudo cargar la imagen de fondo.")
            }
        }
    }

    fun clearCustomWallpaper() {
        val oldPath = _uiState.value.preferences.customWallpaperPath
        CoverStorageHelper.deleteCoverFile(oldPath)
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(
                customWallpaperPath = null,
                wallpaperMode = WallpaperMode.DEFAULT
            ),
            statusMessage = "Fondo restaurado."
        )
        viewModelScope.launch {
            prefsRepo.setCustomWallpaperPath(null)
            prefsRepo.setWallpaperMode(WallpaperMode.DEFAULT)
        }
    }

    fun setWallpaperOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.1f, 1f)
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(wallpaperOpacity = clamped)
        )
        viewModelScope.launch { prefsRepo.setWallpaperOpacity(clamped) }
    }

    fun setWallpaperBlurDp(blurDp: Float) {
        val clamped = blurDp.coerceIn(0f, 24f)
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(wallpaperBlurDp = clamped)
        )
        viewModelScope.launch { prefsRepo.setWallpaperBlurDp(clamped) }
    }

    fun setAmbilightEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(ambilightEnabled = enabled)
        )
        viewModelScope.launch { prefsRepo.setAmbilightEnabled(enabled) }
    }

    fun recordReturnedSessionIfAny() {
        val pkg = pendingLaunchPackage ?: return
        val startedAt = pendingLaunchTimeMillis
        pendingLaunchPackage = null
        pendingLaunchTimeMillis = 0L
        val elapsedMin = ((System.currentTimeMillis() - startedAt) / 60_000L).toInt()
        if (elapsedMin >= 1) {
            viewModelScope.launch {
                prefsRepo.addPlayMinutes(pkg, elapsedMin)
            }
        }
    }

    fun updateSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun setFavoritesOnly(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(favoritesOnly = enabled)
    }

    fun toggleFavoritesOnly() {
        ConsoleAudioHelper.playSelect(_uiState.value.preferences.soundEffectsEnabled)
        _uiState.value = _uiState.value.copy(favoritesOnly = !_uiState.value.favoritesOnly)
    }

    fun selectCategory(category: GameCategory?) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }

    fun toggleFavorite(packageName: String) {
        _uiState.value = _uiState.value.copy(
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(isFavorite = !item.isFavorite) else item
            }
        )
        viewModelScope.launch {
            prefsRepo.toggleFavorite(packageName)
            ArcadeHubWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun setPackageInLibrary(packageName: String, include: Boolean) {
        _uiState.value = _uiState.value.copy(
            allApps = _uiState.value.allApps.map { item ->
                if (item.packageName == packageName) item.copy(isInLibrary = include) else item
            }
        )
        viewModelScope.launch {
            prefsRepo.setPackageInLibrary(packageName, include)
            ArcadeHubWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun setCategory(packageName: String, category: GameCategory) {
        viewModelScope.launch { prefsRepo.setCategory(packageName, category) }
    }

    fun setLayoutStyle(style: LayoutStyle) {
        ConsoleAudioHelper.playSelect(_uiState.value.preferences.soundEffectsEnabled)
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(layoutStyle = style)
        )
        viewModelScope.launch { prefsRepo.setLayoutStyle(style) }
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.preferences.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        _uiState.value = _uiState.value.copy(
            preferences = _uiState.value.preferences.copy(themeMode = next)
        )
        viewModelScope.launch { prefsRepo.setThemeMode(next) }
    }

    fun reloadInstalledApps() {
        viewModelScope.launch {
            val loaded = gamesManager.loadInstalledApps(_uiState.value.preferences)
            _uiState.value = _uiState.value.copy(
                allApps = loaded,
                telemetry = DeviceTelemetry.readSnapshot(getApplication()),
                statusMessage = "Biblioteca actualizada."
            )
        }
    }

    fun launchApp(packageName: String) {
        val app = getApplication<Application>()
        val target = _uiState.value.allApps.firstOrNull { it.packageName == packageName }
        val profile = target?.performanceProfile ?: _uiState.value.preferences.defaultProfile
        val turboEnabled = _uiState.value.preferences.gameTurboEnabled
        val autoBoost = _uiState.value.preferences.autoBoostOnLaunch
        val shouldOptimize = autoBoost || profile == PerformanceProfile.TURBO

        ConsoleAudioHelper.playLaunch(_uiState.value.preferences.soundEffectsEnabled)

        viewModelScope.launch {
            val brightnessTarget = when (profile) {
                PerformanceProfile.BATTERY_SAVER -> 0.30f
                PerformanceProfile.BALANCED -> -1f
                PerformanceProfile.TURBO -> 1.0f
            }

            if (shouldOptimize) {
                _uiState.value = _uiState.value.copy(
                    optimizingGameLabel = target?.label ?: "Juego",
                    optimizingProfileLabel = profile.label
                )
                val boostResult = withContext(Dispatchers.IO) {
                    DeviceTelemetry.boostRam(app, excludePackage = packageName)
                }
                _uiState.value = _uiState.value.copy(telemetry = boostResult.snapshotAfter)
                if (profile == PerformanceProfile.TURBO && DeviceTelemetry.hasDndPermission(app)) {
                    DeviceTelemetry.setDndEnabled(app, true)
                }
                delay(650L)
            }

            // Captura el brillo automático y la rotación actual antes de abrir el juego para restaurarlos al volver
            if (DeviceTelemetry.canWriteSettings(app)) {
                pendingDisplaySnapshot = DeviceTelemetry.captureSystemDisplaySnapshot(app)
                DeviceTelemetry.lockManualBrightness(app)
                val orientation = target?.preferredOrientation ?: GameOrientation.AUTO
                if (orientation != GameOrientation.AUTO) {
                    DeviceTelemetry.applyPreferredOrientation(app, orientation)
                }
            }

            if (brightnessTarget > 0f) {
                DeviceTelemetry.applySystemBrightnessIfAllowed(app, brightnessTarget)
            }

            if (turboEnabled && DeviceTelemetry.canDrawOverlays(app)) {
                GameTurboOverlayService.start(
                    context = app,
                    gamePackage = packageName,
                    gameLabel = target?.label ?: "Juego",
                    initialBrightness = brightnessTarget,
                    keepScreenOn = _uiState.value.preferences.keepScreenOn,
                    breakReminderMinutes = _uiState.value.preferences.breakReminderMinutes
                )
            }

            _uiState.value = _uiState.value.copy(
                optimizingGameLabel = null,
                optimizingProfileLabel = null
            )

            val launched = if (
                target?.isRomShortcut == true &&
                !target.romUri.isNullOrBlank() &&
                !target.emulatorPackage.isNullOrBlank()
            ) {
                gamesManager.launchRom(target.romUri, target.emulatorPackage)
            } else {
                gamesManager.launchApp(packageName)
            }
            if (launched) {
                pendingLaunchPackage = packageName
                pendingLaunchTimeMillis = System.currentTimeMillis()
                prefsRepo.recordLaunch(packageName, estimatedMinutes = 0)
                ArcadeHubWidgetProvider.updateAllWidgets(app)
            } else {
                val errMsg = if (target?.isRomShortcut == true) {
                    "El emulador no pudo abrir la ROM/ISO. Verificá que siga existiendo."
                } else {
                    "No se pudo iniciar la aplicación."
                }
                _uiState.value = _uiState.value.copy(statusMessage = errMsg)
            }
        }
    }

    fun exportAndSharePdf(phone: String) {
        viewModelScope.launch {
            val filtered = libraryApps()
            val file = pdfExporter.generateCatalogPdf(filtered)
            val ok = WhatsAppShareHelper.sharePdfViaWhatsApp(
                context = getApplication(),
                pdfFile = file,
                rawPhone = phone
            )
            _uiState.value = _uiState.value.copy(
                statusMessage = if (ok) "PDF generado y listo para compartir." else "No se encontró WhatsApp instalado."
            )
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.value = _uiState.value.copy(
                    isCheckingUpdate = true,
                    updateCheckResult = null,
                    updateBannerDismissed = false
                )
            }
            val result = AppUpdater.checkForUpdates()
            _uiState.value = if (silent) {
                // En segundo plano solo mostramos el banner si realmente hay una versión más nueva
                if (result is UpdateCheckResult.Available) {
                    _uiState.value.copy(
                        updateCheckResult = result,
                        updateBannerDismissed = false
                    )
                } else {
                    _uiState.value
                }
            } else {
                _uiState.value.copy(
                    isCheckingUpdate = false,
                    updateCheckResult = result,
                    updateBannerDismissed = false
                )
            }
        }
    }

    fun dismissUpdateBanner() {
        _uiState.value = _uiState.value.copy(updateBannerDismissed = true)
    }

    fun downloadAndInstallUpdate(url: String) {
        if (_uiState.value.downloadProgress != null) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(downloadProgress = 0f)
            val result = AppUpdater.downloadApk(getApplication(), url) { progress ->
                _uiState.value = _uiState.value.copy(downloadProgress = progress)
            }
            _uiState.value = _uiState.value.copy(downloadProgress = null)
            result.onSuccess { file ->
                val launched = AppUpdater.installApk(getApplication(), file)
                if (!launched) {
                    _uiState.value = _uiState.value.copy(
                        statusMessage = "Habilitá 'Instalar apps desconocidas' para completar la actualización."
                    )
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    statusMessage = err.localizedMessage ?: "Error al descargar el APK."
                )
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun libraryApps(): List<InstalledAppItem> {
        val state = _uiState.value
        val q = state.searchQuery.trim().lowercase()
        val filtered = state.allApps.filter { app ->
            if (!app.isInLibrary) return@filter false
            if (state.favoritesOnly && !app.isFavorite) return@filter false
            if (state.selectedCategory != null && app.category != state.selectedCategory) return@filter false
            if (q.isNotEmpty() && !app.label.lowercase().contains(q) && !app.packageName.lowercase().contains(q)) {
                return@filter false
            }
            true
        }
        return when (state.preferences.sortOrder) {
            SortOrder.RECENT -> filtered.sortedByDescending { it.lastLaunchedMillis ?: 0L }
            SortOrder.MOST_PLAYED -> filtered.sortedWith(
                compareByDescending<InstalledAppItem> { it.totalMinutesPlayed }
                    .thenByDescending { it.launchCount }
            )
            SortOrder.ALPHABETICAL -> filtered.sortedBy { it.label.lowercase() }
            SortOrder.FAVORITES_FIRST -> filtered.sortedWith(
                compareByDescending<InstalledAppItem> { it.isFavorite }
                    .thenByDescending { it.launchCount }
                    .thenBy { it.label.lowercase() }
            )
        }
    }
}
