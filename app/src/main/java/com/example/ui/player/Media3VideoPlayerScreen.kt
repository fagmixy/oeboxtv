package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.PlayerSurface
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.data.model.CloudItem
import com.example.ui.components.formatDuration
import com.example.ui.strings.TvStrings
import com.example.ui.theme.OeBoxPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun Media3VideoPlayerScreen(
    item: CloudItem,
    playableUri: String,
    initialSpeed: Float,
    subtitleIso: String,
    strings: TvStrings,
    onExit: (lastPositionMs: Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exoPlayer = remember(context) { ExoPlayer.Builder(context).build() }

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPos by remember { mutableLongStateOf(item.lastPositionMs) }
    var totalDuration by remember { mutableLongStateOf(item.durationMs) }
    var currentSpeed by remember { mutableFloatStateOf(initialSpeed) }
    var activeSubtitleIso by remember { mutableStateOf(subtitleIso) }
    var autoHideJob by remember { mutableStateOf<Job?>(null) }

    val playerFocus = remember { FocusRequester() }

    fun scheduleAutoHide() {
        autoHideJob?.cancel()
        autoHideJob = scope.launch {
            delay(5000L)
            showControls = false
        }
    }

    BackHandler {
        onExit(exoPlayer.currentPosition.coerceAtLeast(0L))
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                totalDuration = exoPlayer.duration.coerceAtLeast(totalDuration)
                if (playbackState == Player.STATE_ENDED) {
                    onExit(0L)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            autoHideJob?.cancel()
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(playableUri) {
        playerFocus.requestFocus()
        scheduleAutoHide()
        val mediaItem = MediaItem.fromUri(playableUri)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        if (item.lastPositionMs > 2000L) {
            exoPlayer.seekTo(item.lastPositionMs)
        }
        exoPlayer.playbackParameters = PlaybackParameters(currentSpeed)
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            totalDuration = exoPlayer.duration.coerceAtLeast(totalDuration)
            delay(500L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.MediaPlayPause, Key.Spacebar -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            showControls = true
                            scheduleAutoHide()
                            true
                        }
                        Key.DirectionLeft, Key.MediaRewind -> {
                            if (!showControls) {
                                val next = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(next)
                                showControls = true
                                scheduleAutoHide()
                                true
                            } else false
                        }
                        Key.DirectionRight, Key.MediaFastForward -> {
                            if (!showControls) {
                                val dur = exoPlayer.duration.coerceAtLeast(0L)
                                val next = (exoPlayer.currentPosition + 10_000L).coerceAtMost(dur)
                                exoPlayer.seekTo(next)
                                showControls = true
                                scheduleAutoHide()
                                true
                            } else false
                        }
                        Key.DirectionUp, Key.DirectionDown -> {
                            if (!showControls) {
                                showControls = true
                                scheduleAutoHide()
                                true
                            } else {
                                scheduleAutoHide()
                                false
                            }
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            if (!showControls) {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                showControls = true
                                scheduleAutoHide()
                                true
                            } else {
                                scheduleAutoHide()
                                false
                            }
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        PlayerSurface(
            player = exoPlayer,
            modifier = Modifier.fillMaxSize()
        )

        if (showControls) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .padding(horizontal = 48.dp, vertical = 32.dp)
            ) {
                // Top Info Bar
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { onExit(exoPlayer.currentPosition.coerceAtLeast(0L)) },
                            modifier = Modifier.testTag("player_exit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.playerBack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.playerBack)
                        }
                        Column {
                            Text(item.name, style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                            Text(strings.playerTrackInfo, style = MaterialTheme.typography.labelMedium, color = OeBoxPalette.CyanPrimary)
                        }
                    }

                    Surface(
                        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.CyanContainer),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "AD-FREE STREAM",
                            style = MaterialTheme.typography.labelMedium,
                            color = OeBoxPalette.CyanPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Bottom Transport Bar
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val progress = if (totalDuration > 0L) (currentPos.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = OeBoxPalette.CyanPrimary,
                        trackColor = OeBoxPalette.SurfaceVariantDark
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatDuration(currentPos)} / ${formatDuration(totalDuration)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = OeBoxPalette.TextPrimary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("player_rewind_button")
                            ) {
                                Icon(Icons.Default.Replay10, contentDescription = "-10s")
                            }

                            Button(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("player_play_pause_button"),
                                colors = ButtonDefaults.colors(
                                    containerColor = OeBoxPalette.CyanPrimary,
                                    contentColor = Color(0xFF041B29)
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause"
                                )
                            }

                            Button(
                                onClick = {
                                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                                    exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(dur))
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("player_forward_button")
                            ) {
                                Icon(Icons.Default.Forward10, contentDescription = "+10s")
                            }

                            Button(
                                onClick = {
                                    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                    val next = speeds[(speeds.indexOf(currentSpeed) + 1) % speeds.size]
                                    currentSpeed = next
                                    exoPlayer.playbackParameters = PlaybackParameters(next)
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("player_speed_button")
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = strings.playerSpeed)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${currentSpeed}x")
                            }

                            Button(
                                onClick = {
                                    val langs = listOf("ar", "en", "fr", "off")
                                    activeSubtitleIso = langs[(langs.indexOf(activeSubtitleIso) + 1) % langs.size]
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("player_subtitle_button")
                            ) {
                                Icon(Icons.Default.Subtitles, contentDescription = strings.playerSubtitles)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(activeSubtitleIso.uppercase())
                            }
                        }
                    }
                }
            }
        }
    }
}
