package com.caduco.music.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.caduco.music.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MusicRepository(private val context: Context) {

    suspend fun loadAllTracks(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} > 15000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Desconhecido"
                    val artist = cursor.getString(artistCol) ?: "<Desconhecido>"
                    val album = cursor.getString(albumCol) ?: "Desconhecido"
                    val duration = cursor.getLong(durationCol)
                    val path = cursor.getString(dataCol) ?: ""
                    val albumId = cursor.getLong(albumIdCol)

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val localCover = File(context.filesDir, "covers/track_$id.jpg")
                    val artworkUri = if (localCover.exists() && localCover.length() > 500) {
                        "file://${localCover.absolutePath}"
                    } else {
                        "content://media/external/audio/albumart/$albumId"
                    }

                    // Only include if file actually exists on disk or duration > 0
                    if (path.isNotEmpty() && (File(path).exists() || duration > 0)) {
                        tracks.add(
                            Track(
                                id = id,
                                title = title,
                                artist = artist,
                                album = album,
                                durationMs = duration,
                                path = path,
                                contentUri = contentUri,
                                albumId = albumId,
                                artworkUri = artworkUri
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // If MediaStore returns few files, also scan standard folders directly (/storage/emulated/0/Music, /Download)
        if (tracks.isEmpty()) {
            val directFiles = scanFolderDirectly(File("/storage/emulated/0/Music")) +
                    scanFolderDirectly(File("/storage/emulated/0/Download"))
            tracks.addAll(directFiles)
        }

        tracks
    }

    private fun scanFolderDirectly(folder: File): List<Track> {
        val list = mutableListOf<Track>()
        if (!folder.exists() || !folder.isDirectory) return list
        
        folder.walkTopDown().filter { it.isFile }.forEach { file ->
            val ext = file.extension.lowercase()
            if (ext in listOf("mp3", "flac", "m4a", "wav", "ogg", "opus", "aac")) {
                list.add(
                    Track(
                        id = file.hashCode().toLong(),
                        title = file.nameWithoutExtension,
                        artist = "Áudio Local",
                        album = file.parentFile?.name ?: "Música",
                        durationMs = 0L,
                        path = file.absolutePath,
                        contentUri = Uri.fromFile(file),
                        albumId = -1L,
                        artworkUri = null
                    )
                )
            }
        }
        return list
    }

    suspend fun deleteTrack(track: Track): Boolean = withContext(Dispatchers.IO) {
        var deleted = false
        try {
            // 1. Delete physical file directly
            if (track.path.isNotEmpty()) {
                val file = File(track.path)
                if (file.exists()) {
                    deleted = file.delete()
                }
            }
            // 2. Remove from MediaStore
            if (track.id > 0) {
                try {
                    context.contentResolver.delete(track.contentUri, null, null)
                    deleted = true
                } catch (_: Exception) {}
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        deleted
    }
}
