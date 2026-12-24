package com.raindropstudio.coshare.feature.home

import java.math.BigDecimal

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
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
  private val authRepository: AuthRepository,
  private val chatRepository: ChatRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(HomeUiState())
  val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

  private val _events = Channel<HomeEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private val loadedCoverKeys = mutableMapOf<String, String>()
  private var skipNextResumeRefresh = true

  init {
    observeUser()
    observeDashboard()
    observeChatInboxSummary()
    refresh(isPullToRefresh = false)
  }

  fun onAction(action: HomeAction) {
    when (action) {
      HomeAction.Refresh -> refresh(isPullToRefresh = true)
      HomeAction.ScreenResumed -> {
        if (skipNextResumeRefresh) {
          skipNextResumeRefresh = false
        } else {
          viewModelScope.launch {
            chatRepository.refreshChatInbox()
          }
        }
      }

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

      is HomeAction.SetProjectSwitcherVisible -> {
        if (action.visible && _uiState.value.projects.isEmpty() && action.target != HomeSwitcherTarget.OVERVIEW) {
          viewModelScope.launch {
            _events.send(HomeEvent.NavigateToCreateProject)
          }
        } else {
          _uiState.update {
            it.copy(
              showProjectSwitcherSheet = action.visible,
              switcherTarget = if (action.visible) action.target else HomeSwitcherTarget.OVERVIEW,
            )
          }
        }
      }

      is HomeAction.SelectProjectFromSwitcher -> {
        val target = _uiState.value.switcherTarget
        _uiState.update {
          it.copy(showProjectSwitcherSheet = false, switcherTarget = HomeSwitcherTarget.OVERVIEW)
        }
        viewModelScope.launch {
          when (target) {
            HomeSwitcherTarget.OVERVIEW -> _events.send(HomeEvent.NavigateToProject(action.projectId, "summary"))
            HomeSwitcherTarget.RECEIPTS -> _events.send(HomeEvent.NavigateToProject(action.projectId, "feed"))
            HomeSwitcherTarget.PEOPLE -> _events.send(HomeEvent.NavigateToProject(action.projectId, "people"))
            HomeSwitcherTarget.QUICK_RECORD -> _events.send(HomeEvent.NavigateToAddEntry(action.projectId))
          }
        }
      }

      HomeAction.OpenChatInbox -> {
        viewModelScope.launch {
          _events.send(HomeEvent.NavigateToChatInbox)
        }
      }

      HomeAction.CreateProject -> {
        viewModelScope.launch {
          _events.send(HomeEvent.NavigateToCreateProject)
        }
      }

      HomeAction.OpenProfileOrSettings -> {
        viewModelScope.launch {
          _events.send(HomeEvent.NavigateToSettings)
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
      combine(
        projectRepository.observeDashboard(),
        preferencesRepository.preferences,
      ) { dashboard, prefs -> dashboard to prefs }.collect { (dashboard, prefs) ->
        val activeProjects = dashboard.projects.filter { it.status == ProjectStatus.ACTIVE }
        val positionsByCurrency = if (activeProjects.isEmpty()) {
          listOf(prefs.defaultCurrency to BigDecimal.ZERO)
        } else {
          activeProjects
            .groupBy { it.currency.ifBlank { prefs.defaultCurrency } }
            .entries
            .sortedByDescending { it.key == prefs.defaultCurrency }
            .map { (code, group) ->
              code to group.fold(BigDecimal.ZERO) { acc, project -> acc + project.myNetPosition }
            }
        }
        val primaryPosition = positionsByCurrency.firstOrNull()

        _uiState.update {
          it.copy(
            portfolioNetPosition = primaryPosition?.second ?: BigDecimal.ZERO,
            portfolioPositionsByCurrency = positionsByCurrency,
            primaryCurrency = primaryPosition?.first ?: prefs.defaultCurrency,
            activeProjectsCount = activeProjects.size,
            projects = dashboard.projects,
            pendingInvites = dashboard.pendingInvites,
          )
        }
        resolveCoverUrls(dashboard.projects)
      }
    }
  }

  private fun observeChatInboxSummary() {
    viewModelScope.launch {
      chatRepository.observeChatInbox().collect { inboxItems ->
        val nonEmpty = inboxItems.filter { it.lastMessageId.isNotBlank() }
        val totalUnread = nonEmpty.sumOf { it.unreadCount }
        val totalMentions = nonEmpty.sumOf { it.unreadMentionCount }
        _uiState.update {
          it.copy(
            unreadChatCount = totalUnread,
            unreadMentionCount = totalMentions,
          )
        }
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
        if (result is AppResult.Error && loadedCoverKeys[project.id] == key) loadedCoverKeys.remove(project.id)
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
      chatRepository.refreshChatInbox()
    }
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
