package com.raindropstudio.coshare.feature.ledger.entry

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.PostEntryResult
import com.raindropstudio.coshare.domain.model.RecordMoneyAction
import com.raindropstudio.coshare.domain.usecase.PreviewCapitalSettlementUseCase
import com.raindropstudio.coshare.domain.usecase.ValidateEntryInputUseCase
import com.raindropstudio.coshare.feature.ledger.FakeLedgerAuthRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerPreferencesRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerProjectRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerRepo
import com.raindropstudio.coshare.feature.ledger.FakeTestReceiptStorage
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditEntryViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()
  private val validateUseCase = ValidateEntryInputUseCase()
  private val previewSettlementUseCase = PreviewCapitalSettlementUseCase()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun createMode_autoLinksOpenRoundAndComputesSettlementPreview() = runTest {
    val ledgerRepo = FakeLedgerRepo().apply {
      createEntryResult = AppResult.Success(PostEntryResult.QueuedOffline("idem-1"))
    }
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "deposit",
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(RecordMoneyAction.PUT_MONEY_IN, viewModel.uiState.value.selectedAction)
    assertEquals("cc-1", viewModel.uiState.value.openCapitalCall?.id)
    assertTrue(viewModel.uiState.value.linkOpenCapitalCall)

    viewModel.onAction(AddEditEntryAction.Submit)
    assertNotNull(viewModel.uiState.value.amountError)
    assertNotNull(viewModel.uiState.value.descriptionError)

    viewModel.onAction(AddEditEntryAction.SelectRecordAction(RecordMoneyAction.PARTNER_PAID_ME))
    viewModel.onAction(AddEditEntryAction.UpdateAmount("1500"))
    viewModel.onAction(AddEditEntryAction.SelectTargetPartner("u-2"))

    val preview = viewModel.uiState.value.settlementPreview
    assertNotNull(preview)
    assertEquals(BigDecimal("0.00"), preview?.receiverGapAfter?.setScale(2))
    assertEquals(BigDecimal("0.00"), preview?.payerGapAfter?.setScale(2))

    val events = mutableListOf<AddEditEntryEvent>()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }

    viewModel.onAction(AddEditEntryAction.UpdateDescription("Settled capital balance"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(LedgerEntryType.CAPITAL_SETTLEMENT, ledgerRepo.lastCreateInput?.entryType)
    assertEquals("u-2", ledgerRepo.lastCreateInput?.targetMemberId)
    assertTrue(events.any { it is AddEditEntryEvent.ShowMessage })
    assertTrue(events.any { it is AddEditEntryEvent.NavigateBackAfterSave })
    collectJob.cancel()
  }

  @Test
  fun editMode_prepopulatesAndSubmitsCorrection() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = "e-1",
      initialEntryType = null,
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val state = viewModel.uiState.value
    assertEquals("1200", state.amountInput)
    assertEquals("Urea Fertilizer", state.descriptionInput)
    assertEquals(RecordMoneyAction.PAID_FOR_PROJECT, state.selectedAction)
    assertEquals(CustodyType.PERSONAL, state.selectedCustody)
    assertEquals("https://signed.local/receipt.jpg", state.existingSignedPhotoUrl)

    val events = mutableListOf<AddEditEntryEvent>()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }

    viewModel.onAction(AddEditEntryAction.UpdateAmount("1350"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(BigDecimal("1350.00"), ledgerRepo.lastEditInput?.amount)
    assertEquals(LedgerEntryType.EXPENSE, ledgerRepo.lastEditInput?.entryType)
    assertTrue(events.contains(AddEditEntryEvent.NavigateToEditedEntry("p-1", "e-new")))
    collectJob.cancel()
  }

  @Test
  fun createMode_prefillsAmountFromPayDue_andIgnoresNonNumericText() = runTest {
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "deposit",
      initialAmount = "8000.50",
      ledgerRepository = FakeLedgerRepo(),
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )
    assertEquals("8000.50", viewModel.uiState.value.amountInput)

    val noisy = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "deposit",
      initialAmount = "৳ 1,200",
      ledgerRepository = FakeLedgerRepo(),
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )
    assertEquals("1200", noisy.uiState.value.amountInput)
  }

  @Test
  fun payDueMode_onPreviousRound_defaultsToExpensePersonal_andLinksTargetRound() = runTest {
    val olderCall = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-1",
      title = "Initial Seed Call",
      createdAt = java.time.Instant.parse("2026-12-01T00:00:00Z"),
    )
    val newerCall = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      id = "cc-2",
      title = "Feed & Fertilizer Call",
      createdAt = java.time.Instant.parse("2026-12-10T00:00:00Z"),
    )
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(newerCall, olderCall)
    }

    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "expense",
      initialAmount = "3500",
      initialRoundId = "cc-1",
      payDueMode = true,
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val state = viewModel.uiState.value
    assertTrue(state.payDueMode)
    assertEquals(RecordMoneyAction.PAID_FOR_PROJECT, state.selectedAction)
    assertEquals(CustodyType.PERSONAL, state.selectedCustody)
    assertEquals("cc-1", state.openCapitalCall?.id)
    assertEquals(1, state.openRoundIndex)
    assertTrue(state.linkOpenCapitalCall)

    viewModel.onAction(AddEditEntryAction.UpdateDescription("Paid seed supplier earlier"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(LedgerEntryType.EXPENSE, ledgerRepo.lastCreateInput?.entryType)
    assertEquals(CustodyType.PERSONAL, ledgerRepo.lastCreateInput?.custody)
    assertEquals("cc-1", ledgerRepo.lastCreateInput?.capitalCallId)
  }

  @Test
  fun runningRound_expenseFromVaultOrHeldCash_autoLinksToNewestRunningRound() = runTest {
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
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(newerCall, olderCall)
    }

    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "expense",
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    // Default custody for Spend is PERSONAL (Own pocket) -> links to oldest owed round (cc-1).
    assertEquals(CustodyType.PERSONAL, viewModel.uiState.value.selectedCustody)
    assertEquals("cc-1", viewModel.uiState.value.openCapitalCall?.id)
    assertEquals(1, viewModel.uiState.value.openRoundIndex)

    viewModel.onAction(AddEditEntryAction.UpdateAmount("2500"))
    viewModel.onAction(AddEditEntryAction.UpdateDescription("Bought fish feed from pocket"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(LedgerEntryType.EXPENSE, ledgerRepo.lastCreateInput?.entryType)
    assertEquals(CustodyType.PERSONAL, ledgerRepo.lastCreateInput?.custody)
    assertEquals("cc-1", ledgerRepo.lastCreateInput?.capitalCallId)

    // Switching to VAULT (Project Cash) links to the newest currently running round (cc-2),
    // and manual SelectRound overrides.
    viewModel.onAction(AddEditEntryAction.SelectCustody(CustodyType.VAULT))
    assertEquals("cc-2", viewModel.uiState.value.openCapitalCall?.id)

    viewModel.onAction(AddEditEntryAction.SelectRound("cc-1"))
    assertEquals("cc-1", viewModel.uiState.value.openCapitalCall?.id)
    viewModel.onAction(AddEditEntryAction.Submit)
    assertEquals("cc-1", ledgerRepo.lastCreateInput?.capitalCallId)

    // Skipping unlink clears capitalCallId.
    viewModel.onAction(AddEditEntryAction.ToggleLinkCapitalCall(false))
    viewModel.onAction(AddEditEntryAction.Submit)
    assertEquals(null, ledgerRepo.lastCreateInput?.capitalCallId)
  }

  @Test
  fun createMode_defaultsToSpendActionWhenInitialTypeIsNull() = runTest {
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = null,
      ledgerRepository = FakeLedgerRepo(),
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(RecordMoneyAction.PAID_FOR_PROJECT, viewModel.uiState.value.selectedAction)
  }

  @Test
  fun payDueMode_locksRoundSelectionAndLockedTargetAgainstMutation() = runTest {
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
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(olderCall, newerCall)
    }

    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "deposit",
      initialAmount = "3500",
      initialRoundId = "cc-1",
      initialTargetKey = "u-other",
      lockTarget = true,
      payDueMode = true,
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    viewModel.onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.ROUND))
    assertEquals(null, viewModel.uiState.value.activeSheet)

    viewModel.onAction(AddEditEntryAction.ToggleLinkCapitalCall(false))
    assertTrue(viewModel.uiState.value.linkOpenCapitalCall)

    viewModel.onAction(AddEditEntryAction.SelectRound("cc-2"))
    assertEquals("cc-1", viewModel.uiState.value.openCapitalCall?.id)

    viewModel.onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.ENTRY_TARGET))
    assertEquals(null, viewModel.uiState.value.activeSheet)
    assertEquals("u-other", viewModel.uiState.value.selectedEntryTargetKey)
  }

  @Test
  fun onBehalf_depositForActiveMember_setsTargetMemberIdAndUpdatesRoundDue() = runTest {
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "deposit",
      ledgerRepository = ledgerRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertTrue(viewModel.uiState.value.canRecordForOthers)
    assertTrue(viewModel.uiState.value.showEntryTargetPicker)
    // Default is self (u-1) whose due in sampleOpenCapitalCall is 3500.
    assertEquals(null, viewModel.uiState.value.selectedEntryTargetKey)
    assertEquals(BigDecimal("3500"), viewModel.uiState.value.openRoundMyRemainingDue)

    viewModel.onAction(AddEditEntryAction.SelectEntryTarget("u-2"))
    assertEquals("u-2", viewModel.uiState.value.selectedEntryTargetKey)
    assertEquals(BigDecimal("4000"), viewModel.uiState.value.openRoundMyRemainingDue)

    viewModel.onAction(AddEditEntryAction.UpdateAmount("2000"))
    viewModel.onAction(AddEditEntryAction.UpdateDescription("Rahim deposit collected"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(LedgerEntryType.CAPITAL_DEPOSIT, ledgerRepo.lastCreateInput?.entryType)
    assertEquals("u-2", ledgerRepo.lastCreateInput?.targetMemberId)
    assertEquals(null, ledgerRepo.lastCreateInput?.placeholderSeatId)
  }

  @Test
  fun onBehalf_splitPersonalExpenseForActiveMemberAndPlaceholderSeat_setsProperTargetFields() = runTest {
    val seat = com.raindropstudio.coshare.domain.model.UnclaimedPlaceholderSeat(
      id = "seat-uuid-3",
      seatNumber = 3,
      label = "Partner #3",
      capital = BigDecimal("1000"),
      waivedAmount = BigDecimal.ZERO,
    )
    val projectRepo = FakeLedgerProjectRepo(
      details = com.raindropstudio.coshare.feature.ledger.sampleProjectDetails().copy(
        partnerCount = 3,
        unclaimedSeats = listOf(seat),
      ),
    )
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "expense",
      ledgerRepository = ledgerRepo,
      projectRepository = projectRepo,
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    // Split expense 1: for active partner u-2
    viewModel.onAction(AddEditEntryAction.SelectEntryTarget("u-2"))
    viewModel.onAction(AddEditEntryAction.UpdateAmount("500"))
    viewModel.onAction(AddEditEntryAction.UpdateDescription("Transport"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(LedgerEntryType.EXPENSE, ledgerRepo.lastCreateInput?.entryType)
    assertEquals(CustodyType.PERSONAL, ledgerRepo.lastCreateInput?.custody)
    assertEquals("u-2", ledgerRepo.lastCreateInput?.targetMemberId)
    assertEquals(null, ledgerRepo.lastCreateInput?.placeholderSeatId)

    // Split expense 2: for unjoined placeholder seat
    viewModel.onAction(AddEditEntryAction.SelectEntryTarget("seat-uuid-3"))
    viewModel.onAction(AddEditEntryAction.UpdateAmount("1000"))
    viewModel.onAction(AddEditEntryAction.UpdateDescription("Seeds"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(LedgerEntryType.EXPENSE, ledgerRepo.lastCreateInput?.entryType)
    assertEquals(CustodyType.PERSONAL, ledgerRepo.lastCreateInput?.custody)
    assertEquals(null, ledgerRepo.lastCreateInput?.targetMemberId)
    assertEquals("seat-uuid-3", ledgerRepo.lastCreateInput?.placeholderSeatId)
  }

  @Test
  fun onBehalf_switchingCustodyToHeldCashResetsPlaceholder_andVaultHidesPickerAndClearsTarget() = runTest {
    val seat = com.raindropstudio.coshare.domain.model.UnclaimedPlaceholderSeat(
      id = "seat-uuid-3",
      seatNumber = 3,
      label = "Partner #3",
      capital = BigDecimal.ZERO,
      waivedAmount = BigDecimal.ZERO,
    )
    val projectRepo = FakeLedgerProjectRepo(
      details = com.raindropstudio.coshare.feature.ledger.sampleProjectDetails().copy(
        partnerCount = 3,
        unclaimedSeats = listOf(seat),
      ),
    )
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "expense",
      ledgerRepository = ledgerRepo,
      projectRepository = projectRepo,
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    viewModel.onAction(AddEditEntryAction.SelectEntryTarget("seat-uuid-3"))
    assertEquals("seat-uuid-3", viewModel.uiState.value.selectedEntryTargetKey)

    // Switching to HELD_CASH hides placeholder seats and resets placeholder selection back to self.
    viewModel.onAction(AddEditEntryAction.SelectCustody(CustodyType.HELD_CASH))
    assertEquals(null, viewModel.uiState.value.selectedEntryTargetKey)
    assertTrue(viewModel.uiState.value.entryTargetOptionsForCurrentAction().none { it.isPlaceholder })
    assertTrue(viewModel.uiState.value.showEntryTargetPicker)

    // Active partner is still selectable for HELD_CASH.
    viewModel.onAction(AddEditEntryAction.SelectEntryTarget("u-2"))
    viewModel.onAction(AddEditEntryAction.UpdateAmount("300"))
    viewModel.onAction(AddEditEntryAction.UpdateDescription("Paid from sales cash"))
    viewModel.onAction(AddEditEntryAction.Submit)
    assertEquals("u-2", ledgerRepo.lastCreateInput?.targetMemberId)
    assertEquals(null, ledgerRepo.lastCreateInput?.placeholderSeatId)

    // Switching to VAULT hides picker and submits with no target or placeholder seat.
    viewModel.onAction(AddEditEntryAction.SelectCustody(CustodyType.VAULT))
    assertTrue(!viewModel.uiState.value.showEntryTargetPicker)
    assertTrue(viewModel.uiState.value.entryTargetOptionsForCurrentAction().isEmpty())
    viewModel.onAction(AddEditEntryAction.Submit)
    assertEquals(null, ledgerRepo.lastCreateInput?.targetMemberId)
    assertEquals(null, ledgerRepo.lastCreateInput?.placeholderSeatId)
  }

  @Test
  fun withoutEntryReverseAny_disablesOnBehalfPickerAndIgnoresSelectedTarget() = runTest {
    val projectRepo = FakeLedgerProjectRepo(
      details = com.raindropstudio.coshare.feature.ledger.sampleProjectDetails(
        isOrganizer = false,
        permissions = setOf(
          com.raindropstudio.coshare.domain.model.ProjectPermissionKey.ENTRY_CREATE_PERSONAL,
          com.raindropstudio.coshare.domain.model.ProjectPermissionKey.ENTRY_REVERSE_OWN,
          com.raindropstudio.coshare.domain.model.ProjectPermissionKey.SUMMARY_VIEW,
          com.raindropstudio.coshare.domain.model.ProjectPermissionKey.LEDGER_VIEW,
        ),
      ),
    )
    val ledgerRepo = FakeLedgerRepo()
    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "deposit",
      ledgerRepository = ledgerRepo,
      projectRepository = projectRepo,
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertTrue(!viewModel.uiState.value.canRecordForOthers)
    assertTrue(!viewModel.uiState.value.showEntryTargetPicker)

    viewModel.onAction(AddEditEntryAction.SelectEntryTarget("u-2"))
    viewModel.onAction(AddEditEntryAction.UpdateAmount("500"))
    viewModel.onAction(AddEditEntryAction.UpdateDescription("Own deposit"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(null, ledgerRepo.lastCreateInput?.targetMemberId)
    assertEquals(null, ledgerRepo.lastCreateInput?.placeholderSeatId)
  }

  @Test
  fun onBehalf_deduplicatesPlaceholderSeatsAcrossDetailsRoundsAndPartnerCount() = runTest {
    val materializedSeat3 = com.raindropstudio.coshare.domain.model.UnclaimedPlaceholderSeat(
      id = "seat-uuid-3",
      seatNumber = 3,
      label = "Partner #3",
      capital = BigDecimal("500"),
      waivedAmount = BigDecimal.ZERO,
    )
    val callWithVirtualSeats = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().copy(
      members = com.raindropstudio.coshare.feature.ledger.sampleOpenCapitalCall().members + listOf(
        // Duplicate of seat 3 (virtual key) -> should be ignored in favor of seat-uuid-3
        com.raindropstudio.coshare.domain.model.CapitalCallMemberDue(
          userId = "seat-3",
          fullName = "Partner #3",
          avatarUrl = null,
          capitalBefore = BigDecimal.ZERO,
          due = BigDecimal("5000"),
          paid = BigDecimal.ZERO,
          remaining = BigDecimal("5000"),
          isPlaceholder = true,
        ),
        // Virtual seat 4 from round -> should be included
        com.raindropstudio.coshare.domain.model.CapitalCallMemberDue(
          userId = "seat-4",
          fullName = "Partner #4",
          avatarUrl = null,
          capitalBefore = BigDecimal.ZERO,
          due = BigDecimal("5000"),
          paid = BigDecimal.ZERO,
          remaining = BigDecimal("5000"),
          isPlaceholder = true,
        ),
      ),
    )
    val ledgerRepo = FakeLedgerRepo().apply {
      callsFlow.value = listOf(callWithVirtualSeats)
    }
    val projectRepo = FakeLedgerProjectRepo(
      details = com.raindropstudio.coshare.feature.ledger.sampleProjectDetails().copy(
        partnerCount = 5, // Adds virtual seat-5 fallback
        unclaimedSeats = listOf(materializedSeat3),
      ),
    )

    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = null,
      initialEntryType = "deposit",
      ledgerRepository = ledgerRepo,
      projectRepository = projectRepo,
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val keys = viewModel.uiState.value.entryTargetOptions.map { it.key }
    assertEquals(listOf("u-1", "u-2", "seat-uuid-3", "seat-4", "seat-5"), keys)
  }

  @Test
  fun editMode_restoresPlaceholderSeatOnDepositAndPersonalExpense() = runTest {
    val seatEntry = com.raindropstudio.coshare.feature.ledger.sampleLedgerEntry(
      id = "e-seat",
      createdBy = "u-1",
    ).copy(
      entryType = LedgerEntryType.EXPENSE,
      custody = CustodyType.PERSONAL,
      attributedMemberId = null,
      attributedMemberName = "Partner #3",
      attributedPlaceholderSeatId = "seat-uuid-3",
    )
    val ledgerRepo = FakeLedgerRepo().apply {
      entryDetailResult = AppResult.Success(
        com.raindropstudio.coshare.domain.model.LedgerEntryDetail(
          entry = seatEntry,
          lines = emptyList(),
        ),
      )
    }
    val seat = com.raindropstudio.coshare.domain.model.UnclaimedPlaceholderSeat(
      id = "seat-uuid-3",
      seatNumber = 3,
      label = "Partner #3",
      capital = BigDecimal("1200"),
      waivedAmount = BigDecimal.ZERO,
    )
    val projectRepo = FakeLedgerProjectRepo(
      details = com.raindropstudio.coshare.feature.ledger.sampleProjectDetails().copy(
        partnerCount = 3,
        unclaimedSeats = listOf(seat),
      ),
    )

    val viewModel = AddEditEntryViewModel(
      projectId = "p-1",
      entryId = "e-seat",
      initialEntryType = null,
      ledgerRepository = ledgerRepo,
      projectRepository = projectRepo,
      authRepository = FakeLedgerAuthRepo(),
      validateEntryInputUseCase = validateUseCase,
      previewCapitalSettlementUseCase = previewSettlementUseCase,
      receiptFileStorage = FakeTestReceiptStorage(),
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals("seat-uuid-3", viewModel.uiState.value.selectedEntryTargetKey)
    assertEquals("Partner #3", viewModel.uiState.value.selectedEntryTarget?.label)

    viewModel.onAction(AddEditEntryAction.UpdateAmount("1500"))
    viewModel.onAction(AddEditEntryAction.Submit)

    assertEquals(null, ledgerRepo.lastEditInput?.targetMemberId)
    assertEquals("seat-uuid-3", ledgerRepo.lastEditInput?.placeholderSeatId)
  }
}
