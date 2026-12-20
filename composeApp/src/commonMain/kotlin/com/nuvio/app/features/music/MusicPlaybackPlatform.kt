package com.nuvio.app.features.music

import kotlinx.coroutines.flow.asStateFlow

internal expect object MusicPlaybackPlatform {
    fun play(url: String)
    fun pause()
    fun resume()
    fun stop()
    fun seekTo(positionMs: Long)
    fun positionMs(): Long
    fun durationMs(): Long
}

data class MusicQueueTrack(
    val title: String,
    val artist: String,
    val artwork: String?,
    val url: String,
)

data class MusicPlaybackState(
    val title: String = "ShineStream",
    val artist: String = "Choose a track from your music catalog",
    val artwork: String? = null,
    val sourceUrl: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val error: String? = null,
    val queue: List<MusicQueueTrack> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: Int = 0,
    val shuffleEnabled: Boolean = false,
)

object MusicPlaybackRepository {
    private val mutableState = kotlinx.coroutines.flow.MutableStateFlow(MusicPlaybackState())
    val state = mutableState.asStateFlow()

    fun playQueue(tracks: List<MusicQueueTrack>, startIndex: Int = 0) {
        if (tracks.isEmpty()) {
            mutableState.value = mutableState.value.copy(error = "No playable tracks were found.")
            return
        }
        val index = startIndex.coerceIn(0, tracks.lastIndex)
        mutableState.value = mutableState.value.copy(queue = tracks, currentIndex = index)
        playTrackAt(index)
    }

    fun play(title: String, artist: String, artwork: String?, url: String) {
        playQueue(listOf(MusicQueueTrack(title, artist, artwork, url)))
    }

    private fun playTrackAt(index: Int) {
        val current = mutableState.value
        val track = current.queue.getOrNull(index) ?: return
        if (!track.url.startsWith("https://") && !track.url.startsWith("http://")) {
            mutableState.value = current.copy(error = "Unsupported audio URL.")
            return
        }
        mutableState.value = current.copy(
            title = track.title,
            artist = track.artist,
            artwork = track.artwork,
            sourceUrl = track.url,
            currentIndex = index,
            isPlaying = false,
            isBuffering = true,
            error = null,
            positionMs = 0L,
            durationMs = 0L,
        )
        runCatching { MusicPlaybackPlatform.play(track.url) }
            .onFailure { error ->
                onPlaybackError(track.url, error.message ?: "Could not start audio playback.")
            }
    }

    fun playAt(index: Int) {
        val queue = mutableState.value.queue
        if (index in queue.indices) playTrackAt(index)
    }

    fun onPlaybackStarted(url: String) {
        val current = mutableState.value
        if (current.sourceUrl == url) {
            mutableState.value = current.copy(isPlaying = true, isBuffering = false, error = null)
        }
    }

    fun onPlaybackError(url: String, message: String) {
        val current = mutableState.value
        if (current.sourceUrl == url) {
            mutableState.value = current.copy(isPlaying = false, isBuffering = false, error = message)
        }
    }

    fun onTrackCompleted() {
        val current = mutableState.value
        when {
            current.repeatMode == 1 -> playTrackAt(current.currentIndex)
            current.currentIndex < current.queue.lastIndex -> next()
            current.repeatMode == 2 -> playTrackAt(0)
            else -> mutableState.value = current.copy(isPlaying = false, positionMs = current.durationMs)
        }
    }

    fun cycleRepeatMode() {
        mutableState.value = mutableState.value.copy(
            repeatMode = (mutableState.value.repeatMode + 1) % 3,
        )
    }

    fun toggleShuffle() {
        val current = mutableState.value
        if (current.queue.size < 3) {
            mutableState.value = current.copy(shuffleEnabled = !current.shuffleEnabled)
            return
        }
        val currentTrack = current.queue.getOrNull(current.currentIndex) ?: return
        val remaining = current.queue.filterIndexed { index, _ -> index != current.currentIndex }
        val reordered = if (!current.shuffleEnabled) {
            listOf(currentTrack) + remaining.shuffled()
        } else {
            listOf(currentTrack) + remaining
        }
        mutableState.value = current.copy(
            queue = reordered,
            currentIndex = 0,
            shuffleEnabled = !current.shuffleEnabled,
        )
    }

    fun next() {
        val current = mutableState.value
        if (current.queue.isEmpty()) return
        val nextIndex = (current.currentIndex + 1).coerceAtMost(current.queue.lastIndex)
        if (nextIndex != current.currentIndex) playTrackAt(nextIndex)
    }

    fun previous() {
        val current = mutableState.value
        if (current.queue.isEmpty()) return
        if (current.positionMs > 3_000L) {
            seekTo(0L)
            return
        }
        val previousIndex = (current.currentIndex - 1).coerceAtLeast(0)
        if (previousIndex != current.currentIndex) playTrackAt(previousIndex) else seekTo(0L)
    }

    fun togglePlayback() {
        val current = mutableState.value
        if (current.sourceUrl.isNullOrBlank() || current.isBuffering) return
        runCatching {
            if (current.isPlaying) MusicPlaybackPlatform.pause() else MusicPlaybackPlatform.resume()
        }.onSuccess {
            mutableState.value = current.copy(isPlaying = !current.isPlaying, error = null)
        }.onFailure { error ->
            mutableState.value = current.copy(error = error.message ?: "Playback control failed.")
        }
    }

    fun seekTo(positionMs: Long) {
        val duration = mutableState.value.durationMs
        val target = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        runCatching { MusicPlaybackPlatform.seekTo(target) }
            .onSuccess { mutableState.value = mutableState.value.copy(positionMs = target) }
            .onFailure { error ->
                mutableState.value = mutableState.value.copy(error = error.message ?: "Seeking failed.")
            }
    }

    fun refreshProgress() {
        val current = mutableState.value
        if (current.sourceUrl == null) return
        val position = runCatching { MusicPlaybackPlatform.positionMs() }.getOrDefault(current.positionMs)
        val duration = runCatching { MusicPlaybackPlatform.durationMs() }.getOrDefault(current.durationMs)
        mutableState.value = current.copy(
            positionMs = position.coerceAtLeast(0L),
            durationMs = duration.coerceAtLeast(0L),
        )
    }

    fun stop() {
        runCatching { MusicPlaybackPlatform.stop() }
        mutableState.value = mutableState.value.copy(isPlaying = false)
    }
}
