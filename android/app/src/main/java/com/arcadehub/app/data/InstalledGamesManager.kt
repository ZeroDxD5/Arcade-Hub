package com.arcadehub.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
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

            val installedItems = resolved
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
                        progressStatus = prefs.gameProgress[packageName] ?: GameProgressStatus.NONE,
                        preferredOrientation = prefs.gameOrientations[packageName] ?: GameOrientation.AUTO,
                        launchCount = prefs.launchCounts[packageName] ?: 0,
                        totalMinutesPlayed = mergedMinutes,
                        lastLaunchedMillis = prefs.lastLaunched[packageName]
                    )
                }

            val iconByPackage = installedItems.associateBy({ it.packageName }, { it.icon })
            val labelByPackage = installedItems.associateBy({ it.packageName }, { it.label })

            val romItems = prefs.romShortcuts.map { rom ->
                val pkgKey = "rom:${rom.id}"
                val category = prefs.customCategories[pkgKey] ?: GameCategory.EMULADORES
                val assignedFolders = prefs.gameFolders[pkgKey] ?: setOf("Emuladores")
                val emuLabel = labelByPackage[rom.emulatorPackage] ?: rom.emulatorPackage.substringAfterLast('.')
                InstalledAppItem(
                    packageName = pkgKey,
                    label = rom.name,
                    versionName = "ROM • $emuLabel",
                    isDetectedGame = true,
                    icon = iconByPackage[rom.emulatorPackage],
                    customCoverPath = prefs.customCoverPaths[pkgKey] ?: rom.coverPath,
                    isFavorite = prefs.favoritePackages.contains(pkgKey),
                    isInLibrary = true,
                    isRomShortcut = true,
                    romUri = rom.uriString,
                    emulatorPackage = rom.emulatorPackage,
                    category = category,
                    folders = assignedFolders,
                    notes = prefs.gameNotes[pkgKey].orEmpty(),
                    performanceProfile = prefs.gameProfiles[pkgKey] ?: prefs.defaultProfile,
                    progressStatus = prefs.gameProgress[pkgKey] ?: GameProgressStatus.NONE,
                    preferredOrientation = prefs.gameOrientations[pkgKey] ?: GameOrientation.AUTO,
                    launchCount = prefs.launchCounts[pkgKey] ?: 0,
                    totalMinutesPlayed = prefs.playMinutes[pkgKey] ?: 0,
                    lastLaunchedMillis = prefs.lastLaunched[pkgKey]
                )
            }

            (installedItems + romItems)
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

    fun launchRom(romUriString: String, emulatorPackage: String): Boolean {
        val uri = runCatching { Uri.parse(romUriString) }.getOrNull() ?: return false
        val primary = Intent(Intent.ACTION_VIEW).apply {
            setData(uri)
            setPackage(emulatorPackage)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(primary)
            true
        }.getOrDefault(false)
        if (opened) return true

        val fallback = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "*/*")
            setPackage(emulatorPackage)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    fun isEmulatorApp(label: String, packageName: String): Boolean {
        val haystack = "$label $packageName".lowercase()
        val keywords = listOf(
            "armsx2", "nethersx2", "aethersx2", "ppsspp", "retroarch", "dolphin",
            "citra", "lime3ds", "drastic", "melonds", "duckstation", "yuzu",
            "sudachi", "ryujinx", "skyline", "winlator", "vita3k", "flycast",
            "mupen64", "scummvm", "myboy", "pizzaboy", "epsxe", "redream",
            "snes9x", "emulator", "emulador", "emu"
        )
        return keywords.any { haystack.contains(it) }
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
        val keywords = listOf("game", "games", "gaming", "arcade", "play.", "chess", "racing", "soccer", "craft", "ppsspp", "retroarch", "aether", "armsx2", "nethersx2", "dolphin", "citra", "drastic", "duckstation")
        return keywords.any { pkg.contains(it) }
    }

    private fun inferCategory(label: String, packageName: String): GameCategory {
        val haystack = "$label $packageName".lowercase()
        return when {
            isEmulatorApp(label, packageName) -> GameCategory.EMULADORES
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
