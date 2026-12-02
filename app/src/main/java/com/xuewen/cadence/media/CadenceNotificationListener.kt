package com.xuewen.cadence.media

import android.service.notification.NotificationListenerService

/**
 * Declared so the app can obtain a MediaSessionManager listener component and read
 * the active media session. It intentionally does nothing with notifications.
 */
class CadenceNotificationListener : NotificationListenerService()
