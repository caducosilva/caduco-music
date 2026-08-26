package com.caduco.music.lyrics

import com.caduco.music.data.model.LyricLine
import com.caduco.music.data.model.Lyrics
import java.util.regex.Pattern

object LrcParser {
    private val LRC_LINE_PATTERN = Pattern.compile("\\[(\\d{2}):(\\d{2})(?:\\.(\\d{2,3}))?\\](.*)")

    fun parse(trackId: Long, lrcContent: String): Lyrics {
        val lines = mutableListOf<LyricLine>()
        val plainBuilder = StringBuilder()

        for (rawLine in lrcContent.lines()) {
            val matcher = LRC_LINE_PATTERN.matcher(rawLine.trim())
            if (matcher.matches()) {
                val min = matcher.group(1)?.toLongOrNull() ?: 0L
                val sec = matcher.group(2)?.toLongOrNull() ?: 0L
                val fracStr = matcher.group(3) ?: "0"
                val millis = when (fracStr.length) {
                    1 -> fracStr.toLong() * 100
                    2 -> fracStr.toLong() * 10
                    else -> fracStr.take(3).toLong()
                }
                val totalMs = (min * 60 + sec) * 1000 + millis
                val text = matcher.group(4)?.trim() ?: ""

                if (text.isNotEmpty()) {
                    lines.add(LyricLine(totalMs, text))
                    plainBuilder.appendLine(text)
                }
            } else if (rawLine.isNotBlank()) {
                plainBuilder.appendLine(rawLine)
            }
        }

        lines.sortBy { it.timestampMs }

        return Lyrics(
            trackId = trackId,
            plainLyrics = plainBuilder.toString().trim(),
            lines = lines
        )
    }
}
