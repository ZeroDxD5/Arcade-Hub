package com.arcadehub.app.data

import android.graphics.drawable.Drawable
import java.util.Locale

enum class GameCategory(val label: String) {
    ACCION("Acción"),
    AVENTURA("Aventura"),
    CARRERAS("Carreras"),
    DEPORTES("Deportes"),
    ESTRATEGIA("Estrategia"),
    RPG("RPG"),
    INDIE("Indie"),
    EMULADORES("Emuladores"),
    OTRO("Otros");

    companion object {
        fun fromStored(value: String?): GameCategory =
            entries.firstOrNull { it.name == value } ?: OTRO
    }
}

val DEFAULT_CONSOLE_FOLDERS = listOf("Todos", "Emuladores", "Acción", "Indie", "Otros")

enum class PerformanceProfile(val label: String, val shortLabel: String) {
    BATTERY_SAVER("Ahorro", "Ahorro"),
    BALANCED("Equilibrado", "Normal"),
    TURBO("Modo Turbo", "Turbo");

    companion object {
        fun fromStored(value: String?): PerformanceProfile =
            entries.firstOrNull { it.name == value } ?: BALANCED
    }
}

enum class GameProgressStatus(val label: String, val shortLabel: String) {
    NONE("Sin etiqueta", ""),
    PLAYING("Jugando", "Jugando"),
    COMPLETED("Completado 100%", "100%"),
    BACKLOG("Pendiente", "Pendiente"),
    PAUSED("Pausado", "Pausado");

    companion object {
        fun fromStored(value: String?): GameProgressStatus =
            entries.firstOrNull { it.name == value } ?: NONE
    }
}

enum class GameOrientation(val label: String, val shortLabel: String) {
    AUTO("Automática", "Auto"),
    LANDSCAPE("Forzar Horizontal", "Horizontal"),
    PORTRAIT("Forzar Vertical", "Vertical");

    companion object {
        fun fromStored(value: String?): GameOrientation =
            entries.firstOrNull { it.name == value } ?: AUTO
    }
}

enum class LayoutStyle(val label: String, val subtitle: String) {
    SWITCH_CONSOLE(
        label = "Consola Horizontal",
        subtitle = "Carrusel gigante estilo Nintendo Switch"
    ),
    CYBERPUNK_HUD(
        label = "Terminal Cyberpunk",
        subtitle = "HUD angular negro puro y monoespaciado"
    ),
    BENTO_DASHBOARD(
        label = "Panel Bento",
        subtitle = "Mosaico asimétrico estilo Xbox / Steam"
    ),
    PHYSICAL_SHELF(
        label = "Estantería Retro",
        subtitle = "Cajas físicas 3D sobre repisas"
    );

    companion object {
        fun fromStored(value: String?): LayoutStyle =
            entries.firstOrNull { it.name == value } ?: SWITCH_CONSOLE
    }
}

enum class SortOrder(val label: String) {
    RECENT("Recientes"),
    MOST_PLAYED("Más jugados (horas)"),
    ALPHABETICAL("Alfabético (A-Z)"),
    FAVORITES_FIRST("Favoritos primero");

    companion object {
        fun fromStored(value: String?): SortOrder =
            entries.firstOrNull { it.name == value } ?: FAVORITES_FIRST
    }
}

enum class WallpaperMode(val label: String) {
    DEFAULT("Predeterminado"),
    PSP_WAVES("Ondas PSP/PS3"),
    NEON_PARTICLES("Partículas Neón"),
    CUSTOM_IMAGE("Imagen propia");

    companion object {
        fun fromStored(value: String?): WallpaperMode =
            entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

data class RomShortcut(
    val id: String,
    val name: String,
    val uriString: String,
    val emulatorPackage: String,
    val coverPath: String? = null
)

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val versionName: String,
    val isDetectedGame: Boolean,
    val icon: Drawable?,
    val customCoverPath: String? = null,
    val isFavorite: Boolean = false,
    val isInLibrary: Boolean = false,
    val isRomShortcut: Boolean = false,
    val romUri: String? = null,
    val emulatorPackage: String? = null,
    val category: GameCategory = GameCategory.OTRO,
    val folders: Set<String> = emptySet(),
    val notes: String = "",
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val progressStatus: GameProgressStatus = GameProgressStatus.NONE,
    val preferredOrientation: GameOrientation = GameOrientation.AUTO,
    val launchCount: Int = 0,
    val totalMinutesPlayed: Int = 0,
    val lastLaunchedMillis: Long? = null
) {
    fun formattedPlayStats(): String {
        val hours = totalMinutesPlayed / 60f
        val hoursLabel = String.format(Locale.US, "%.1f hs", hours)
        val launchWord = if (launchCount == 1) "inicio" else "inicios"
        return "$hoursLabel • $launchCount $launchWord"
    }
}

data class ArcadePreferences(
    val favoritePackages: Set<String> = emptySet(),
    val addedPackages: Set<String> = emptySet(),
    val removedPackages: Set<String> = emptySet(),
    val romShortcuts: List<RomShortcut> = emptyList(),
    val customFolders: Set<String> = emptySet(),
    val gameFolders: Map<String, Set<String>> = emptyMap(),
    val customCoverPaths: Map<String, String> = emptyMap(),
    val gameNotes: Map<String, String> = emptyMap(),
    val customCategories: Map<String, GameCategory> = emptyMap(),
    val gameProfiles: Map<String, PerformanceProfile> = emptyMap(),
    val gameProgress: Map<String, GameProgressStatus> = emptyMap(),
    val gameOrientations: Map<String, GameOrientation> = emptyMap(),
    val defaultProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val autoBoostOnLaunch: Boolean = false,
    val gameTurboEnabled: Boolean = false,
    val keepScreenOn: Boolean = false,
    val breakReminderMinutes: Int = 0,
    val bestCpsRecord: Float = 0f,
    val soundEffectsEnabled: Boolean = true,
    val landscapeLocked: Boolean = false,
    val sortOrder: SortOrder = SortOrder.FAVORITES_FIRST,
    val wallpaperMode: WallpaperMode = WallpaperMode.DEFAULT,
    val customWallpaperPath: String? = null,
    val wallpaperOpacity: Float = 0.45f,
    val wallpaperBlurDp: Float = 0f,
    val ambilightEnabled: Boolean = true,
    val launchCounts: Map<String, Int> = emptyMap(),
    val playMinutes: Map<String, Int> = emptyMap(),
    val lastLaunched: Map<String, Long> = emptyMap(),
    val layoutStyle: LayoutStyle = LayoutStyle.SWITCH_CONSOLE,
    val themeMode: ThemeMode = ThemeMode.DARK
)
