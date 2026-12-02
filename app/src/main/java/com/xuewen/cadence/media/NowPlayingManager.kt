package com.xuewen.cadence.media

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.core.app.NotificationManagerCompat

/**
 * Reads the active media session (NetEase Cloud Music in the target scenario) and sends
 * transport commands to it. Requires the user to grant notification-listener access,
 * which is the only public Android API that allows controlling another app's media session.
 */
class NowPlayingManager(private val context: Context) {

    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val listenerComponent = ComponentName(context, CadenceNotificationListener::class.java)

    private var controller: MediaController? = null
    private var controllerToken: MediaSession.Token? = null

    fun hasPermission(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun refresh(): NowPlaying? {
        if (!hasPermission()) {
            releaseController()
            return null
        }
        val sessions = try {
            sessionManager.getActiveSessions(listenerComponent)
        } catch (_: SecurityException) {
            releaseController()
            return null
        }
        val candidates = sessions.filter { it.packageName != context.packageName }
        val session = candidates.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: candidates.firstOrNull { it.metadata != null }
        if (session == null) {
            releaseController()
            return null
        }
        if (session.sessionToken != controllerToken) {
            releaseController()
            @Suppress("DEPRECATION")
            controller = MediaController(context, session.sessionToken)
            controllerToken = session.sessionToken
            controller?.registerCallback(object : MediaController.Callback() {
                override fun onSessionDestroyed() {
                    releaseController()
                }
            })
        }
        val active = controller ?: return null
        val playbackState = active.playbackState
        val metadata = active.metadata
        val actions = playbackState?.actions ?: 0L
        val label = if (session.packageName == "com.netease.cloudmusic") {
            "网易云音乐"
        } else {
            try {
                val info = context.packageManager.getApplicationInfo(session.packageName, 0)
                context.packageManager.getApplicationLabel(info).toString()
            } catch (_: Exception) {
                session.packageName
            }
        }
        return NowPlaying(
            packageName = session.packageName,
            appLabel = label,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING,
            canPlayPause = actions and PlaybackState.ACTION_PLAY_PAUSE != 0L ||
                actions and PlaybackState.ACTION_PLAY != 0L ||
                actions and PlaybackState.ACTION_PAUSE != 0L,
            canSkipNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            canSkipPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
        )
    }

    fun togglePlayPause() {
        val transport = controller?.transportControls ?: return
        if (controller?.playbackState?.state == PlaybackState.STATE_PLAYING) {
            transport.pause()
        } else {
            transport.play()
        }
    }

    fun skipNext() {
        controller?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        controller?.transportControls?.skipToPrevious()
    }

    fun systemVolume(): Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    fun maxSystemVolume(): Int = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    fun setSystemVolume(index: Int) {
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, index, 0)
    }

    private fun releaseController() {
        controller = null
        controllerToken = null
    }
}
