package com.caduco.music.data.repository

import android.content.Context
import android.net.Uri
import com.caduco.music.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ArtworkRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val coversDir: File by lazy {
        val dir = File(context.filesDir, "covers")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    fun getLocalCoverFile(trackId: Long): File {
        return File(coversDir, "track_$trackId.jpg")
    }

    fun hasLocalCover(trackId: Long): Boolean {
        val f = getLocalCoverFile(trackId)
        return f.exists() && f.length() > 500
    }

    fun getArtworkUri(track: Track): String? {
        val localCover = getLocalCoverFile(track.id)
        if (localCover.exists() && localCover.length() > 500) {
            return "file://${localCover.absolutePath}"
        }
        return track.artworkUri
    }

    suspend fun fetchAndSaveArtwork(track: Track): String? = withContext(Dispatchers.IO) {
        val localCover = getLocalCoverFile(track.id)
        if (localCover.exists() && localCover.length() > 500) {
            return@withContext "file://${localCover.absolutePath}"
        }

        val cleanTitle = cleanTerm(track.title)
        val cleanArtist = cleanTerm(track.artist)
        val query = "$cleanArtist $cleanTitle".trim()
        if (query.isBlank()) return@withContext track.artworkUri

        // 1. Try iTunes Search API
        val itunesArt = fetchFromItunes(query)
        if (itunesArt != null) {
            val saved = downloadImage(itunesArt, localCover)
            if (saved) return@withContext "file://${localCover.absolutePath}"
        }

        // 2. Try Deezer Search API
        val deezerArt = fetchFromDeezer(query)
        if (deezerArt != null) {
            val saved = downloadImage(deezerArt, localCover)
            if (saved) return@withContext "file://${localCover.absolutePath}"
        }

        track.artworkUri
    }

    private fun fetchFromItunes(query: String): String? {
        try {
            val url = "https://itunes.apple.com/search?term=${URLEncoder.encode(query, "UTF-8")}&media=music&limit=1"
            val req = Request.Builder().url(url).header("User-Agent", "CaducoMusic/1.0").build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: return null
                    val json = JSONObject(body)
                    if (json.optInt("resultCount", 0) > 0) {
                        val first = json.optJSONArray("results")?.optJSONObject(0)
                        val rawArt = first?.optString("artworkUrl100")
                        if (!rawArt.isNullOrBlank()) {
                            return rawArt.replace("100x100bb.jpg", "600x600bb.jpg")
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun fetchFromDeezer(query: String): String? {
        try {
            val url = "https://api.deezer.com/search?q=${URLEncoder.encode(query, "UTF-8")}&limit=1"
            val req = Request.Builder().url(url).header("User-Agent", "CaducoMusic/1.0").build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: return null
                    val json = JSONObject(body)
                    val data = json.optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        val album = data.optJSONObject(0)?.optJSONObject("album")
                        val art = album?.optString("cover_xl")
                            ?: album?.optString("cover_big")
                            ?: album?.optString("cover_medium")
                        if (!art.isNullOrBlank()) {
                            return art
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun downloadImage(imageUrl: String, targetFile: File): Boolean {
        try {
            val req = Request.Builder().url(imageUrl).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val bytes = resp.body?.bytes() ?: return false
                    if (bytes.size > 500) {
                        FileOutputStream(targetFile).use { it.write(bytes) }
                        return true
                    }
                }
            }
        } catch (_: Exception) {}
        return false
    }

    private fun cleanTerm(term: String): String {
        return term.replace(Regex("(?i)\\b(feat|ft|official|music|video|audio|lyrics|hd|4k|hq|remix|slowed|reverb|remastered|\\d{4})\\b"), "")
            .replace(Regex("[\\[\\]\\(\\)\\{\\}_\\-\\.]"), " ")
            .trim()
    }
}
