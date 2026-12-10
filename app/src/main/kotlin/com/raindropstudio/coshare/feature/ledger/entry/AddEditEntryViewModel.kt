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
  private val ledgerRepository: LedgerRepository,
  private val projectRepository: ProjectRepository,
  private val authRepository: AuthRepository,
  private val validateEntryInputUseCase: ValidateEntryInputUseCase,
  private val previewCapitalSettlementUseCase: PreviewCapitalSettlementUseCase,
  private val receiptFileStorage: ReceiptFileStorage,
  private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

  @AssistedFactory
  interface Factory {
    fun create(
      @Assisted("projectId") projectId: String,
      @Assisted("entryId") entryId: String?,
      @Assisted("initialEntryType") initialEntryType: String?,
      @Assisted("initialAmount") initialAmount: String?,
    ): AddEditEntryViewModel
  }

  private val _uiState = MutableStateFlow(
    AddEditEntryUiState(
      projectId = projectId,
      entryId = entryId,
      isLoadingInitial = entryId != null,
      selectedAction = RecordMoneyAction.fromInitialType(initialEntryType),
      amountInput = initialAmount?.let(::sanitizeDecimal).orEmpty(),
    ),
  )
  val uiState: StateFlow<AddEditEntryUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<AddEditEntryEvent>(extraBufferCapacity = 12)
  val events: SharedFlow<AddEditEntryEvent> = _events.asSharedFlow()

  private var latestSummary: ProjectSummary? = null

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
        val clean = sanitizeDecimal(action.value)
        _uiState.update { state ->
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
        _uiState.update { it.copy(activeSheet = action.sheet) }
      }
      is AddEditEntryAction.SelectRecordAction -> {
        val defaultCustody = CustodyType.VAULT
        _uiState.update { state ->
          val updated = state.copy(
            selectedAction = action.action,
            selectedCustody = defaultCustody,
            partnerError = null,
            activeSheet = null,
          )
          updated.copy(settlementPreview = computeSettlementPreview(updated))
        }
      }
      is AddEditEntryAction.SelectCustody -> {
        _uiState.update { it.copy(selectedCustody = action.custody, activeSheet = null) }
      }
      is AddEditEntryAction.SelectRepayMode -> {
        _uiState.update { it.copy(selectedRepayMode = action.entryType, activeSheet = null) }
      }
      is AddEditEntryAction.SelectRound -> {
        _uiState.update { state ->
          val ordered = state.allRounds.sortedBy { it.createdAt }
          val chosen = ordered.firstOrNull { it.id == action.roundId } ?: return@update state
          state.copy(
            selectedRoundId = chosen.id,
            linkOpenCapitalCall = true,
            openCapitalCall = chosen,
            openRoundIndex = ordered.indexOf(chosen) + 1,
            openRoundMyRemainingDue = chosen.members.firstOrNull { it.userId == state.currentUserId }?.remaining,
          )
        }
      }
      is AddEditEntryAction.ToggleLinkCapitalCall -> {
        _uiState.update { it.copy(linkOpenCapitalCall = action.link) }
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
      ) { details, summary, calls ->
        Triple(details, summary, calls)
      }.collect { (details, summary, calls) ->
        latestSummary = summary
        val userId = details?.myUserId?.takeIf { it.isNotBlank() } ?: fallbackUserId
        val permissions = details?.myPermissions.orEmpty()
        val isOrganizer = details?.isMyRoleOrganizer ?: false
        val canDistribute = isOrganizer || permissions.contains(ProjectPermissionKey.ENTRY_DISTRIBUTE)

        val orderedCalls = calls.sortedBy { it.createdAt }
        val openCallEntry = orderedCalls.mapIndexedNotNull { idx, call ->
          if (call.status == CapitalCallStatus.OPEN) call to (idx + 1) else null
        }.lastOrNull()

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

        _uiState.update { state ->
          val picked = orderedCalls.firstOrNull { it.id == state.selectedRoundId }
          val openCall: CapitalCall? = picked ?: openCallEntry?.first
          val openIndex = if (picked != null) orderedCalls.indexOf(picked) + 1 else openCallEntry?.second ?: 1
          val myRemaining = openCall?.members?.firstOrNull { it.userId == userId }?.remaining
          val nextState = state.copy(
            allRounds = orderedCalls,
            colorHex = details?.colorHex ?: state.colorHex,
            currency = summary?.currency ?: details?.currency ?: state.currency,
            canDistributeProfit = canDistribute,
            currentUserId = userId,
            openCapitalCall = openCall,
            openRoundIndex = openIndex,
            openRoundMyRemainingDue = myRemaining,
            partnerOptions = activeMembers,
          )
          nextState.copy(settlementPreview = computeSettlementPreview(nextState))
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
      LedgerEntryType.REVERSAL -> RecordMoneyAction.PAID_FOR_PROJECT
    }

    _uiState.update { state ->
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
        selectedRoundId = entry.capitalCallId,
        selectedTargetPartnerId = entry.attributedMemberId,
        occurredOn = entry.occurredOn,
        descriptionInput = entry.description,
        existingPhotoKey = entry.photoKey,
        localPhotoPath = entry.localPhotoPath,
      )
      updated.copy(settlementPreview = computeSettlementPreview(updated))
    }
  }

  private fun submit() {
    val state = _uiState.value
    val amount = MoneyFormatter.parseOrNull(state.amountInput)
    val resolvedType = resolveLedgerEntryType(state)
    val resolvedCustody = resolveCustody(state)
    val resolvedTargetPartner = if (
      state.selectedAction == RecordMoneyAction.PARTNER_PAID_ME ||
      state.selectedAction == RecordMoneyAction.SHARE_PROFIT
    ) {
      state.selectedTargetPartnerId
    } else {
      null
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
          amountError = if (EntryValidationError.AMOUNT_NOT_POSITIVE in errors) {
            UiText.StringResource(R.string.add_entry_error_amount)
          } else {
            null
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
    val countsTowardRound = state.selectedAction == RecordMoneyAction.PUT_MONEY_IN ||
      (state.selectedAction == RecordMoneyAction.PAID_FOR_PROJECT && state.selectedCustody == CustodyType.PERSONAL)
    val capitalCallId = if (countsTowardRound && state.linkOpenCapitalCall) {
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

  private fun sanitizeDecimal(raw: String): String {
    val sb = StringBuilder()
    var seenDot = false
    for (ch in raw) {
      if (ch.isDigit()) {
        sb.append(ch)
      } else if (ch == '.' && !seenDot) {
        seenDot = true
        sb.append(ch)
      }
    }
    return sb.toString()
  }
}

private const val KEY_DRAFT_AMOUNT = "draft_amount"
private const val KEY_DRAFT_DESCRIPTION = "draft_description"
