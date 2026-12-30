package com.arcadehub.app.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.arcadehub.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val normalizedVersion: String,
    val title: String,
    val releaseNotes: String,
    val downloadUrl: String?,
    val fileSizeBytes: Long,
    val isUpdateAvailable: Boolean
)

sealed interface UpdateCheckResult {
    data class Available(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestTag: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdater {

    private const val ACCEPT_HEADER = "application/vnd.github+json"
    private const val USER_AGENT_HEADER = "ArcadeHub-Android"

    /**
     * Consulta BuildConfig.APP_RELEASE_URL enviando SIEMPRE:
     *  - Accept: application/vnd.github+json
     *  - User-Agent: ArcadeHub-Android
     *  - Authorization: Bearer <token> SOLO si BuildConfig.APP_UPDATE_TOKEN no está vacío.
     */
    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val urlString = BuildConfig.APP_RELEASE_URL.trim()
        if (urlString.isEmpty()) {
            return@withContext UpdateCheckResult.Error("APP_RELEASE_URL no está configurada.")
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Accept", ACCEPT_HEADER)
                setRequestProperty("User-Agent", USER_AGENT_HEADER)

                val token = BuildConfig.APP_UPDATE_TOKEN.trim()
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            val statusCode = connection.responseCode
            val body = (if (statusCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            if (statusCode !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "GitHub Releases respondió HTTP $statusCode."
                )
            }

            val json = JSONObject(body)
            val rawTag = json.optString("tag_name").trim()
            val remoteVersion = rawTag.removePrefix("v").removePrefix("V").trim()
            val currentVersion = BuildConfig.APP_VERSION_NAME.removePrefix("v").removePrefix("V").trim()

            val assets = json.optJSONArray("assets")
            val firstAsset = if (assets != null && assets.length() > 0) assets.optJSONObject(0) else null
            val downloadUrl = firstAsset?.optString("browser_download_url")?.takeIf { it.isNotBlank() }
            val fileSize = firstAsset?.optLong("size", 0L) ?: 0L

            val hasUpdate = isNewerVersion(remoteVersion, currentVersion)
            val info = ReleaseInfo(
                tagName = rawTag,
                normalizedVersion = remoteVersion,
                title = json.optString("name").ifBlank { rawTag },
                releaseNotes = json.optString("body").ifBlank { "Sin notas de versión." },
                downloadUrl = downloadUrl,
                fileSizeBytes = fileSize,
                isUpdateAvailable = hasUpdate
            )

            if (hasUpdate) {
                UpdateCheckResult.Available(info)
            } else {
                UpdateCheckResult.UpToDate(currentVersion, rawTag.ifBlank { currentVersion })
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "No se pudo consultar la actualización.")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", USER_AGENT_HEADER)

                val token = BuildConfig.APP_UPDATE_TOKEN.trim()
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            if (connection.responseCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Descarga fallida (HTTP ${connection.responseCode}).")
                )
            }

            val totalBytes = connection.contentLengthLong.coerceAtLeast(1L)
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "arcade-hub-update.apk")

            connection.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(8192)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                    output.flush()
                }
            }

            onProgress(1f)
            Result.success(apkFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permissionIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permissionIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }
}
