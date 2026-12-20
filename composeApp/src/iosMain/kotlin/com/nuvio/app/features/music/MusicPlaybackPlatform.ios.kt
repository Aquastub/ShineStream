package com.nuvio.app.features.music

import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFoundation.AVPlayer
import platform.Foundation.NSURL
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake

internal actual object MusicPlaybackPlatform {
    private var player: AVPlayer? = null

    actual fun play(url: String) {
        val nsUrl = NSURL.URLWithString(url) ?: error("Invalid audio URL.")
        AVAudioSession.sharedInstance().setCategory(
            category = AVAudioSessionCategoryPlayback,
            error = null
        )
        player?.pause()
        player = AVPlayer.playerWithURL(nsUrl).also {
            it.play()
            MusicPlaybackRepository.onPlaybackStarted(url)
        }
    }

    actual fun pause() {
        player?.pause()
    }

    actual fun resume() {
        player?.play()
    }

    actual fun seekTo(positionMs: Long) {
        player?.seekToTime(CMTimeMake(value = positionMs, timescale = 1000))
    }

    actual fun positionMs(): Long {
        val seconds = player?.currentTime()?.let { CMTimeGetSeconds(it) } ?: 0.0
        return if (seconds.isFinite() && seconds > 0.0) (seconds * 1000.0).toLong() else 0L
    }

    actual fun durationMs(): Long {
        val seconds = player?.currentItem()?.duration()?.let { CMTimeGetSeconds(it) } ?: 0.0
        return if (seconds.isFinite() && seconds > 0.0) (seconds * 1000.0).toLong() else 0L
    }

    actual fun stop() {
        player?.pause()
        player = null
    }
}
