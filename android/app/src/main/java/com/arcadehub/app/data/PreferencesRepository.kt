package com.arcadehub.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.arcadeDataStore by preferencesDataStore(name = "arcade_hub_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorite_packages")
        val HIDDEN_APPS = stringSetPreferencesKey("hidden_non_game_packages")
        val CATEGORIES_JSON = stringPreferencesKey("categories_json")
        val LAUNCH_COUNTS_JSON = stringPreferencesKey("launch_counts_json")
        val PLAY_MINUTES_JSON = stringPreferencesKey("play_minutes_json")
        val LAST_LAUNCHED_JSON = stringPreferencesKey("last_launched_json")
        val HIDE_NON_GAMES = booleanPreferencesKey("hide_non_games")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<ArcadePreferences> = context.arcadeDataStore.data.map { prefs ->
        ArcadePreferences(
            favoritePackages = prefs[Keys.FAVORITES] ?: emptySet(),
            hiddenNonGamePackages = prefs[Keys.HIDDEN_APPS] ?: emptySet(),
            customCategories = decodeStringMap(prefs[Keys.CATEGORIES_JSON])
                .mapValues { GameCategory.fromStored(it.value) },
            launchCounts = decodeIntMap(prefs[Keys.LAUNCH_COUNTS_JSON]),
            playMinutes = decodeIntMap(prefs[Keys.PLAY_MINUTES_JSON]),
            lastLaunched = decodeLongMap(prefs[Keys.LAST_LAUNCHED_JSON]),
            hideNonGames = prefs[Keys.HIDE_NON_GAMES] ?: true,
            viewMode = runCatching {
                LibraryViewMode.valueOf(prefs[Keys.VIEW_MODE] ?: LibraryViewMode.GRID.name)
            }.getOrDefault(LibraryViewMode.GRID),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK)
        )
    }

    suspend fun toggleFavorite(packageName: String) {
        context.arcadeDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITES] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.FAVORITES] = current
        }
    }

    suspend fun toggleHidden(packageName: String) {
        context.arcadeDataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_APPS] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.HIDDEN_APPS] = current
        }
    }

    suspend fun setCategory(packageName: String, category: GameCategory) {
        context.arcadeDataStore.edit { prefs ->
            val current = decodeStringMap(prefs[Keys.CATEGORIES_JSON]).toMutableMap()
            current[packageName] = category.name
            prefs[Keys.CATEGORIES_JSON] = encodeMap(current)
        }
    }

    suspend fun recordLaunch(packageName: String, estimatedMinutes: Int = 0) {
        val now = System.currentTimeMillis()
        context.arcadeDataStore.edit { prefs ->
            val counts = decodeIntMap(prefs[Keys.LAUNCH_COUNTS_JSON]).toMutableMap()
            counts[packageName] = (counts[packageName] ?: 0) + 1
            prefs[Keys.LAUNCH_COUNTS_JSON] = encodeMap(counts)

            if (estimatedMinutes > 0) {
                val mins = decodeIntMap(prefs[Keys.PLAY_MINUTES_JSON]).toMutableMap()
                mins[packageName] = (mins[packageName] ?: 0) + estimatedMinutes
                prefs[Keys.PLAY_MINUTES_JSON] = encodeMap(mins)
            }

            val last = decodeLongMap(prefs[Keys.LAST_LAUNCHED_JSON]).toMutableMap()
            last[packageName] = now
            prefs[Keys.LAST_LAUNCHED_JSON] = encodeMap(last)
        }
    }

    suspend fun setHideNonGames(hide: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.HIDE_NON_GAMES] = hide
        }
    }

    suspend fun setViewMode(mode: LibraryViewMode) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.VIEW_MODE] = mode.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    private fun encodeMap(map: Map<String, Any>): String {
        val json = JSONObject()
        map.forEach { (k, v) -> json.put(k, v) }
        return json.toString()
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                json.keys().forEach { key -> put(key, json.optString(key)) }
            }
        }.getOrDefault(emptyMap())
    }

    private fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                json.keys().forEach { key -> put(key, json.optInt(key, 0)) }
            }
        }.getOrDefault(emptyMap())
    }

    private fun decodeLongMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                json.keys().forEach { key -> put(key, json.optLong(key, 0L)) }
            }
        }.getOrDefault(emptyMap())
    }
}
