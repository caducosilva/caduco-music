package com.caduco.music.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.caduco.music.data.model.Lyrics
import com.caduco.music.data.model.LyricsState
import com.caduco.music.data.model.LyricsStatus
import com.caduco.music.data.model.Track
import com.caduco.music.dlna.DlnaManager
import com.caduco.music.player.MusicPlayerController
import com.caduco.music.ui.components.DeleteConfirmDialog
import com.caduco.music.ui.components.PlaybackControls
import com.caduco.music.ui.theme.BackgroundDark
import com.caduco.music.ui.theme.ErrorRed
import com.caduco.music.ui.theme.GlassBackground
import com.caduco.music.ui.theme.PrimaryNeon
import com.caduco.music.ui.theme.SuccessGreen
import com.caduco.music.ui.theme.SurfaceDark
import com.caduco.music.ui.theme.SurfaceVariantDark
import com.caduco.music.ui.theme.TextPrimary
import com.caduco.music.ui.theme.TextSecondary
import com.caduco.music.ui.theme.TextTertiary
import java.io.File

@Composable
fun PlayerScreen(
    controller: MusicPlayerController,
    dlnaManager: DlnaManager,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentTrack by controller.currentTrack.collectAsState()
    val isPlaying by controller.isPlaying.collectAsState()
    val currentPosition by controller.currentPosition.collectAsState()
    val duration by controller.duration.collectAsState()
    val isShuffle by controller.isShuffle.collectAsState()
    val repeatMode by controller.repeatMode.collectAsState()
    val lyricsState by controller.lyricsState.collectAsState()
    val queue by controller.queue.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDlnaDialog by remember { mutableStateOf(false) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showLyricsView by remember { mutableStateOf(false) }

    val track = currentTrack ?: return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SurfaceVariantDark,
                        BackgroundDark,
                        BackgroundDark
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Recolher",
                        tint = TextPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = "Tocando Agora",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )

                IconButton(onClick = { showQueueDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = "Fila",
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Lyrics Status Banner
            LyricsStatusPill(
                lyricsState = lyricsState,
                onClick = {
                    showLyricsView = true
                    if (lyricsState.status == LyricsStatus.NOT_FOUND || lyricsState.status == LyricsStatus.ERROR) {
                        showLyricsDialog = true
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Artwork or Lyrics view
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(SurfaceDark)
                    .clickable { showLyricsView = !showLyricsView },
                contentAlignment = Alignment.Center
            ) {
                if (showLyricsView) {
                    LyricsDisplayView(
                        lyricsState = lyricsState,
                        currentPosition = currentPosition,
                        onSearchOnlineClick = { showLyricsDialog = true },
                        onRetryClick = { controller.retryLyricsSearch() }
                    )
                } else {
                    if (track.artworkUri != null) {
                        AsyncImage(
                            model = track.artworkUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = PrimaryNeon,
                            modifier = Modifier.size(96.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Track Info (Title and Artist)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = track.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = track.artist,
                    fontSize = 15.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Actions: DLNA Cast, Letras, Compartilhar, Excluir
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassBackground)
                    .padding(vertical = 8.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // DLNA Cast
                IconButton(onClick = { showDlnaDialog = true }) {
                    Icon(
                        imageVector = if (dlnaManager.activeDevice != null) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                        contentDescription = "DLNA / TV",
                        tint = if (dlnaManager.activeDevice != null) PrimaryNeon else TextSecondary
                    )
                }

                // Lyrics
                IconButton(onClick = { showLyricsView = !showLyricsView }) {
                    val tint = when (lyricsState.status) {
                        LyricsStatus.SUCCESS -> SuccessGreen
                        LyricsStatus.SEARCHING -> PrimaryNeon
                        LyricsStatus.NOT_FOUND -> TextSecondary
                        LyricsStatus.ERROR -> ErrorRed
                        LyricsStatus.IDLE -> TextSecondary
                    }
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Letras",
                        tint = if (showLyricsView) PrimaryNeon else tint
                    )
                }

                // Share
                IconButton(onClick = {
                    shareTrackFile(context, track)
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Compartilhar",
                        tint = TextSecondary
                    )
                }

                // Delete
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Excluir Música",
                        tint = ErrorRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Slider
            Column(modifier = Modifier.fillMaxWidth()) {
                val progress = if (duration > 0L) (currentPosition.toFloat() / duration.toFloat()) else 0f
                Slider(
                    value = progress.coerceIn(0f, 1f),
                    onValueChange = { frac ->
                        controller.seekTo((frac * duration).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = PrimaryNeon,
                        activeTrackColor = PrimaryNeon,
                        inactiveTrackColor = SurfaceVariantDark
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(currentPosition),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = formatTime(duration),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Playback Controls (Shuffle, Prev, Play/Pause, Next, Repeat)
            PlaybackControls(
                isPlaying = isPlaying,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                onPlayPauseClick = { controller.togglePlayPause() },
                onNextClick = { controller.next() },
                onPreviousClick = { controller.previous() },
                onShuffleClick = { controller.toggleShuffle() },
                onRepeatClick = { controller.toggleRepeat() },
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }

    // Dialogs
    if (showDeleteDialog) {
        DeleteConfirmDialog(
            track = track,
            onConfirm = {
                controller.deleteCurrentTrack()
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showDlnaDialog) {
        DlnaCastDialog(
            dlnaManager = dlnaManager,
            currentTrack = track,
            onDismiss = { showDlnaDialog = false }
        )
    }

    if (showLyricsDialog) {
        LyricsBrowserDialog(
            track = track,
            onSaveLyrics = { text ->
                controller.saveLyricsManual(track.id, text)
            },
            onDismiss = { showLyricsDialog = false }
        )
    }

    if (showQueueDialog) {
        QueueSheet(
            queue = queue,
            currentTrack = track,
            onTrackClick = { clicked ->
                controller.playTrack(clicked, queue)
                showQueueDialog = false
            },
            onDeleteTrack = { toDelete ->
                controller.deleteTrack(toDelete)
            },
            onDismiss = { showQueueDialog = false }
        )
    }
}

@Composable
fun LyricsStatusPill(
    lyricsState: LyricsState,
    onClick: () -> Unit
) {
    val (icon, color, label) = when (lyricsState.status) {
        LyricsStatus.SEARCHING -> Triple(Icons.Rounded.Search, PrimaryNeon, "Procurando letra online...")
        LyricsStatus.SUCCESS -> if (lyricsState.isLocal) {
            Triple(Icons.Rounded.Storage, SuccessGreen, "Letra salva localmente")
        } else {
            Triple(Icons.Rounded.CloudDone, SuccessGreen, "Letra baixada online com sucesso")
        }
        LyricsStatus.NOT_FOUND -> Triple(Icons.Rounded.CloudOff, TextSecondary, "Letra não encontrada online")
        LyricsStatus.ERROR -> Triple(Icons.Rounded.ErrorOutline, ErrorRed, "Erro de conexão ao buscar letra")
        LyricsStatus.IDLE -> Triple(Icons.Rounded.Lyrics, TextSecondary, "Letras")
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceVariantDark)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (lyricsState.status == LyricsStatus.SEARCHING) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                color = PrimaryNeon,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LyricsDisplayView(
    lyricsState: LyricsState,
    currentPosition: Long,
    onSearchOnlineClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GlassBackground)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        when (lyricsState.status) {
            LyricsStatus.SEARCHING -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = PrimaryNeon)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Buscando letra online...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Consultando base de dados pública de letras",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            LyricsStatus.NOT_FOUND -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Nenhuma Letra Encontrada",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lyricsState.message,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSearchOnlineClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = BackgroundDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Navegador Web", color = BackgroundDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onRetryClick,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tentar de Novo", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            LyricsStatus.ERROR -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Erro ao Buscar Letra",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ErrorRed
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lyricsState.message,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRetryClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BackgroundDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tentar Novamente", color = BackgroundDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onSearchOnlineClick,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buscar na Web", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            LyricsStatus.SUCCESS -> {
                val lyrics = lyricsState.lyrics
                if (lyrics != null && lyrics.isSynced) {
                    val listState = rememberLazyListState()
                    val activeIndex = lyrics.lines.indexOfLast { it.timestampMs <= currentPosition }.coerceAtLeast(0)

                    LaunchedEffect(activeIndex) {
                        if (activeIndex in lyrics.lines.indices) {
                            listState.animateScrollToItem(activeIndex)
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top status badge with edit button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (lyricsState.isLocal) Icons.Rounded.Storage else Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (lyricsState.isLocal) "Letra Local" else "Letra Sincronizada",
                                    fontSize = 11.sp,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            IconButton(
                                onClick = onSearchOnlineClick,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar / Buscar",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            itemsIndexed(lyrics.lines) { index, line ->
                                val isActive = index == activeIndex
                                Text(
                                    text = line.text,
                                    fontSize = if (isActive) 18.sp else 14.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) PrimaryNeon else TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                } else if (lyrics != null && lyrics.plainLyrics.isNotBlank()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (lyricsState.isLocal) Icons.Rounded.Storage else Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (lyricsState.isLocal) "Letra Local" else "Letra Baixada",
                                    fontSize = 11.sp,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            IconButton(
                                onClick = onSearchOnlineClick,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar / Buscar",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            item {
                                Text(
                                    text = lyrics.plainLyrics,
                                    fontSize = 15.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 24.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.clickable(onClick = onSearchOnlineClick)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = PrimaryNeon,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Nenhuma letra baixada",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Toque para buscar ou colar a letra na internet",
                            fontSize = 12.sp,
                            color = PrimaryNeon,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            LyricsStatus.IDLE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.clickable(onClick = onSearchOnlineClick)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = PrimaryNeon,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Toque para buscar a letra",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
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
