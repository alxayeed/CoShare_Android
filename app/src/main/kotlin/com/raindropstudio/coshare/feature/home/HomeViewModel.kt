package com.raindropstudio.coshare.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
  private val authRepository: AuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(HomeUiState())
  val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

  private val _events = Channel<HomeEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private val loadedCoverKeys = mutableMapOf<String, String>()

  init {
    observeUser()
    observeDashboard()
    refresh(isPullToRefresh = false)
  }

  fun onAction(action: HomeAction) {
    when (action) {
      HomeAction.Refresh -> refresh(isPullToRefresh = true)

      HomeAction.OpenJoinCodeSheet -> {
        _uiState.update {
          it.copy(showJoinCodeSheet = true, joinCodeInput = "", joinCodeError = null)
        }
      }

      HomeAction.DismissJoinCodeSheet -> {
        _uiState.update {
          it.copy(showJoinCodeSheet = false, joinCodeError = null, isLookingUpInvite = false)
        }
      }

      is HomeAction.UpdateJoinCode -> {
        _uiState.update {
          it.copy(joinCodeInput = action.value.uppercase(), joinCodeError = null)
        }
      }

      HomeAction.SubmitJoinCodeLookup -> lookupInviteByCode()

      is HomeAction.ReviewInvite -> {
        viewModelScope.launch {
          _events.send(HomeEvent.NavigateToInviteByProject(action.projectId))
        }
      }

      is HomeAction.OpenProject -> {
        viewModelScope.launch {
          _events.send(HomeEvent.NavigateToProject(action.projectId))
        }
      }

      HomeAction.CreateProject -> {
        viewModelScope.launch {
          _events.send(HomeEvent.NavigateToCreateProject)
        }
      }

      HomeAction.OpenProfileOrSettings -> {
        _uiState.update { it.copy(showAccountSheet = true) }
      }

      HomeAction.DismissAccountSheet -> {
        _uiState.update { it.copy(showAccountSheet = false) }
      }

      HomeAction.OpenSettingsFromSheet -> {
        _uiState.update { it.copy(showAccountSheet = false) }
        viewModelScope.launch {
          _events.send(HomeEvent.NavigateToSettings)
        }
      }

      HomeAction.SignOut -> {
        _uiState.update { it.copy(showAccountSheet = false) }
        viewModelScope.launch {
          authRepository.signOut()
        }
      }
    }
  }

  private fun observeUser() {
    viewModelScope.launch {
      authRepository.authState.collect { authState ->
        val user = (authState as? AuthState.Authenticated)?.user
        if (user != null) {
          val firstName = user.fullName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
          _uiState.update {
            it.copy(
              userFirstName = firstName,
              userFullName = user.fullName,
              userEmail = user.email,
              userAvatarUrl = user.avatarUrl,
            )
          }
        }
      }
    }
  }

  private fun observeDashboard() {
    viewModelScope.launch {
      projectRepository.observeDashboard().collect { dashboard ->
        val activeProjects = dashboard.projects.filter { it.status == ProjectStatus.ACTIVE }
        val currency = activeProjects.firstOrNull()?.currency
          ?: dashboard.projects.firstOrNull()?.currency
          ?: "BDT"

        _uiState.update {
          it.copy(
            portfolioNetPosition = dashboard.portfolioNetPosition,
            primaryCurrency = currency,
            activeProjectsCount = activeProjects.size,
            projects = dashboard.projects,
            pendingInvites = dashboard.pendingInvites,
          )
        }
        resolveCoverUrls(dashboard.projects)
      }
    }
  }

  private fun resolveCoverUrls(projects: List<ProjectOverview>) {
    projects.forEach { project ->
      val key = project.coverPhotoKey ?: return@forEach
      if (loadedCoverKeys[project.id] == key && _uiState.value.coverUrls.containsKey(project.id)) {
        return@forEach
      }
      loadedCoverKeys[project.id] = key
      viewModelScope.launch {
        val result = projectRepository.getSignedPhotoUrl(project.id, key)
        if (result is AppResult.Success) {
          _uiState.update { state ->
            state.copy(coverUrls = state.coverUrls + (project.id to result.data))
          }
        }
      }
    }
  }

  private fun refresh(isPullToRefresh: Boolean) {
    viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          isLoading = !isPullToRefresh && state.projects.isEmpty(),
          isRefreshing = isPullToRefresh,
          errorMessage = null,
          isShowingOfflineCache = false,
        )
      }
      when (val result = projectRepository.refreshDashboard()) {
        is AppResult.Success -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              isRefreshing = false,
              errorMessage = null,
              isShowingOfflineCache = false,
            )
          }
        }
        is AppResult.Error -> {
          val hasCached = _uiState.value.projects.isNotEmpty() || _uiState.value.pendingInvites.isNotEmpty()
          if (hasCached && result.error == AppError.NetworkUnavailable) {
            _uiState.update {
              it.copy(
                isLoading = false,
                isRefreshing = false,
                isShowingOfflineCache = true,
              )
            }
          } else if (hasCached) {
            _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
            _events.send(HomeEvent.ShowMessage(result.error.toUiText()))
          } else {
            _uiState.update {
              it.copy(
                isLoading = false,
                isRefreshing = false,
                errorMessage = result.error.toUiText(),
              )
            }
          }
        }
      }
    }
  }

  private fun lookupInviteByCode() {
    val cleanCode = _uiState.value.joinCodeInput.trim()
    if (cleanCode.isEmpty()) {
      _uiState.update {
        it.copy(joinCodeError = UiText.StringResource(R.string.home_join_code_error_empty))
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isLookingUpInvite = true, joinCodeError = null) }
      when (val result = projectRepository.getInvitePreviewByCode(cleanCode)) {
        is AppResult.Success -> {
          _uiState.update {
            it.copy(isLookingUpInvite = false, showJoinCodeSheet = false, joinCodeInput = "")
          }
          _events.send(HomeEvent.NavigateToInviteByCode(cleanCode))
        }
        is AppResult.Error -> {
          _uiState.update {
            it.copy(isLookingUpInvite = false, joinCodeError = result.error.toUiText())
          }
        }
      }
    }
  }
}
