package com.raindropstudio.coshare.feature.project.dashboard

import com.raindropstudio.coshare.core.ui.component.ProjectSwitcherItem
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.FeedTimePeriod
import com.raindropstudio.coshare.domain.model.HeldSubmission
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.LedgerFeedFilter
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.ProjectSummary
import java.math.BigDecimal
import java.time.LocalDate

enum class DashboardTab(val wireKey: String) {
  SUMMARY("summary"),
  FEED("feed"),
  PEOPLE("people");

  companion object {
    fun fromKey(key: String?): DashboardTab = when (key?.lowercase()) {
      FEED.wireKey -> FEED
      PEOPLE.wireKey, "collections", "partners" -> PEOPLE
      else -> SUMMARY
    }
  }
}

enum class PeopleTab {
  COLLECTIONS,
  PARTNERS;

  companion object {
    fun fromDashboardKey(key: String?): PeopleTab = when (key?.lowercase()) {
      "collections" -> COLLECTIONS
      "people", "partners" -> PARTNERS
      else -> COLLECTIONS
    }
  }
}

enum class FeedViewMode {
  MEMO,
  CARDS,
}

enum class FeedFilterMenu {
  ROUND,
  TIME,
  PERSON,
  TYPE,
}

data class PartnerFilterItem(
  val userId: String,
  val fullName: String,
)

data class SummaryGoalDisplay(
  val targetAmount: BigDecimal,
  val raisedAmount: BigDecimal,
  val progressFraction: Float,
  val percentLabel: String,
  val endDateLabel: String?,
)

data class CapitalCallDisplay(
  val call: CapitalCall,
  val roundIndex: Int,
  val totalCollected: BigDecimal,
  val totalDue: BigDecimal,
  val progressFraction: Float,
  val myRemainingDue: BigDecimal,
  val isPreviousRound: Boolean = false,
  val spentAgainstRound: BigDecimal = BigDecimal.ZERO,
)

data class CloseRoundMemberDraft(
  val memberKey: String,
  val fullName: String,
  val isPlaceholder: Boolean,
  val remaining: BigDecimal,
  val paidOnBehalf: Boolean = false,
  val carryForward: Boolean = true,
)

data class CloseRoundSheetState(
  val callId: String,
  val roundIndex: Int,
  val title: String,
  val amountPerMember: BigDecimal,
  val unspentVaultAmount: BigDecimal,
  val spendRemainingPool: Boolean,
  val memberDrafts: List<CloseRoundMemberDraft>,
)

