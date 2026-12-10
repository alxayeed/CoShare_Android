package com.raindropstudio.coshare.core.notifications

import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

interface DevicePushRegistrar {
  /** Links this phone to the signed-in person (or unlinks it after sign-out), honouring the Push setting. */
  suspend fun syncPush()

  /** The Push Notifications switch in Settings. */
  fun setPushEnabled(enabled: Boolean)
}

@Singleton
class CoShareNotificationHelper @Inject constructor(
  private val authRepository: AuthRepository,
  private val preferencesRepository: PreferencesRepository,
  private val oneSignalPush: OneSignalPush,
) : DevicePushRegistrar {

  override suspend fun syncPush() {
    when (val state = authRepository.authState.value) {
      is AuthState.Authenticated -> {
        oneSignalPush.login(state.user.id)
        // Never opt back in here (that could re-prompt); only honour a switched-off setting.
        if (!preferencesRepository.preferences.first().pushNotificationsEnabled) {
          oneSignalPush.setOptedIn(false)
        }
      }
      AuthState.Unauthenticated -> oneSignalPush.logout()
      AuthState.Loading -> Unit
    }
  }

  override fun setPushEnabled(enabled: Boolean) {
    oneSignalPush.setOptedIn(enabled)
  }
}
