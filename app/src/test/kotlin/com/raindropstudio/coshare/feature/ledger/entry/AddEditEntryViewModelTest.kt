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
}
