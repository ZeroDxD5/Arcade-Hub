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
    val layoutStyle: LayoutStyle = LayoutStyle.SWITCH_CONSOLE,
    val themeMode: ThemeMode = ThemeMode.DARK
)
