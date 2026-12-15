package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
  private val sampleRate = 22050
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile var soundEnabled: Boolean = true
  @Volatile var musicEnabled: Boolean = true

  private var musicJob: Job? = null

  fun playPickup() {
    if (!soundEnabled) return
    playToneAsync(freqHz = 520.0, durationMs = 55, gain = 0.22)
  }

  fun playPlace() {
    if (!soundEnabled) return
    scope.launch {
      playPcm(synthesizeDualTone(340.0, 510.0, 85, 0.28))
    }
  }

  fun playInvalid() {
    if (!soundEnabled) return
    scope.launch {
      playPcm(synthesizeTone(170.0, 90, 0.22))
    }
  }

  fun playClear(linesCleared: Int, combo: Int) {
    if (!soundEnabled) return
    scope.launch {
      val baseFreq = 523.25 * (1.0 + (combo - 1).coerceAtMost(5) * 0.08)
      val notes =
        when {
          linesCleared >= 3 -> listOf(baseFreq, baseFreq * 1.25, baseFreq * 1.5, baseFreq * 2.0)
          linesCleared == 2 -> listOf(baseFreq, baseFreq * 1.25, baseFreq * 1.5)
          else -> listOf(baseFreq, baseFreq * 1.25)
        }
      for ((idx, freq) in notes.withIndex()) {
        playPcm(synthesizeTone(freq, 110, 0.28))
        if (idx < notes.lastIndex) delay(48)
      }
    }
  }

  fun playGameOver() {
    if (!soundEnabled) return
    scope.launch {
      val notes = listOf(392.0, 329.63, 261.63)
      for (f in notes) {
        playPcm(synthesizeTone(f, 170, 0.25))
        delay(120)
      }
    }
  }

  fun playButton() {
    if (!soundEnabled) return
    playToneAsync(freqHz = 660.0, durationMs = 45, gain = 0.18)
  }

  fun setMusicPlaying(active: Boolean) {
    if (!active || !musicEnabled) {
      musicJob?.cancel()
      musicJob = null
      return
    }
    if (musicJob?.isActive == true) return
    musicJob =
      scope.launch {
        val progression =
          listOf(
            261.63 to 329.63, // C4 + E4
            220.00 to 261.63, // A3 + C4
            174.61 to 261.63, // F3 + C4
            196.00 to 293.66, // G3 + D4
          )
        var step = 0
        while (isActive && musicEnabled) {
          val (f1, f2) = progression[step % progression.size]
          val pcm = synthesizePadChord(f1, f2, durationMs = 1500, gain = 0.06)
          playPcm(pcm)
          step++
          delay(1520)
        }
      }
  }

  fun release() {
    musicJob?.cancel()
    scope.cancel()
  }

  private fun playToneAsync(freqHz: Double, durationMs: Int, gain: Double) {
    scope.launch {
      playPcm(synthesizeTone(freqHz, durationMs, gain))
    }
  }

  private fun synthesizeTone(freqHz: Double, durationMs: Int, gain: Double): ShortArray {
    val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = exp(-t * 22.0) * (1.0 - exp(-t * 160.0))
      val sample = sin(2.0 * PI * freqHz * t) * env * gain
      out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthesizeDualTone(f1: Double, f2: Double, durationMs: Int, gain: Double): ShortArray {
    val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = exp(-t * 20.0)
      val s = (sin(2.0 * PI * f1 * t) * 0.6 + sin(2.0 * PI * f2 * t) * 0.4) * env * gain
      out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthesizePadChord(f1: Double, f2: Double, durationMs: Int, gain: Double): ShortArray {
    val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
    val out = ShortArray(count)
    val fadeSamples = (sampleRate * 0.25).toInt().coerceAtLeast(1)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val fadeIn = (i.toDouble() / fadeSamples).coerceAtMost(1.0)
      val fadeOut = ((count - i).toDouble() / fadeSamples).coerceAtMost(1.0)
      val env = fadeIn * fadeOut
      val s = (sin(2.0 * PI * f1 * t) + sin(2.0 * PI * f2 * t)) * 0.5 * env * gain
      out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun playPcm(pcm: ShortArray) {
    try {
      val byteSize = pcm.size * 2
      val track =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(byteSize)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

      track.write(pcm, 0, pcm.size)
      track.play()
      Thread.sleep((pcm.size * 1000L / sampleRate) + 25L)
      track.stop()
      track.release()
    } catch (_: Throwable) {
      // Safe fallback in headless JVM / Robolectric or devices without audio sink
    }
  }
}
