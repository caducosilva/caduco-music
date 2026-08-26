package com.caduco.music.data.model

enum class TrackLyricsStatus {
    PENDING,
    DOWNLOADING,
    DOWNLOADED_SYNCED,
    DOWNLOADED_PLAIN,
    LOCAL_SAVED,
    NOT_FOUND,
    ERROR
}

data class TrackLyricsSyncInfo(
    val track: Track,
    val status: TrackLyricsStatus = TrackLyricsStatus.PENDING,
    val detailMessage: String = ""
)
