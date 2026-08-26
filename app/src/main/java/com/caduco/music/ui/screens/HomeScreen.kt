package com.caduco.music.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.caduco.music.data.model.Track
import com.caduco.music.dlna.DlnaManager
import com.caduco.music.player.MusicPlayerController
import com.caduco.music.ui.components.DeleteConfirmDialog
import com.caduco.music.ui.components.MiniPlayer
import com.caduco.music.ui.components.TrackItem
import com.caduco.music.ui.theme.BackgroundDark
import com.caduco.music.ui.theme.PrimaryNeon
import com.caduco.music.ui.theme.SecondaryAccent
import com.caduco.music.ui.theme.SuccessGreen
import com.caduco.music.ui.theme.SurfaceDark
import com.caduco.music.ui.theme.SurfaceVariantDark
import com.caduco.music.ui.theme.TextPrimary
import com.caduco.music.ui.theme.TextSecondary
import java.io.File

@Composable
fun HomeScreen(
    controller: MusicPlayerController,
    dlnaManager: DlnaManager
) {
    val context = LocalContext.current
    val allTracks by controller.allTracks.collectAsState()
    val currentTrack by controller.currentTrack.collectAsState()
    val isPlaying by controller.isPlaying.collectAsState()
    val currentPosition by controller.currentPosition.collectAsState()
    val duration by controller.duration.collectAsState()

    val isSyncing by controller.lyricsSyncManager.isSyncing.collectAsState()
    val downloadedCount by controller.lyricsSyncManager.downloadedCount.collectAsState()
    val progressPercent by controller.lyricsSyncManager.progressPercent.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var showLyricsSyncDialog by remember { mutableStateOf(false) }
    var trackToDelete by remember { mutableStateOf<Track?>(null) }

    val filteredTracks = remember(allTracks, searchQuery) {
        if (searchQuery.isBlank()) allTracks
        else allTracks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.artist.contains(searchQuery, ignoreCase = true) ||
            it.album.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = BackgroundDark,
        bottomBar = {
            if (currentTrack != null) {
                val progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
                MiniPlayer(
                    track = currentTrack!!,
                    isPlaying = isPlaying,
                    progress = progress,
                    onClick = { isPlayerExpanded = true },
                    onPlayPauseClick = { controller.togglePlayPause() },
                    onNextClick = { controller.next() }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Caduco Music",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${allTracks.size} músicas encontradas",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }

                // Lyrics Sync Dashboard Chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceVariantDark)
                        .clickable { showLyricsSyncDialog = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = PrimaryNeon,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Letras $progressPercent%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNeon
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = if (downloadedCount > 0) SuccessGreen else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Letras ($downloadedCount)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Hero Button: "Tocar Tudo no Aleatório"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(PrimaryNeon, SecondaryAccent)
                        )
                    )
                    .clickable {
                        controller.playAllShuffle(filteredTracks)
                    }
                    .padding(vertical = 16.dp, horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = BackgroundDark,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Tocar Tudo no Aleatório",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BackgroundDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Buscar música, artista...", color = TextSecondary) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = PrimaryNeon)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar", tint = TextSecondary)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark,
                    focusedBorderColor = PrimaryNeon,
                    unfocusedBorderColor = SurfaceVariantDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tracks List
            if (filteredTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = SurfaceVariantDark,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isEmpty()) "Buscando músicas no aparelho..." else "Nenhuma música encontrada.",
                            fontSize = 14.sp,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredTracks, key = { it.id }) { track ->
                        val isCurrent = currentTrack?.id == track.id
                        TrackItem(
                            track = track,
                            isPlaying = isPlaying,
                            isCurrent = isCurrent,
                            onClick = {
                                controller.playTrack(track, filteredTracks)
                            },
                            onDeleteClick = {
                                trackToDelete = track
                            },
                            onShareClick = {
                                shareTrackFile(context, track)
                            }
                        )
                    }
                }
            }
        }
    }

    // Delete dialog from home list
    if (trackToDelete != null) {
        DeleteConfirmDialog(
            track = trackToDelete!!,
            onConfirm = {
                controller.deleteTrack(trackToDelete!!)
                trackToDelete = null
            },
            onDismiss = { trackToDelete = null }
        )
    }

    // Lyrics Sync Dialog
    if (showLyricsSyncDialog) {
        LyricsSyncDialog(
            controller = controller,
            onDismiss = { showLyricsSyncDialog = false }
        )
    }

    // Expanded Player Screen
    AnimatedVisibility(
        visible = isPlayerExpanded,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        PlayerScreen(
            controller = controller,
            dlnaManager = dlnaManager,
            onCollapse = { isPlayerExpanded = false }
        )
    }
}

private fun shareTrackFile(context: android.content.Context, track: Track) {
    try {
        val file = File(track.path)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "com.caduco.music.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartilhar Música"))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
