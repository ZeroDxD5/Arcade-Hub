package com.arcadehub.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.arcadehub.app.stats.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledGamesManager(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun loadInstalledApps(prefs: ArcadePreferences): List<InstalledAppItem> =
        withContext(Dispatchers.IO) {
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }

            val ownPackage = context.packageName
            val systemUsageMinutes = UsageStatsHelper.queryForegroundMinutes(context)

            resolved
                .mapNotNull { it.activityInfo?.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != ownPackage }
                .map { appInfo ->
                    val packageName = appInfo.packageName
                    val label = pm.getApplicationLabel(appInfo).toString()
                    val versionName = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).versionName
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getPackageInfo(packageName, 0).versionName
                        }
                    }.getOrNull().orEmpty().ifBlank { "1.0" }

                    val detectedGame = isGameApp(appInfo)
                    val category = prefs.customCategories[packageName] ?: inferCategory(label, packageName)
                    val isInLibrary = when {
                        prefs.addedPackages.contains(packageName) -> true
                        prefs.removedPackages.contains(packageName) -> false
                        else -> detectedGame
                    }

                    val assignedFolders = prefs.gameFolders[packageName] ?: setOf(defaultFolderFor(category))
                    val localMins = prefs.playMinutes[packageName] ?: 0
                    val systemMins = systemUsageMinutes[packageName] ?: 0
                    val mergedMinutes = maxOf(localMins, systemMins)

                    InstalledAppItem(
                        packageName = packageName,
                        label = label,
                        versionName = versionName,
                        isDetectedGame = detectedGame,
                        icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull(),
                        customCoverPath = prefs.customCoverPaths[packageName],
                        isFavorite = prefs.favoritePackages.contains(packageName),
                        isInLibrary = isInLibrary,
                        category = category,
                        folders = assignedFolders,
                        notes = prefs.gameNotes[packageName].orEmpty(),
                        performanceProfile = prefs.gameProfiles[packageName] ?: prefs.defaultProfile,
                        launchCount = prefs.launchCounts[packageName] ?: 0,
                        totalMinutesPlayed = mergedMinutes,
                        lastLaunchedMillis = prefs.lastLaunched[packageName]
                    )
                }
                .sortedWith(
                    compareByDescending<InstalledAppItem> { it.isFavorite }
                        .thenByDescending { it.launchCount }
                        .thenBy { it.label.lowercase() }
                )
        }

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun isGameApp(info: ApplicationInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && info.category == ApplicationInfo.CATEGORY_GAME) {
            return true
        }
        @Suppress("DEPRECATION")
        if ((info.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
            return true
        }
        val pkg = info.packageName.lowercase()
        val keywords = listOf("game", "games", "gaming", "arcade", "play.", "chess", "racing", "soccer", "craft", "ppsspp", "retroarch", "aether", "armsx2", "nethersx2", "dolphin", "citra", "drastic")
        return keywords.any { pkg.contains(it) }
    }

    private fun inferCategory(label: String, packageName: String): GameCategory {
        val haystack = "$label $packageName".lowercase()
        return when {
            listOf("ppsspp", "retroarch", "dolphin", "citra", "aether", "armsx2", "nethersx2", "drastic", "duckstation", "emulator", "emu").any { haystack.contains(it) } -> GameCategory.EMULADORES
            listOf("race", "racing", "drift", "asphalt", "kart").any { haystack.contains(it) } -> GameCategory.CARRERAS
            listOf("fc", "fifa", "football", "soccer", "nba", "sport").any { haystack.contains(it) } -> GameCategory.DEPORTES
            listOf("chess", "tactic", "clash", "strategy", "civilization").any { haystack.contains(it) } -> GameCategory.ESTRATEGIA
            listOf("rpg", "genshin", "honkai", "diablo", "quest").any { haystack.contains(it) } -> GameCategory.RPG
            listOf("call of duty", "pubg", "brawl", "strike", "shooter", "action").any { haystack.contains(it) } -> GameCategory.ACCION
            listOf("adventure", "minecraft", "terraria", "hollow", "zelda").any { haystack.contains(it) } -> GameCategory.AVENTURA
            listOf("indie", "balatro", "stardew", "celeste", "vampire").any { haystack.contains(it) } -> GameCategory.INDIE
            else -> GameCategory.OTRO
        }
    }

    private fun defaultFolderFor(category: GameCategory): String = when (category) {
        GameCategory.EMULADORES -> "Emuladores"
        GameCategory.ACCION, GameCategory.CARRERAS, GameCategory.DEPORTES -> "Acción"
        GameCategory.INDIE, GameCategory.AVENTURA -> "Indie"
        else -> "Otros"
    }
}
