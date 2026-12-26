package com.raindropstudio.coshare.feature.project.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.component.ProjectSwitcherItem
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.CloseCapitalCallInput
import com.raindropstudio.coshare.domain.model.CreateCapitalCallInput
import com.raindropstudio.coshare.domain.model.EntrySubmissionStatus
import com.raindropstudio.coshare.domain.model.FeedTimePeriod
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.LedgerFeedFilter
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.domain.model.RoundCloseMemberResolution
import com.raindropstudio.coshare.domain.model.RoundMemberCloseAction
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ProjectDashboardViewModel.Factory::class)
class ProjectDashboardViewModel @AssistedInject constructor(
  @Assisted("projectId") private val projectId: String,
  @Assisted("initialTab") private val initialTab: String,
  private val projectRepository: ProjectRepository,
  private val ledgerRepository: LedgerRepository,
  private val chatRepository: ChatRepository,
  private val authRepository: AuthRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  @AssistedFactory
  interface Factory {
    fun create(
      @Assisted("projectId") projectId: String,
      @Assisted("initialTab") initialTab: String,
    ): ProjectDashboardViewModel
  }

  private val _uiState = MutableStateFlow(
    ProjectDashboardUiState(
      projectId = projectId,
      activeTab = DashboardTab.fromKey(initialTab),
      peopleTab = PeopleTab.fromDashboardKey(initialTab),
    ),
  )
  val uiState: StateFlow<ProjectDashboardUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<ProjectDashboardEvent>(extraBufferCapacity = 12)
  val events: SharedFlow<ProjectDashboardEvent> = _events.asSharedFlow()

  private var feedOffset = 0
  private var roundDetailEntriesJob: Job? = null
  private var latestSummaryTargetEndDate: LocalDate? = null
  private var skipNextResumeRefresh = true
  private var lastResolvedCoverKey: String? = null
  private var seenOutboxKeys: Set<String> = emptySet()
  private val discardedOutboxKeys = mutableSetOf<String>()

  init {
    observeCurrentUser()
    observeCachedStreams()
    refreshAll()
    acknowledgeChatDelivery()
    observeUnreadChat()
  }

  private fun observeCurrentUser() {
    viewModelScope.launch {
      authRepository.authState.collect { authState ->
        val user = (authState as? AuthState.Authenticated)?.user
        if (user != null) {
          _uiState.update {
            it.copy(
              currentUserName = user.fullName,
              currentUserAvatarUrl = user.avatarUrl,
            )
          }
        }
      }
    }
  }

  private fun observeUnreadChat() {
    viewModelScope.launch {
      combine(chatRepository.observeMessages(projectId), authRepository.authState) { messages, auth ->
        val me = (auth as? AuthState.Authenticated)?.user?.id.orEmpty()
        messages.count { it.isUnreadFor(me) } to messages.count { it.isUnreadMentionFor(me) }
      }.collect { (count, mentionCount) ->
        _uiState.update { it.copy(unreadChatCount = count, unreadMentionCount = mentionCount) }
      }
    }
  }

  /** Fetching chat here records a "Delivered" receipt even if the Chat screen is never opened. */
  private fun acknowledgeChatDelivery() {
    viewModelScope.launch { chatRepository.refreshMessages(projectId = projectId) }
  }

  fun onAction(action: ProjectDashboardAction) {
    when (action) {
      is ProjectDashboardAction.SelectTab -> {
        _uiState.update { it.copy(activeTab = action.tab, activeFeedMenu = null) }
      }
      is ProjectDashboardAction.SelectPeopleTab -> {
        _uiState.update { it.copy(peopleTab = action.tab) }
      }
      is ProjectDashboardAction.SetProjectSwitcherVisible -> {
        _uiState.update { it.copy(showProjectSwitcherSheet = action.visible) }
      }
      is ProjectDashboardAction.SwitchProject -> {
        val currentState = _uiState.value
        _uiState.update { it.copy(showProjectSwitcherSheet = false) }
        if (action.projectId != projectId) {
          val preservedTab = when (currentState.activeTab) {
            DashboardTab.SUMMARY -> DashboardTab.SUMMARY.wireKey
            DashboardTab.FEED -> DashboardTab.FEED.wireKey
            DashboardTab.PEOPLE -> if (currentState.peopleTab == PeopleTab.COLLECTIONS) "collections" else DashboardTab.PEOPLE.wireKey
          }
          _events.tryEmit(
            ProjectDashboardEvent.NavigateToProject(
              projectId = action.projectId,
              initialTab = preservedTab,
            ),
          )
        }
      }
      ProjectDashboardAction.SelectAllProjects -> {
        _uiState.update { it.copy(showProjectSwitcherSheet = false) }
        _events.tryEmit(ProjectDashboardEvent.NavigateToAllProjects)
      }
      ProjectDashboardAction.CreateNewProject -> {
        _uiState.update { it.copy(showProjectSwitcherSheet = false) }
        _events.tryEmit(ProjectDashboardEvent.NavigateToCreateProject)
      }
      is ProjectDashboardAction.UpdateFeedSearchQuery -> {
        _uiState.update { it.copy(feedSearchQuery = action.query) }
      }
      ProjectDashboardAction.Refresh -> refreshAll()
      ProjectDashboardAction.ScreenResumed -> {
        if (skipNextResumeRefresh) {
          skipNextResumeRefresh = false
        } else {
          refreshAll()
        }
        // Coming back from the chat: pick up what was read there (or newly arrived) for the badge.
        acknowledgeChatDelivery()
      }
      ProjectDashboardAction.OpenProjectDetails -> {
        _events.tryEmit(ProjectDashboardEvent.NavigateToSettings(projectId))
      }
      ProjectDashboardAction.OpenInvitePartners -> {
        _events.tryEmit(ProjectDashboardEvent.NavigateToInvitePartners(projectId))
      }
      ProjectDashboardAction.OpenUserProfile -> {
        _events.tryEmit(ProjectDashboardEvent.NavigateToUserSettings)
      }
      ProjectDashboardAction.OpenEditProject -> {
        _events.tryEmit(ProjectDashboardEvent.NavigateToEditProject(projectId))
      }
      ProjectDashboardAction.OpenChat -> {
        _events.tryEmit(ProjectDashboardEvent.NavigateToChat(projectId))
      }
      is ProjectDashboardAction.OpenAddEntry -> {
        _events.tryEmit(
          ProjectDashboardEvent.NavigateToAddEntry(
            projectId = projectId,
            initialType = action.initialType,
            initialAmount = action.initialAmount,
            initialRoundId = action.initialRoundId,
            initialTargetKey = action.initialTargetKey,
            lockTarget = action.lockTarget,
            payDueMode = action.payDueMode,
          ),
        )
      }
      is ProjectDashboardAction.OpenEntryDetail -> {
        _events.tryEmit(ProjectDashboardEvent.NavigateToEntryDetail(projectId, action.entryId))
      }
      is ProjectDashboardAction.SelectFeedViewMode -> {
        _uiState.update { it.copy(feedViewMode = action.mode) }
        val style = if (action.mode == FeedViewMode.CARDS) FeedViewStyle.CARDS else FeedViewStyle.MEMO
        viewModelScope.launch { preferencesRepository.setDefaultFeedView(style) }
      }
      is ProjectDashboardAction.StartEditRound -> {
        val call = _uiState.value.capitalCalls.firstOrNull { it.call.id == action.callId }?.call
        if (call != null && call.status == CapitalCallStatus.OPEN) {
          _uiState.update {
            it.copy(
              showCreateRoundSheet = true,
              editingRoundId = call.id,
              roundTitleInput = call.title,
              roundAmountInput = call.amountPerMember.stripTrailingZeros().toPlainString(),
              roundDueOn = call.dueOn,
              roundAlreadyHappened = false,
              roundStartedOn = null,
              roundTitleError = null,
              roundAmountError = null,
            )
          }
        }
      }
      is ProjectDashboardAction.RequestDeleteRound -> {
        val call = _uiState.value.capitalCalls.firstOrNull { it.call.id == action.callId }?.call
        if (call != null && call.status == CapitalCallStatus.OPEN) {
          _uiState.update { it.copy(deleteRoundConfirmId = action.callId) }
        }
      }
      ProjectDashboardAction.DismissDeleteRound -> {
        _uiState.update { it.copy(deleteRoundConfirmId = null) }
      }
      ProjectDashboardAction.ConfirmDeleteRound -> deleteRound()
      is ProjectDashboardAction.ShowCancelledEntries -> {
        val nextFilter = _uiState.value.feedFilter.copy(includeVoided = action.show)
        _uiState.update { it.copy(feedFilter = nextFilter) }
        loadFeed(reset = true)
      }
      is ProjectDashboardAction.SetRoundAlreadyHappened -> {
        _uiState.update {
          it.copy(
            roundAlreadyHappened = action.value,
            roundStartedOn = if (action.value) it.roundStartedOn ?: LocalDate.now() else null,
          )
        }
      }
      is ProjectDashboardAction.UpdateRoundStartedOn -> {
        _uiState.update { it.copy(roundStartedOn = action.date) }
      }
      is ProjectDashboardAction.OpenFeedFilterMenu -> {
        _uiState.update { it.copy(activeFeedMenu = action.menu) }
      }
      is ProjectDashboardAction.SelectFeedTimePeriod -> {
        if (action.period == FeedTimePeriod.CUSTOM) {
          _uiState.update { it.copy(activeFeedMenu = null, showCustomDatePicker = true) }
        } else {
          val nextFilter = _uiState.value.feedFilter.copy(
            timePeriod = action.period,
            customFrom = null,
            customTo = null,
          )
          _uiState.update { it.copy(activeFeedMenu = null, feedFilter = nextFilter) }
          loadFeed(reset = true)
        }
      }
      is ProjectDashboardAction.ApplyCustomDateRange -> {
        val nextFilter = _uiState.value.feedFilter.copy(
          timePeriod = FeedTimePeriod.CUSTOM,
          customFrom = action.from,
          customTo = action.to,
        )
        _uiState.update { it.copy(showCustomDatePicker = false, feedFilter = nextFilter) }
        loadFeed(reset = true)
      }
      ProjectDashboardAction.DismissCustomDatePicker -> {
        _uiState.update { it.copy(showCustomDatePicker = false) }
      }
      is ProjectDashboardAction.SelectFeedPartner -> {
        val nextFilter = _uiState.value.feedFilter.copy(memberUserId = action.userId)
        _uiState.update { it.copy(activeFeedMenu = null, feedFilter = nextFilter) }
        loadFeed(reset = true)
      }
      is ProjectDashboardAction.SelectFeedEntryType -> {
        val nextFilter = _uiState.value.feedFilter.copy(entryType = action.entryType)
        _uiState.update { it.copy(activeFeedMenu = null, feedFilter = nextFilter) }
        loadFeed(reset = true)
      }
      is ProjectDashboardAction.FilterFeedByRound -> {
        val nextFilter = if (action.callId != null) {
          _uiState.value.feedFilter.copy(
            capitalCallId = action.callId,
            timePeriod = FeedTimePeriod.ALL_TIME,
            customFrom = null,
            customTo = null,
          )
        } else {
          _uiState.value.feedFilter.copy(capitalCallId = null)
        }
        _uiState.update {
          it.copy(
            activeTab = if (action.callId != null) DashboardTab.FEED else it.activeTab,
            roundDetailsId = null,
            activeFeedMenu = null,
            feedFilter = nextFilter,
          )
        }
        loadFeed(reset = true)
      }
      ProjectDashboardAction.ResetFeedFilters -> {
        _uiState.update {
          it.copy(
            feedSearchQuery = "",
            activeFeedMenu = null,
            showCustomDatePicker = false,
            feedFilter = LedgerFeedFilter(
              timePeriod = FeedTimePeriod.ALL_TIME,
              includeVoided = it.feedFilter.includeVoided,
            ),
          )
        }
        loadFeed(reset = true)
      }
      ProjectDashboardAction.LoadMoreFeed -> {
        if (!_uiState.value.isLoadingMoreFeed && _uiState.value.feedHasMore) {
          loadFeed(reset = false)
        }
      }
      is ProjectDashboardAction.RetryOutboxEntry -> retryOutbox(action.idempotencyKey)
      is ProjectDashboardAction.DiscardOutboxEntry -> discardOutbox(action.idempotencyKey)
      ProjectDashboardAction.OpenCreateRoundSheet -> {
        _uiState.update {
          it.copy(
            showCreateRoundSheet = true,
            roundTitleInput = "",
            roundAmountInput = "",
            roundDueOn = null,
            roundAlreadyHappened = false,
            roundStartedOn = null,
            editingRoundId = null,
            roundTitleError = null,
            roundAmountError = null,
          )
        }
      }
      is ProjectDashboardAction.OpenRoundDetails -> {
        val callId = action.callId
        val seedEntries = _uiState.value.feedEntries
          .filter { it.capitalCallId == callId && !it.isVoided }
          .sortedByDescending { it.occurredOn }
        _uiState.update {
          it.copy(
            roundDetailsId = callId,
            roundDetailEntries = seedEntries,
            isRoundDetailEntriesLoading = true,
          )
        }
        loadRoundDetailEntries(callId)
      }
      ProjectDashboardAction.DismissRoundDetails -> {
        roundDetailEntriesJob?.cancel()
        roundDetailEntriesJob = null
        _uiState.update {
          it.copy(
            roundDetailsId = null,
            roundDetailEntries = emptyList(),
            isRoundDetailEntriesLoading = false,
          )
        }
      }
      ProjectDashboardAction.DismissCreateRoundSheet -> {
        _uiState.update { it.copy(showCreateRoundSheet = false, editingRoundId = null) }
      }
      is ProjectDashboardAction.UpdateRoundTitle -> {
        _uiState.update { it.copy(roundTitleInput = action.title, roundTitleError = null) }
      }
      is ProjectDashboardAction.UpdateRoundAmount -> {
        val clean = action.amount.filter { it.isDigit() || it == '.' }
        _uiState.update { it.copy(roundAmountInput = clean, roundAmountError = null) }
      }
      is ProjectDashboardAction.UpdateRoundDueOn -> {
        _uiState.update { it.copy(roundDueOn = action.dueOn) }
      }
      ProjectDashboardAction.SubmitCreateRound -> submitCreateRound()
      is ProjectDashboardAction.OpenCloseRoundSheet -> openCloseRoundSheet(action.callId)
      ProjectDashboardAction.DismissCloseRoundSheet -> {
        _uiState.update { it.copy(closeRoundSheet = null) }
      }
      is ProjectDashboardAction.SetCloseRoundMemberPaidOnBehalf -> {
        _uiState.update { state ->
          val sheet = state.closeRoundSheet ?: return@update state
          state.copy(
            closeRoundSheet = sheet.copy(
              memberDrafts = sheet.memberDrafts.map { draft ->
                if (draft.memberKey == action.memberKey) {
                  draft.copy(paidOnBehalf = action.paidOnBehalf)
                } else {
                  draft
                }
              },
            ),
          )
        }
      }
      is ProjectDashboardAction.SetCloseRoundMemberCarryForward -> {
        _uiState.update { state ->
          val sheet = state.closeRoundSheet ?: return@update state
          state.copy(
            closeRoundSheet = sheet.copy(
              memberDrafts = sheet.memberDrafts.map { draft ->
                if (draft.memberKey == action.memberKey) {
                  draft.copy(carryForward = action.carryForward)
                } else {
                  draft
                }
              },
            ),
          )
        }
      }
      is ProjectDashboardAction.SetCloseRoundSpendRemainingPool -> {
        _uiState.update { state ->
          val sheet = state.closeRoundSheet ?: return@update state
          state.copy(closeRoundSheet = sheet.copy(spendRemainingPool = action.spend))
        }
      }
      ProjectDashboardAction.SubmitCloseRound -> submitCloseRound()
      is ProjectDashboardAction.CloseRound -> closeRound(action.callId)
      ProjectDashboardAction.OpenHeldSubmissionsSheet -> {
        _uiState.update { it.copy(showHeldSubmissionsSheet = true) }
      }
      ProjectDashboardAction.DismissHeldSubmissionsSheet -> {
        _uiState.update { it.copy(showHeldSubmissionsSheet = false) }
      }
      is ProjectDashboardAction.DecideHeldSubmission -> {
        decideSubmission(action.submissionId, action.approve)
      }
    }
  }

  private fun observeCachedStreams() {
    viewModelScope.launch {
      val preferredStyle = runCatching {
        preferencesRepository.preferences.first().defaultFeedView
      }.getOrDefault(FeedViewStyle.MEMO)
      _uiState.update {
        it.copy(
          feedViewMode = if (preferredStyle == FeedViewStyle.CARDS) FeedViewMode.CARDS else FeedViewMode.MEMO,
        )
      }

      val currentUserId = (authRepository.authState.value as? AuthState.Authenticated)?.user?.id.orEmpty()

      val projectDataFlow = combine(
        projectRepository.observeProjectOverview(projectId),
        projectRepository.observeProjectDetails(projectId),
        ledgerRepository.observeProjectSummary(projectId),
        ledgerRepository.observeCapitalCalls(projectId),
        ledgerRepository.observeEntrySubmissions(projectId),
      ) { overview, details, summary, calls, submissions ->
        CombinedDashboardData(
          currentUserId = details?.myUserId?.takeIf { it.isNotBlank() } ?: currentUserId,
          overview = overview,
          details = details,
          summary = summary,
          calls = calls,
          submissions = submissions,
        )
      }

      combine(
        projectDataFlow,
        preferencesRepository.preferences,
        ledgerRepository.observeCachedFeedEntries(projectId),
      ) { data, prefs, cachedEntries ->
        data.copy(defaultCurrency = prefs.defaultCurrency, cachedEntries = cachedEntries)
      }.collect { data ->
        applyCombinedData(data)
      }
    }

    viewModelScope.launch {
      ledgerRepository.observePendingOutboxEntries(projectId).collect { outbox ->
        val currentKeys = outbox.map { it.idempotencyKey ?: it.id }.toSet()
        val drainedKeys = seenOutboxKeys - currentKeys - discardedOutboxKeys
        discardedOutboxKeys.retainAll(currentKeys)
        val shouldRefreshAfterSync = seenOutboxKeys.isNotEmpty() && drainedKeys.isNotEmpty()
        seenOutboxKeys = currentKeys
        _uiState.update { it.copy(pendingOutboxEntries = outbox) }
        if (shouldRefreshAfterSync) {
          refreshAll()
        }
      }
    }

    viewModelScope.launch {
      projectRepository.observeDashboard().collect { dashboard ->
        val items = dashboard.projects.map { proj ->
          ProjectSwitcherItem(
            id = proj.id,
            name = proj.name,
            accentHex = proj.colorHex,
            partnerCount = proj.memberCount,
            roleLabel = proj.roleName,
            balanceFormatted = MoneyFormatter.format(proj.vaultBalance, proj.currency),
            isSelected = proj.id == projectId,
          )
        }
        _uiState.update { it.copy(projectSwitcherItems = items) }
      }
    }
  }

  private fun applyCombinedData(data: CombinedDashboardData) {
    val overview = data.overview
    val details = data.details
    val summary = data.summary
    val userId = data.currentUserId

    latestSummaryTargetEndDate = details?.targetEndDate ?: overview?.targetEndDate

    val projectName = details?.name ?: overview?.name ?: _uiState.value.projectName
    val currency = details?.currency?.takeIf { it.isNotBlank() }
      ?: summary?.currency?.takeIf { it.isNotBlank() }
      ?: overview?.currency?.takeIf { it.isNotBlank() }
      ?: data.defaultCurrency
    val adjustedSummary = summary?.copy(currency = currency)
    val colorHex = details?.colorHex ?: overview?.colorHex ?: _uiState.value.colorHex
    val activeMemberCount = details?.members?.count { it.status == MembershipStatus.ACTIVE }
      ?: overview?.memberCount
      ?: summary?.members?.count { it.status == MembershipStatus.ACTIVE }
      ?: _uiState.value.memberCount

    val myRoleName = details?.members?.firstOrNull { it.userId == userId }?.roleName
      ?: overview?.roleName
      ?: summary?.members?.firstOrNull { it.userId == userId }?.roleName
      ?: _uiState.value.roleName

    val isOrganizer = details?.isMyRoleOrganizer
      ?: myRoleName.equals("Organizer", ignoreCase = true)

    val permissions = details?.myPermissions.orEmpty()
    val projectStatus = details?.status ?: ProjectStatus.ACTIVE
    val isArchived = projectStatus == ProjectStatus.ARCHIVED
    val canEditProject = !isArchived && permissions.contains(ProjectPermissionKey.PROJECT_UPDATE)
    val canManageCalls = permissions.contains(ProjectPermissionKey.CAPITAL_CALL_MANAGE)
    val canCloseRound = permissions.contains(ProjectPermissionKey.CAPITAL_CALL_CLOSE) || canManageCalls
    val canDeleteRound = permissions.contains(ProjectPermissionKey.CAPITAL_CALL_DELETE) || canManageCalls
    val canRecordForOthers = permissions.contains(ProjectPermissionKey.ENTRY_REVERSE_ANY)
    val canDistribute = permissions.contains(ProjectPermissionKey.ENTRY_DISTRIBUTE)
    val canApproveHeld = permissions.contains(ProjectPermissionKey.ENTRY_APPROVE_HELD)
    val canRecordMoney = details == null ||
      permissions.contains(ProjectPermissionKey.ENTRY_CREATE_VAULT) ||
      permissions.contains(ProjectPermissionKey.ENTRY_CREATE_PERSONAL) ||
      canDistribute
    val canViewChat = details == null ||
      permissions.contains(ProjectPermissionKey.CHAT_VIEW) ||
      permissions.contains(ProjectPermissionKey.CHAT_SEND)

    val mySummary = summary?.members?.firstOrNull { it.userId == userId }
    val sharePercentLabel = if (summary != null && summary.totalCapital > BigDecimal.ZERO && mySummary != null) {
      mySummary.capital
        .multiply(BigDecimal(100))
        .divide(summary.totalCapital, 1, RoundingMode.HALF_UP)
        .toPlainString()
    } else {
      "0.0"
    }

    val targetCap = summary?.targetCapital ?: details?.targetCapital ?: overview?.targetCapital
    val goalDisplay = if (targetCap != null && targetCap > BigDecimal.ZERO && summary != null) {
      val pct = summary.totalCapital
        .multiply(BigDecimal(100))
        .divide(targetCap, 1, RoundingMode.HALF_UP)
      val fraction = (pct.toFloat() / 100f).coerceIn(0f, 1f)
      SummaryGoalDisplay(
        targetAmount = targetCap,
        raisedAmount = summary.totalCapital,
        progressFraction = fraction,
        percentLabel = pct.toPlainString(),
        endDateLabel = latestSummaryTargetEndDate?.format(GOAL_DATE_FORMATTER),
      )
    } else {
      null
    }

    val chronologicalCalls = data.calls.sortedWith(compareBy({ it.createdAt }, { it.id }))
    val roundNumberById = chronologicalCalls.mapIndexed { idx, call -> call.id to (idx + 1) }.toMap()
    val knownEntries = (data.cachedEntries + _uiState.value.feedEntries).distinctBy { it.id }
    val spentByCallId = knownEntries
      .asSequence()
      .filter { !it.isVoided && it.entryType == LedgerEntryType.EXPENSE && it.capitalCallId != null }
      .groupBy { it.capitalCallId }
      .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount } }

    val mappedCalls = data.calls
      .filter { it.status == CapitalCallStatus.OPEN || it.status == CapitalCallStatus.CLOSED }
      .sortedWith(
        compareBy<CapitalCall> {
          if (it.status == CapitalCallStatus.OPEN) 0 else 1
        }.thenByDescending { it.createdAt },
      )
      .map { call ->
        val chronologicalRoundNumber = roundNumberById[call.id] ?: 1
        val totalDue = call.totalDue
        val totalCollected = call.totalCollected
        val progress = if (totalDue > BigDecimal.ZERO) {
          totalCollected.divide(totalDue, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
        } else {
          0f
        }
        val myRemaining = call.members.firstOrNull { it.userId == userId }?.toPayNow ?: BigDecimal.ZERO
        CapitalCallDisplay(
          call = call,
          roundIndex = chronologicalRoundNumber,
          totalCollected = totalCollected,
          totalDue = totalDue,
          progressFraction = progress,
          myRemainingDue = myRemaining,
          isPreviousRound = chronologicalRoundNumber < chronologicalCalls.size,
          spentAgainstRound = spentByCallId[call.id] ?: BigDecimal.ZERO,
        )
      }

    val partnerOptions = buildList {
      details?.members
        ?.filter { it.status == MembershipStatus.ACTIVE }
        ?.forEach { add(PartnerFilterItem(it.userId, it.fullName)) }
        ?: summary?.members
          ?.filter { it.status == MembershipStatus.ACTIVE }
          ?.forEach { add(PartnerFilterItem(it.userId, it.fullName)) }
    }

    val pendingSubmissions = data.submissions.filter { it.status == EntrySubmissionStatus.PENDING }

    resolveCoverPhotoIfNeeded(details?.coverPhotoKey)

    _uiState.update { state ->
      state.copy(
        projectName = projectName,
        projectDescription = details?.description,
        isArchived = isArchived,
        currency = currency,
        colorHex = colorHex,
        memberCount = activeMemberCount,
        roleName = myRoleName,
        isOrganizer = isOrganizer,
        canEditProject = canEditProject,
        canRecordMoney = canRecordMoney,
        canManageCapitalCalls = canManageCalls,
        canCloseRound = canCloseRound,
        canDeleteRound = canDeleteRound,
        canRecordForOthers = canRecordForOthers,
        canDistributeProfit = canDistribute,
        canApproveHeld = canApproveHeld,
        canViewChat = canViewChat,
        currentUserId = userId,
        summary = adjustedSummary,
        mySummary = mySummary,
        myProfitSharePercentLabel = sharePercentLabel,
        goalDisplay = goalDisplay,
        capitalCalls = mappedCalls,
        roundNumbersById = roundNumberById,
        pendingHeldSubmissions = pendingSubmissions,
        partnerFilterOptions = partnerOptions,
        isSummaryLoading = if (summary != null) false else state.isSummaryLoading,
        isCapitalCallsLoading = if (mappedCalls.isNotEmpty()) false else state.isCapitalCallsLoading,
      )
    }
  }

  private fun resolveCoverPhotoIfNeeded(coverPhotoKey: String?) {
    if (coverPhotoKey.isNullOrBlank()) {
      lastResolvedCoverKey = null
      _uiState.update { it.copy(coverPhotoUrl = null) }
      return
    }
    if (coverPhotoKey == lastResolvedCoverKey && _uiState.value.coverPhotoUrl != null) return
    lastResolvedCoverKey = coverPhotoKey
    viewModelScope.launch {
      when (val signed = projectRepository.getSignedPhotoUrl(projectId, coverPhotoKey)) {
        is AppResult.Success -> _uiState.update { it.copy(coverPhotoUrl = signed.data) }
        is AppResult.Error -> if (lastResolvedCoverKey == coverPhotoKey) lastResolvedCoverKey = null
      }
    }
  }

  private fun refreshAll() {
    viewModelScope.launch {
      _uiState.update { it.copy(isRefreshing = true) }
      coroutineScope {
        listOf(
          async { projectRepository.refreshProjectDetails(projectId) },
          async { ledgerRepository.refreshProjectSummary(projectId) },
          async { ledgerRepository.refreshCapitalCalls(projectId) },
          async { ledgerRepository.refreshEntrySubmissions(projectId) },
        ).awaitAll()
      }
      _uiState.update {
        it.copy(
          isRefreshing = false,
          isSummaryLoading = false,
          isCapitalCallsLoading = false,
        )
      }
    }
    loadFeed(reset = true)
  }

  private fun loadFeed(reset: Boolean) {
    viewModelScope.launch {
      val filter = _uiState.value.feedFilter
      val nextOffset = if (reset) 0 else feedOffset
      _uiState.update {
        if (reset) {
          it.copy(isFeedLoading = it.feedEntries.isEmpty(), isRefreshing = true)
        } else {
          it.copy(isLoadingMoreFeed = true)
        }
      }

      val pageLimit = if (filter.capitalCallId != null) ROUND_FEED_PAGE_SIZE else FEED_PAGE_SIZE
      when (val res = ledgerRepository.getProjectEntries(projectId, filter, limit = pageLimit, offset = nextOffset)) {
        is AppResult.Success -> {
          val page = res.data
          feedOffset = nextOffset + page.entries.size
          _uiState.update { state ->
            val combined = if (reset) page.entries else (state.feedEntries + page.entries).distinctBy { it.id }
            val updatedCalls = if (reset && filter.capitalCallId == null) {
              val spentMap = combined
                .asSequence()
                .filter { !it.isVoided && it.entryType == LedgerEntryType.EXPENSE && it.capitalCallId != null }
                .groupBy { it.capitalCallId }
                .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount } }
              state.capitalCalls.map { callDisplay ->
                val spent = spentMap[callDisplay.call.id]
                if (spent != null && spent > callDisplay.spentAgainstRound) {
                  callDisplay.copy(spentAgainstRound = spent)
                } else {
                  callDisplay
                }
              }
            } else {
              state.capitalCalls
            }
            state.copy(
              isFeedLoading = false,
              isRefreshing = false,
              isLoadingMoreFeed = false,
              isFeedOfflineFallback = false,
              feedEntries = combined,
              feedTotalIn = page.totalIn,
              feedTotalOut = page.totalOut,
              feedHasMore = page.hasMore,
              capitalCalls = updatedCalls,
            )
          }
        }
        is AppResult.Error -> {
          if (reset && res.error is AppError.NetworkUnavailable) {
            val cached = ledgerRepository.observeCachedFeedEntries(projectId).first()
            val filtered = applyLocalFeedFilter(cached, filter)
            val (totalIn, totalOut) = computeSubtotals(filtered)
            _uiState.update {
              it.copy(
                isFeedLoading = false,
                isRefreshing = false,
                isLoadingMoreFeed = false,
                isFeedOfflineFallback = true,
                feedEntries = filtered,
                feedTotalIn = totalIn,
                feedTotalOut = totalOut,
                feedHasMore = false,
              )
            }
          } else {
            _uiState.update {
              it.copy(isFeedLoading = false, isRefreshing = false, isLoadingMoreFeed = false)
            }
            _events.tryEmit(ProjectDashboardEvent.ShowMessage(res.error.toUiText()))
          }
        }
      }
    }
  }

  private fun loadRoundDetailEntries(callId: String) {
    roundDetailEntriesJob?.cancel()
    roundDetailEntriesJob = viewModelScope.launch {
      val filter = LedgerFeedFilter(
        capitalCallId = callId,
        timePeriod = FeedTimePeriod.ALL_TIME,
        includeVoided = false,
      )
      when (
        val res = ledgerRepository.getProjectEntries(
          projectId = projectId,
          filter = filter,
          limit = ROUND_FEED_PAGE_SIZE,
          offset = 0,
        )
      ) {
        is AppResult.Success -> {
          val entries = res.data.entries
            .filter { !it.isVoided }
            .sortedByDescending { it.occurredOn }
          _uiState.update { state ->
            if (state.roundDetailsId == callId) {
              state.copy(
                roundDetailEntries = entries,
                isRoundDetailEntriesLoading = false,
              )
            } else {
              state
            }
          }
        }
        is AppResult.Error -> {
          val cached = ledgerRepository.observeCachedFeedEntries(projectId).first()
            .filter { it.capitalCallId == callId && !it.isVoided }
            .sortedByDescending { it.occurredOn }
          _uiState.update { state ->
            if (state.roundDetailsId == callId) {
              state.copy(
                roundDetailEntries = state.roundDetailEntries.ifEmpty { cached },
                isRoundDetailEntriesLoading = false,
              )
            } else {
              state
            }
          }
        }
      }
    }
  }

  private fun applyLocalFeedFilter(
    entries: List<LedgerEntry>,
    filter: LedgerFeedFilter,
  ): List<LedgerEntry> {
    val today = LocalDate.now()
    val fromDate = when (filter.timePeriod) {
      FeedTimePeriod.TODAY -> today
      FeedTimePeriod.THIS_WEEK -> today.minusDays(today.dayOfWeek.value.toLong() - 1)
      FeedTimePeriod.THIS_MONTH -> today.withDayOfMonth(1)
      FeedTimePeriod.ALL_TIME -> null
      FeedTimePeriod.CUSTOM -> filter.customFrom
    }
    val toDate = when (filter.timePeriod) {
      FeedTimePeriod.CUSTOM -> filter.customTo
      FeedTimePeriod.ALL_TIME -> null
      else -> today
    }
    return entries.filter { entry ->
      val afterFrom = fromDate == null || !entry.occurredOn.isBefore(fromDate)
      val beforeTo = toDate == null || !entry.occurredOn.isAfter(toDate)
      val matchesMember = filter.memberUserId == null ||
        entry.createdBy == filter.memberUserId ||
        entry.attributedMemberId == filter.memberUserId
      val matchesType = filter.entryType == null || entry.entryType == filter.entryType
      val matchesRound = filter.capitalCallId == null || entry.capitalCallId == filter.capitalCallId
      val matchesVoid = filter.includeVoided || (
        !entry.isVoided &&
          entry.entryType != LedgerEntryType.REVERSAL &&
          // automatic bookkeeping move (pocket spending counted as contribution); kept in the audit trail only
          entry.entryType != LedgerEntryType.ADVANCE_TO_CAPITAL
        )
      afterFrom && beforeTo && matchesMember && matchesType && matchesRound && matchesVoid
    }
  }

  private fun computeSubtotals(entries: List<LedgerEntry>): Pair<BigDecimal, BigDecimal> {
    var totalIn = BigDecimal.ZERO
    var totalOut = BigDecimal.ZERO
    entries.forEach { entry ->
      if (!entry.isVoided) {
        when (entry.entryType) {
          LedgerEntryType.CAPITAL_DEPOSIT, LedgerEntryType.INCOME -> totalIn += entry.amount
          LedgerEntryType.EXPENSE, LedgerEntryType.ADVANCE_REPAYMENT, LedgerEntryType.PROFIT_DISTRIBUTION ->
            totalOut += entry.amount
          else -> Unit
        }
      }
    }
    return totalIn to totalOut
  }

  private fun submitCreateRound() {
    val state = _uiState.value
    val title = state.roundTitleInput.trim()
    val amount = MoneyFormatter.parseOrNull(state.roundAmountInput)
    var hasError = false
    if (title.isEmpty()) {
      _uiState.update {
        it.copy(roundTitleError = UiText.StringResource(R.string.summary_round_validation_title))
      }
      hasError = true
    }
    if (amount == null || amount <= BigDecimal.ZERO) {
      _uiState.update {
        it.copy(roundAmountError = UiText.StringResource(R.string.summary_round_validation_amount))
      }
      hasError = true
    }
    if (hasError || amount == null) return

    val editingId = state.editingRoundId
    if (editingId != null) {
      viewModelScope.launch {
        _uiState.update { it.copy(isCreatingRound = true) }
        when (
          val res = ledgerRepository.updateCapitalCall(
            projectId = projectId,
            callId = editingId,
            input = CreateCapitalCallInput(title = title, amountPerMember = amount, dueOn = state.roundDueOn),
          )
        ) {
          is AppResult.Success -> {
            _uiState.update { it.copy(isCreatingRound = false, showCreateRoundSheet = false, editingRoundId = null) }
            _events.tryEmit(
              ProjectDashboardEvent.ShowMessage(UiText.StringResource(R.string.summary_round_updated_success)),
            )
          }
          is AppResult.Error -> {
            _uiState.update { it.copy(isCreatingRound = false) }
            _events.tryEmit(ProjectDashboardEvent.ShowMessage(res.error.toUiText()))
          }
        }
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isCreatingRound = true) }
      when (
        val res = ledgerRepository.createCapitalCall(
          projectId = projectId,
          input = CreateCapitalCallInput(
            title = title,
            amountPerMember = amount,
            dueOn = state.roundDueOn,
            startedOn = if (state.roundAlreadyHappened) state.roundStartedOn else null,
            alreadyClosed = state.roundAlreadyHappened,
          ),
        )
      ) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isCreatingRound = false, showCreateRoundSheet = false) }
          _events.tryEmit(
            ProjectDashboardEvent.ShowMessage(
              UiText.StringResource(R.string.summary_round_created_success),
            ),
          )
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isCreatingRound = false) }
          _events.tryEmit(ProjectDashboardEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun deleteRound() {
    val callId = _uiState.value.deleteRoundConfirmId ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isDeletingRound = true) }
      when (val res = ledgerRepository.deleteCapitalCall(projectId, callId)) {
        is AppResult.Success -> {
          _uiState.update {
            it.copy(
              isDeletingRound = false,
              deleteRoundConfirmId = null,
              roundDetailsId = if (it.roundDetailsId == callId) null else it.roundDetailsId,
            )
          }
          _events.tryEmit(
            ProjectDashboardEvent.ShowMessage(UiText.StringResource(R.string.summary_round_deleted_success)),
          )
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isDeletingRound = false) }
          _events.tryEmit(ProjectDashboardEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun openCloseRoundSheet(callId: String) {
    val display = _uiState.value.capitalCalls.firstOrNull { it.call.id == callId } ?: return
    val call = display.call
    if (call.status != CapitalCallStatus.OPEN) return
    val drafts = call.members
      .filter { it.remaining > BigDecimal.ZERO }
      .map { member ->
        CloseRoundMemberDraft(
          memberKey = member.userId,
          fullName = member.fullName,
          isPlaceholder = member.isPlaceholder,
          remaining = member.remaining,
          paidOnBehalf = false,
          carryForward = true,
        )
      }
    _uiState.update {
      it.copy(
        closeRoundSheet = CloseRoundSheetState(
          callId = call.id,
          roundIndex = display.roundIndex,
          title = call.title,
          amountPerMember = call.amountPerMember,
          unspentVaultAmount = call.unspentVaultAmount,
          spendRemainingPool = false,
          memberDrafts = drafts,
        ),
      )
    }
  }

  private fun submitCloseRound() {
    val sheet = _uiState.value.closeRoundSheet ?: return
    val input = CloseCapitalCallInput(
      resolutions = sheet.memberDrafts.map { draft ->
        RoundCloseMemberResolution(
          memberKey = draft.memberKey,
          isPlaceholder = draft.isPlaceholder,
          action = if (draft.paidOnBehalf) RoundMemberCloseAction.PAID_ON_BEHALF else RoundMemberCloseAction.NOT_PAID,
          carryForward = if (draft.paidOnBehalf) true else draft.carryForward,
          amount = if (draft.paidOnBehalf) draft.remaining else null,
        )
      },
      spendRemainingPool = sheet.spendRemainingPool,
    )
    closeRound(sheet.callId, input)
  }

  private fun closeRound(
    callId: String,
    input: CloseCapitalCallInput = CloseCapitalCallInput(),
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(closingRoundId = callId) }
      when (val res = ledgerRepository.closeCapitalCall(projectId, callId, input)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(closingRoundId = null, closeRoundSheet = null) }
          _events.tryEmit(
            ProjectDashboardEvent.ShowMessage(
              UiText.StringResource(R.string.summary_round_closed_success),
            ),
          )
          loadFeed(reset = true)
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(closingRoundId = null) }
          _events.tryEmit(ProjectDashboardEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun decideSubmission(submissionId: String, approve: Boolean) {
    viewModelScope.launch {
      _uiState.update { it.copy(decidingSubmissionId = submissionId) }
      when (val res = ledgerRepository.decideSubmission(projectId, submissionId, approve)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(decidingSubmissionId = null) }
          val msgRes = if (approve) {
            R.string.summary_held_approved_toast
          } else {
            R.string.summary_held_declined_toast
          }
          _events.tryEmit(ProjectDashboardEvent.ShowMessage(UiText.StringResource(msgRes)))
          loadFeed(reset = true)
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(decidingSubmissionId = null) }
          _events.tryEmit(ProjectDashboardEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun retryOutbox(idempotencyKey: String) {
    viewModelScope.launch {
      when (val res = ledgerRepository.retryOutboxEntry(idempotencyKey)) {
        is AppResult.Success -> Unit
        is AppResult.Error -> _events.tryEmit(ProjectDashboardEvent.ShowMessage(res.error.toUiText()))
      }
    }
  }

  private fun discardOutbox(idempotencyKey: String) {
    discardedOutboxKeys += idempotencyKey
    viewModelScope.launch {
      ledgerRepository.discardOutboxEntry(idempotencyKey)
    }
  }

  private data class CombinedDashboardData(
    val currentUserId: String,
    val overview: ProjectOverview?,
    val details: ProjectDetails?,
    val summary: ProjectSummary?,
    val calls: List<CapitalCall>,
    val submissions: List<com.raindropstudio.coshare.domain.model.HeldSubmission>,
    val cachedEntries: List<LedgerEntry> = emptyList(),
    val defaultCurrency: String = "BDT",
  )

  private companion object {
    const val FEED_PAGE_SIZE = 50
    const val ROUND_FEED_PAGE_SIZE = 200
    val GOAL_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
  }
}
