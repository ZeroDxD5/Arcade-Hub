package com.arcadehub.app.data

import android.content.Context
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
        val ADDED_PACKAGES = stringSetPreferencesKey("added_packages")
        val REMOVED_PACKAGES = stringSetPreferencesKey("removed_packages")
        val CATEGORIES_JSON = stringPreferencesKey("categories_json")
        val GAME_PROFILES_JSON = stringPreferencesKey("game_profiles_json")
        val DEFAULT_PROFILE = stringPreferencesKey("default_profile")
        val GAME_TURBO_ENABLED = booleanPreferencesKey("game_turbo_enabled")
        val LAUNCH_COUNTS_JSON = stringPreferencesKey("launch_counts_json")
        val PLAY_MINUTES_JSON = stringPreferencesKey("play_minutes_json")
        val LAST_LAUNCHED_JSON = stringPreferencesKey("last_launched_json")
        val LAYOUT_STYLE = stringPreferencesKey("layout_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<ArcadePreferences> = context.arcadeDataStore.data.map { prefs ->
        ArcadePreferences(
            favoritePackages = prefs[Keys.FAVORITES] ?: emptySet(),
            addedPackages = prefs[Keys.ADDED_PACKAGES] ?: emptySet(),
            removedPackages = prefs[Keys.REMOVED_PACKAGES] ?: emptySet(),
            customCategories = decodeStringMap(prefs[Keys.CATEGORIES_JSON])
                .mapValues { GameCategory.fromStored(it.value) },
            gameProfiles = decodeStringMap(prefs[Keys.GAME_PROFILES_JSON])
                .mapValues { PerformanceProfile.fromStored(it.value) },
            defaultProfile = PerformanceProfile.fromStored(prefs[Keys.DEFAULT_PROFILE]),
            gameTurboEnabled = prefs[Keys.GAME_TURBO_ENABLED] ?: false,
            launchCounts = decodeIntMap(prefs[Keys.LAUNCH_COUNTS_JSON]),
            playMinutes = decodeIntMap(prefs[Keys.PLAY_MINUTES_JSON]),
            lastLaunched = decodeLongMap(prefs[Keys.LAST_LAUNCHED_JSON]),
            layoutStyle = LayoutStyle.fromStored(prefs[Keys.LAYOUT_STYLE]),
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

    suspend fun setPackageInLibrary(packageName: String, include: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            val added = (prefs[Keys.ADDED_PACKAGES] ?: emptySet()).toMutableSet()
            val removed = (prefs[Keys.REMOVED_PACKAGES] ?: emptySet()).toMutableSet()
            if (include) {
                added.add(packageName)
                removed.remove(packageName)
            } else {
                added.remove(packageName)
                removed.add(packageName)
            }
            prefs[Keys.ADDED_PACKAGES] = added
            prefs[Keys.REMOVED_PACKAGES] = removed
        }
    }

    suspend fun setCategory(packageName: String, category: GameCategory) {
        context.arcadeDataStore.edit { prefs ->
            val current = decodeStringMap(prefs[Keys.CATEGORIES_JSON]).toMutableMap()
            current[packageName] = category.name
            prefs[Keys.CATEGORIES_JSON] = encodeMap(current)
        }
    }

    suspend fun setGameProfile(packageName: String, profile: PerformanceProfile) {
        context.arcadeDataStore.edit { prefs ->
            val current = decodeStringMap(prefs[Keys.GAME_PROFILES_JSON]).toMutableMap()
            current[packageName] = profile.name
            prefs[Keys.GAME_PROFILES_JSON] = encodeMap(current)
        }
    }

    suspend fun setDefaultProfile(profile: PerformanceProfile) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_PROFILE] = profile.name
        }
    }

    suspend fun setGameTurboEnabled(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GAME_TURBO_ENABLED] = enabled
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

    suspend fun setLayoutStyle(style: LayoutStyle) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.LAYOUT_STYLE] = style.name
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
