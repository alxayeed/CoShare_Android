package com.raindropstudio.coshare.feature.auth

import com.raindropstudio.coshare.BuildConfig
import com.raindropstudio.coshare.core.ui.error.UiText

const val OnboardingSlideCount = 3

data class DevPresetAccount(
  val fullName: String,
  val email: String,
  val label: String = fullName.substringBefore(' '),
)

val DevPresetAccounts = listOf(
  DevPresetAccount("Tanvir Rahman", "tanvir@coshare.test"),
  DevPresetAccount("Rahim Uddin", "rahim@coshare.test"),
  DevPresetAccount("Karim Hasan", "karim@coshare.test"),
  DevPresetAccount("Al Xayeed", "alxayeed@gmail.com", label = "Al Xayeed"),
)

data class AuthUiState(
  val isPreferencesLoaded: Boolean = false,
  val showOnboarding: Boolean = true,
  val currentSlide: Int = 0,
  val isSigningIn: Boolean = false,
  val errorMessage: UiText? = null,
  val isDevAuthAvailable: Boolean = BuildConfig.COSHARE_TARGET.equals("local", ignoreCase = true),
  val showDevSignInDialog: Boolean = false,
  val devEmail: String = DevPresetAccounts.first().email,
  val devFullName: String = DevPresetAccounts.first().fullName,
) {
  val isLastSlide: Boolean get() = currentSlide >= OnboardingSlideCount - 1
}

sealed interface AuthAction {
  data class SelectSlide(val index: Int) : AuthAction
  data object NextSlide : AuthAction
  data object PreviousSlide : AuthAction
  data object SkipToSignIn : AuthAction
  data object RequestGoogleSignIn : AuthAction
  data class SubmitGoogleToken(val idToken: String, val nonce: String?) : AuthAction
  data class ReportGoogleSignInError(val message: String?) : AuthAction
  data object CancelGoogleSignIn : AuthAction
  data object OpenDevSignIn : AuthAction
  data object DismissDevSignIn : AuthAction
  data class SelectDevPreset(val preset: DevPresetAccount) : AuthAction
  data class UpdateDevEmail(val value: String) : AuthAction
  data class UpdateDevFullName(val value: String) : AuthAction
  data object SubmitDevSignIn : AuthAction
  data object DismissError : AuthAction
}
