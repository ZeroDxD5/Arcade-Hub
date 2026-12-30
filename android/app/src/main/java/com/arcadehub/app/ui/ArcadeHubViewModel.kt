package com.arcadehub.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arcadehub.app.data.ArcadePreferences
import com.arcadehub.app.data.GameCategory
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.InstalledGamesManager
import com.arcadehub.app.data.LibraryViewMode
import com.arcadehub.app.data.PreferencesRepository
import com.arcadehub.app.data.ThemeMode
import com.arcadehub.app.export.PdfCatalogExporter
import com.arcadehub.app.export.WhatsAppShareHelper
import com.arcadehub.app.updater.AppUpdater
import com.arcadehub.app.updater.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class ArcadeUiState(
    val apps: List<InstalledAppItem> = emptyList(),
    val preferences: ArcadePreferences = ArcadePreferences(),
    val searchQuery: String = "",
    val favoritesOnly: Boolean = false,
    val selectedCategory: GameCategory? = null,
    val isLoading: Boolean = true,
    val updateCheckResult: UpdateCheckResult? = null,
    val isCheckingUpdate: Boolean = false,
    val downloadProgress: Float? = null,
    val statusMessage: String? = null
)

class ArcadeHubViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val gamesManager = InstalledGamesManager(application)
    private val pdfExporter = PdfCatalogExporter(application)

    private val _uiState = MutableStateFlow(ArcadeUiState())
    val uiState: StateFlow<ArcadeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collectLatest { prefs ->
                val loaded = gamesManager.loadInstalledApps(prefs)
                _uiState.value = _uiState.value.copy(
                    apps = loaded,
                    preferences = prefs,
                    isLoading = false
                )
            }
        }
    }

    fun updateSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun toggleFavoritesOnly() {
        _uiState.value = _uiState.value.copy(favoritesOnly = !_uiState.value.favoritesOnly)
    }

    fun selectCategory(category: GameCategory?) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch { prefsRepo.toggleFavorite(packageName) }
    }

    fun toggleHidden(packageName: String) {
        viewModelScope.launch { prefsRepo.toggleHidden(packageName) }
    }

    fun setCategory(packageName: String, category: GameCategory) {
        viewModelScope.launch { prefsRepo.setCategory(packageName, category) }
    }

    fun setHideNonGames(hide: Boolean) {
        viewModelScope.launch { prefsRepo.setHideNonGames(hide) }
    }

    fun setViewMode(mode: LibraryViewMode) {
        viewModelScope.launch { prefsRepo.setViewMode(mode) }
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.preferences.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        viewModelScope.launch { prefsRepo.setThemeMode(next) }
    }

    fun launchApp(packageName: String) {
        val launched = gamesManager.launchApp(packageName)
        if (launched) {
            viewModelScope.launch { prefsRepo.recordLaunch(packageName, estimatedMinutes = 15) }
        } else {
            _uiState.value = _uiState.value.copy(statusMessage = "No se pudo iniciar la aplicación.")
        }
    }

    fun exportAndSharePdf(phone: String) {
        viewModelScope.launch {
            val filtered = filteredApps()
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

    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCheckingUpdate = true, updateCheckResult = null)
            val result = AppUpdater.checkForUpdates()
            _uiState.value = _uiState.value.copy(isCheckingUpdate = false, updateCheckResult = result)
        }
    }

    fun downloadAndInstallUpdate(url: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(downloadProgress = 0f)
            val result = AppUpdater.downloadApk(getApplication(), url) { progress ->
                _uiState.value = _uiState.value.copy(downloadProgress = progress)
            }
            _uiState.value = _uiState.value.copy(downloadProgress = null)
            result.onSuccess { file ->
                AppUpdater.installApk(getApplication(), file)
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

    fun filteredApps(): List<InstalledAppItem> {
        val state = _uiState.value
        val q = state.searchQuery.trim().lowercase()
        return state.apps.filter { app ->
            if (state.preferences.hideNonGames && (!app.isDetectedGame || app.isHidden)) return@filter false
            if (state.favoritesOnly && !app.isFavorite) return@filter false
            if (state.selectedCategory != null && app.category != state.selectedCategory) return@filter false
            if (q.isNotEmpty() && !app.label.lowercase().contains(q) && !app.packageName.lowercase().contains(q)) {
                return@filter false
            }
            true
        }
    }
}
