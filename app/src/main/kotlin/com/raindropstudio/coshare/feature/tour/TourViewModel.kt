package com.raindropstudio.coshare.feature.tour

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class TourViewModel @Inject constructor(
  private val authRepository: AuthRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _name = MutableStateFlow(nameOf(authRepository.authState.value))
  val name: StateFlow<Pair<String, String>> = _name.asStateFlow()

  /** Remembers that this account has seen the tour, so it is not offered again automatically. */
  fun markCompleted() {
    val state = authRepository.authState.value
    if (state is AuthState.Authenticated) {
      viewModelScope.launch {
        preferencesRepository.markTourCompleted(state.user.id)
        authRepository.markTourCompleted()
      }
    }
  }

  private fun nameOf(state: AuthState): Pair<String, String> {
    val full = (state as? AuthState.Authenticated)?.user?.fullName.orEmpty().ifBlank { "there" }
    return full.trim().substringBefore(' ') to full
  }
}
