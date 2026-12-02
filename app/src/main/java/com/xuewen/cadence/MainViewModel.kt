package com.xuewen.cadence

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xuewen.cadence.audio.ClickSound
import com.xuewen.cadence.data.CadenceSettings
import com.xuewen.cadence.data.Prefs
import com.xuewen.cadence.media.NowPlaying
import com.xuewen.cadence.media.NowPlayingManager
import com.xuewen.cadence.service.CadenceRuntime
import com.xuewen.cadence.service.CadenceService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val media = NowPlayingManager(app)

    private val _settings = MutableStateFlow(prefs.read())
    val settings = _settings.asStateFlow()

    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying = _nowPlaying.asStateFlow()

    private val _mediaAuthorized = MutableStateFlow(media.hasPermission())
    val mediaAuthorized = _mediaAuthorized.asStateFlow()

    private val _systemVolume = MutableStateFlow(media.systemVolume())
    val systemVolume = _systemVolume.asStateFlow()

    private val _maxVolume = MutableStateFlow(media.maxSystemVolume())
    val maxVolume = _maxVolume.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                refreshMedia()
                delay(1_500)
            }
        }
    }

    fun refreshMedia() {
        val authorized = media.hasPermission()
        _mediaAuthorized.value = authorized
        _nowPlaying.value = if (authorized) media.refresh() else null
        _systemVolume.value = media.systemVolume()
        _maxVolume.value = media.maxSystemVolume()
    }

    fun startRun() {
        val current = _settings.value
        prefs.write(current)
        val context = getApplication<Application>()
        androidx.core.content.ContextCompat.startForegroundService(
            context,
            CadenceService.startIntent(context, current)
        )
    }

    fun stopRun() {
        val context = getApplication<Application>()
        context.startService(CadenceService.stopIntent(context))
    }

    fun setBpm(bpm: Int) {
        update { it.copy(bpm = bpm.coerceIn(CadenceSettings.BPM_RANGE)) }
    }

    fun setSound(sound: ClickSound) {
        update { it.copy(sound = sound) }
    }

    fun setBeatVolume(volume: Float) {
        update { it.copy(beatVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setAccent(enabled: Boolean) {
        update { it.copy(accent = enabled) }
    }

    fun setVibration(enabled: Boolean) {
        update { it.copy(vibration = enabled) }
    }

    fun setKeepAwake(enabled: Boolean) {
        update { it.copy(keepAwake = enabled) }
    }

    fun toggleReminder(minute: Int) {
        update {
            val next = if (it.reminders.contains(minute)) it.reminders - minute else it.reminders + minute
            it.copy(reminders = next)
        }
    }

    fun togglePlayPause() {
        media.togglePlayPause()
        viewModelScope.launch {
            delay(250)
            refreshMedia()
        }
    }

    fun skipNext() {
        media.skipNext()
        viewModelScope.launch {
            delay(250)
            refreshMedia()
        }
    }

    fun skipPrevious() {
        media.skipPrevious()
        viewModelScope.launch {
            delay(250)
            refreshMedia()
        }
    }

    fun setSystemVolume(index: Int) {
        media.setSystemVolume(index)
        _systemVolume.value = media.systemVolume()
    }

    fun isRunning(): Boolean = CadenceRuntime.running.value

    private fun update(transform: (CadenceSettings) -> CadenceSettings) {
        val next = transform(_settings.value)
        if (next == _settings.value) return
        _settings.value = next
        prefs.write(next)
        if (CadenceRuntime.running.value) {
            val context = getApplication<Application>()
            context.startService(CadenceService.updateIntent(context, next))
        }
    }
}
