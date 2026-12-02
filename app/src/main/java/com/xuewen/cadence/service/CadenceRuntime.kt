package com.xuewen.cadence.service

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-process state shared between the foreground service and the UI.
 * The service is the single source of truth while a run is active.
 */
object CadenceRuntime {
    val running = MutableStateFlow(false)
    val elapsedSec = MutableStateFlow(0L)
    val steps = MutableStateFlow(0L)
    val bpm = MutableStateFlow(180)
    val beatPulse = MutableStateFlow(0)
    val reminderFlash = MutableStateFlow(0)

    fun resetForIdle() {
        running.value = false
        elapsedSec.value = 0L
        steps.value = 0L
        beatPulse.value = 0
    }
}
