package com.caduco.music.data.model

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class Lyrics(
    val trackId: Long,
    val plainLyrics: String = "",
    val lines: List<LyricLine> = emptyList()
) {
    val isSynced: Boolean
        get() = lines.isNotEmpty()
}

enum class LyricsStatus {
    IDLE,
    SEARCHING,
    SUCCESS,
    NOT_FOUND,
    ERROR
}

data class LyricsState(
    val status: LyricsStatus = LyricsStatus.IDLE,
    val lyrics: Lyrics? = null,
    val message: String = "",
    val isLocal: Boolean = false
)
