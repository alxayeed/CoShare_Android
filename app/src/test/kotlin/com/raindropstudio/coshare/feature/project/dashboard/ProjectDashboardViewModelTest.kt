package com.raindropstudio.coshare.feature.project.dashboard

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.FeedTimePeriod
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.LedgerFeedPage
import com.raindropstudio.coshare.domain.model.RoundMemberCloseAction
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatReplySummary
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import com.raindropstudio.coshare.feature.ledger.FakeLedgerAuthRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerPreferencesRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerProjectRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerRepo
import com.raindropstudio.coshare.feature.ledger.sampleLedgerEntry
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private object FakeChatRepo : ChatRepository {
  override fun observeChatInbox(): Flow<List<com.raindropstudio.coshare.domain.model.ChatInboxItem>> =
    emptyFlow()
  override suspend fun refreshChatInbox() =
    AppResult.Success(emptyList<com.raindropstudio.coshare.domain.model.ChatInboxItem>())
  override fun observeMessages(projectId: String): Flow<List<ChatMessage>> = emptyFlow()
  override fun observeRealtimeSignals(projectId: String): Flow<Unit> = emptyFlow()
  override suspend fun refreshMessages(projectId: String, afterMessageId: String?, limit: Int) =
    AppResult.Success(emptyList<ChatMessage>())
  override suspend fun sendMessage(
    projectId: String,
    content: String,
    referencedEntryId: String?,
    actorUserId: String,
    actorName: String,
    referencedEntry: ReferencedEntrySummary?,
    photoPath: String?,
    mentionedUserIds: List<String>,
    mentionsAll: Boolean,
    replyToMessageId: String?,
    replyTo: ChatReplySummary?,
    attachmentPath: String?,
    attachmentName: String?,
    attachmentMime: String?,
    attachmentSize: Long?,
  ): AppResult<ChatMessage> = AppResult.Error(AppError.NotFound())
  override suspend fun retryFailedMessage(projectId: String, localMessageId: String): AppResult<ChatMessage> =
    AppResult.Error(AppError.NotFound())
  override suspend fun markMessagesRead(projectId: String, lastReadMessageId: String) = AppResult.Success(Unit)
  override suspend fun markMessagesDelivered(projectId: String, lastDeliveredMessageId: String) =
    AppResult.Success(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectDashboardViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun init_computesSummaryGoalRoundProgressAndFeedPreference() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val projectRepo = FakeLedgerProjectRepo()
    val authRepo = FakeLedgerAuthRepo()
    val prefsRepo = FakeLedgerPreferencesRepo(FeedViewStyle.CARDS)

    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "summary",
      projectRepository = projectRepo,
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = authRepo,
      preferencesRepository = prefsRepo,
    )

    val state = viewModel.uiState.value
    assertEquals(DashboardTab.SUMMARY, state.activeTab)
    assertEquals(FeedViewMode.CARDS, state.feedViewMode)
    assertTrue(state.isOrganizer)
    assertTrue(state.canManageCapitalCalls)
    assertTrue(state.canDistributeProfit)
    assertEquals("53.8", state.myProfitSharePercentLabel)
    assertEquals("40.0", state.goalDisplay?.percentLabel)
    assertEquals(1, state.capitalCalls.size)
    assertEquals(BigDecimal("3500"), state.capitalCalls.first().myRemainingDue)
    assertEquals(1, state.feedEntries.size)
  }

  @Test
  fun feedFiltersAndOfflineFallback_updateStateCleanly() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "feed",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(DashboardTab.FEED, viewModel.uiState.value.activeTab)

    ledgerRepo.feedResult = AppResult.Error(AppError.NetworkUnavailable)
    viewModel.onAction(ProjectDashboardAction.SelectFeedTimePeriod(FeedTimePeriod.ALL_TIME))
    viewModel.onAction(ProjectDashboardAction.SelectFeedEntryType(LedgerEntryType.EXPENSE))

    val state = viewModel.uiState.value
    assertTrue(state.isFeedOfflineFallback)
    assertEquals(FeedTimePeriod.ALL_TIME, state.feedFilter.timePeriod)
    assertEquals(LedgerEntryType.EXPENSE, ledgerRepo.lastFeedFilter?.entryType)
    assertEquals(1, state.feedEntries.size)
  }

  @Test
  fun createAndCloseRound_validatesAndDelegatesToRepository() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "summary",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    viewModel.onAction(ProjectDashboardAction.OpenCreateRoundSheet)
    viewModel.onAction(ProjectDashboardAction.SubmitCreateRound)
    assertNotNull(viewModel.uiState.value.roundTitleError)
    assertNotNull(viewModel.uiState.value.roundAmountError)

    viewModel.onAction(ProjectDashboardAction.UpdateRoundTitle("Monsoon Batch Call"))
    viewModel.onAction(ProjectDashboardAction.UpdateRoundAmount("5000"))
    viewModel.onAction(ProjectDashboardAction.SubmitCreateRound)

    assertNull(viewModel.uiState.value.roundTitleError)
    assertFalse(viewModel.uiState.value.showCreateRoundSheet)
    assertEquals("Monsoon Batch Call", ledgerRepo.lastCapitalCallInput?.title)
    assertEquals(BigDecimal("5000.00"), ledgerRepo.lastCapitalCallInput?.amountPerMember)

    viewModel.onAction(ProjectDashboardAction.CloseRound("cc-1"))
    assertEquals("cc-1", ledgerRepo.closedCallId)
  }

  @Test
  fun screenResumed_skipsInitialResumeThenRefreshesOnSubsequentResumes() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "feed",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(1, ledgerRepo.getEntriesCallCount)

    // Initial ON_RESUME immediately follows init -> must not trigger a duplicate fetch.
    viewModel.onAction(ProjectDashboardAction.ScreenResumed)
    assertEquals(1, ledgerRepo.getEntriesCallCount)

    // Returning from AddEditEntry / EntryDetail re-triggers ON_RESUME on the surviving ViewModel.
    ledgerRepo.feedResult = AppResult.Success(
      LedgerFeedPage(
        entries = listOf(sampleLedgerEntry(id = "e-1"), sampleLedgerEntry(id = "e-2")),
        totalIn = BigDecimal("9000.00"),
        totalOut = BigDecimal("1200.00"),
        hasMore = false,
      ),
    )
    viewModel.onAction(ProjectDashboardAction.ScreenResumed)
    assertEquals(2, ledgerRepo.getEntriesCallCount)
    assertEquals(2, viewModel.uiState.value.feedEntries.size)
  }

  @Test
  fun outboxDrain_refreshesFeedAutomaticallyWhenWorkerCompletes() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val pendingItem = sampleLedgerEntry(id = "outbox:k-1").copy(idempotencyKey = "k-1")
    ledgerRepo.outboxFlow.value = listOf(pendingItem)

    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "feed",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(1, ledgerRepo.getEntriesCallCount)
    assertEquals(1, viewModel.uiState.value.pendingOutboxEntries.size)

    // Simulate OutboxSyncWorker finishing and removing the queued row from Room.
    ledgerRepo.outboxFlow.value = emptyList()
    assertEquals(2, ledgerRepo.getEntriesCallCount)
    assertTrue(viewModel.uiState.value.pendingOutboxEntries.isEmpty())
  }

  @Test
  fun openChat_emitsNavigateToChatEvent_andLegacyChatInitialTabFallsBackToSummary() = runTest {
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "chat",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(DashboardTab.SUMMARY, viewModel.uiState.value.activeTab)

    val events = mutableListOf<ProjectDashboardEvent>()
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }
    viewModel.onAction(ProjectDashboardAction.OpenChat)
    assertEquals(listOf(ProjectDashboardEvent.NavigateToChat("p-1")), events)
    job.cancel()
  }

  @Test
  fun peopleInitialTab_opensPartnersSubTab() = runTest {
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "people",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(DashboardTab.PEOPLE, viewModel.uiState.value.activeTab)
    assertEquals(PeopleTab.PARTNERS, viewModel.uiState.value.peopleTab)
  }

  @Test
  fun switchProject_preservesActiveDashboardAndPeopleTab() = runTest {
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "people",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )
    val events = mutableListOf<ProjectDashboardEvent>()
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }

    viewModel.onAction(ProjectDashboardAction.SelectPeopleTab(PeopleTab.PARTNERS))
    viewModel.onAction(ProjectDashboardAction.SelectTab(DashboardTab.PEOPLE))
    viewModel.onAction(ProjectDashboardAction.SwitchProject("p-2"))

    viewModel.onAction(ProjectDashboardAction.SelectPeopleTab(PeopleTab.COLLECTIONS))
    viewModel.onAction(ProjectDashboardAction.SwitchProject("p-3"))

    viewModel.onAction(ProjectDashboardAction.SelectTab(DashboardTab.FEED))
    viewModel.onAction(ProjectDashboardAction.SwitchProject("p-4"))

    assertEquals(
      listOf(
        ProjectDashboardEvent.NavigateToProject("p-2", initialTab = "people"),
        ProjectDashboardEvent.NavigateToProject("p-3", initialTab = "collections"),
        ProjectDashboardEvent.NavigateToProject("p-4", initialTab = "feed"),
      ),
      events,
    )
    job.cancel()
  }

  @Test
  fun unreadMentionCount_tracksUnreadMentionsAndAllSeparatelyFromTotalUnread() = runTest {
    val messagesFlow = MutableStateFlow(
      listOf(
        ChatMessage(
          id = "m1",
          projectId = "p-1",
          senderId = "u-2",
          senderName = "Rahim Uddin",
          messageType = com.raindropstudio.coshare.domain.model.ChatMessageType.TEXT,
          content = "Plain message",
          createdAt = java.time.Instant.parse("2026-12-06T10:00:00Z"),
        ),
        ChatMessage(
          id = "m2",
          projectId = "p-1",
          senderId = "u-2",
          senderName = "Rahim Uddin",
          messageType = com.raindropstudio.coshare.domain.model.ChatMessageType.TEXT,
          content = "@Tanvir Rahman check this",
          mentionedUserIds = listOf("u-1"),
          createdAt = java.time.Instant.parse("2026-12-06T10:01:00Z"),
        ),
        ChatMessage(
          id = "m3",
          projectId = "p-1",
          senderId = "u-2",
          senderName = "Rahim Uddin",
          messageType = com.raindropstudio.coshare.domain.model.ChatMessageType.TEXT,
          content = "@All meeting at 5",
          mentionsAll = true,
          createdAt = java.time.Instant.parse("2026-12-06T10:02:00Z"),
        ),
      ),
    )
    val chatRepo = object : ChatRepository by FakeChatRepo {
      override fun observeMessages(projectId: String): Flow<List<ChatMessage>> = messagesFlow
    }
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "feed",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      chatRepository = chatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(3, viewModel.uiState.value.unreadChatCount)
    assertEquals(2, viewModel.uiState.value.unreadMentionCount)
  }

  @Test
  fun defaultCurrencyChange_preservesLockedProjectCurrency() = runTest {
    val prefsRepo = FakeLedgerPreferencesRepo()
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "summary",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = prefsRepo,
    )

    assertEquals("BDT", viewModel.uiState.value.currency)
    assertEquals("BDT", viewModel.uiState.value.summary?.currency)

    prefsRepo.setDefaultCurrency("EUR")

    assertEquals("BDT", viewModel.uiState.value.currency)
    assertEquals("BDT", viewModel.uiState.value.summary?.currency)
  }

  @Test
  fun multipleOpenRounds_marksOlderAsPreviousRound_computesSpentAndFiltersFeed() = runTest {
    val olderCall = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-1",
      title = "Round 1",
      createdAt = java.time.Instant.parse("2026-12-01T00:00:00Z"),
    )
    val newerCall = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-2",
      title = "Round 2",
      createdAt = java.time.Instant.parse("2026-12-10T00:00:00Z"),
    )
    val expenseForRound2 = sampleLedgerEntry(id = "e-r2").copy(
      capitalCallId = "cc-2",
      amount = BigDecimal("1800.00"),
    )
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(newerCall, olderCall)
      cachedFeedFlow.value = listOf(expenseForRound2)
      feedResult = AppResult.Success(
        LedgerFeedPage(
          entries = listOf(expenseForRound2),
          totalIn = BigDecimal.ZERO,
          totalOut = BigDecimal("1800.00"),
          hasMore = false,
        ),
      )
    }

    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "summary",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val calls = viewModel.uiState.value.capitalCalls
    assertEquals(2, calls.size)
    val r2 = calls.first { it.call.id == "cc-2" }
    val r1 = calls.first { it.call.id == "cc-1" }
    assertTrue(r1.isPreviousRound)
    assertEquals(1, r1.roundIndex)
    assertFalse(r2.isPreviousRound)
    assertEquals(2, r2.roundIndex)
    assertEquals(BigDecimal("1800.00"), r2.spentAgainstRound)

    viewModel.onAction(ProjectDashboardAction.FilterFeedByRound("cc-2"))
    val stateAfterFilter = viewModel.uiState.value
    assertEquals(DashboardTab.FEED, stateAfterFilter.activeTab)
    assertEquals("cc-2", stateAfterFilter.feedFilter.capitalCallId)
    assertEquals(FeedTimePeriod.ALL_TIME, stateAfterFilter.feedFilter.timePeriod)
  }

  @Test
  fun closeRoundSheet_collectsUnpaidResolutionsAndPoolFlushAndSubmits() = runTest {
    val callWithUnpaid = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-close",
      title = "Round 2",
      unspentVaultAmount = BigDecimal("10600.00"),
      members = listOf(
        com.raindropstudio.coshare.domain.model.CapitalCallMemberDue(
          userId = "u-1",
          fullName = "Al Xayeed",
          avatarUrl = null,
          capitalBefore = BigDecimal("10000.00"),
          due = BigDecimal("5300.00"),
          paid = BigDecimal("5300.00"),
          remaining = BigDecimal.ZERO,
        ),
        com.raindropstudio.coshare.domain.model.CapitalCallMemberDue(
          userId = "u-2",
          fullName = "Abid",
          avatarUrl = null,
          capitalBefore = BigDecimal("7500.00"),
          due = BigDecimal("5300.00"),
          paid = BigDecimal.ZERO,
          remaining = BigDecimal("5300.00"),
        ),
        com.raindropstudio.coshare.domain.model.CapitalCallMemberDue(
          userId = "seat-4",
          fullName = "Partner #4",
          avatarUrl = null,
          capitalBefore = BigDecimal.ZERO,
          due = BigDecimal("5300.00"),
          paid = BigDecimal.ZERO,
          remaining = BigDecimal("5300.00"),
          isPlaceholder = true,
        ),
      ),
    )
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(callWithUnpaid)
    }

    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "summary",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    viewModel.onAction(ProjectDashboardAction.OpenCloseRoundSheet("cc-close"))
    val initialSheet = viewModel.uiState.value.closeRoundSheet
    assertNotNull(initialSheet)
    assertEquals(2, initialSheet!!.memberDrafts.size)
    assertEquals(BigDecimal("10600.00"), initialSheet.unspentVaultAmount)
    assertFalse(initialSheet.spendRemainingPool)

    // Mark Partner #4 paid on behalf, and waive Abid's unpaid share (carryForward = false)
    viewModel.onAction(
      ProjectDashboardAction.SetCloseRoundMemberPaidOnBehalf(
        memberKey = "seat-4",
        paidOnBehalf = true,
      ),
    )
    viewModel.onAction(
      ProjectDashboardAction.SetCloseRoundMemberCarryForward(
        memberKey = "u-2",
        carryForward = false,
      ),
    )
    viewModel.onAction(ProjectDashboardAction.SetCloseRoundSpendRemainingPool(true))
    viewModel.onAction(ProjectDashboardAction.SubmitCloseRound)

    assertEquals("cc-close", ledgerRepo.closedCallId)
    val submitted = ledgerRepo.lastCloseInput
    assertNotNull(submitted)
    assertTrue(submitted!!.spendRemainingPool)
    assertEquals(2, submitted.resolutions.size)
    val abidRes = submitted.resolutions.first { it.memberKey == "u-2" }
    val seat4Res = submitted.resolutions.first { it.memberKey == "seat-4" }
    assertEquals(RoundMemberCloseAction.NOT_PAID, abidRes.action)
    assertFalse(abidRes.carryForward)
    assertEquals(RoundMemberCloseAction.PAID_ON_BEHALF, seat4Res.action)
    assertTrue(seat4Res.isPlaceholder)
    assertEquals(BigDecimal("5300.00"), seat4Res.amount)
    assertNull(viewModel.uiState.value.closeRoundSheet)
  }

  @Test
  fun closedRoundsRemainVisibleAndLocked_cannotBeEditedDeletedOrReclosed() = runTest {
    val closedRound = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-closed",
      title = "Starting Fund",
      status = com.raindropstudio.coshare.domain.model.CapitalCallStatus.CLOSED,
      createdAt = java.time.Instant.parse("2026-12-01T10:00:00Z"),
    )
    val openRound = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-open",
      title = "Round 2",
      status = com.raindropstudio.coshare.domain.model.CapitalCallStatus.OPEN,
      createdAt = java.time.Instant.parse("2026-12-10T10:00:00Z"),
    )
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(closedRound, openRound)
    }

    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "summary",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = ledgerRepo,
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val calls = viewModel.uiState.value.capitalCalls
    assertEquals(2, calls.size)
    assertEquals("cc-open", calls[0].call.id)
    assertEquals("cc-closed", calls[1].call.id)
    assertEquals(1, calls[1].roundIndex)
    assertEquals(2, calls[0].roundIndex)

    viewModel.onAction(ProjectDashboardAction.OpenCloseRoundSheet("cc-closed"))
    assertNull(viewModel.uiState.value.closeRoundSheet)

    viewModel.onAction(ProjectDashboardAction.StartEditRound("cc-closed"))
    assertFalse(viewModel.uiState.value.showCreateRoundSheet)

    viewModel.onAction(ProjectDashboardAction.RequestDeleteRound("cc-closed"))
    assertNull(viewModel.uiState.value.deleteRoundConfirmId)
  }

  @Test
  fun resetFeedFilters_clearsSearchAndFilterState() = runTest {
    val viewModel = ProjectDashboardViewModel(
      projectId = "p-1",
      initialTab = "feed",
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      chatRepository = FakeChatRepo,
      authRepository = FakeLedgerAuthRepo(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertFalse(viewModel.uiState.value.hasActiveFeedFilter)

    viewModel.onAction(ProjectDashboardAction.UpdateFeedSearchQuery("diesel"))
    viewModel.onAction(ProjectDashboardAction.SelectFeedTimePeriod(FeedTimePeriod.THIS_MONTH))
    viewModel.onAction(ProjectDashboardAction.SelectFeedPartner("u-2"))
    viewModel.onAction(ProjectDashboardAction.ShowCancelledEntries(true))

    assertTrue(viewModel.uiState.value.hasActiveFeedFilter)

    viewModel.onAction(ProjectDashboardAction.ResetFeedFilters)

    val state = viewModel.uiState.value
    assertFalse(state.hasActiveFeedFilter)
    assertEquals("", state.feedSearchQuery)
    assertEquals(FeedTimePeriod.ALL_TIME, state.feedFilter.timePeriod)
    assertNull(state.feedFilter.memberUserId)
    assertTrue(state.feedFilter.includeVoided)
  }
}
