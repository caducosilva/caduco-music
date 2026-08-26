package com.caduco.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.caduco.music.player.RepeatMode
import com.caduco.music.ui.theme.BackgroundDark
import com.caduco.music.ui.theme.PrimaryNeon
import com.caduco.music.ui.theme.SecondaryAccent
import com.caduco.music.ui.theme.TextPrimary
import com.caduco.music.ui.theme.TextTertiary

@Composable
fun PlaybackControls(
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: RepeatMode,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shuffle button
        IconButton(onClick = onShuffleClick) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Aleatório",
                tint = if (isShuffle) PrimaryNeon else TextTertiary,
                modifier = Modifier.size(26.dp)
            )
        }

        // Previous button
        IconButton(onClick = onPreviousClick) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Anterior",
                tint = TextPrimary,
                modifier = Modifier.size(38.dp)
            )
        }

        // Big Play/Pause Button
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(PrimaryNeon, SecondaryAccent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onPlayPauseClick,
                modifier = Modifier.size(72.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Tocar",
                    tint = BackgroundDark,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        // Next button
        IconButton(onClick = onNextClick) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Próxima",
                tint = TextPrimary,
                modifier = Modifier.size(38.dp)
            )
        }

        // Repeat button
        IconButton(onClick = onRepeatClick) {
            val (icon, tint) = when (repeatMode) {
                RepeatMode.OFF -> Icons.Rounded.Repeat to TextTertiary
                RepeatMode.ALL -> Icons.Rounded.Repeat to PrimaryNeon
                RepeatMode.ONE -> Icons.Rounded.RepeatOne to PrimaryNeon
            }
            Icon(
                imageVector = icon,
                contentDescription = "Repetir",
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
