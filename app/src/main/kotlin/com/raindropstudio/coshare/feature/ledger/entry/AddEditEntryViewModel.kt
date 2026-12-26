package com.raindropstudio.coshare.feature.ledger.entry

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.CreateLedgerEntryInput
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.EntryValidationError
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.PostEntryResult
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.domain.model.RecordMoneyAction
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.domain.usecase.PreviewCapitalSettlementUseCase
import com.raindropstudio.coshare.domain.usecase.ValidateEntryInputUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = AddEditEntryViewModel.Factory::class)
class AddEditEntryViewModel @AssistedInject constructor(
  @Assisted("projectId") private val projectId: String,
  @Assisted("entryId") private val entryId: String?,
  @Assisted("initialEntryType") initialEntryType: String?,
  @Assisted("initialAmount") initialAmount: String? = null,
  @Assisted("initialRoundId") private val initialRoundId: String? = null,
  @Assisted("initialTargetKey") initialTargetKey: String? = null,
  @Assisted("lockTarget") private val lockTarget: Boolean = false,
  @Assisted("payDueMode") private val payDueMode: Boolean = false,
  private val ledgerRepository: LedgerRepository,
  private val projectRepository: ProjectRepository,
  private val authRepository: AuthRepository,
  private val validateEntryInputUseCase: ValidateEntryInputUseCase,
  private val previewCapitalSettlementUseCase: PreviewCapitalSettlementUseCase,
  private val receiptFileStorage: ReceiptFileStorage,
  private val preferencesRepository: PreferencesRepository,
  private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

  @AssistedFactory
  interface Factory {
    fun create(
      @Assisted("projectId") projectId: String,
      @Assisted("entryId") entryId: String?,
      @Assisted("initialEntryType") initialEntryType: String?,
      @Assisted("initialAmount") initialAmount: String?,
      @Assisted("initialRoundId") initialRoundId: String?,
      @Assisted("initialTargetKey") initialTargetKey: String?,
      @Assisted("lockTarget") lockTarget: Boolean,
      @Assisted("payDueMode") payDueMode: Boolean,
    ): AddEditEntryViewModel
  }

  private val initialSelectedAction = RecordMoneyAction.fromInitialType(initialEntryType)
  private val initialSelectedCustody = if (initialSelectedAction == RecordMoneyAction.PAID_FOR_PROJECT) {
    CustodyType.PERSONAL
  } else {
    CustodyType.VAULT
  }

  private val _uiState = MutableStateFlow(
    AddEditEntryUiState(
      projectId = projectId,
      entryId = entryId,
      isLoadingInitial = entryId != null,
      selectedAction = initialSelectedAction,
      selectedCustody = initialSelectedCustody,
      payDueMode = payDueMode,
      lockEntryTarget = lockTarget,
      selectedEntryTargetKey = initialTargetKey?.takeIf { it.isNotBlank() },
      amountInput = initialAmount?.let(::sanitizeDecimal).orEmpty(),
    ),
  )
  val uiState: StateFlow<AddEditEntryUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<AddEditEntryEvent>(extraBufferCapacity = 12)
  val events: SharedFlow<AddEditEntryEvent> = _events.asSharedFlow()

  private var latestSummary: ProjectSummary? = null
  private var manualRoundId: String? = null
  private var allOrderedRoundOptions: List<OpenRoundOption> = emptyList()

  init {
    observeProjectMetadata()
    if (entryId != null) {
      loadExistingEntry(entryId)
    } else {
      restoreDraft()
    }
    refreshMetadataIfNeeded()
  }

  /** Keeps a half-typed new entry across process death; edits load from the server instead. */
  private fun restoreDraft() {
    val amount = savedStateHandle.get<String>(KEY_DRAFT_AMOUNT).orEmpty()
    val description = savedStateHandle.get<String>(KEY_DRAFT_DESCRIPTION).orEmpty()
    if (amount.isNotEmpty() || description.isNotEmpty()) {
      _uiState.update { it.copy(amountInput = amount, descriptionInput = description) }
    }
    viewModelScope.launch {
      _uiState.collect { state ->
        savedStateHandle[KEY_DRAFT_AMOUNT] = state.amountInput
        savedStateHandle[KEY_DRAFT_DESCRIPTION] = state.descriptionInput
      }
    }
  }

  fun onAction(action: AddEditEntryAction) {
    when (action) {
      is AddEditEntryAction.UpdateAmount -> {
        _uiState.update { state ->
          val clean = sanitizeDecimal(
            raw = action.value,
            maxDecimals = com.raindropstudio.coshare.domain.model.CurrencyCatalog.decimalDigitsFor(state.currency),
          )
          val updated = state.copy(amountInput = clean, amountError = null)
          updated.copy(settlementPreview = computeSettlementPreview(updated))
        }
      }
      is AddEditEntryAction.AddQuickAmount -> {
        val current = MoneyFormatter.parseOrNull(_uiState.value.amountInput) ?: BigDecimal.ZERO
        val next = (current + action.delta).stripTrailingZeros().toPlainString()
        _uiState.update { state ->
          val updated = state.copy(amountInput = next, amountError = null)
          updated.copy(settlementPreview = computeSettlementPreview(updated))
        }
      }
      is AddEditEntryAction.OpenSheet -> {
        _uiState.update { state ->
          val blockedByLock = (action.sheet == AddEditEntrySheet.ENTRY_TARGET && state.lockEntryTarget) ||
            (action.sheet == AddEditEntrySheet.ROUND && state.payDueMode)
          if (blockedByLock) {
            state
          } else {
            state.copy(activeSheet = action.sheet)
          }
        }
      }
      is AddEditEntryAction.SelectRecordAction -> {
        val defaultCustody = if (action.action == RecordMoneyAction.PAID_FOR_PROJECT) {
          CustodyType.PERSONAL
        } else {
          CustodyType.VAULT
        }
        _uiState.update { state ->
          val keepTarget = action.action == RecordMoneyAction.PUT_MONEY_IN ||
            action.action == RecordMoneyAction.PAID_FOR_PROJECT
          val updated = state.copy(
            selectedAction = action.action,
            selectedCustody = defaultCustody,
            selectedEntryTargetKey = if (keepTarget) state.selectedEntryTargetKey else null,
            partnerError = null,
            activeSheet = null,
          )
          applyResolvedRound(updated).let { resolved ->
            resolved.copy(settlementPreview = computeSettlementPreview(resolved))
          }
        }
      }
      is AddEditEntryAction.SelectCustody -> {
        _uiState.update { state ->
          val currentTarget = state.selectedEntryTarget
          val shouldResetTarget = !state.lockEntryTarget &&
            action.custody == CustodyType.HELD_CASH &&
            currentTarget?.isPlaceholder == true
          val updated = state.copy(
            selectedCustody = action.custody,
            selectedEntryTargetKey = if (shouldResetTarget) null else state.selectedEntryTargetKey,
            activeSheet = null,
          )
          applyResolvedRound(updated)
        }
      }
      is AddEditEntryAction.SelectRepayMode -> {
        _uiState.update { it.copy(selectedRepayMode = action.entryType, activeSheet = null) }
      }
      is AddEditEntryAction.ToggleLinkCapitalCall -> {
        _uiState.update { state ->
          if (state.payDueMode) state else state.copy(linkOpenCapitalCall = action.link)
        }
      }
      is AddEditEntryAction.SelectRound -> {
        if (_uiState.value.payDueMode) return
        manualRoundId = action.callId
        _uiState.update { state ->
          val updated = state.copy(linkOpenCapitalCall = true, activeSheet = null)
          applyResolvedRound(updated)
        }
      }
      is AddEditEntryAction.SelectEntryTarget -> {
        _uiState.update { state ->
          if (state.lockEntryTarget) return@update state
          val normalizedKey = action.key.takeIf { it.isNotBlank() && it != state.currentUserId }
          val updated = state.copy(
            selectedEntryTargetKey = normalizedKey,
            activeSheet = null,
          )
          applyResolvedRound(updated)
        }
      }
      is AddEditEntryAction.SelectTargetPartner -> {
        _uiState.update { state ->
          val updated = state.copy(
            selectedTargetPartnerId = action.userId,
            partnerError = null,
            activeSheet = null,
          )
          updated.copy(settlementPreview = computeSettlementPreview(updated))
        }
      }
      is AddEditEntryAction.SelectDate -> {
        _uiState.update { it.copy(occurredOn = action.date, activeSheet = null) }
      }
      is AddEditEntryAction.UpdateDescription -> {
        _uiState.update { it.copy(descriptionInput = action.value, descriptionError = null) }
      }
      AddEditEntryAction.RequestPickCamera -> {
        _uiState.update { it.copy(activeSheet = null) }
        _events.tryEmit(AddEditEntryEvent.LaunchCamera)
      }
      AddEditEntryAction.RequestPickGallery -> {
        _uiState.update { it.copy(activeSheet = null) }
        _events.tryEmit(AddEditEntryEvent.LaunchGallery)
      }
      is AddEditEntryAction.PhotoAttached -> {
        val oldPath = _uiState.value.localPhotoPath
        if (oldPath != null && oldPath != action.filePath) {
          viewModelScope.launch { receiptFileStorage.deleteIfExists(oldPath) }
        }
        _uiState.update {
          it.copy(
            localPhotoPath = action.filePath,
            localPhotoName = action.fileName,
            localPhotoKb = action.sizeKb.coerceAtLeast(1),
            existingPhotoKey = null,
            existingSignedPhotoUrl = null,
          )
        }
      }
      AddEditEntryAction.RemovePhoto -> {
        val oldPath = _uiState.value.localPhotoPath
        if (oldPath != null) {
          viewModelScope.launch { receiptFileStorage.deleteIfExists(oldPath) }
        }
        _uiState.update {
          it.copy(
            localPhotoPath = null,
            localPhotoName = null,
            localPhotoKb = 0,
            existingPhotoKey = null,
            existingSignedPhotoUrl = null,
          )
        }
      }
      AddEditEntryAction.Submit -> submit()
    }
  }

  private fun observeProjectMetadata() {
    viewModelScope.launch {
      val fallbackUserId = (authRepository.authState.value as? AuthState.Authenticated)?.user?.id.orEmpty()
      combine(
        projectRepository.observeProjectDetails(projectId),
        ledgerRepository.observeProjectSummary(projectId),
        ledgerRepository.observeCapitalCalls(projectId),
        preferencesRepository.preferences,
      ) { details, summary, calls, prefs ->
        MetadataSnapshot(details, summary, calls, prefs.defaultCurrency)
      }.collect { (details, summary, calls, preferredCurrency) ->
        latestSummary = summary
        val userId = details?.myUserId?.takeIf { it.isNotBlank() } ?: fallbackUserId
        val permissions = details?.myPermissions.orEmpty()
        val canDistribute = permissions.contains(ProjectPermissionKey.ENTRY_DISTRIBUTE)
        val canRecordForOthers = permissions.contains(ProjectPermissionKey.ENTRY_REVERSE_ANY)

        val orderedCalls = calls.sortedWith(compareBy({ it.createdAt }, { it.id }))
        val allOptions = orderedCalls.mapIndexed { idx, call ->
          OpenRoundOption(
            call = call,
            roundIndex = idx + 1,
            myRemainingDue = call.members.firstOrNull { it.userId == userId }?.remaining,
          )
        }
        allOrderedRoundOptions = allOptions
        val openRoundOptions = allOptions.filter { it.call.status == CapitalCallStatus.OPEN }

        val activeMembers: List<MemberSummary> = summary?.members
          ?.filter { it.status == MembershipStatus.ACTIVE }
          ?: details?.members
            ?.filter { it.status == MembershipStatus.ACTIVE }
            ?.map {
              MemberSummary(
                memberId = it.memberId,
                userId = it.userId,
                fullName = it.fullName,
                avatarUrl = it.avatarUrl,
                status = it.status,
                roleName = it.roleName,
                capital = it.capital ?: BigDecimal.ZERO,
                profitShare = BigDecimal.ZERO,
                drawings = BigDecimal.ZERO,
                advancesOwed = BigDecimal.ZERO,
                cashHeld = BigDecimal.ZERO,
                netPosition = it.capital ?: BigDecimal.ZERO,
                capitalGap = BigDecimal.ZERO,
              )
            }.orEmpty()

        val entryTargetOptions = buildEntryTargetOptions(
          currentUserId = userId,
          activeMembers = activeMembers,
          details = details,
          calls = orderedCalls,
        )

        val projectCurrency = details?.currency?.takeIf { it.isNotBlank() }
          ?: summary?.currency?.takeIf { it.isNotBlank() }
          ?: preferredCurrency
        _uiState.update { state ->
          val nextState = state.copy(
            colorHex = details?.colorHex ?: state.colorHex,
            currency = projectCurrency,
            canDistributeProfit = canDistribute,
            canRecordForOthers = canRecordForOthers,
            currentUserId = userId,
            availableOpenRounds = openRoundOptions,
            partnerOptions = activeMembers,
            entryTargetOptions = entryTargetOptions,
          )
          applyResolvedRound(nextState).let { resolved ->
            resolved.copy(settlementPreview = computeSettlementPreview(resolved))
          }
        }
      }
    }
  }

  private fun refreshMetadataIfNeeded() {
    viewModelScope.launch {
      if (latestSummary == null) {
        ledgerRepository.refreshProjectSummary(projectId)
        ledgerRepository.refreshCapitalCalls(projectId)
      }
      projectRepository.refreshProjectDetails(projectId)
    }
  }

  private fun loadExistingEntry(targetEntryId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingInitial = true) }
      when (val res = ledgerRepository.getEntryDetail(projectId, targetEntryId)) {
        is AppResult.Success -> {
          val entry = res.data.entry
          applyExistingEntry(entry)
          val photoKey = entry.photoKey
          if (!photoKey.isNullOrBlank()) {
            when (val signed = projectRepository.getSignedPhotoUrl(projectId, photoKey)) {
              is AppResult.Success -> _uiState.update { it.copy(existingSignedPhotoUrl = signed.data) }
              is AppResult.Error -> Unit
            }
          }
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isLoadingInitial = false) }
          _events.tryEmit(AddEditEntryEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun applyExistingEntry(entry: LedgerEntry) {
    val action = when (entry.entryType) {
      LedgerEntryType.CAPITAL_DEPOSIT -> RecordMoneyAction.PUT_MONEY_IN
      LedgerEntryType.EXPENSE -> RecordMoneyAction.PAID_FOR_PROJECT
      LedgerEntryType.INCOME -> RecordMoneyAction.SOLD_EARNED
      LedgerEntryType.HANDOVER -> RecordMoneyAction.GAVE_CASH_TO_POOL
      LedgerEntryType.ADVANCE_REPAYMENT,
      LedgerEntryType.ADVANCE_TO_CAPITAL -> RecordMoneyAction.GOT_PAID_BACK
      LedgerEntryType.CAPITAL_SETTLEMENT -> RecordMoneyAction.PARTNER_PAID_ME
      LedgerEntryType.PROFIT_DISTRIBUTION -> RecordMoneyAction.SHARE_PROFIT
      LedgerEntryType.SEAT_CLAIM,
      LedgerEntryType.REVERSAL -> RecordMoneyAction.PAID_FOR_PROJECT
    }

    if (entry.capitalCallId != null) {
      manualRoundId = entry.capitalCallId
    }
    _uiState.update { state ->
      val supportsOnBehalf = entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT ||
        (entry.entryType == LedgerEntryType.EXPENSE && entry.custody != CustodyType.VAULT)
      val restoredTargetKey = if (supportsOnBehalf) {
        entry.attributedPlaceholderSeatId?.takeIf { it.isNotBlank() }
          ?: entry.attributedMemberId?.takeIf { it.isNotBlank() && it != state.currentUserId }
      } else {
        null
      }
      val updated = state.copy(
        isLoadingInitial = false,
        amountInput = entry.amount.stripTrailingZeros().toPlainString(),
        selectedAction = action,
        selectedCustody = entry.custody ?: CustodyType.VAULT,
        selectedRepayMode = if (entry.entryType == LedgerEntryType.ADVANCE_TO_CAPITAL) {
          LedgerEntryType.ADVANCE_TO_CAPITAL
        } else {
          LedgerEntryType.ADVANCE_REPAYMENT
        },
        linkOpenCapitalCall = entry.capitalCallId != null,
        selectedEntryTargetKey = restoredTargetKey,
        selectedTargetPartnerId = entry.attributedMemberId,
        occurredOn = entry.occurredOn,
        descriptionInput = entry.description,
        existingPhotoKey = entry.photoKey,
        localPhotoPath = entry.localPhotoPath,
      )
      applyResolvedRound(updated).let { resolved ->
        resolved.copy(settlementPreview = computeSettlementPreview(resolved))
      }
    }
  }

  private fun submit() {
    val state = _uiState.value
    val amount = MoneyFormatter.parseOrNull(state.amountInput)
    val resolvedType = resolveLedgerEntryType(state)
    val resolvedCustody = resolveCustody(state)
    val supportsOnBehalf = state.selectedAction == RecordMoneyAction.PUT_MONEY_IN ||
      (state.selectedAction == RecordMoneyAction.PAID_FOR_PROJECT && resolvedCustody != CustodyType.VAULT)
    val supportsPlaceholderSeat = state.selectedAction == RecordMoneyAction.PUT_MONEY_IN ||
      (state.selectedAction == RecordMoneyAction.PAID_FOR_PROJECT && resolvedCustody == CustodyType.PERSONAL)
    val selectedTarget = if (supportsOnBehalf && state.canRecordForOthers) {
      state.selectedEntryTarget
    } else {
      null
    }
    val resolvedPlaceholderSeatId = if (
      supportsPlaceholderSeat && selectedTarget?.isPlaceholder == true
    ) {
      selectedTarget.key
    } else {
      null
    }
    val resolvedTargetPartner = when {
      state.selectedAction == RecordMoneyAction.PARTNER_PAID_ME ||
        state.selectedAction == RecordMoneyAction.SHARE_PROFIT -> state.selectedTargetPartnerId
      supportsOnBehalf && selectedTarget != null && !selectedTarget.isSelf && !selectedTarget.isPlaceholder ->
        selectedTarget.key
      else -> null
    }

    val errors = validateEntryInputUseCase(
      entryType = resolvedType,
      custody = resolvedCustody,
      amount = amount,
      description = state.descriptionInput,
      currentUserId = state.currentUserId,
      targetMemberId = resolvedTargetPartner,
    )

    if (errors.isNotEmpty()) {
      _uiState.update { current ->
        current.copy(
          amountError = when {
            EntryValidationError.AMOUNT_NOT_POSITIVE in errors ->
              UiText.StringResource(R.string.add_entry_error_amount)
            EntryValidationError.AMOUNT_TOO_LARGE in errors ->
              UiText.StringResource(R.string.add_entry_error_amount_too_large)
            else -> null
          },
          descriptionError = if (EntryValidationError.DESCRIPTION_REQUIRED in errors) {
            UiText.StringResource(R.string.add_entry_error_description)
          } else {
            null
          },
          partnerError = when {
            EntryValidationError.TARGET_PARTNER_CANNOT_BE_SELF in errors ->
              UiText.StringResource(R.string.add_entry_error_self_partner)
            EntryValidationError.TARGET_PARTNER_REQUIRED in errors ->
              UiText.StringResource(R.string.add_entry_error_partner)
            else -> null
          },
        )
      }
      return
    }

    val validAmount = amount ?: return
    val supportsRoundLink = state.selectedAction == RecordMoneyAction.PUT_MONEY_IN ||
      state.selectedAction == RecordMoneyAction.PAID_FOR_PROJECT
    val capitalCallId = if (supportsRoundLink && state.linkOpenCapitalCall) {
      state.openCapitalCall?.id
    } else {
      null
    }

    val input = CreateLedgerEntryInput(
      entryType = resolvedType,
      custody = resolvedCustody,
      amount = validAmount,
      description = state.descriptionInput.trim(),
      occurredOn = state.occurredOn,
      localPhotoPath = state.localPhotoPath,
      existingPhotoKey = state.existingPhotoKey,
      capitalCallId = capitalCallId,
      targetMemberId = resolvedTargetPartner,
      placeholderSeatId = resolvedPlaceholderSeatId,
    )

    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      if (state.entryId != null) {
        when (val res = ledgerRepository.editEntry(projectId, state.entryId, input)) {
          is AppResult.Success -> {
            _uiState.update { it.copy(isSubmitting = false) }
            _events.tryEmit(
              AddEditEntryEvent.ShowMessage(UiText.StringResource(R.string.add_entry_edited_notice)),
            )
            _events.tryEmit(
              AddEditEntryEvent.NavigateToEditedEntry(
                projectId = projectId,
                newEntryId = res.data.newEntryId,
              ),
            )
          }
          is AppResult.Error -> {
            _uiState.update { it.copy(isSubmitting = false) }
            _events.tryEmit(AddEditEntryEvent.ShowMessage(res.error.toUiText()))
          }
        }
      } else {
        val authUser = (authRepository.authState.value as? AuthState.Authenticated)?.user
        val actorId = state.currentUserId.ifBlank { authUser?.id.orEmpty() }
        val actorName = authUser?.fullName.orEmpty().ifBlank { "Partner" }

        when (val res = ledgerRepository.createOrQueueEntry(projectId, actorId, actorName, input)) {
          is AppResult.Success -> {
            _uiState.update { it.copy(isSubmitting = false) }
            when (val result = res.data) {
              is PostEntryResult.Posted -> Unit
              is PostEntryResult.Held -> {
                _events.tryEmit(
                  AddEditEntryEvent.ShowMessage(
                    UiText.StringResource(
                      R.string.add_entry_held_notice,
                      listOf(result.holdReason.orEmpty()),
                    ),
                  ),
                )
              }
              is PostEntryResult.QueuedOffline -> {
                _events.tryEmit(
                  AddEditEntryEvent.ShowMessage(UiText.StringResource(R.string.add_entry_queued_offline)),
                )
              }
            }
            _events.tryEmit(AddEditEntryEvent.NavigateBackAfterSave)
          }
          is AppResult.Error -> {
            _uiState.update { it.copy(isSubmitting = false) }
            _events.tryEmit(AddEditEntryEvent.ShowMessage(res.error.toUiText()))
          }
        }
      }
    }
  }

  private fun resolveLedgerEntryType(state: AddEditEntryUiState): LedgerEntryType =
    when (state.selectedAction) {
      RecordMoneyAction.GOT_PAID_BACK -> state.selectedRepayMode
      else -> state.selectedAction.entryType
    }

  private fun resolveCustody(state: AddEditEntryUiState): CustodyType? =
    when (state.selectedAction) {
      RecordMoneyAction.PUT_MONEY_IN,
      RecordMoneyAction.GAVE_CASH_TO_POOL,
      RecordMoneyAction.SHARE_PROFIT -> CustodyType.VAULT
      RecordMoneyAction.PAID_FOR_PROJECT -> state.selectedCustody
      RecordMoneyAction.SOLD_EARNED -> {
        if (state.selectedCustody == CustodyType.HELD_CASH) CustodyType.HELD_CASH else CustodyType.VAULT
      }
      RecordMoneyAction.GOT_PAID_BACK -> {
        if (state.selectedRepayMode == LedgerEntryType.ADVANCE_REPAYMENT) CustodyType.VAULT else null
      }
      RecordMoneyAction.PARTNER_PAID_ME -> null
    }

  private fun computeSettlementPreview(state: AddEditEntryUiState): com.raindropstudio.coshare.domain.model.CapitalSettlementPreview? {
    if (state.selectedAction != RecordMoneyAction.PARTNER_PAID_ME) return null
    val amount = MoneyFormatter.parseOrNull(state.amountInput) ?: return null
    if (amount <= BigDecimal.ZERO) return null
    val payerId = state.selectedTargetPartnerId ?: return null
    val receiver = state.partnerOptions.firstOrNull { it.userId == state.currentUserId } ?: return null
    val payer = state.partnerOptions.firstOrNull { it.userId == payerId } ?: return null
    return previewCapitalSettlementUseCase(receiver = receiver, payer = payer, amount = amount)
  }

  private fun applyResolvedRound(state: AddEditEntryUiState): AddEditEntryUiState {
    val openOptions = state.availableOpenRounds
    val supportsTargetDue = state.selectedAction == RecordMoneyAction.PUT_MONEY_IN ||
      (state.selectedAction == RecordMoneyAction.PAID_FOR_PROJECT && state.selectedCustody == CustodyType.PERSONAL)
    val targetKey = if (supportsTargetDue && state.canRecordForOthers) {
      state.selectedEntryTargetKey?.takeIf { it.isNotBlank() } ?: state.currentUserId
    } else {
      state.currentUserId
    }
    val remainingForTarget: (OpenRoundOption) -> BigDecimal? = { opt ->
      opt.call.members.firstOrNull { it.userId == targetKey }?.remaining
        ?: if (targetKey == state.currentUserId) opt.myRemainingDue else null
    }
    val targetOption = manualRoundId?.let { id ->
      allOrderedRoundOptions.firstOrNull { it.call.id == id }
    } ?: initialRoundId?.let { id ->
      openOptions.firstOrNull { it.call.id == id }
    } ?: run {
      val spendingFromSharedFunds = state.selectedAction == RecordMoneyAction.PAID_FOR_PROJECT &&
        state.selectedCustody != CustodyType.PERSONAL
      if (spendingFromSharedFunds) {
        // Expenses from shared funds (Project Cash / Cash I Hold) default to the currently running round.
        openOptions.lastOrNull()
      } else {
        // Contributions & pocket spending settle the oldest open round this person still owes on.
        openOptions.firstOrNull { (remainingForTarget(it) ?: BigDecimal.ZERO) > BigDecimal.ZERO }
          ?: openOptions.lastOrNull()
      }
    }
    return state.copy(
      openCapitalCall = targetOption?.call,
      openRoundIndex = targetOption?.roundIndex ?: 1,
      openRoundMyRemainingDue = targetOption?.let(remainingForTarget),
    )
  }

  private fun buildEntryTargetOptions(
    currentUserId: String,
    activeMembers: List<MemberSummary>,
    details: com.raindropstudio.coshare.domain.model.ProjectDetails?,
    calls: List<CapitalCall>,
  ): List<EntryTargetOption> {
    val result = mutableListOf<EntryTargetOption>()
    val selfMember = activeMembers.firstOrNull { it.userId == currentUserId }
    if (currentUserId.isNotBlank()) {
      result += EntryTargetOption(
        key = currentUserId,
        label = selfMember?.fullName?.takeIf { it.isNotBlank() } ?: "Myself",
        subtitle = selfMember?.roleName,
        isPlaceholder = false,
        isSelf = true,
        capital = selfMember?.capital ?: BigDecimal.ZERO,
      )
    }
    activeMembers
      .filter { it.userId != currentUserId }
      .forEach { member ->
        result += EntryTargetOption(
          key = member.userId,
          label = member.fullName,
          subtitle = member.roleName,
          isPlaceholder = false,
          isSelf = false,
          capital = member.capital,
        )
      }

    val placeholderList = mutableListOf<EntryTargetOption>()
    val usedKeys = mutableSetOf<String>()
    val usedSeatNumbers = mutableSetOf<Int>()

    details?.unclaimedSeats
      .orEmpty()
      .sortedBy { it.seatNumber }
      .forEach { seat ->
        if (usedKeys.add(seat.id)) {
          usedSeatNumbers += seat.seatNumber
          placeholderList += EntryTargetOption(
            key = seat.id,
            label = seat.label,
            isPlaceholder = true,
            capital = seat.capital,
          )
        }
      }

    calls.flatMap { it.members }
      .filter { it.isPlaceholder }
      .forEach { due ->
        val seatNumber = parseSeatNumber(due.userId, due.fullName)
        if (due.userId !in usedKeys && (seatNumber == null || seatNumber !in usedSeatNumbers)) {
          usedKeys += due.userId
          if (seatNumber != null) usedSeatNumbers += seatNumber
          placeholderList += EntryTargetOption(
            key = due.userId,
            label = due.fullName,
            isPlaceholder = true,
            capital = due.capitalBefore,
          )
        }
      }

    val targetPartnerCount = details?.partnerCount ?: 0
    val currentTotalSeats = activeMembers.size + placeholderList.size
    if (targetPartnerCount > currentTotalSeats) {
      var candidate = activeMembers.size + 1
      while (activeMembers.size + placeholderList.size < targetPartnerCount) {
        val virtualKey = "seat-$candidate"
        if (candidate !in usedSeatNumbers && virtualKey !in usedKeys) {
          usedSeatNumbers += candidate
          usedKeys += virtualKey
          placeholderList += EntryTargetOption(
            key = virtualKey,
            label = "Partner #$candidate",
            isPlaceholder = true,
            capital = BigDecimal.ZERO,
          )
        }
        candidate++
      }
    }

    result += placeholderList
    return result
  }

  private fun parseSeatNumber(key: String, label: String): Int? {
    if (key.startsWith("seat-")) {
      key.removePrefix("seat-").toIntOrNull()?.let { return it }
    }
    return SEAT_LABEL_REGEX.find(label)?.groupValues?.getOrNull(1)?.toIntOrNull()
  }

  private fun sanitizeDecimal(raw: String, maxDecimals: Int = 2): String {
    val sb = StringBuilder()
    var seenDot = false
    var intDigits = 0
    var fracDigits = 0
    for (ch in raw) {
      if (ch.isDigit()) {
        if (!seenDot) {
          if (intDigits < 12) {
            sb.append(ch)
            intDigits++
          }
        } else if (fracDigits < maxDecimals) {
          sb.append(ch)
          fracDigits++
        }
      } else if (ch == '.' && !seenDot && maxDecimals > 0) {
        seenDot = true
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  private data class MetadataSnapshot(
    val details: com.raindropstudio.coshare.domain.model.ProjectDetails?,
    val summary: ProjectSummary?,
    val calls: List<CapitalCall>,
    val preferredCurrency: String,
  )
}

private const val KEY_DRAFT_AMOUNT = "draft_amount"
private const val KEY_DRAFT_DESCRIPTION = "draft_description"
private val SEAT_LABEL_REGEX = Regex("""#(\d+)$""")
