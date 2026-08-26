package com.caduco.music.lyrics

import android.content.Context
import com.caduco.music.data.model.LyricsStatus
import com.caduco.music.data.model.Track
import com.caduco.music.data.model.TrackLyricsStatus
import com.caduco.music.data.model.TrackLyricsSyncInfo
import com.caduco.music.data.repository.ArtworkRepository
import com.caduco.music.data.repository.LyricsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LyricsSyncManager(
    private val context: Context,
    private val lyricsRepo: LyricsRepository
) {

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val artworkRepo = ArtworkRepository(context)
    private var syncJob: Job? = null

    private val _syncMap = MutableStateFlow<Map<Long, TrackLyricsSyncInfo>>(emptyMap())
    val syncMap = _syncMap.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing = _isSyncing.asStateFlow()

    private val _currentTrackBeingDownloaded = MutableStateFlow<Track?>(null)
    val currentTrackBeingDownloaded = _currentTrackBeingDownloaded.asStateFlow()

    private val _progressPercent = MutableStateFlow(0)
    val progressPercent = _progressPercent.asStateFlow()

    private val _downloadedCount = MutableStateFlow(0)
    val downloadedCount = _downloadedCount.asStateFlow()

    private val _notFoundCount = MutableStateFlow(0)
    val notFoundCount = _notFoundCount.asStateFlow()

    private val _errorCount = MutableStateFlow(0)
    val errorCount = _errorCount.asStateFlow()

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount = _pendingCount.asStateFlow()

    fun initializeLibrary(tracks: List<Track>) {
        scope.launch {
            val map = HashMap<Long, TrackLyricsSyncInfo>()
            var downloaded = 0
            var notFound = 0
            var pending = 0

            for (track in tracks) {
                if (lyricsRepo.hasLocalLyrics(track.id)) {
                    val content = lyricsRepo.getLocalLyrics(track.id) ?: ""
                    val status = if (content.contains(Regex("\\[\\d{2}:\\d{2}"))) {
                        TrackLyricsStatus.DOWNLOADED_SYNCED
                    } else {
                        TrackLyricsStatus.DOWNLOADED_PLAIN
                    }
                    map[track.id] = TrackLyricsSyncInfo(
                        track = track,
                        status = status,
                        detailMessage = "Letra e capa disponíveis"
                    )
                    downloaded++
                } else {
                    map[track.id] = TrackLyricsSyncInfo(
                        track = track,
                        status = TrackLyricsStatus.PENDING,
                        detailMessage = "Pendente para download"
                    )
                    pending++
                }
            }

            _syncMap.value = map
            _downloadedCount.value = downloaded
            _notFoundCount.value = notFound
            _pendingCount.value = pending
            updateProgress(tracks.size, downloaded)
        }
    }

    fun startSyncAll(tracks: List<Track>, forceAll: Boolean = false) {
        if (_isSyncing.value) return
        syncJob?.cancel()

        syncJob = scope.launch {
            _isSyncing.value = true
            val tracksToProcess = if (forceAll) {
                tracks
            } else {
                tracks.filter { !lyricsRepo.hasLocalLyrics(it.id) || !artworkRepo.hasLocalCover(it.id) }
            }

            val total = tracks.size
            for (track in tracksToProcess) {
                if (!isActive) break

                _currentTrackBeingDownloaded.value = track
                updateTrackStatus(track, TrackLyricsStatus.DOWNLOADING, "Buscando letra e capa online...")

                // 1. Download Cover Artwork if missing
                try {
                    artworkRepo.fetchAndSaveArtwork(track)
                } catch (_: Exception) {}

                // 2. Download Lyrics
                val result = lyricsRepo.getLyricsDetailed(track)
                when (result.status) {
                    LyricsStatus.SUCCESS -> {
                        val status = if (result.lyrics?.isSynced == true) {
                            TrackLyricsStatus.DOWNLOADED_SYNCED
                        } else {
                            TrackLyricsStatus.DOWNLOADED_PLAIN
                        }
                        updateTrackStatus(track, status, result.message)
                    }
                    LyricsStatus.NOT_FOUND -> {
                        updateTrackStatus(track, TrackLyricsStatus.NOT_FOUND, "Não encontrada online para este título")
                    }
                    LyricsStatus.ERROR -> {
                        updateTrackStatus(track, TrackLyricsStatus.ERROR, "Erro de conexão ao buscar")
                    }
                    LyricsStatus.IDLE, LyricsStatus.SEARCHING -> {}
                }

                recalculateCounts(total)
                delay(250) // gentle delay to respect server rates
            }

            _currentTrackBeingDownloaded.value = null
            _isSyncing.value = false
            recalculateCounts(total)
        }
    }

    fun syncSingleTrack(track: Track) {
        scope.launch {
            updateTrackStatus(track, TrackLyricsStatus.DOWNLOADING, "Buscando letra e capa online...")
            try {
                artworkRepo.fetchAndSaveArtwork(track)
            } catch (_: Exception) {}

            val result = lyricsRepo.getLyricsDetailed(track)
            when (result.status) {
                LyricsStatus.SUCCESS -> {
                    val status = if (result.lyrics?.isSynced == true) {
                        TrackLyricsStatus.DOWNLOADED_SYNCED
                    } else {
                        TrackLyricsStatus.DOWNLOADED_PLAIN
                    }
                    updateTrackStatus(track, status, result.message)
                }
                LyricsStatus.NOT_FOUND -> {
                    updateTrackStatus(track, TrackLyricsStatus.NOT_FOUND, "Não encontrada online")
                }
                LyricsStatus.ERROR -> {
                    updateTrackStatus(track, TrackLyricsStatus.ERROR, "Erro de conexão")
                }
                LyricsStatus.IDLE, LyricsStatus.SEARCHING -> {}
            }
            recalculateCounts(_syncMap.value.size)
        }
    }

    fun markTrackAsSaved(track: Track, message: String = "Salva manualmente") {
        updateTrackStatus(track, TrackLyricsStatus.LOCAL_SAVED, message)
        recalculateCounts(_syncMap.value.size)
    }

    fun pauseSync() {
        syncJob?.cancel()
        _isSyncing.value = false
        _currentTrackBeingDownloaded.value = null
    }

    private fun updateTrackStatus(track: Track, status: TrackLyricsStatus, message: String) {
        val map = _syncMap.value.toMutableMap()
        map[track.id] = TrackLyricsSyncInfo(
            track = track,
            status = status,
            detailMessage = message
        )
        _syncMap.value = map
    }

    private fun recalculateCounts(total: Int) {
        val map = _syncMap.value
        var downloaded = 0
        var notFound = 0
        var error = 0
        var pending = 0

        for (item in map.values) {
            when (item.status) {
                TrackLyricsStatus.DOWNLOADED_SYNCED,
                TrackLyricsStatus.DOWNLOADED_PLAIN,
                TrackLyricsStatus.LOCAL_SAVED -> downloaded++
                TrackLyricsStatus.NOT_FOUND -> notFound++
                TrackLyricsStatus.ERROR -> error++
                TrackLyricsStatus.PENDING,
                TrackLyricsStatus.DOWNLOADING -> pending++
            }
        }

        _downloadedCount.value = downloaded
        _notFoundCount.value = notFound
        _errorCount.value = error
        _pendingCount.value = pending
        updateProgress(total, downloaded)
    }

    private fun updateProgress(total: Int, downloaded: Int) {
        if (total > 0) {
            _progressPercent.value = ((downloaded.toFloat() / total.toFloat()) * 100).toInt().coerceIn(0, 100)
        } else {
            _progressPercent.value = 0
        }
    }
}
