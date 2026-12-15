package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.example.data.model.CloudItem
import com.example.data.model.LoopMode
import com.example.data.model.MediaType
import com.example.media.MusicPlayerState
import com.example.ui.components.formatDuration
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import com.example.ui.viewmodel.UiState

@Composable
fun MusicLoungeScreen(
    itemsState: UiState<List<CloudItem>>,
    musicState: MusicPlayerState,
    strings: TvStrings,
    onPlayTrack: (CloudItem, List<CloudItem>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onCycleLoopMode: () -> Unit
) {
    val isTv = LocalIsTvMode.current
    val audioFiles = ((itemsState as? UiState.Success)?.data.orEmpty())
        .filter { !it.vaulted && it.resolvedType == MediaType.AUDIO }

    val activeTrack = musicState.currentTrack ?: audioFiles.firstOrNull()
    val queue = if (musicState.queue.isNotEmpty()) musicState.queue else audioFiles

    if (isTv) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            NowPlayingStageCard(
                activeTrack = activeTrack,
                queue = queue,
                musicState = musicState,
                strings = strings,
                onPlayTrack = onPlayTrack,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeekBy = onSeekBy,
                onCycleLoopMode = onCycleLoopMode,
                isTv = true,
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.musicQueue, style = MaterialTheme.typography.headlineMedium, color = OeBoxPalette.TextPrimary)

                if (queue.isEmpty()) {
                    Surface(
                        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.musicNoTrack, style = MaterialTheme.typography.bodyLarge, color = OeBoxPalette.TextSecondary, modifier = Modifier.padding(24.dp))
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(queue, key = { idx, item -> "${idx}_${item.id}" }) { _, track ->
                            MusicQueueRow(
                                track = track,
                                isCurrent = musicState.currentTrack?.id == track.id,
                                onClick = { onPlayTrack(track, queue) }
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                NowPlayingStageCard(
                    activeTrack = activeTrack,
                    queue = queue,
                    musicState = musicState,
                    strings = strings,
                    onPlayTrack = onPlayTrack,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onSeekBy = onSeekBy,
                    onCycleLoopMode = onCycleLoopMode,
                    isTv = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(strings.musicQueue, style = MaterialTheme.typography.headlineMedium, color = OeBoxPalette.TextPrimary)
            }

            if (queue.isEmpty()) {
                item {
                    Surface(
                        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.musicNoTrack, style = MaterialTheme.typography.bodyLarge, color = OeBoxPalette.TextSecondary, modifier = Modifier.padding(20.dp))
                    }
                }
            } else {
                itemsIndexed(queue, key = { idx, item -> "${idx}_${item.id}" }) { _, track ->
                    MusicQueueRow(
                        track = track,
                        isCurrent = musicState.currentTrack?.id == track.id,
                        onClick = { onPlayTrack(track, queue) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NowPlayingStageCard(
    activeTrack: CloudItem?,
    queue: List<CloudItem>,
    musicState: MusicPlayerState,
    strings: TvStrings,
    onPlayTrack: (CloudItem, List<CloudItem>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onCycleLoopMode: () -> Unit,
    isTv: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .then(if (isTv) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(if (isTv) 28.dp else 18.dp),
            verticalArrangement = if (isTv) Arrangement.SpaceBetween else Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(strings.musicTitle, style = MaterialTheme.typography.headlineMedium, color = OeBoxPalette.TextPrimary)

            Box(
                modifier = Modifier
                    .size(if (isTv) 200.dp else 136.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(OeBoxPalette.VioletContainer),
                contentAlignment = Alignment.Center
            ) {
                if (activeTrack?.thumbnailUrl?.isNotBlank() == true) {
                    AsyncImage(
                        model = activeTrack.thumbnailUrl,
                        contentDescription = activeTrack.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = OeBoxPalette.VioletSecondary,
                        modifier = Modifier.size(if (isTv) 72.dp else 54.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = activeTrack?.name ?: strings.musicNoTrack,
                    style = MaterialTheme.typography.titleLarge,
                    color = OeBoxPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val progress = if (musicState.durationMs > 0L) {
                    (musicState.positionMs.toFloat() / musicState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = OeBoxPalette.VioletSecondary,
                    trackColor = OeBoxPalette.SurfaceVariantDark
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDuration(musicState.positionMs), style = MaterialTheme.typography.labelMedium, color = OeBoxPalette.TextSecondary)
                    Text(formatDuration(musicState.durationMs), style = MaterialTheme.typography.labelMedium, color = OeBoxPalette.TextSecondary)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 12.dp else 8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { onSeekBy(-10_000L) }, modifier = Modifier.testTag("music_rewind_button")) {
                    Icon(Icons.Default.Replay10, contentDescription = "-10s")
                }
                Button(onClick = onPrevious, modifier = Modifier.testTag("music_prev_button")) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                }
                Button(
                    onClick = {
                        if (musicState.currentTrack == null && activeTrack != null) {
                            onPlayTrack(activeTrack, queue)
                        } else {
                            onTogglePlayPause()
                        }
                    },
                    modifier = Modifier.testTag("music_play_pause_button"),
                    colors = ButtonDefaults.colors(
                        containerColor = OeBoxPalette.VioletSecondary,
                        contentColor = Color(0xFF1E1042)
                    )
                ) {
                    Icon(
                        imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause"
                    )
                }
                Button(onClick = onNext, modifier = Modifier.testTag("music_next_button")) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next")
                }
                Button(onClick = { onSeekBy(10_000L) }, modifier = Modifier.testTag("music_forward_button")) {
                    Icon(Icons.Default.Forward10, contentDescription = "+10s")
                }
            }

            Button(
                onClick = onCycleLoopMode,
                modifier = Modifier.testTag("music_loop_button"),
                colors = ButtonDefaults.colors(
                    containerColor = OeBoxPalette.SurfaceVariantDark,
                    contentColor = OeBoxPalette.TextPrimary
                )
            ) {
                val (loopIcon, loopLabel) = when (musicState.loopMode) {
                    LoopMode.REPEAT_ALL -> Icons.Default.Repeat to strings.musicRepeatAll
                    LoopMode.REPEAT_ONE -> Icons.Default.RepeatOne to strings.musicRepeatOne
                    LoopMode.SHUFFLE -> Icons.Default.Shuffle to strings.musicShuffle
                }
                Icon(loopIcon, contentDescription = loopLabel, tint = OeBoxPalette.CyanPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(loopLabel)
            }
        }
    }
}

@Composable
private fun MusicQueueRow(
    track: CloudItem,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        selected = isCurrent,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("music_queue_item_${track.id}"),
        colors = ListItemDefaults.colors(
            containerColor = OeBoxPalette.SurfaceDark,
            selectedContainerColor = OeBoxPalette.VioletContainer,
            focusedContainerColor = OeBoxPalette.SurfaceElevated
        ),
        border = ListItemDefaults.border(
            border = Border(BorderStroke(1.dp, OeBoxPalette.BorderSubtle)),
            focusedBorder = Border(BorderStroke(2.dp, OeBoxPalette.VioletSecondary))
        ),
        leadingContent = {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = if (isCurrent) OeBoxPalette.CyanPrimary else OeBoxPalette.VioletSecondary)
        },
        headlineContent = {
            Text(track.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Text(formatDuration(track.durationMs), color = OeBoxPalette.TextSecondary)
        }
    )
}
