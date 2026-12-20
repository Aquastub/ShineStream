package com.nuvio.app.features.music

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

internal actual object MusicPlaybackPlatform {
    private var appContext: Context? = null
    private var player: MediaPlayer? = null
    private var prepared = false

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    actual fun play(url: String) {
        val context = appContext ?: error("Music player is not initialized.")
        player?.runCatching { reset(); release() }
        prepared = false
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setDataSource(context, android.net.Uri.parse(url))
            setOnPreparedListener { mediaPlayer ->
                if (mediaPlayer !== player) return@setOnPreparedListener
                prepared = true
                runCatching { mediaPlayer.start() }
                    .onSuccess { MusicPlaybackRepository.onPlaybackStarted(url) }
                    .onFailure { error ->
                        prepared = false
                        MusicPlaybackRepository.onPlaybackError(
                            url,
                            error.message ?: "Android could not start this audio stream.",
                        )
                    }
            }
            setOnCompletionListener {
                MusicPlaybackRepository.onTrackCompleted()
            }
            setOnErrorListener { _, what, extra ->
                prepared = false
                val message = "Audio playback failed (MediaPlayer $what/$extra). The source may be unavailable or unsupported."
                android.util.Log.e("ShineStreamMusic", message)
                MusicPlaybackRepository.onPlaybackError(url, message)
                true
            }
            prepareAsync()
        }
    }

    actual fun pause() {
        if (prepared) player?.takeIf { it.isPlaying }?.pause()
    }

    actual fun resume() {
        if (prepared) {
            val current = player ?: return
            if (!current.isPlaying) current.start()
        }
    }

    actual fun seekTo(positionMs: Long) {
        if (prepared) player?.seekTo(positionMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
    }

    actual fun positionMs(): Long =
        if (prepared) runCatching { player?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L) else 0L

    actual fun durationMs(): Long =
        if (prepared) runCatching { player?.duration?.toLong() ?: 0L }.getOrDefault(0L) else 0L

    actual fun stop() {
        player?.runCatching {
            if (prepared) stop()
            release()
        }
        player = null
        prepared = false
    }
}
