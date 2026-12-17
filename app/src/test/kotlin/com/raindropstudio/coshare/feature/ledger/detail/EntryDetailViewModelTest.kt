package com.raindropstudio.coshare.feature.ledger.detail

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import com.raindropstudio.coshare.feature.ledger.FakeLedgerAuthRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerPreferencesRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerProjectRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerRepo
import com.raindropstudio.coshare.feature.ledger.sampleLedgerEntry
import com.raindropstudio.coshare.feature.ledger.sampleProjectDetails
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EntryDetailViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()
  private val checkPermission = CheckPermissionUseCase()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun loadDetail_resolvesSignedPhotoUrlAndPermissions() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val projectRepo = FakeLedgerProjectRepo()
    val viewModel = EntryDetailViewModel(
      projectId = "p-1",
      entryId = "e-1",
      ledgerRepository = ledgerRepo,
      projectRepository = projectRepo,
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertTrue(state.canEditOrReverse)
    assertEquals("https://signed.local/receipt.jpg", state.signedPhotoUrl)
    assertEquals(2, state.detail?.lines?.size)
  }

  @Test
  fun loadDetail_disallowsReverseForVoidedOrUnpermittedEntry() = runTest {
    val ledgerRepo = FakeLedgerRepo().apply {
      entryDetailResult = AppResult.Success(
        LedgerEntryDetail(
          entry = sampleLedgerEntry(createdBy = "u-2", isVoided = false),
          lines = emptyList(),
        ),
      )
    }
    val projectRepo = FakeLedgerProjectRepo(
      details = sampleProjectDetails(
        myUserId = "u-1",
        isOrganizer = false,
        permissions = setOf(ProjectPermissionKey.ENTRY_REVERSE_OWN),
      ),
    )

    val viewModel = EntryDetailViewModel(
      projectId = "p-1",
      entryId = "e-1",
      ledgerRepository = ledgerRepo,
      projectRepository = projectRepo,
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertFalse(viewModel.uiState.value.canEditOrReverse)
  }

  @Test
  fun confirmReverse_validatesReasonAndEmitsNavigateBack() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = EntryDetailViewModel(
      projectId = "p-1",
      entryId = "e-1",
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    viewModel.onAction(EntryDetailAction.ToggleReverseForm(true))
    viewModel.onAction(EntryDetailAction.ConfirmReverse)
    assertNotNull(viewModel.uiState.value.reverseReasonError)

    val events = mutableListOf<EntryDetailEvent>()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }

    viewModel.onAction(EntryDetailAction.UpdateReverseReason("Wrong amount entered"))
    viewModel.onAction(EntryDetailAction.ConfirmReverse)

    assertEquals("Wrong amount entered", ledgerRepo.lastReverseReason)
    assertTrue(events.any { it is EntryDetailEvent.NavigateBackAfterReverse })
    collectJob.cancel()
  }

  @Test
  fun discussInChat_emitsNavigateToChatWithProjectAndEntryId() = runTest {
    val viewModel = EntryDetailViewModel(
      projectId = "p-1",
      entryId = "e-1",
      ledgerRepository = FakeLedgerRepo(),
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val events = mutableListOf<EntryDetailEvent>()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }

    viewModel.onAction(EntryDetailAction.DiscussInChat)

    assertEquals(listOf(EntryDetailEvent.NavigateToChat("p-1", "e-1")), events)
    collectJob.cancel()
  }

  @Test
  fun loadDetail_resolvesLinkedRoundIndexAndTitle() = runTest {
    val olderCall = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-1",
      title = "Seed & Land Prep",
      createdAt = java.time.Instant.parse("2026-12-01T00:00:00Z"),
    )
    val newerCall = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-2",
      title = "Feed & Fertilizer Call",
      createdAt = java.time.Instant.parse("2026-12-10T00:00:00Z"),
    )
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(newerCall, olderCall)
      entryDetailResult = AppResult.Success(
        LedgerEntryDetail(
          entry = sampleLedgerEntry(id = "e-1").copy(capitalCallId = "cc-2"),
          lines = emptyList(),
        ),
      )
    }

    val viewModel = EntryDetailViewModel(
      projectId = "p-1",
      entryId = "e-1",
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(2, viewModel.uiState.value.linkedRoundIndex)
    assertEquals("Feed & Fertilizer Call", viewModel.uiState.value.linkedRoundTitle)
  }
}
