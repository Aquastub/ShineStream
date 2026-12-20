package com.nuvio.app.features.music

import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFoundation.AVPlayer
import platform.Foundation.NSURL

internal actual object MusicPlaybackPlatform {
    private var player: AVPlayer? = null

    actual fun play(url: String) {
        val nsUrl = NSURL.URLWithString(url) ?: error("Invalid audio URL.")
        AVAudioSession.sharedInstance().setCategory(
            category = AVAudioSessionCategoryPlayback,
            error = null
        )
        player?.pause()
        player = AVPlayer.playerWithURL(nsUrl).also { it.play() }
    }

    actual fun pause() {
        player?.pause()
    }

    actual fun resume() {
        player?.play()
    }

    actual fun stop() {
        player?.pause()
        player = null
    }
}
