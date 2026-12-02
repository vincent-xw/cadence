package com.xuewen.cadence.data

import com.xuewen.cadence.audio.ClickSound

data class CadenceSettings(
    val bpm: Int = 180,
    val sound: ClickSound = ClickSound.BEEP,
    val beatVolume: Float = 0.78f,
    val accent: Boolean = true,
    val reminders: Set<Int> = setOf(20, 30),
    val vibration: Boolean = true,
    val keepAwake: Boolean = false,
) {
    companion object {
        val BPM_RANGE = 120..220
        val REMINDER_OPTIONS = listOf(10, 20, 30, 45, 60)
    }
}
