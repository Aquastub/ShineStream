package com.nuvio.app.features.music

import kotlinx.coroutines.flow.asStateFlow

internal expect object MusicPlaybackPlatform {
    fun play(url: String)
    fun pause()
    fun resume()
    fun stop()
}

data class MusicPlaybackState(
    val title: String = "ShineStream",
    val artist: String = "Choose a track from your music catalog",
    val artwork: String? = null,
    val sourceUrl: String? = null,
    val isPlaying: Boolean = false,
    val error: String? = null,
)

object MusicPlaybackRepository {
    private val mutableState = kotlinx.coroutines.flow.MutableStateFlow(MusicPlaybackState())
    val state = mutableState.asStateFlow()

    fun play(title: String, artist: String, artwork: String?, url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            mutableState.value = mutableState.value.copy(error = "Unsupported audio URL.")
            return
        }
        runCatching { MusicPlaybackPlatform.play(url) }
            .onSuccess {
                mutableState.value = MusicPlaybackState(
                    title = title, artist = artist, artwork = artwork,
                    sourceUrl = url, isPlaying = true,
                )
            }
            .onFailure { error ->
                mutableState.value = mutableState.value.copy(
                    isPlaying = false,
                    error = error.message ?: "Could not start audio playback.",
                )
            }
    }

    fun togglePlayback() {
        val current = mutableState.value
        if (current.sourceUrl.isNullOrBlank()) return
        runCatching {
            if (current.isPlaying) MusicPlaybackPlatform.pause() else MusicPlaybackPlatform.resume()
        }.onSuccess {
            mutableState.value = current.copy(isPlaying = !current.isPlaying, error = null)
        }.onFailure { error ->
            mutableState.value = current.copy(error = error.message ?: "Playback control failed.")
        }
    }

    fun stop() {
        runCatching { MusicPlaybackPlatform.stop() }
        mutableState.value = mutableState.value.copy(isPlaying = false)
    }
}
