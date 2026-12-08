package com.raindropstudio.coshare.core.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

sealed interface BiometricResult {
  data object Success : BiometricResult

  data object Unavailable : BiometricResult

  data class Failed(val message: String) : BiometricResult

  data object Cancelled : BiometricResult
}

interface BiometricCapabilityChecker {
  fun canAuthenticate(): Boolean
}

@Singleton
class BiometricAuthenticator @Inject constructor(
  @param:ApplicationContext private val context: Context,
) : BiometricCapabilityChecker {

  private val activePrompts = AtomicInteger(0)

  val isAuthenticating: Boolean
    get() = activePrompts.get() > 0

  override fun canAuthenticate(): Boolean {
    val manager = BiometricManager.from(context)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL) ==
        BiometricManager.BIOMETRIC_SUCCESS
    } else {
      val biometricReady = manager.canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
      val keyguardReady = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
      biometricReady || keyguardReady
    }
  }

  suspend fun authenticate(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
  ): BiometricResult = withContext(Dispatchers.Main.immediate) {
    if (!canAuthenticate()) return@withContext BiometricResult.Unavailable
    if (activity.isFinishing || activity.isDestroyed) return@withContext BiometricResult.Cancelled

    awaitActivityResumed(activity)
    if (activity.isFinishing || activity.isDestroyed) return@withContext BiometricResult.Cancelled

    activePrompts.incrementAndGet()
    try {
      suspendCancellableCoroutine { continuation ->
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
          activity,
          executor,
          object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
              if (continuation.isActive) continuation.resume(BiometricResult.Success)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
              if (!continuation.isActive) return
              val cancelled =
                errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                  errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                  errorCode == BiometricPrompt.ERROR_CANCELED
              if (cancelled) {
                continuation.resume(BiometricResult.Cancelled)
              } else {
                continuation.resume(BiometricResult.Failed(errString.toString()))
              }
            }
          },
        )

        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        } else {
          BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        }

        val info = BiometricPrompt.PromptInfo.Builder()
          .setTitle(title)
          .setSubtitle(subtitle)
          .setAllowedAuthenticators(authenticators)
          .build()

        prompt.authenticate(info)
        continuation.invokeOnCancellation { prompt.cancelAuthentication() }
      }
    } finally {
      activePrompts.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
    }
  }

  private suspend fun awaitActivityResumed(activity: FragmentActivity) {
    if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
    suspendCancellableCoroutine { cont ->
      val observer = object : LifecycleEventObserver {
        override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
          if (event == Lifecycle.Event.ON_RESUME) {
            activity.lifecycle.removeObserver(this)
            if (cont.isActive) cont.resume(Unit)
          } else if (event == Lifecycle.Event.ON_DESTROY) {
            activity.lifecycle.removeObserver(this)
            if (cont.isActive) cont.resume(Unit)
          }
        }
      }
      activity.lifecycle.addObserver(observer)
      cont.invokeOnCancellation { activity.lifecycle.removeObserver(observer) }
    }
  }
}
