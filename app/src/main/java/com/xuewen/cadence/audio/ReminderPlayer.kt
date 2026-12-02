package com.xuewen.cadence.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

/**
 * Plays the interval reminder. Voice prompts are synthesized to a local wav once and
 * played through a plain MediaPlayer without requesting audio focus, so the music keeps
 * playing underneath.
 */
class ReminderPlayer(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private val prepared = mutableSetOf<Int>()
    private var pendingMinutes: Set<Int> = emptySet()
    private val cacheDir = File(context.cacheDir, "reminders").apply { mkdirs() }
    private val handler = Handler(Looper.getMainLooper())

    fun prepare(minutes: Set<Int>) {
        pendingMinutes = minutes
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext, this)
        } else if (ready) {
            minutes.forEach(::synthesize)
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val result = tts?.setLanguage(Locale.SIMPLIFIED_CHINESE)
        ready = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        if (!ready) return
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                val minute = utteranceId?.removePrefix("reminder_")?.toIntOrNull() ?: return
                val file = fileFor(minute)
                if (file.exists() && file.length() > 2_000) {
                    synchronized(prepared) { prepared.add(minute) }
                    android.util.Log.e("CadenceReminder", "synthesized minute=$minute bytes=${file.length()}")
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = Unit
        })
        pendingMinutes.forEach(::synthesize)
    }

    fun play(minute: Int, vibrate: Boolean) {
        if (vibrate) vibrate()
        val file = fileFor(minute)
        val canSpeak = synchronized(prepared) { prepared.contains(minute) } && file.exists()
        android.util.Log.e("CadenceReminder", "play minute=$minute canSpeak=$canSpeak")
        if (canSpeak) {
            if (playFile(file)) return
        }
        playChime()
    }

    private fun playFile(file: File): Boolean {
        releasePlayer()
        return try {
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.prepare()
            player.start()
            player.setOnCompletionListener {
                it.release()
                if (mediaPlayer === it) mediaPlayer = null
            }
            mediaPlayer = player
            true
        } catch (_: Exception) {
            releasePlayer()
            false
        }
    }

    private fun playChime() {
        try {
            val tone = toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 70).also { toneGenerator = it }
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
            handler.postDelayed({
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
            }, 320)
        } catch (_: RuntimeException) {
            // Device without a tone generator; vibration still fires.
        }
    }

    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        } ?: return
        if (!vibrator.hasVibrator()) return
        val pattern = longArrayOf(0, 90, 70, 90)
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }

    private fun fileFor(minute: Int) = File(cacheDir, "reminder_$minute.wav")

    private fun synthesize(minute: Int) {
        if (!ready) return
        if (synchronized(prepared) { prepared.contains(minute) }) return
        val file = fileFor(minute)
        if (file.exists() && file.length() > 2_000) {
            synchronized(prepared) { prepared.add(minute) }
            return
        }
        val utteranceId = "reminder_$minute"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        try {
            tts?.synthesizeToFile("已经运动 $minute 分钟", params, file, utteranceId)
        } catch (_: Exception) {
            // Fall back to the chime.
        }
    }

    private fun releasePlayer() {
        mediaPlayer?.release()
        mediaPlayer = null
    }

    fun shutdown() {
        releasePlayer()
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        toneGenerator?.release()
        toneGenerator = null
    }
}
