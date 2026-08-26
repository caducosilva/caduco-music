package com.caduco.music.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.caduco.music.data.model.Track
import com.caduco.music.data.model.TrackLyricsStatus
import com.caduco.music.data.model.TrackLyricsSyncInfo
import com.caduco.music.lyrics.LyricsSyncManager
import com.caduco.music.player.MusicPlayerController
import com.caduco.music.ui.theme.BackgroundDark
import com.caduco.music.ui.theme.DividerColor
import com.caduco.music.ui.theme.ErrorRed
import com.caduco.music.ui.theme.PrimaryNeon
import com.caduco.music.ui.theme.SecondaryAccent
import com.caduco.music.ui.theme.SuccessGreen
import com.caduco.music.ui.theme.SurfaceDark
import com.caduco.music.ui.theme.SurfaceVariantDark
import com.caduco.music.ui.theme.TextPrimary
import com.caduco.music.ui.theme.TextSecondary
import com.caduco.music.ui.theme.TextTertiary

@Composable
fun LyricsSyncDialog(
    controller: MusicPlayerController,
    onDismiss: () -> Unit
) {
    val syncManager = controller.lyricsSyncManager
    val allTracks by controller.allTracks.collectAsState()
    val syncMap by syncManager.syncMap.collectAsState()
    val isSyncing by syncManager.isSyncing.collectAsState()
    val currentTrackBeingDownloaded by syncManager.currentTrackBeingDownloaded.collectAsState()
    val progressPercent by syncManager.progressPercent.collectAsState()
    val downloadedCount by syncManager.downloadedCount.collectAsState()
    val notFoundCount by syncManager.notFoundCount.collectAsState()
    val errorCount by syncManager.errorCount.collectAsState()
    val pendingCount by syncManager.pendingCount.collectAsState()

    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var trackForBrowser by remember { mutableStateOf<Track?>(null) }

    val trackList = remember(allTracks, syncMap, selectedFilterIndex, searchQuery) {
        val list = allTracks.map { track ->
            syncMap[track.id] ?: TrackLyricsSyncInfo(track, TrackLyricsStatus.PENDING)
        }

        val filteredByTab = when (selectedFilterIndex) {
            1 -> list.filter {
                it.status == TrackLyricsStatus.DOWNLOADED_SYNCED ||
                it.status == TrackLyricsStatus.DOWNLOADED_PLAIN ||
                it.status == TrackLyricsStatus.LOCAL_SAVED
            }
            2 -> list.filter { it.status == TrackLyricsStatus.DOWNLOADING }
            3 -> list.filter { it.status == TrackLyricsStatus.NOT_FOUND }
            4 -> list.filter { it.status == TrackLyricsStatus.ERROR || it.status == TrackLyricsStatus.PENDING }
            else -> list
        }

        if (searchQuery.isBlank()) {
            filteredByTab
        } else {
            filteredByTab.filter {
                it.track.title.contains(searchQuery, ignoreCase = true) ||
                it.track.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = PrimaryNeon,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Central de Letras",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Download e sincronização em segundo plano",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Stats Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        count = downloadedCount,
                        label = "Baixadas",
                        color = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        count = notFoundCount,
                        label = "Não Achadas",
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        count = errorCount,
                        label = "Erros",
                        color = ErrorRed,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        count = pendingCount,
                        label = "Pendentes",
                        color = PrimaryNeon,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Active Downloading Banner
                if (isSyncing && currentTrackBeingDownloaded != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = PrimaryNeon,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Baixando agora: ${currentTrackBeingDownloaded!!.title}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryNeon,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$progressPercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = PrimaryNeon,
                                trackColor = BackgroundDark
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Action Buttons (Download All, Pause, Retry)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSyncing) {
                        Button(
                            onClick = { syncManager.pauseSync() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, tint = PrimaryNeon)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pausar Download", color = PrimaryNeon, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else {
                        Button(
                            onClick = { syncManager.startSyncAll(allTracks) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BackgroundDark)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Baixar Todas as Letras", color = BackgroundDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = { syncManager.startSyncAll(allTracks, forceAll = true) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Forçar Busca", color = TextPrimary, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Filtrar por música...", fontSize = 13.sp, color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PrimaryNeon, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark,
                        focusedBorderColor = PrimaryNeon,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Filter Tabs / Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf("Todas", "Baixadas", "Baixando", "Não Achadas", "Pendentes")
                    tabs.forEachIndexed { index, tabName ->
                        FilterChip(
                            selected = selectedFilterIndex == index,
                            onClick = { selectedFilterIndex = index },
                            label = { Text(tabName, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryNeon,
                                selectedLabelColor = BackgroundDark,
                                containerColor = SurfaceVariantDark,
                                labelColor = TextSecondary
                            ),
                            border = null
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Track List with Lyrics Status
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(trackList, key = { it.track.id }) { item ->
                        TrackLyricsRow(
                            item = item,
                            onDownloadClick = { syncManager.syncSingleTrack(item.track) },
                            onSearchWebClick = { trackForBrowser = item.track }
                        )
                    }
                }
            }
        }
    }

    if (trackForBrowser != null) {
        LyricsBrowserDialog(
            track = trackForBrowser!!,
            onSaveLyrics = { text ->
                controller.saveLyricsManual(trackForBrowser!!.id, text)
                syncManager.markTrackAsSaved(trackForBrowser!!)
                trackForBrowser = null
            },
            onDismiss = { trackForBrowser = null }
        )
    }
}

@Composable
fun StatCard(
    count: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TrackLyricsRow(
    item: TrackLyricsSyncInfo,
    onDownloadClick: () -> Unit,
    onSearchWebClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceVariantDark)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Artwork / Icon
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(BackgroundDark),
            contentAlignment = Alignment.Center
        ) {
            if (item.track.artworkUri != null) {
                AsyncImage(
                    model = item.track.artworkUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Title and Status
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.track.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.track.artist,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.detailMessage,
                fontSize = 10.sp,
                color = when (item.status) {
                    TrackLyricsStatus.DOWNLOADED_SYNCED,
                    TrackLyricsStatus.DOWNLOADED_PLAIN,
                    TrackLyricsStatus.LOCAL_SAVED -> SuccessGreen
                    TrackLyricsStatus.DOWNLOADING -> PrimaryNeon
                    TrackLyricsStatus.NOT_FOUND -> TextTertiary
                    TrackLyricsStatus.ERROR -> ErrorRed
                    TrackLyricsStatus.PENDING -> TextTertiary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Action / Status Icon
        when (item.status) {
            TrackLyricsStatus.DOWNLOADING -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = PrimaryNeon,
                    strokeWidth = 2.dp
                )
            }
            TrackLyricsStatus.DOWNLOADED_SYNCED -> {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Sincronizada",
                    tint = SuccessGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
            TrackLyricsStatus.DOWNLOADED_PLAIN -> {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Baixada",
                    tint = SuccessGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
            TrackLyricsStatus.LOCAL_SAVED -> {
                Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = "Local",
                    tint = SuccessGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
            TrackLyricsStatus.NOT_FOUND -> {
                IconButton(onClick = onSearchWebClick) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Buscar na Web",
                        tint = PrimaryNeon,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            TrackLyricsStatus.ERROR -> {
                IconButton(onClick = onDownloadClick) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Tentar de Novo",
                        tint = ErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            TrackLyricsStatus.PENDING -> {
                IconButton(onClick = onDownloadClick) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = "Baixar",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
