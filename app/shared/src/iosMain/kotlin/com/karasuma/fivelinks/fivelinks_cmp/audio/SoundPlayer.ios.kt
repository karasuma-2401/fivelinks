@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.karasuma.fivelinks.fivelinks_cmp.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.NSLog
import platform.Foundation.create

@Composable
actual fun rememberPlatformSoundPlayer(): PlatformSoundPlayer {
    val scope = rememberCoroutineScope()
    val player = remember(scope) { IosSoundPlayer(scope) }
    DisposableEffect(player) { onDispose { player.close() } }
    return player
}

private class IosSoundPlayer(private val scope: CoroutineScope) : PlatformSoundPlayer {
    private val active = mutableListOf<AVAudioPlayer>()

    override fun playPcm16Mono(samples: ShortArray, sampleRate: Int) {
        if (samples.isEmpty() || sampleRate <= 0) return
        val session = AVAudioSession.sharedInstance()
        if (!session.setCategory(AVAudioSessionCategoryAmbient, error = null) ||
            !session.setActive(true, error = null)
        ) {
            NSLog("Five Links could not activate game audio")
            return
        }
        val wav = SoundSynthesizer.toWavBytes(samples, sampleRate)
        val data = wav.usePinned { NSData.create(bytes = it.addressOf(0), length = wav.size.toULong()) }
        val player = AVAudioPlayer(data = data, error = null)
        if (!player.prepareToPlay() || !player.play()) {
            NSLog("Five Links could not play a game sound")
            return
        }
        if (active.size == 8) active.removeAt(0).stop()
        active += player
        scope.launch {
            delay(samples.size * 1000L / sampleRate + 100L)
            player.stop()
            active.remove(player)
        }
    }

    fun close() {
        active.forEach { it.stop() }
        active.clear()
    }
}

