package com.caduco.music.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.caduco.music.data.model.Lyrics
import com.caduco.music.data.model.LyricsState
import com.caduco.music.data.model.LyricsStatus
import com.caduco.music.data.model.Track
import com.caduco.music.data.repository.LyricsRepository
import com.caduco.music.data.repository.MusicRepository
import com.caduco.music.lyrics.LrcParser
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MusicPlayerController(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val musicRepo = MusicRepository(context)
    val lyricsRepo = LyricsRepository(context)
    val lyricsSyncManager = com.caduco.music.lyrics.LyricsSyncManager(context, lyricsRepo)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _allTracks = MutableStateFlow<List<Track>>(emptyList())
    val allTracks = _allTracks.asStateFlow()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue = _queue.asStateFlow()

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration = _duration.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode = _repeatMode.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsState())
    val lyricsState = _lyricsState.asStateFlow()

    init {
        initializeController()
        loadLibrary()
        startProgressTracker()
    }

    private fun initializeController() {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            try {
                mediaController = controllerFuture?.get()
                setupPlayerListener()
                restaurarReproducao()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())
    }

    private fun setupPlayerListener() {
        mediaController?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _duration.value = mediaController?.duration?.coerceAtLeast(0L) ?: 0L
                } else if (playbackState == Player.STATE_ENDED) {
                    handleTrackEnded()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val mediaId = mediaItem?.mediaId?.toLongOrNull()
                val track = _queue.value.find { it.id == mediaId }
                if (track != null) {
                    _currentTrack.value = track
                    _duration.value = track.durationMs
                    loadLyricsForCurrentTrack(track)
                }
            }
        })
    }

    /** A música segue tocando com a tela fechada: ao reabrir, a tela volta a mostrar a fila e a faixa atual. */
    private fun restaurarReproducao() {
        val controller = mediaController ?: return
        if (_currentTrack.value != null || controller.mediaItemCount == 0) return
        val porId = _allTracks.value.associateBy { it.id.toString() }
        val fila = (0 until controller.mediaItemCount).mapNotNull { porId[controller.getMediaItemAt(it).mediaId] }
        val atual = porId[controller.currentMediaItem?.mediaId] ?: return
        _queue.value = fila
        _currentTrack.value = atual
        _isPlaying.value = controller.isPlaying
        _currentPosition.value = controller.currentPosition
        _duration.value = atual.durationMs
        _repeatMode.value = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        loadLyricsForCurrentTrack(atual)
    }

    /** Solta a conexão com o serviço. A reprodução continua. */
    fun liberar() {
        scope.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
    }

    fun loadLibrary() {
        scope.launch {
            val list = musicRepo.loadAllTracks()
            _allTracks.value = list
            restaurarReproducao()
            lyricsSyncManager.initializeLibrary(list)
        }
    }

    fun playTrack(track: Track, newQueue: List<Track> = _allTracks.value) {
        val queueToUse = if (newQueue.isNotEmpty()) newQueue else listOf(track)
        _queue.value = queueToUse
        _currentTrack.value = track

        val controller = mediaController ?: return
        val mediaItems = queueToUse.map { it.toMediaItem() }
        val startIndex = queueToUse.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
        loadLyricsForCurrentTrack(track)
    }

    fun playAllShuffle(tracks: List<Track> = _allTracks.value) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        _isShuffle.value = true
        playTrack(shuffled.first(), shuffled)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.mediaItemCount == 0 && _allTracks.value.isNotEmpty()) {
                playTrack(_allTracks.value.first())
            } else {
                controller.play()
            }
        }
    }

    fun next() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (_repeatMode.value == RepeatMode.ALL && _queue.value.isNotEmpty()) {
            controller.seekToDefaultPosition(0)
            controller.play()
        }
    }

    fun previous() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000) {
            controller.seekTo(0)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else if (_queue.value.isNotEmpty()) {
            controller.seekToDefaultPosition(_queue.value.size - 1)
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
        _currentPosition.value = positionMs
    }

    fun toggleShuffle() {
        val newShuffle = !_isShuffle.value
        _isShuffle.value = newShuffle
        val current = _currentTrack.value
        if (current != null && _queue.value.isNotEmpty()) {
            val list = if (newShuffle) {
                listOf(current) + (_queue.value.filter { it.id != current.id }.shuffled())
            } else {
                _allTracks.value
            }
            _queue.value = list
            val controller = mediaController ?: return
            val currentPos = controller.currentPosition
            val items = list.map { it.toMediaItem() }
            val index = list.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
            controller.setMediaItems(items, index, currentPos)
        }
    }

    fun toggleRepeat() {
        val nextMode = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _repeatMode.value = nextMode
        mediaController?.repeatMode = when (nextMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun deleteCurrentTrack(onDeleted: ((Boolean) -> Unit)? = null) {
        val current = _currentTrack.value ?: return
        deleteTrack(current, onDeleted)
    }

    fun deleteTrack(track: Track, onDeleted: ((Boolean) -> Unit)? = null) {
        scope.launch {
            val isCurrent = _currentTrack.value?.id == track.id
            if (isCurrent) {
                // If it's playing, skip to next track before deleting
                val nextIndex = _queue.value.indexOfFirst { it.id == track.id } + 1
                if (nextIndex < _queue.value.size) {
                    playTrack(_queue.value[nextIndex], _queue.value)
                } else if (_queue.value.size > 1) {
                    playTrack(_queue.value[0], _queue.value)
                } else {
                    mediaController?.stop()
                    mediaController?.clearMediaItems()
                    _currentTrack.value = null
                }
            }

            val success = musicRepo.deleteTrack(track)
            if (success) {
                _allTracks.value = _allTracks.value.filter { it.id != track.id }
                _queue.value = _queue.value.filter { it.id != track.id }
            }
            onDeleted?.invoke(success)
        }
    }

    fun loadLyricsForCurrentTrack(track: Track) {
        scope.launch {
            _lyricsState.value = LyricsState(
                status = LyricsStatus.SEARCHING,
                lyrics = null,
                message = "Procurando letra online para \"${track.title}\"..."
            )
            val result = lyricsRepo.getLyricsDetailed(track)
            _lyricsState.value = result
        }
    }

    fun retryLyricsSearch() {
        _currentTrack.value?.let {
            loadLyricsForCurrentTrack(it)
        }
    }

    fun saveLyricsManual(trackId: Long, text: String) {
        scope.launch {
            lyricsRepo.saveLyrics(trackId, text)
            val parsed = LrcParser.parse(trackId, text)
            _lyricsState.value = LyricsState(
                status = LyricsStatus.SUCCESS,
                lyrics = parsed,
                message = "Letra salva manualmente com sucesso!",
                isLocal = true
            )
        }
    }

    private fun handleTrackEnded() {
        if (_repeatMode.value == RepeatMode.ONE) {
            mediaController?.seekTo(0)
            mediaController?.play()
        } else if (_repeatMode.value == RepeatMode.ALL && !mediaController!!.hasNextMediaItem()) {
            mediaController?.seekToDefaultPosition(0)
            mediaController?.play()
        }
    }

    private fun startProgressTracker() {
        scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    _currentPosition.value = controller.currentPosition
                    _duration.value = controller.duration.coerceAtLeast(0L)
                }
                delay(400)
            }
        }
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }
}
