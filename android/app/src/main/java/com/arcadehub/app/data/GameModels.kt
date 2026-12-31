package com.arcadehub.app.data

import android.graphics.drawable.Drawable

enum class GameCategory(val label: String) {
    ACCION("Acción"),
    AVENTURA("Aventura"),
    CARRERAS("Carreras"),
    DEPORTES("Deportes"),
    ESTRATEGIA("Estrategia"),
    RPG("RPG"),
    INDIE("Indie"),
    OTRO("Otro");

    companion object {
        fun fromStored(value: String?): GameCategory =
            entries.firstOrNull { it.name == value } ?: OTRO
    }
}

enum class LibraryViewMode {
    GRID,
    CAROUSEL
}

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
    val isFavorite: Boolean = false,
    val isInLibrary: Boolean = false,
    val category: GameCategory = GameCategory.OTRO,
    val launchCount: Int = 0,
    val totalMinutesPlayed: Int = 0,
    val lastLaunchedMillis: Long? = null
)

data class ArcadePreferences(
    val favoritePackages: Set<String> = emptySet(),
    val addedPackages: Set<String> = emptySet(),
    val removedPackages: Set<String> = emptySet(),
    val customCategories: Map<String, GameCategory> = emptyMap(),
    val launchCounts: Map<String, Int> = emptyMap(),
    val playMinutes: Map<String, Int> = emptyMap(),
    val lastLaunched: Map<String, Long> = emptyMap(),
    val viewMode: LibraryViewMode = LibraryViewMode.GRID,
    val themeMode: ThemeMode = ThemeMode.DARK
)
