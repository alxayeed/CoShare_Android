package com.raindropstudio.coshare.core.notifications

import android.content.Context
import android.content.Intent
import com.onesignal.OneSignal
import com.onesignal.debug.LogLevel
import com.onesignal.notifications.INotificationClickEvent
import com.onesignal.notifications.INotificationClickListener
import com.onesignal.notifications.INotificationLifecycleListener
import com.onesignal.notifications.INotificationWillDisplayEvent
import com.raindropstudio.coshare.BuildConfig
import com.raindropstudio.coshare.MainActivity
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

/**
 * Thin wrapper around the OneSignal SDK, the only place that touches it. When no app id is configured
 * (see COSHARE_ONESIGNAL_APP_ID in local.properties) every call does nothing, so builds without push still run.
 */
@Singleton
class OneSignalPush @Inject constructor() {
  private val isConfigured: Boolean get() = BuildConfig.ONESIGNAL_APP_ID.isNotBlank()
  private var started = false

  fun initialize(context: Context) {
    if (!isConfigured || started) return
    OneSignal.Debug.logLevel = LogLevel.NONE
    OneSignal.initWithContext(context.applicationContext, BuildConfig.ONESIGNAL_APP_ID)
    started = true

    // Tapping a notification opens the matching screen through the app's existing deep-link handling.
    OneSignal.Notifications.addClickListener(object : INotificationClickListener {
      override fun onClick(event: INotificationClickEvent) {
        val data = event.notification.additionalData.toStringMap()
        if (data.isEmpty()) return
        val intent = Intent(context.applicationContext, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
          NotificationDeepLinkParser.writeToIntent(this, data)
        }
        context.applicationContext.startActivity(intent)
      }
    })

    // While the app is open: stay quiet for a chat the person is already reading, show everything else.
    OneSignal.Notifications.addForegroundLifecycleListener(object : INotificationLifecycleListener {
      override fun onWillDisplay(event: INotificationWillDisplayEvent) {
        val data = event.notification.additionalData.toStringMap()
        val chatOpen = data["type"] == "chat" && data["project_id"] == ActiveChat.projectId
        if (chatOpen) event.preventDefault()
      }
    })
  }

  /** The notification service knows this phone by the person's CoShare user id, so one person gets every device. */
  fun login(userId: String) {
    if (isConfigured && started) OneSignal.login(userId)
  }

  fun logout() {
    if (isConfigured && started) OneSignal.logout()
  }

  fun setOptedIn(enabled: Boolean) {
    if (!isConfigured || !started) return
    if (enabled) OneSignal.User.pushSubscription.optIn() else OneSignal.User.pushSubscription.optOut()
  }
}

private fun JSONObject?.toStringMap(): Map<String, String> {
  if (this == null) return emptyMap()
  return keys().asSequence().associateWith { optString(it) }
}
