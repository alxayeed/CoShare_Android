package com.raindropstudio.coshare.core.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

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
  override fun canAuthenticate(): Boolean {
    val manager = BiometricManager.from(context)
    val result = manager.canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
    return result == BiometricManager.BIOMETRIC_SUCCESS
  }

  suspend fun authenticate(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
  ): BiometricResult {
    if (!canAuthenticate()) return BiometricResult.Unavailable

    return suspendCancellableCoroutine { continuation ->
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

      val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
        .build()

      prompt.authenticate(info)
      continuation.invokeOnCancellation { prompt.cancelAuthentication() }
    }
  }
}
