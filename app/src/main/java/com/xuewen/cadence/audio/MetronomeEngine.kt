package com.xuewen.cadence.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * A sample-accurate, battery-friendly metronome built on a looping static AudioTrack.
 *
 * The app deliberately never requests audio focus: Android mixes this track on top of
 * whatever the user is already playing (NetEase Cloud Music in our target scenario).
 */
class MetronomeEngine {

    private data class Params(
        val bpm: Int,
        val sound: ClickSound,
        val accent: Boolean,
    )

    private var track: AudioTrack? = null
    private var params: Params? = null
    private var volume: Float = 0.78f

    val isPlaying: Boolean
        get() = track?.playState == AudioTrack.PLAYSTATE_PLAYING

    fun start(bpm: Int, sound: ClickSound, accent: Boolean, volume: Float) {
        stop()
        this.volume = volume.coerceIn(0f, 1f)
        val nextParams = Params(bpm, sound, accent)
        val nextTrack = buildTrack(nextParams) ?: return
        params = nextParams
        track = nextTrack
        nextTrack.setVolume(this.volume)
        nextTrack.play()
        Log.e(TAG, "start bpm=${bpm} frames=${nextTrack.bufferSizeInFrames} playState=${nextTrack.playState} volume=$volume")
    }

    fun update(bpm: Int, sound: ClickSound, accent: Boolean, volume: Float) {
        this.volume = volume.coerceIn(0f, 1f)
        val nextParams = Params(bpm, sound, accent)
        val current = params
        if (current == null) {
            start(bpm, sound, accent, volume)
            return
        }
        if (current != nextParams) {
            start(bpm, sound, accent, volume)
        } else {
            track?.setVolume(this.volume)
        }
    }

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        track?.setVolume(volume)
    }

    fun stop() {
        val current = track ?: return
        try {
            if (current.playState == AudioTrack.PLAYSTATE_PLAYING) current.stop()
        } catch (_: IllegalStateException) {
            // Already stopped.
        }
        try {
            current.release()
        } catch (_: IllegalStateException) {
            // Already released.
        }
        track = null
        params = null
    }

    private fun buildTrack(params: Params): AudioTrack? {
        val pattern = renderPattern(params)
        if (pattern.isEmpty()) return null

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val built = try {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pattern.size * 2)
                .build()
        } catch (_: IllegalArgumentException) {
            return null
        }

        // For MODE_STATIC, a freshly built track is STATE_NO_STATIC_DATA until the
        // first write. Treat both initialized states as valid.
        if (built.state != AudioTrack.STATE_INITIALIZED && built.state != AudioTrack.STATE_NO_STATIC_DATA) {
            Log.e(TAG, "AudioTrack init failed state=${built.state} frames=${built.bufferSizeInFrames} bytes=${pattern.size * 2}")
            built.release()
            return null
        }
        Log.e(TAG, "AudioTrack initialized state=${built.state} frames=${built.bufferSizeInFrames} bytes=${pattern.size * 2}")

        val written = built.write(pattern, 0, pattern.size)
        Log.e(TAG, "buildTrack bpm=${params.bpm} pattern=${pattern.size} frames=${built.bufferSizeInFrames} written=$written state=${built.state}")
        if (written <= 0) {
            built.release()
            return null
        }
        try {
            built.setLoopPoints(0, pattern.size, -1)
            Log.e(TAG, "setLoopPoints ok end=${pattern.size}")
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "setLoopPoints failed end=${pattern.size} frames=${built.bufferSizeInFrames}", e)
            built.release()
            return null
        }
        return built
    }

    private fun renderPattern(params: Params): ShortArray {
        val beatFrames = 60.0 / params.bpm * SAMPLE_RATE
        val totalFrames = (beatFrames * BEATS_PER_BAR).roundToInt()
        if (totalFrames <= 0) return ShortArray(0)
        val output = ShortArray(totalFrames)
        for (beat in 0 until BEATS_PER_BAR) {
            val start = (beat * beatFrames).roundToInt()
            if (start >= totalFrames) break
            val accent = params.accent && beat == 0
            renderClick(output, start, accent, params.sound)
        }
        return output
    }

    private fun renderClick(output: ShortArray, startFrame: Int, accent: Boolean, sound: ClickSound) {
        val durationSec = if (sound == ClickSound.BEEP) 0.075 else 0.060
        val count = (durationSec * SAMPLE_RATE).toInt()
        val frequency = when (sound) {
            ClickSound.BEEP -> if (accent) 1980.0 else 1480.0
            ClickSound.WOOD -> if (accent) 920.0 else 690.0
        }
        val decay = if (sound == ClickSound.BEEP) 42.0 else 58.0
        val noiseAmount = if (sound == ClickSound.WOOD) 0.30 else 0.0
        val random = Random((startFrame + frequency.toInt()).toLong())

        for (i in 0 until count) {
            val index = startFrame + i
            if (index >= output.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i / (0.0015 * SAMPLE_RATE)).coerceIn(0.0, 1.0)
            var envelope = exp(-decay * t) * attack
            val remaining = count - i
            val fadeFrames = 0.004 * SAMPLE_RATE
            if (remaining < fadeFrames) {
                envelope *= remaining / fadeFrames
            }
            var sample = sin(2.0 * PI * frequency * t) * 0.88
            sample += sin(2.0 * PI * frequency * 2.02 * t) * 0.12
            if (noiseAmount > 0.0) {
                sample += (random.nextDouble() * 2.0 - 1.0) * noiseAmount
            }
            val value = (sample * envelope * 0.82).coerceIn(-1.0, 1.0)
            output[index] = (value * Short.MAX_VALUE).toInt().toShort()
        }
    }

    companion object {
        private const val TAG = "CadenceMetronome"
        private const val SAMPLE_RATE = 48_000
        private const val BEATS_PER_BAR = 4
    }
}
