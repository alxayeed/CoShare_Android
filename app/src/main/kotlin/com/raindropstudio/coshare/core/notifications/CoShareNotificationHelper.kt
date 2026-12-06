package com.raindropstudio.coshare.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.raindropstudio.coshare.MainActivity
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine

interface DevicePushRegistrar {
  suspend fun syncFcmToken()
}

@Singleton
class CoShareNotificationHelper @Inject constructor(
  @param:ApplicationContext private val context: Context,
  private val authRepository: AuthRepository,
  private val preferencesRepository: PreferencesRepository,
) : DevicePushRegistrar {
  private val nextNotificationId = AtomicInteger(1000)

  fun ensureChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (manager.getNotificationChannel(CHANNEL_ID) != null) return
    val channel = NotificationChannel(
      CHANNEL_ID,
      context.getString(R.string.notif_channel_name),
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = context.getString(R.string.notif_channel_desc)
    }
    manager.createNotificationChannel(channel)
  }

  suspend fun showNotification(
    title: String?,
    body: String?,
    data: Map<String, String>,
  ) {
    val prefs = preferencesRepository.preferences.first()
    if (!prefs.pushNotificationsEnabled) return
    if (authRepository.authState.value !is AuthState.Authenticated) return
    if (!hasNotificationPermission()) return

    ensureChannel()

    val resolvedTitle = title?.takeIf { it.isNotBlank() }
      ?: data["title"]?.takeIf { it.isNotBlank() }
      ?: context.getString(R.string.app_name)
    val resolvedBody = body?.takeIf { it.isNotBlank() }
      ?: data["body"]?.takeIf { it.isNotBlank() }
      ?: context.getString(R.string.notif_default_body)

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      NotificationDeepLinkParser.writeToIntent(this, data)
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      nextNotificationId.get(),
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_coshare_logo)
      .setContentTitle(resolvedTitle)
      .setContentText(resolvedBody)
      .setStyle(NotificationCompat.BigTextStyle().bigText(resolvedBody))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) != PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    try {
      NotificationManagerCompat.from(context).notify(
        nextNotificationId.getAndIncrement(),
        notification,
      )
    } catch (_: SecurityException) {
      // User revoked notification permission concurrently.
    }
  }

  override suspend fun syncFcmToken() {
    if (authRepository.authState.value !is AuthState.Authenticated) return
    val prefs = preferencesRepository.preferences.first()
    if (!prefs.pushNotificationsEnabled) return

    val token = fetchTokenSafely() ?: return
    authRepository.registerDeviceToken(token)
  }

  suspend fun registerTokenIfAuthorized(token: String) {
    if (token.isBlank()) return
    if (authRepository.authState.value !is AuthState.Authenticated) return
    val prefs = preferencesRepository.preferences.first()
    if (!prefs.pushNotificationsEnabled) return
    authRepository.registerDeviceToken(token)
  }

  private fun hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED

  @Suppress("DEPRECATION")
  private suspend fun fetchTokenSafely(): String? = try {
    suspendCancellableCoroutine { continuation ->
      FirebaseMessaging.getInstance().token
        .addOnSuccessListener { token ->
          if (continuation.isActive) continuation.resume(token)
        }
        .addOnFailureListener {
          if (continuation.isActive) continuation.resume(null)
        }
    }
  } catch (e: CancellationException) {
    throw e
  } catch (_: Throwable) {
    null
  }

  companion object {
    const val CHANNEL_ID = "coshare_updates"
  }
}
