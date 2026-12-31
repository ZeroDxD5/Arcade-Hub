package com.arcadehub.app.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CoverSearchResult(
    val title: String,
    val source: String,
    val imageUrl: String,
    val fallbackUrl: String? = null
)

object CoverSearchHelper {

    suspend fun searchCovers(rawQuery: String): Result<List<CoverSearchResult>> =
        withContext(Dispatchers.IO) {
            val cleaned = rawQuery.trim()
            if (cleaned.isEmpty()) return@withContext Result.success(emptyList())

            runCatching {
                val encoded = URLEncoder.encode(cleaned, "UTF-8")
                val combined = mutableListOf<CoverSearchResult>()
                combined.addAll(querySteamCovers(encoded))
                combined.addAll(queryStoreCovers(encoded))
                combined.distinctBy { it.imageUrl }.take(12)
            }
        }

    suspend fun downloadCoverBitmap(result: CoverSearchResult): Bitmap? =
        withContext(Dispatchers.IO) {
            fetchBitmap(result.imageUrl) ?: result.fallbackUrl?.let { fetchBitmap(it) }
        }

    suspend fun fetchThumbnail(url: String): Bitmap? =
        withContext(Dispatchers.IO) { fetchBitmap(url) }

    fun openWebImageSearch(context: Context, query: String) {
        val encoded = runCatching { URLEncoder.encode("$query cover art", "UTF-8") }.getOrDefault(query)
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?tbm=isch&q=$encoded")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun querySteamCovers(encodedQuery: String): List<CoverSearchResult> {
        return runCatching {
            val url = "https://store.steampowered.com/api/storesearch/?term=$encodedQuery&l=spanish&cc=US"
            val body = httpGetString(url) ?: return@runCatching emptyList()
            val root = JSONObject(body)
            val items = root.optJSONArray("items") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(items.length(), 6)) {
                    val obj = items.optJSONObject(i) ?: continue
                    val id = obj.optInt("id", 0)
                    val name = obj.optString("name").trim()
                    val tiny = obj.optString("tiny_image").trim().ifBlank { null }
                    if (id > 0 && name.isNotEmpty()) {
                        add(
                            CoverSearchResult(
                                title = name,
                                source = "Portada HD",
                                imageUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/$id/library_600x900.jpg",
                                fallbackUrl = tiny
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun queryStoreCovers(encodedQuery: String): List<CoverSearchResult> {
        return runCatching {
            val url = "https://itunes.apple.com/search?term=$encodedQuery&entity=software&limit=6"
            val body = httpGetString(url) ?: return@runCatching emptyList()
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val name = obj.optString("trackName").trim()
                    val rawArt = obj.optString("artworkUrl100").trim()
                    if (name.isNotEmpty() && rawArt.startsWith("https://")) {
                        val hdArt = rawArt
                            .replace("100x100bb", "512x512bb")
                            .replace("100x100", "512x512")
                        add(
                            CoverSearchResult(
                                title = name,
                                source = "App Icon HD",
                                imageUrl = hdArt,
                                fallbackUrl = rawArt
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun httpGetString(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "ArcadeHub-Android")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchBitmap(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ArcadeHub-Android")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
