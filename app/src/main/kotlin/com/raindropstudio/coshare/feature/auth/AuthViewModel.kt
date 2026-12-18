package com.raindropstudio.coshare.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AuthViewModel @Inject constructor(
  private val authRepository: AuthRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(AuthUiState())
  val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      preferencesRepository.preferences.collect {
        _uiState.update { state -> state.copy(isPreferencesLoaded = true) }
      }
    }
  }

  fun onAction(action: AuthAction) {
    when (action) {
      AuthAction.RequestGoogleSignIn -> {
        _uiState.update { it.copy(isSigningIn = true, errorMessage = null) }
      }

      is AuthAction.SubmitGoogleToken -> signInWithGoogle(action.idToken, action.nonce)

      is AuthAction.ReportGoogleSignInError -> {
        val clean = action.message?.takeIf { it.isNotBlank() }
        val error = if (clean != null) {
          UiText.DynamicString(clean)
        } else {
          UiText.StringResource(R.string.auth_google_failed)
        }
        _uiState.update { it.copy(isSigningIn = false, errorMessage = error) }
      }

      AuthAction.CancelGoogleSignIn -> {
        _uiState.update { it.copy(isSigningIn = false) }
      }

      AuthAction.OpenDevSignIn -> {
        _uiState.update { it.copy(showDevSignInDialog = true, errorMessage = null) }
      }

      AuthAction.DismissDevSignIn -> {
        _uiState.update { it.copy(showDevSignInDialog = false) }
      }

      is AuthAction.SelectDevPreset -> {
        _uiState.update {
          it.copy(devEmail = action.preset.email, devFullName = action.preset.fullName)
        }
      }

      is AuthAction.UpdateDevEmail -> {
        _uiState.update { it.copy(devEmail = action.value) }
      }

      is AuthAction.UpdateDevFullName -> {
        _uiState.update { it.copy(devFullName = action.value) }
      }

      AuthAction.SubmitDevSignIn -> signInDev()

      AuthAction.ContinueAsGuest -> signInAsGuest()

      AuthAction.OpenEmailAuth -> _uiState.update {
        it.copy(showEmailDialog = true, errorMessage = null, emailError = null, emailInfo = null)
      }
      AuthAction.DismissEmailAuth -> _uiState.update {
        it.copy(showEmailDialog = false, emailPassword = "", emailError = null, emailInfo = null, canResendConfirmation = false)
      }
      is AuthAction.SetEmailMode -> _uiState.update {
        it.copy(emailMode = action.mode, emailError = null, emailInfo = null, canResendConfirmation = false)
      }
      is AuthAction.UpdateEmailName -> _uiState.update { it.copy(emailName = action.value, emailError = null) }
      is AuthAction.UpdateEmailAddress -> _uiState.update { it.copy(emailAddress = action.value, emailError = null) }
      is AuthAction.UpdateEmailPassword -> _uiState.update { it.copy(emailPassword = action.value, emailError = null) }
      AuthAction.SubmitEmailAuth -> submitEmailAuth()
      AuthAction.ResendConfirmation -> resendConfirmation()

      AuthAction.DismissError -> {
        _uiState.update { it.copy(errorMessage = null) }
      }
    }
  }

  private fun signInWithGoogle(idToken: String, nonce: String?) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSigningIn = true, errorMessage = null) }
      when (val result = authRepository.signInWithGoogle(idToken, nonce)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSigningIn = false) }
        }
        is AppResult.Error -> _uiState.update {
          it.copy(isSigningIn = false, errorMessage = result.error.toUiText())
        }
      }
    }
  }

  private fun signInDev() {
    val state = _uiState.value
    val email = state.devEmail.trim()
    val fullName = state.devFullName.trim()
    if (email.isEmpty() || fullName.isEmpty()) {
      _uiState.update {
        it.copy(errorMessage = UiText.StringResource(R.string.auth_dev_validation_empty))
      }
      return
    }

    viewModelScope.launch {
      _uiState.update {
        it.copy(isSigningIn = true, showDevSignInDialog = false, errorMessage = null)
      }
      when (val result = authRepository.signInDev(email = email, fullName = fullName)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSigningIn = false) }
        }
        is AppResult.Error -> _uiState.update {
          it.copy(isSigningIn = false, errorMessage = result.error.toUiText())
        }
      }
    }
  }

  private fun signInAsGuest() {
    if (_uiState.value.isSigningIn || _uiState.value.isGuestSigningIn) return
    viewModelScope.launch {
      _uiState.update { it.copy(isGuestSigningIn = true, errorMessage = null) }
      when (val result = authRepository.signInAsGuest()) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isGuestSigningIn = false) }
        }
        is AppResult.Error -> _uiState.update {
          it.copy(isGuestSigningIn = false, errorMessage = result.error.toUiText())
        }
      }
    }
  }

  private fun emailFail(message: Int) {
    _uiState.update { it.copy(emailError = UiText.StringResource(message), emailInfo = null) }
  }

  private fun submitEmailAuth() {
    val state = _uiState.value
    if (state.isEmailBusy) return
    val email = state.emailAddress.trim()
    val name = state.emailName.trim()
    val password = state.emailPassword
    if (!EMAIL_REGEX.matches(email)) return emailFail(R.string.auth_email_invalid)
    when (state.emailMode) {
      EmailAuthMode.REGISTER -> {
        if (name.isEmpty()) return emailFail(R.string.auth_email_name_required)
        if (password.length < 8) return emailFail(R.string.auth_email_password_short)
      }
      EmailAuthMode.SIGN_IN -> if (password.isEmpty()) return emailFail(R.string.auth_email_password_required)
      EmailAuthMode.FORGOT -> Unit
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isEmailBusy = true, emailError = null, emailInfo = null) }
      when (state.emailMode) {
        EmailAuthMode.SIGN_IN -> when (val r = authRepository.signInWithEmail(email, password)) {
          is AppResult.Success -> _uiState.update { it.copy(isEmailBusy = false, showEmailDialog = false, emailPassword = "") }
          is AppResult.Error -> _uiState.update {
            it.copy(
              isEmailBusy = false,
              emailError = r.error.toUiText(),
              canResendConfirmation = r.error is AppError.Forbidden,
            )
          }
        }
        EmailAuthMode.REGISTER -> when (val r = authRepository.registerWithEmail(email, password, name)) {
          is AppResult.Success -> _uiState.update {
            if (r.data != null) {
              it.copy(isEmailBusy = false, showEmailDialog = false, emailPassword = "")
            } else {
              it.copy(
                isEmailBusy = false,
                emailMode = EmailAuthMode.SIGN_IN,
                emailPassword = "",
                emailInfo = UiText.StringResource(R.string.auth_email_check_inbox),
                canResendConfirmation = true,
              )
            }
          }
          is AppResult.Error -> _uiState.update { it.copy(isEmailBusy = false, emailError = r.error.toUiText()) }
        }
        EmailAuthMode.FORGOT -> when (val r = authRepository.forgotPassword(email)) {
          is AppResult.Success -> _uiState.update {
            it.copy(isEmailBusy = false, emailMode = EmailAuthMode.SIGN_IN, emailInfo = UiText.StringResource(R.string.auth_email_reset_sent))
          }
          is AppResult.Error -> _uiState.update { it.copy(isEmailBusy = false, emailError = r.error.toUiText()) }
        }
      }
    }
  }

  private fun resendConfirmation() {
    val email = _uiState.value.emailAddress.trim()
    if (email.isEmpty() || _uiState.value.isEmailBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isEmailBusy = true, emailError = null) }
      when (val r = authRepository.resendConfirmation(email)) {
        is AppResult.Success -> _uiState.update {
          it.copy(isEmailBusy = false, emailInfo = UiText.StringResource(R.string.auth_email_check_inbox))
        }
        is AppResult.Error -> _uiState.update { it.copy(isEmailBusy = false, emailError = r.error.toUiText()) }
      }
    }
  }

  private companion object {
    val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")
  }
}
