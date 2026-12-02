package com.xuewen.cadence.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.xuewen.cadence.MainActivity
import com.xuewen.cadence.R
import com.xuewen.cadence.audio.ClickSound
import com.xuewen.cadence.audio.MetronomeEngine
import com.xuewen.cadence.audio.ReminderPlayer
import com.xuewen.cadence.data.CadenceSettings
import com.xuewen.cadence.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

class CadenceService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val engine = MetronomeEngine()
    private lateinit var reminderPlayer: ReminderPlayer
    private lateinit var prefs: Prefs

    private var running = false
    private var startRealtime = 0L
    private var lastStepRealtime = 0L
    private var steps = 0.0
    private var currentBpm = 180
    private var reminderMinutes: Set<Int> = emptySet()
    private var vibrationEnabled = true
    private val firedReminders = mutableSetOf<Int>()
    private var tickerJob: Job? = null
    private var beatJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotificationSecond = -1L

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        reminderPlayer = ReminderPlayer(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val settings = intent.readCadenceSettings(prefs.read())
                if (running) {
                    applySettings(settings)
                } else {
                    startRun(settings)
                }
            }

            ACTION_UPDATE -> {
                if (running) applySettings(intent.readCadenceSettings(prefs.read()))
            }

            ACTION_STOP -> stopRun()
            else -> if (!running) stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startRun(settings: CadenceSettings) {
        running = true
        startRealtime = SystemClock.elapsedRealtime()
        lastStepRealtime = startRealtime
        steps = 0.0
        currentBpm = settings.bpm
        reminderMinutes = settings.reminders
        vibrationEnabled = settings.vibration
        firedReminders.clear()
        CadenceRuntime.running.value = true
        CadenceRuntime.elapsedSec.value = 0L
        CadenceRuntime.steps.value = 0L
        CadenceRuntime.bpm.value = settings.bpm
        CadenceRuntime.reminderFlash.value = 0

        engine.start(settings.bpm, settings.sound, settings.accent, settings.beatVolume)
        reminderPlayer.prepare(settings.reminders)

        acquireWakeLock()
        startForegroundSafely(settings.bpm, 0L)
        startTicker()
        startBeatTicker(settings.bpm)
    }

    private fun applySettings(settings: CadenceSettings) {
        val changedTempo = settings.bpm != currentBpm
        if (changedTempo) {
            accumulateSteps()
            currentBpm = settings.bpm
            lastStepRealtime = SystemClock.elapsedRealtime()
            CadenceRuntime.bpm.value = settings.bpm
            startBeatTicker(settings.bpm)
        }
        engine.update(settings.bpm, settings.sound, settings.accent, settings.beatVolume)
        reminderMinutes = settings.reminders
        vibrationEnabled = settings.vibration
        reminderPlayer.prepare(settings.reminders)
        updateNotification(currentBpm, CadenceRuntime.elapsedSec.value)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                delay(1_000)
                if (!running) break
                val now = SystemClock.elapsedRealtime()
                val elapsed = ((now - startRealtime) / 1000L).coerceAtLeast(0)
                CadenceRuntime.elapsedSec.value = elapsed
                accumulateSteps(now)
                CadenceRuntime.steps.value = steps.roundToLong()
                if (elapsed != lastNotificationSecond && elapsed % 5L == 0L) {
                    lastNotificationSecond = elapsed
                    updateNotification(currentBpm, elapsed)
                }
                checkReminders(elapsed)
            }
        }
    }

    private fun startBeatTicker(bpm: Int) {
        beatJob?.cancel()
        beatJob = scope.launch {
            val interval = (60_000L / bpm).coerceAtLeast(120L)
            while (isActive && running) {
                CadenceRuntime.beatPulse.value += 1
                delay(interval)
            }
        }
    }

    private fun accumulateSteps(now: Long = SystemClock.elapsedRealtime()) {
        val deltaSec = ((now - lastStepRealtime).coerceAtLeast(0L)) / 1000.0
        steps += deltaSec * currentBpm / 60.0
        lastStepRealtime = now
    }

    private fun checkReminders(elapsedSec: Long) {
        reminderMinutes.sorted().forEach { minute ->
            if (elapsedSec >= minute * 60L && firedReminders.add(minute)) {
                android.util.Log.e("CadenceReminder", "fire minute=$minute elapsed=$elapsedSec")
                CadenceRuntime.reminderFlash.value = minute
                reminderPlayer.play(minute, vibrationEnabled)
                updateNotification(currentBpm, elapsedSec)
            }
        }
    }

    private fun stopRun() {
        if (!running) {
            stopSelf()
            return
        }
        running = false
        tickerJob?.cancel()
        beatJob?.cancel()
        tickerJob = null
        beatJob = null
        engine.stop()
        releaseWakeLock()
        CadenceRuntime.running.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        tickerJob?.cancel()
        beatJob?.cancel()
        engine.stop()
        reminderPlayer.shutdown()
        releaseWakeLock()
        CadenceRuntime.running.value = false
        scope.cancel()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        if (wakeLock != null) return
        val powerManager = getSystemService(PowerManager::class.java)
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Cadence::RunService"
        ).apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
    }

    private fun startForegroundSafely(bpm: Int, elapsed: Long) {
        val notification = buildNotification(bpm, elapsed)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
        )
    }

    private fun updateNotification(bpm: Int, elapsed: Long) {
        if (!running) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(bpm, elapsed))
    }

    private fun buildNotification(bpm: Int, elapsed: Long): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, CadenceService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val minutes = elapsed / 60
        val seconds = elapsed % 60
        val timeText = "%02d:%02d".format(minutes, seconds)
        val reminderText = if (reminderMinutes.isEmpty()) {
            "未设置间隔提醒"
        } else {
            reminderMinutes.sorted().joinToString(" / ") + " 分钟提醒"
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_cadence)
            .setColor(0xFF25F4D7.toInt())
            .setContentTitle("Cadence · $bpm SPM")
            .setContentText("已运动 $timeText · $reminderText")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_stat_cadence, "结束本次", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_START = "com.xuewen.cadence.action.START"
        const val ACTION_STOP = "com.xuewen.cadence.action.STOP"
        const val ACTION_UPDATE = "com.xuewen.cadence.action.UPDATE"
        private const val CHANNEL_ID = "cadence_run"
        private const val NOTIFICATION_ID = 42
        private const val EXTRA_BPM = "bpm"
        private const val EXTRA_SOUND = "sound"
        private const val EXTRA_VOLUME = "beat_volume"
        private const val EXTRA_ACCENT = "accent"
        private const val EXTRA_REMINDERS = "reminders"
        private const val EXTRA_VIBRATION = "vibration"

        fun startIntent(context: Context, settings: CadenceSettings): Intent =
            Intent(context, CadenceService::class.java)
                .setAction(ACTION_START)
                .putCadenceSettings(settings)

        fun updateIntent(context: Context, settings: CadenceSettings): Intent =
            Intent(context, CadenceService::class.java)
                .setAction(ACTION_UPDATE)
                .putCadenceSettings(settings)

        fun stopIntent(context: Context): Intent =
            Intent(context, CadenceService::class.java).setAction(ACTION_STOP)

        private fun Intent.putCadenceSettings(settings: CadenceSettings): Intent = apply {
            putExtra(EXTRA_BPM, settings.bpm)
            putExtra(EXTRA_SOUND, settings.sound.storageKey)
            putExtra(EXTRA_VOLUME, settings.beatVolume)
            putExtra(EXTRA_ACCENT, settings.accent)
            putExtra(EXTRA_REMINDERS, settings.reminders.sorted().toIntArray())
            putExtra(EXTRA_VIBRATION, settings.vibration)
        }

        private fun Intent.readCadenceSettings(fallback: CadenceSettings): CadenceSettings {
            val reminders = getIntArrayExtra(EXTRA_REMINDERS)?.toSet() ?: fallback.reminders
            return CadenceSettings(
                bpm = getIntExtra(EXTRA_BPM, fallback.bpm).coerceIn(CadenceSettings.BPM_RANGE),
                sound = ClickSound.fromKey(getStringExtra(EXTRA_SOUND) ?: fallback.sound.storageKey),
                beatVolume = getFloatExtra(EXTRA_VOLUME, fallback.beatVolume).coerceIn(0f, 1f),
                accent = getBooleanExtra(EXTRA_ACCENT, fallback.accent),
                reminders = reminders,
                vibration = getBooleanExtra(EXTRA_VIBRATION, fallback.vibration),
                keepAwake = fallback.keepAwake,
            )
        }
    }
}
