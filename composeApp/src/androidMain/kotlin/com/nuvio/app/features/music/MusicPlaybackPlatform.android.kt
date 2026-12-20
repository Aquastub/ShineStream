package com.nuvio.app.features.music

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

internal actual object MusicPlaybackPlatform {
    private var appContext: Context? = null
    private var player: MediaPlayer? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    actual fun play(url: String) {
        val context = appContext ?: error("Music player is not initialized.")
        player?.release()
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setDataSource(context, android.net.Uri.parse(url))
            setOnPreparedListener { it.start() }
            setOnErrorListener { _, what, extra ->
                android.util.Log.e("ShineStreamMusic", "MediaPlayer error: $what/$extra")
                true
            }
            prepareAsync()
        }
    }

    actual fun pause() {
        player?.takeIf { it.isPlaying }?.pause()
    }

    actual fun resume() {
        val current = player ?: return
        if (!current.isPlaying) current.start()
    }

    actual fun stop() {
        player?.runCatching { stop() }
        player?.release()
        player = null
    }
}
