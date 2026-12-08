package com.raindropstudio.coshare.feature.project.dashboard

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.FeedTimePeriod
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.LedgerFeedPage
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
    assertEquals(1, state.openCapitalCalls.size)
    assertEquals(BigDecimal("3500"), state.openCapitalCalls.first().myRemainingDue)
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
}
