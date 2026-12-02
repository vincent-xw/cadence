package com.xuewen.cadence.data

import android.content.Context
import com.xuewen.cadence.audio.ClickSound

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("cadence_prefs", Context.MODE_PRIVATE)

    fun read(): CadenceSettings = CadenceSettings(
        bpm = sp.getInt(KEY_BPM, 180).coerceIn(CadenceSettings.BPM_RANGE),
        sound = ClickSound.fromKey(sp.getString(KEY_SOUND, null)),
        beatVolume = sp.getFloat(KEY_VOLUME, 0.78f).coerceIn(0f, 1f),
        accent = sp.getBoolean(KEY_ACCENT, true),
        reminders = sp.getString(KEY_REMINDERS, null)
            ?.split(',')
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: setOf(20, 30),
        vibration = sp.getBoolean(KEY_VIBRATION, true),
        keepAwake = sp.getBoolean(KEY_KEEP_AWAKE, false),
    )

    fun write(settings: CadenceSettings) {
        sp.edit()
            .putInt(KEY_BPM, settings.bpm)
            .putString(KEY_SOUND, settings.sound.storageKey)
            .putFloat(KEY_VOLUME, settings.beatVolume)
            .putBoolean(KEY_ACCENT, settings.accent)
            .putString(KEY_REMINDERS, settings.reminders.sorted().joinToString(","))
            .putBoolean(KEY_VIBRATION, settings.vibration)
            .putBoolean(KEY_KEEP_AWAKE, settings.keepAwake)
            .apply()
    }

    private companion object {
        const val KEY_BPM = "bpm"
        const val KEY_SOUND = "sound"
        const val KEY_VOLUME = "beat_volume"
        const val KEY_ACCENT = "accent"
        const val KEY_REMINDERS = "reminders"
        const val KEY_VIBRATION = "vibration"
        const val KEY_KEEP_AWAKE = "keep_awake"
    }
}
