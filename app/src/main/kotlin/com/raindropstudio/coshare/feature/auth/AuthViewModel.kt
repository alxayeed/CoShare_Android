package com.raindropstudio.coshare.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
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
      preferencesRepository.preferences.collect { prefs ->
        val showOnboarding = !prefs.hasCompletedOnboarding && prefs.completedOnboardingUserIds.isEmpty()
        _uiState.update { state ->
          state.copy(
            isPreferencesLoaded = true,
            showOnboarding = showOnboarding,
            currentSlide = if (!showOnboarding) OnboardingSlideCount - 1 else state.currentSlide,
          )
        }
      }
    }
  }

  fun onAction(action: AuthAction) {
    when (action) {
      is AuthAction.SelectSlide -> {
        val clamped = action.index.coerceIn(0, OnboardingSlideCount - 1)
        _uiState.update { it.copy(currentSlide = clamped) }
      }

      AuthAction.NextSlide -> {
        _uiState.update {
          it.copy(currentSlide = (it.currentSlide + 1).coerceAtMost(OnboardingSlideCount - 1))
        }
      }

      AuthAction.PreviousSlide -> {
        _uiState.update {
          it.copy(currentSlide = (it.currentSlide - 1).coerceAtLeast(0))
        }
      }

      AuthAction.SkipToSignIn -> {
        _uiState.update { it.copy(currentSlide = OnboardingSlideCount - 1) }
      }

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
          preferencesRepository.markOnboardingCompleted(result.data.id)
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
          preferencesRepository.markOnboardingCompleted(result.data.id)
          _uiState.update { it.copy(isSigningIn = false) }
        }
        is AppResult.Error -> _uiState.update {
          it.copy(isSigningIn = false, errorMessage = result.error.toUiText())
        }
      }
    }
  }
}