data class ProjectDashboardUiState(
  val projectId: String = "",
  val projectName: String = "",
  val projectDescription: String? = null,
  val coverPhotoUrl: String? = null,
  val isArchived: Boolean = false,
  val currency: String = "BDT",
  val colorHex: String? = null,
  val memberCount: Int = 0,
  val roleName: String = "",
  val isOrganizer: Boolean = false,
  val canEditProject: Boolean = false,
  val canRecordMoney: Boolean = true,
  val canManageCapitalCalls: Boolean = false,
  val canCloseRound: Boolean = false,
  val canDeleteRound: Boolean = false,
  val canRecordForOthers: Boolean = false,
  val canDistributeProfit: Boolean = false,
  val canApproveHeld: Boolean = false,
  val canViewChat: Boolean = true,
  val currentUserId: String = "",
  val currentUserName: String = "",
  val currentUserAvatarUrl: String? = null,
  val activeTab: DashboardTab = DashboardTab.SUMMARY,
  val peopleTab: PeopleTab = PeopleTab.COLLECTIONS,
  val showProjectSwitcherSheet: Boolean = false,
  val projectSwitcherItems: List<ProjectSwitcherItem> = emptyList(),
  val isRefreshing: Boolean = false,
  val isSummaryLoading: Boolean = true,
  val isCapitalCallsLoading: Boolean = true,
  val summary: ProjectSummary? = null,
  val mySummary: MemberSummary? = null,
  val myProfitSharePercentLabel: String = "0.0",
  val goalDisplay: SummaryGoalDisplay? = null,
  val capitalCalls: List<CapitalCallDisplay> = emptyList(),
  val roundNumbersById: Map<String, Int> = emptyMap(),
  val pendingHeldSubmissions: List<HeldSubmission> = emptyList(),
  val isFeedLoading: Boolean = true,
  val isLoadingMoreFeed: Boolean = false,
  val isFeedOfflineFallback: Boolean = false,
  val feedFilter: LedgerFeedFilter = LedgerFeedFilter(timePeriod = FeedTimePeriod.ALL_TIME),
  val feedSearchQuery: String = "",
  val feedViewMode: FeedViewMode = FeedViewMode.MEMO,
  val activeFeedMenu: FeedFilterMenu? = null,
  val showCustomDatePicker: Boolean = false,
  val feedEntries: List<LedgerEntry> = emptyList(),
  val pendingOutboxEntries: List<LedgerEntry> = emptyList(),
  val feedTotalIn: BigDecimal = BigDecimal.ZERO,
  val feedTotalOut: BigDecimal = BigDecimal.ZERO,
  /** Chat messages from partners that this person has not read yet (drives the chat button's badge). */
  val unreadChatCount: Int = 0,
  /** Unread partner chat messages that mention this person or @All (Telegram-style @ badge). */
  val unreadMentionCount: Int = 0,
  val feedHasMore: Boolean = false,
  val partnerFilterOptions: List<PartnerFilterItem> = emptyList(),
  val showCreateRoundSheet: Boolean = false,
  val roundDetailsId: String? = null,
  val roundDetailEntries: List<LedgerEntry> = emptyList(),
  val isRoundDetailEntriesLoading: Boolean = false,
  val roundTitleInput: String = "",
  val roundAmountInput: String = "",
  val roundDueOn: LocalDate? = null,
  val roundAlreadyHappened: Boolean = false,
  val editingRoundId: String? = null,
  val deleteRoundConfirmId: String? = null,
  val isDeletingRound: Boolean = false,
  val roundStartedOn: LocalDate? = null,
  val roundTitleError: UiText? = null,
  val roundAmountError: UiText? = null,
  val isCreatingRound: Boolean = false,
  val closeRoundSheet: CloseRoundSheetState? = null,
  val closingRoundId: String? = null,
  val showHeldSubmissionsSheet: Boolean = false,
  val decidingSubmissionId: String? = null,
) {
  val hasActiveFeedFilter: Boolean
    get() = feedSearchQuery.isNotBlank() ||
      feedFilter.timePeriod != FeedTimePeriod.ALL_TIME ||
      feedFilter.customFrom != null ||
      feedFilter.customTo != null ||
      feedFilter.memberUserId != null ||
      feedFilter.entryType != null ||
      feedFilter.custody != null ||
      feedFilter.capitalCallId != null
}

sealed interface ProjectDashboardAction {
  data class SelectTab(val tab: DashboardTab) : ProjectDashboardAction
  data class SelectPeopleTab(val tab: PeopleTab) : ProjectDashboardAction
  data class SetProjectSwitcherVisible(val visible: Boolean) : ProjectDashboardAction
  data class SwitchProject(val projectId: String) : ProjectDashboardAction
  data object SelectAllProjects : ProjectDashboardAction
  data object CreateNewProject : ProjectDashboardAction
  data class UpdateFeedSearchQuery(val query: String) : ProjectDashboardAction
  data object Refresh : ProjectDashboardAction
  data object ScreenResumed : ProjectDashboardAction
  data object OpenProjectDetails : ProjectDashboardAction
  data object OpenInvitePartners : ProjectDashboardAction
  data object OpenUserProfile : ProjectDashboardAction
  data object OpenEditProject : ProjectDashboardAction
  data object OpenChat : ProjectDashboardAction
  data class OpenAddEntry(
    val initialType: String? = null,
    val initialAmount: String? = null,
    val initialRoundId: String? = null,
    val initialTargetKey: String? = null,
    val lockTarget: Boolean = false,
    val payDueMode: Boolean = false,
  ) : ProjectDashboardAction
  data class OpenEntryDetail(val entryId: String) : ProjectDashboardAction
  data class SelectFeedViewMode(val mode: FeedViewMode) : ProjectDashboardAction
  data class OpenFeedFilterMenu(val menu: FeedFilterMenu?) : ProjectDashboardAction

