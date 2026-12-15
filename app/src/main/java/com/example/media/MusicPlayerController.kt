package com.example.media

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.CloudItem
import com.example.data.model.LoopMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MusicPlayerState(
    val queue: List<CloudItem> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val loopMode: LoopMode = LoopMode.REPEAT_ALL
) {
    val currentTrack: CloudItem? get() = queue.getOrNull(currentIndex)
}

class MusicPlayerController(
    context: Context,
    private val scope: CoroutineScope
) {
    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private var tickerJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startTicker() else stopTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            _state.update { it.copy(durationMs = dur) }
            if (playbackState == Player.STATE_ENDED) {
                playNext()
            }
        }
    }

    init {
        exoPlayer.addListener(listener)
    }

    fun playQueue(tracks: List<CloudItem>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        _state.update { it.copy(queue = tracks, currentIndex = safeIdx, positionMs = 0L) }
        loadAndPlay(tracks[safeIdx])
    }

    fun togglePlayPause() {
        if (_state.value.currentTrack == null) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_IDLE) {
                _state.value.currentTrack?.let { loadAndPlay(it) }
            } else {
                exoPlayer.play()
            }
        }
    }

    fun playNext() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val nextIdx = when (current.loopMode) {
            LoopMode.REPEAT_ONE -> current.currentIndex
            LoopMode.SHUFFLE -> if (current.queue.size > 1) {
                (current.queue.indices - current.currentIndex).random()
            } else 0
            LoopMode.REPEAT_ALL -> (current.currentIndex + 1) % current.queue.size
        }
        _state.update { it.copy(currentIndex = nextIdx, positionMs = 0L) }
        loadAndPlay(current.queue[nextIdx])
    }

    fun playPrevious() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val prevIdx = if (current.currentIndex > 0) current.currentIndex - 1 else current.queue.lastIndex
        _state.update { it.copy(currentIndex = prevIdx, positionMs = 0L) }
        loadAndPlay(current.queue[prevIdx])
    }

    fun seekBy(deltaMs: Long) {
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, dur)
        exoPlayer.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun cycleLoopMode() {
        _state.update {
            val next = when (it.loopMode) {
                LoopMode.REPEAT_ALL -> LoopMode.REPEAT_ONE
                LoopMode.REPEAT_ONE -> LoopMode.SHUFFLE
                LoopMode.SHUFFLE -> LoopMode.REPEAT_ALL
            }
            it.copy(loopMode = next)
        }
    }

    fun stopAndClear() {
        stopTicker()
        exoPlayer.stop()
        _state.update { MusicPlayerState() }
    }

    private fun loadAndPlay(track: CloudItem) {
        if (track.streamUrl.isBlank()) return
        exoPlayer.setMediaItem(MediaItem.fromUri(track.streamUrl))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                _state.update {
                    it.copy(
                        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                        durationMs = exoPlayer.duration.coerceAtLeast(it.durationMs)
                    )
                }
                delay(500L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun release() {
        stopTicker()
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }
}
