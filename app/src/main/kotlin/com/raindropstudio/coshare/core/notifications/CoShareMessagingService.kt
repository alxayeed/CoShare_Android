package com.raindropstudio.coshare.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.raindropstudio.coshare.data.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CoShareMessagingService : FirebaseMessagingService() {

  @Inject
  lateinit var notificationHelper: CoShareNotificationHelper

  @Inject
  @ApplicationScope
  lateinit var applicationScope: CoroutineScope

  @Deprecated("Uses legacy FCM token callback for standard FCM HTTP v1 tokens.")
  @Suppress("DEPRECATION")
  override fun onNewToken(token: String) {
    super.onNewToken(token)
    applicationScope.launch {
      notificationHelper.registerTokenIfAuthorized(token)
    }
  }

  override fun onRegistered(fid: String) {
    super.onRegistered(fid)
    applicationScope.launch {
      notificationHelper.registerTokenIfAuthorized(fid)
    }
  }

  override fun onMessageReceived(message: RemoteMessage) {
    super.onMessageReceived(message)
    val title = message.notification?.title
    val body = message.notification?.body
    val data = message.data
    applicationScope.launch {
      notificationHelper.showNotification(
        title = title,
        body = body,
        data = data,
      )
    }
  }
}
