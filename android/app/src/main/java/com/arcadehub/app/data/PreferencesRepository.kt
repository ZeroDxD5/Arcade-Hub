package com.arcadehub.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.arcadeDataStore by preferencesDataStore(name = "arcade_hub_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorite_packages")
        val ADDED_PACKAGES = stringSetPreferencesKey("added_packages")
        val REMOVED_PACKAGES = stringSetPreferencesKey("removed_packages")
        val CUSTOM_FOLDERS = stringSetPreferencesKey("custom_folders")
        val GAME_FOLDERS_JSON = stringPreferencesKey("game_folders_json")
        val CUSTOM_COVERS_JSON = stringPreferencesKey("custom_covers_json")
        val GAME_NOTES_JSON = stringPreferencesKey("game_notes_json")
        val CATEGORIES_JSON = stringPreferencesKey("categories_json")
        val GAME_PROFILES_JSON = stringPreferencesKey("game_profiles_json")
        val DEFAULT_PROFILE = stringPreferencesKey("default_profile")
        val AUTO_BOOST_ON_LAUNCH = booleanPreferencesKey("auto_boost_on_launch")
        val GAME_TURBO_ENABLED = booleanPreferencesKey("game_turbo_enabled")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val LANDSCAPE_LOCKED = booleanPreferencesKey("landscape_locked")
        val SORT_ORDER = stringPreferencesKey("sort_order")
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
            customFolders = prefs[Keys.CUSTOM_FOLDERS] ?: emptySet(),
            gameFolders = decodeStringSetMap(prefs[Keys.GAME_FOLDERS_JSON]),
            customCoverPaths = decodeStringMap(prefs[Keys.CUSTOM_COVERS_JSON]),
            gameNotes = decodeStringMap(prefs[Keys.GAME_NOTES_JSON]),
            customCategories = decodeStringMap(prefs[Keys.CATEGORIES_JSON])
                .mapValues { GameCategory.fromStored(it.value) },
            gameProfiles = decodeStringMap(prefs[Keys.GAME_PROFILES_JSON])
                .mapValues { PerformanceProfile.fromStored(it.value) },
            defaultProfile = PerformanceProfile.fromStored(prefs[Keys.DEFAULT_PROFILE]),
            autoBoostOnLaunch = prefs[Keys.AUTO_BOOST_ON_LAUNCH] ?: false,
            gameTurboEnabled = prefs[Keys.GAME_TURBO_ENABLED] ?: false,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: true,
            landscapeLocked = prefs[Keys.LANDSCAPE_LOCKED] ?: false,
            sortOrder = SortOrder.fromStored(prefs[Keys.SORT_ORDER]),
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

    suspend fun addCustomFolder(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty() || DEFAULT_CONSOLE_FOLDERS.any { it.equals(cleaned, ignoreCase = true) }) return
        context.arcadeDataStore.edit { prefs ->
            val current = (prefs[Keys.CUSTOM_FOLDERS] ?: emptySet()).toMutableSet()
            current.add(cleaned)
            prefs[Keys.CUSTOM_FOLDERS] = current
        }
    }

    suspend fun toggleGameFolder(packageName: String, folder: String) {
        context.arcadeDataStore.edit { prefs ->
            val map = decodeStringSetMap(prefs[Keys.GAME_FOLDERS_JSON]).toMutableMap()
            val set = (map[packageName] ?: emptySet()).toMutableSet()
            if (!set.add(folder)) set.remove(folder)
            map[packageName] = set
            prefs[Keys.GAME_FOLDERS_JSON] = encodeStringSetMap(map)
        }
    }

    suspend fun setCustomCoverPath(packageName: String, path: String?) {
        context.arcadeDataStore.edit { prefs ->
            val map = decodeStringMap(prefs[Keys.CUSTOM_COVERS_JSON]).toMutableMap()
            if (path.isNullOrBlank()) {
                map.remove(packageName)
            } else {
                map[packageName] = path
            }
            prefs[Keys.CUSTOM_COVERS_JSON] = encodeMap(map)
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

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SOUND_EFFECTS_ENABLED] = enabled
        }
    }

    suspend fun setGameNote(packageName: String, note: String) {
        context.arcadeDataStore.edit { prefs ->
            val map = decodeStringMap(prefs[Keys.GAME_NOTES_JSON]).toMutableMap()
            val cleaned = note.trim()
            if (cleaned.isEmpty()) {
                map.remove(packageName)
            } else {
                map[packageName] = cleaned
            }
            prefs[Keys.GAME_NOTES_JSON] = encodeMap(map)
        }
    }

    suspend fun setAutoBoostOnLaunch(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.AUTO_BOOST_ON_LAUNCH] = enabled
        }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SORT_ORDER] = order.name
        }
    }

    suspend fun setLandscapeLocked(locked: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.LANDSCAPE_LOCKED] = locked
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

    suspend fun addPlayMinutes(packageName: String, extraMinutes: Int) {
        if (extraMinutes <= 0) return
        context.arcadeDataStore.edit { prefs ->
            val mins = decodeIntMap(prefs[Keys.PLAY_MINUTES_JSON]).toMutableMap()
            mins[packageName] = (mins[packageName] ?: 0) + extraMinutes
            prefs[Keys.PLAY_MINUTES_JSON] = encodeMap(mins)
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

    private fun encodeStringSetMap(map: Map<String, Set<String>>): String {
        val json = JSONObject()
        map.forEach { (k, values) ->
            val arr = JSONArray()
            values.forEach { arr.put(it) }
            json.put(k, arr)
        }
        return json.toString()
    }

    private fun decodeStringSetMap(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                json.keys().forEach { key ->
                    val arr = json.optJSONArray(key) ?: return@forEach
                    val set = buildSet {
                        for (i in 0 until arr.length()) {
                            val value = arr.optString(i).trim()
                            if (value.isNotEmpty()) add(value)
                        }
                    }
                    put(key, set)
                }
            }
        }.getOrDefault(emptyMap())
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
