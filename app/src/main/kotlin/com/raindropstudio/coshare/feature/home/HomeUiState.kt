package com.raindropstudio.coshare.feature.home

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.PendingInvite
import com.raindropstudio.coshare.domain.model.ProjectOverview
import java.math.BigDecimal

data class HomeUiState(
  val userFirstName: String = "",
  val userFullName: String = "",
  val userEmail: String? = null,
  val userAvatarUrl: String? = null,
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val portfolioNetPosition: BigDecimal = BigDecimal.ZERO,
  val portfolioPositionsByCurrency: List<Pair<String, BigDecimal>> = emptyList(),
  val primaryCurrency: String = "BDT",
  val activeProjectsCount: Int = 0,
  val unreadChatCount: Int = 0,
  val unreadMentionCount: Int = 0,
  val projects: List<ProjectOverview> = emptyList(),
  val pendingInvites: List<PendingInvite> = emptyList(),
  val coverUrls: Map<String, String> = emptyMap(),
  val errorMessage: UiText? = null,
  val isShowingOfflineCache: Boolean = false,
  val showJoinCodeSheet: Boolean = false,
  val joinCodeInput: String = "",
  val joinCodeError: UiText? = null,
  val isLookingUpInvite: Boolean = false,
  val showProjectSwitcherSheet: Boolean = false,
  val switcherTarget: HomeSwitcherTarget = HomeSwitcherTarget.OVERVIEW,
)

enum class HomeSwitcherTarget {
  OVERVIEW,
  RECEIPTS,
  PEOPLE,
  QUICK_RECORD,
}

sealed interface HomeAction {
  data object Refresh : HomeAction
  data object ScreenResumed : HomeAction
  data object OpenJoinCodeSheet : HomeAction
  data object DismissJoinCodeSheet : HomeAction
  data class UpdateJoinCode(val value: String) : HomeAction
  data object SubmitJoinCodeLookup : HomeAction
  data class ReviewInvite(val projectId: String) : HomeAction
  data class OpenProject(val projectId: String) : HomeAction
  data class SetProjectSwitcherVisible(
    val visible: Boolean,
    val target: HomeSwitcherTarget = HomeSwitcherTarget.OVERVIEW,
  ) : HomeAction
  data class SelectProjectFromSwitcher(val projectId: String) : HomeAction
  data object OpenChatInbox : HomeAction
  data object CreateProject : HomeAction
  data object OpenProfileOrSettings : HomeAction
}

sealed interface HomeEvent {
  data class NavigateToInviteByProject(val projectId: String) : HomeEvent
  data class NavigateToInviteByCode(val code: String) : HomeEvent
  data class NavigateToProject(
    val projectId: String,
    val initialTab: String = "summary",
  ) : HomeEvent
  data class NavigateToAddEntry(val projectId: String) : HomeEvent
  data object NavigateToChatInbox : HomeEvent
  data object NavigateToCreateProject : HomeEvent
  data object NavigateToSettings : HomeEvent
  data class ShowMessage(val message: UiText) : HomeEvent
}