  data class ShowCancelledEntries(val show: Boolean) : ProjectDashboardAction

  data class StartEditRound(val callId: String) : ProjectDashboardAction

  data class RequestDeleteRound(val callId: String) : ProjectDashboardAction

  data object DismissDeleteRound : ProjectDashboardAction

  data object ConfirmDeleteRound : ProjectDashboardAction

  data class SetRoundAlreadyHappened(val value: Boolean) : ProjectDashboardAction

  data class UpdateRoundStartedOn(val date: LocalDate?) : ProjectDashboardAction
  data class SelectFeedTimePeriod(val period: FeedTimePeriod) : ProjectDashboardAction
  data class ApplyCustomDateRange(val from: LocalDate?, val to: LocalDate?) : ProjectDashboardAction
  data object DismissCustomDatePicker : ProjectDashboardAction
  data class SelectFeedPartner(val userId: String?) : ProjectDashboardAction
  data class SelectFeedEntryType(val entryType: LedgerEntryType?) : ProjectDashboardAction
  data class FilterFeedByRound(val callId: String?) : ProjectDashboardAction
  data object ResetFeedFilters : ProjectDashboardAction
  data object LoadMoreFeed : ProjectDashboardAction
  data class RetryOutboxEntry(val idempotencyKey: String) : ProjectDashboardAction
  data class DiscardOutboxEntry(val idempotencyKey: String) : ProjectDashboardAction
  data object OpenCreateRoundSheet : ProjectDashboardAction
  data class OpenRoundDetails(val callId: String) : ProjectDashboardAction
  data object DismissRoundDetails : ProjectDashboardAction
  data object DismissCreateRoundSheet : ProjectDashboardAction
  data class UpdateRoundTitle(val title: String) : ProjectDashboardAction
  data class UpdateRoundAmount(val amount: String) : ProjectDashboardAction
  data class UpdateRoundDueOn(val dueOn: LocalDate?) : ProjectDashboardAction
  data object SubmitCreateRound : ProjectDashboardAction
  data class OpenCloseRoundSheet(val callId: String) : ProjectDashboardAction
  data object DismissCloseRoundSheet : ProjectDashboardAction
  data class SetCloseRoundMemberPaidOnBehalf(
    val memberKey: String,
    val paidOnBehalf: Boolean,
  ) : ProjectDashboardAction
  data class SetCloseRoundMemberCarryForward(
    val memberKey: String,
    val carryForward: Boolean,
  ) : ProjectDashboardAction
  data class SetCloseRoundSpendRemainingPool(val spend: Boolean) : ProjectDashboardAction
  data object SubmitCloseRound : ProjectDashboardAction
  data class CloseRound(val callId: String) : ProjectDashboardAction
  data object OpenHeldSubmissionsSheet : ProjectDashboardAction
  data object DismissHeldSubmissionsSheet : ProjectDashboardAction
  data class DecideHeldSubmission(val submissionId: String, val approve: Boolean) : ProjectDashboardAction
}

sealed interface ProjectDashboardEvent {
  data class ShowMessage(val message: UiText) : ProjectDashboardEvent
  data class NavigateToSettings(val projectId: String) : ProjectDashboardEvent
  data class NavigateToInvitePartners(val projectId: String) : ProjectDashboardEvent
  data object NavigateToUserSettings : ProjectDashboardEvent
  data class NavigateToEditProject(val projectId: String) : ProjectDashboardEvent
  data class NavigateToProject(
    val projectId: String,
    val initialTab: String = "summary",
  ) : ProjectDashboardEvent
  data object NavigateToAllProjects : ProjectDashboardEvent
  data object NavigateToCreateProject : ProjectDashboardEvent
  data class NavigateToChat(val projectId: String) : ProjectDashboardEvent
  data class NavigateToAddEntry(
    val projectId: String,
    val initialType: String?,
    val initialAmount: String? = null,
    val initialRoundId: String? = null,
    val initialTargetKey: String? = null,
    val lockTarget: Boolean = false,
    val payDueMode: Boolean = false,
  ) : ProjectDashboardEvent
  data class NavigateToEntryDetail(val projectId: String, val entryId: String) : ProjectDashboardEvent
}
