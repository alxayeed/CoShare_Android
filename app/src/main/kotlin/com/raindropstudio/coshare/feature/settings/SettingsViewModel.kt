package com.raindropstudio.coshare.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.notifications.DevicePushRegistrar
import com.raindropstudio.coshare.core.security.BiometricCapabilityChecker
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val authRepository: AuthRepository,
  private val projectRepository: ProjectRepository,
  private val ledgerRepository: LedgerRepository,
  private val preferencesRepository: PreferencesRepository,
  private val biometricCapabilityChecker: BiometricCapabilityChecker,
  private val devicePushRegistrar: DevicePushRegistrar,
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    SettingsUiState(canUseBiometrics = biometricCapabilityChecker.canAuthenticate()),
  )
  val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

  init {
    observeState()
    refreshProfile()
  }

  fun onAction(action: SettingsAction) {
    when (action) {
      SettingsAction.Back -> {
        if (_uiState.value.isEditingProfile) {
          cancelEditMode()
        } else {
          _events.tryEmit(SettingsEvent.NavigateBack)
        }
      }
      SettingsAction.EnterEditMode -> enterEditMode()
      SettingsAction.CancelEditMode -> cancelEditMode()
      SettingsAction.SaveProfile -> saveProfile()
      is SettingsAction.UpdateFullName -> {
        _uiState.update { it.copy(editFullName = action.value, fullNameError = null) }
      }
      is SettingsAction.OpenCountryPicker -> {
        _uiState.update { it.copy(showCountryPicker = action.show) }
      }
      is SettingsAction.SelectCountryCode -> {
        _uiState.update { it.copy(editCountryCode = action.code, showCountryPicker = false) }
      }
      is SettingsAction.UpdatePhone -> {
        _uiState.update { it.copy(editPhone = action.value) }
      }
      is SettingsAction.UpdateBio -> {
        _uiState.update { it.copy(editBio = action.value) }
      }
      is SettingsAction.UpdateAvatarUrl -> {
        _uiState.update { it.copy(editAvatarUrl = action.value) }
      }
      is SettingsAction.SelectTheme -> {
        viewModelScope.launch { preferencesRepository.setThemePreference(action.theme) }
      }
      is SettingsAction.TogglePushNotifications -> {
        viewModelScope.launch {
          preferencesRepository.setPushNotificationsEnabled(action.enabled)
          devicePushRegistrar.setPushEnabled(action.enabled)
          if (action.enabled) {
            _events.tryEmit(SettingsEvent.RequestPushPermissionIfNeeded)
          }
        }
      }
      is SettingsAction.ToggleBiometricLock -> {
        if (!action.enabled) {
          viewModelScope.launch { preferencesRepository.setBiometricLockEnabled(false) }
        } else if (!biometricCapabilityChecker.canAuthenticate()) {
          _uiState.update { it.copy(canUseBiometrics = false) }
          _events.tryEmit(
            SettingsEvent.ShowMessage(UiText.StringResource(R.string.settings_biometric_unavailable)),
          )
        } else {
          _uiState.update { it.copy(canUseBiometrics = true) }
          _events.tryEmit(SettingsEvent.RequestBiometricEnablePrompt)
        }
      }
      is SettingsAction.ConfirmBiometricLockSetting -> {
        viewModelScope.launch { preferencesRepository.setBiometricLockEnabled(action.enabled) }
      }
      SettingsAction.RefreshBiometricAvailability -> {
        _uiState.update { it.copy(canUseBiometrics = biometricCapabilityChecker.canAuthenticate()) }
      }
      is SettingsAction.SelectFontSize -> {
        viewModelScope.launch { preferencesRepository.setFontSizeScale(action.scale) }
      }
      is SettingsAction.OpenCurrencyPicker -> {
        _uiState.update { it.copy(showCurrencyPicker = action.show) }
      }
      is SettingsAction.SelectDefaultCurrency -> {
        _uiState.update { it.copy(showCurrencyPicker = false) }
        viewModelScope.launch { preferencesRepository.setDefaultCurrency(action.currencyCode) }
      }
      SettingsAction.SignOut -> requestSignOut()
      SettingsAction.DismissSignOutWarning -> {
        _uiState.update { it.copy(showSignOutOutboxWarning = false, pendingOutboxCount = 0) }
      }
      SettingsAction.ConfirmSignOutForce -> {
        _uiState.update { it.copy(showSignOutOutboxWarning = false, pendingOutboxCount = 0) }
        performSignOut()
      }
      SettingsAction.OpenTour -> _events.tryEmit(SettingsEvent.NavigateToTour)
      is SettingsAction.OpenDeleteDialog -> {
        _uiState.update {
          it.copy(
            showDeleteDialog = action.show,
            deleteConfirmInput = if (!action.show) "" else it.deleteConfirmInput,
            deleteError = null,
          )
        }
      }
      is SettingsAction.UpdateDeleteConfirmInput -> {
        _uiState.update { it.copy(deleteConfirmInput = action.value, deleteError = null) }
      }
      SettingsAction.ConfirmDeleteAccount -> confirmDeleteAccount()
    }
  }

  private fun observeState() {
    viewModelScope.launch {
      combine(
        authRepository.authState,
        projectRepository.observeDashboard(),
        preferencesRepository.preferences,
      ) { auth, dashboard, prefs ->
        Triple(auth, dashboard.projects.size, prefs)
      }.collect { (auth, projectCount, prefs) ->
        val user = (auth as? AuthState.Authenticated)?.user
        val canBiometric = biometricCapabilityChecker.canAuthenticate()
        _uiState.update { state ->
          val memberSince = user?.createdAt
            ?.atZone(ZoneId.systemDefault())
            ?.format(MONTH_YEAR_FORMATTER)
            .orEmpty()
          val emailStr = user?.email.orEmpty()
          val isGuest = emailStr.endsWith("@guest.coshare.app", ignoreCase = true)
          val isDev = emailStr.endsWith("@coshare.test", ignoreCase = true)
          val isGoogle = user != null && !isDev && !isGuest
          state.copy(
            fullName = user?.fullName ?: state.fullName,
            email = user?.email ?: state.email,
            phoneCountryCode = user?.phoneCountryCode?.takeIf { it.isNotBlank() } ?: "+880",
            phone = user?.phone.orEmpty(),
            bio = user?.bio.orEmpty(),
            avatarUrl = user?.avatarUrl,
            memberSinceLabel = memberSince,
            projectsCount = projectCount,
            isGoogleAccount = isGoogle,
            isGuestAccount = isGuest,
            themePreference = prefs.themePreference,
            fontSizeScale = prefs.fontSizeScale,
            pushNotificationsEnabled = prefs.pushNotificationsEnabled,
            biometricLockEnabled = prefs.biometricLockEnabled,
            canUseBiometrics = canBiometric,
            defaultCurrency = prefs.defaultCurrency,
          )
        }
      }
    }
  }

  private fun refreshProfile() {
    viewModelScope.launch {
      authRepository.refreshProfile()
    }
  }

  private fun enterEditMode() {
    _uiState.update { state ->
      state.copy(
        isEditingProfile = true,
        editFullName = state.fullName,
        editCountryCode = state.phoneCountryCode,
        editPhone = state.phone,
        editBio = state.bio,
        editAvatarUrl = state.avatarUrl.orEmpty(),
        fullNameError = null,
      )
    }
  }

  private fun cancelEditMode() {
    _uiState.update {
      it.copy(
        isEditingProfile = false,
        fullNameError = null,
        showCountryPicker = false,
      )
    }
  }

  private fun saveProfile() {
    val state = _uiState.value
    val name = state.editFullName.trim()
    if (name.isEmpty()) {
      _uiState.update {
        it.copy(fullNameError = UiText.StringResource(R.string.settings_full_name_error))
      }
      return
    }

    val countryCode = state.editCountryCode.trim().ifBlank { "+880" }
    val phone = state.editPhone.trim()
    val bio = state.editBio.trim()
    val avatar = state.editAvatarUrl.trim()

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingProfile = true) }
      when (
        val result = authRepository.updateProfile(
          fullName = name,
          phoneCountryCode = countryCode,
          phone = phone,
          bio = bio,
          avatarUrl = avatar,
        )
      ) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSavingProfile = false, isEditingProfile = false) }
          _events.tryEmit(
            SettingsEvent.ShowMessage(UiText.StringResource(R.string.settings_profile_saved)),
          )
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isSavingProfile = false) }
          _events.tryEmit(SettingsEvent.ShowMessage(result.error.toUiText()))
        }
      }
    }
  }

  private fun requestSignOut() {
    viewModelScope.launch {
      val pendingCount = ledgerRepository.getTotalOutboxCount()
      if (pendingCount > 0 || _uiState.value.isGuestAccount) {
        _uiState.update {
          it.copy(showSignOutOutboxWarning = true, pendingOutboxCount = pendingCount)
        }
      } else {
        performSignOut()
      }
    }
  }

  private fun performSignOut() {
    viewModelScope.launch {
      _uiState.update { it.copy(isSigningOut = true) }
      authRepository.signOut()
      _uiState.update { it.copy(isSigningOut = false) }
    }
  }

  private fun confirmDeleteAccount() {
    val typed = _uiState.value.deleteConfirmInput.trim()
    if (typed != "DELETE") {
      _uiState.update {
        it.copy(deleteError = UiText.StringResource(R.string.settings_delete_mismatch))
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isDeletingAccount = true, deleteError = null) }
      when (val result = authRepository.deleteAccount()) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isDeletingAccount = false, showDeleteDialog = false) }
        }
        is AppResult.Error -> {
          _uiState.update {
            it.copy(
              isDeletingAccount = false,
              deleteError = result.error.toUiText(),
            )
          }
        }
      }
    }
  }

  private companion object {
    val MONTH_YEAR_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
  }
}
