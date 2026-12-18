package com.raindropstudio.coshare.feature.settings

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.CurrencyCatalog
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference

data class CountryDialOption(
  val code: String,
  val label: String,
  val countryName: String,
)

val DEFAULT_COUNTRY_CODES: List<CountryDialOption> = listOf(
  CountryDialOption("+880", "🇧🇩 +880", "Bangladesh"),
  CountryDialOption("+91", "🇮🇳 +91", "India"),
  CountryDialOption("+1", "🇺🇸 +1", "United States / Canada"),
  CountryDialOption("+44", "🇬🇧 +44", "United Kingdom"),
  CountryDialOption("+971", "🇦🇪 +971", "United Arab Emirates"),
  CountryDialOption("+65", "🇸🇬 +65", "Singapore"),
)

data class SettingsUiState(
  val fullName: String = "",
  val email: String? = null,
  val phoneCountryCode: String = "+880",
  val phone: String = "",
  val bio: String = "",
  val avatarUrl: String? = null,
  val memberSinceLabel: String = "",
  val projectsCount: Int = 0,
  val isGoogleAccount: Boolean = false,
  val isGuestAccount: Boolean = false,
  val isEditingProfile: Boolean = false,
  val editFullName: String = "",
  val editCountryCode: String = "+880",
  val editPhone: String = "",
  val editBio: String = "",
  val editAvatarUrl: String = "",
  val fullNameError: UiText? = null,
  val showCountryPicker: Boolean = false,
  val isSavingProfile: Boolean = false,
  val themePreference: ThemePreference = ThemePreference.SYSTEM,
  val fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
  val pushNotificationsEnabled: Boolean = true,
  val biometricLockEnabled: Boolean = false,
  val canUseBiometrics: Boolean = true,
  val defaultCurrency: String = CurrencyCatalog.DEFAULT_CODE,
  val showCurrencyPicker: Boolean = false,
  val isSigningOut: Boolean = false,
  val showSignOutOutboxWarning: Boolean = false,
  val pendingOutboxCount: Int = 0,
  val showDeleteDialog: Boolean = false,
  val deleteConfirmInput: String = "",
  val deleteError: UiText? = null,
  val isDeletingAccount: Boolean = false,
)

sealed interface SettingsAction {
  data object Back : SettingsAction
  data object EnterEditMode : SettingsAction
  data object CancelEditMode : SettingsAction
  data object SaveProfile : SettingsAction
  data class UpdateFullName(val value: String) : SettingsAction
  data class OpenCountryPicker(val show: Boolean) : SettingsAction
  data class SelectCountryCode(val code: String) : SettingsAction
  data class UpdatePhone(val value: String) : SettingsAction
  data class UpdateBio(val value: String) : SettingsAction
  data class UpdateAvatarUrl(val value: String) : SettingsAction
  data class SelectTheme(val theme: ThemePreference) : SettingsAction
  data class TogglePushNotifications(val enabled: Boolean) : SettingsAction
  data class ToggleBiometricLock(val enabled: Boolean) : SettingsAction
  data class ConfirmBiometricLockSetting(val enabled: Boolean) : SettingsAction
  data object RefreshBiometricAvailability : SettingsAction
  data class SelectFontSize(val scale: FontSizeScale) : SettingsAction
  data class OpenCurrencyPicker(val show: Boolean) : SettingsAction
  data class SelectDefaultCurrency(val currencyCode: String) : SettingsAction
  data object SignOut : SettingsAction
  data object DismissSignOutWarning : SettingsAction
  data object ConfirmSignOutForce : SettingsAction
  data object OpenTour : SettingsAction
  data class OpenDeleteDialog(val show: Boolean) : SettingsAction
  data class UpdateDeleteConfirmInput(val value: String) : SettingsAction
  data object ConfirmDeleteAccount : SettingsAction
}

sealed interface SettingsEvent {
  data object NavigateBack : SettingsEvent
  data object RequestPushPermissionIfNeeded : SettingsEvent
  data object RequestBiometricEnablePrompt : SettingsEvent
  data object NavigateToTour : SettingsEvent
  data class ShowMessage(val message: UiText) : SettingsEvent
}
