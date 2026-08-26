package com.caduco.music.data.repository

import android.content.Context
import com.caduco.music.data.model.Lyrics
import com.caduco.music.data.model.LyricsState
import com.caduco.music.data.model.LyricsStatus
import com.caduco.music.data.model.Track
import com.caduco.music.lyrics.LrcParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class LyricsRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val lyricsDir: File by lazy {
        val dir = File(context.filesDir, "lyrics")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    private fun getFileForTrack(trackId: Long): File {
        return File(lyricsDir, "track_$trackId.lrc")
    }

    fun hasLocalLyrics(trackId: Long): Boolean {
        return getFileForTrack(trackId).exists()
    }

    fun getLocalLyrics(trackId: Long): String? {
        val f = getFileForTrack(trackId)
        return if (f.exists()) f.readText() else null
    }

    suspend fun getLyricsDetailed(track: Track): LyricsState = withContext(Dispatchers.IO) {
        val localFile = getFileForTrack(track.id)
        if (localFile.exists()) {
            val content = localFile.readText()
            val parsed = LrcParser.parse(track.id, content)
            return@withContext LyricsState(
                status = LyricsStatus.SUCCESS,
                lyrics = parsed,
                message = "Letra carregada do armazenamento local.",
                isLocal = true
            )
        }

        // Try downloading online
        try {
            val cleanTitle = cleanSearchTerm(track.title)
            val cleanArtist = cleanSearchTerm(track.artist)

            val encodedTrack = URLEncoder.encode(cleanTitle, "UTF-8")
            val encodedArtist = URLEncoder.encode(cleanArtist, "UTF-8")
            val durationSec = track.durationMs / 1000

            val url = "https://lrclib.net/api/get?track_name=$encodedTrack&artist_name=$encodedArtist&duration=$durationSec"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "CaducoMusicPlayer/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank()) {
                        val json = JSONObject(body)
                        val synced = json.optString("syncedLyrics")
                        val plain = json.optString("plainLyrics")
                        val contentToSave = if (synced.isNotBlank()) synced else plain

                        if (contentToSave.isNotBlank()) {
                            saveLyrics(track.id, contentToSave)
                            val parsed = LrcParser.parse(track.id, contentToSave)
                            return@withContext LyricsState(
                                status = LyricsStatus.SUCCESS,
                                lyrics = parsed,
                                message = if (parsed.isSynced) "Letra sincronizada baixada com sucesso!" else "Letra baixada online com sucesso!",
                                isLocal = false
                            )
                        }
                    }
                } else if (response.code == 404) {
                    return@withContext LyricsState(
                        status = LyricsStatus.NOT_FOUND,
                        lyrics = Lyrics(track.id, ""),
                        message = "Título \"${track.title}\" não compatível com nenhuma busca online."
                    )
                }
            }

            // Fallback secondary public search
            val ovhUrl = "https://api.lyrics.ovh/v1/$encodedArtist/$encodedTrack"
            val ovhReq = Request.Builder().url(ovhUrl).build()
            client.newCall(ovhReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val b = resp.body?.string()
                    if (!b.isNullOrBlank()) {
                        val j = JSONObject(b)
                        val lyr = j.optString("lyrics")
                        if (lyr.isNotBlank()) {
                            saveLyrics(track.id, lyr)
                            val parsed = LrcParser.parse(track.id, lyr)
                            return@withContext LyricsState(
                                status = LyricsStatus.SUCCESS,
                                lyrics = parsed,
                                message = "Letra baixada online com sucesso!",
                                isLocal = false
                            )
                        }
                    }
                }
            }

            LyricsState(
                status = LyricsStatus.NOT_FOUND,
                lyrics = Lyrics(track.id, ""),
                message = "Nenhuma letra encontrada para \"${track.title}\". Toque para buscar no navegador."
            )
        } catch (e: IOException) {
            LyricsState(
                status = LyricsStatus.ERROR,
                lyrics = Lyrics(track.id, ""),
                message = "Erro de conexão ao buscar letra online. Verifique o Wi-Fi."
            )
        } catch (e: Exception) {
            LyricsState(
                status = LyricsStatus.ERROR,
                lyrics = Lyrics(track.id, ""),
                message = "Falha ao processar busca de letra: ${e.localizedMessage ?: "Erro desconhecido"}"
            )
        }
    }

    suspend fun saveLyrics(trackId: Long, text: String): Unit = withContext(Dispatchers.IO) {
        val file = getFileForTrack(trackId)
        file.writeText(text)
    }

    private fun cleanSearchTerm(term: String): String {
        return term.replace(Regex("(?i)\\b(feat|ft|official|audio|video|lyrics|remix|hd|4k|hq|extended|radio edit)\\b.*"), "")
            .replace(Regex("[\\[\\]\\(\\)\\{\\}]"), "")
            .trim()
    }
}
