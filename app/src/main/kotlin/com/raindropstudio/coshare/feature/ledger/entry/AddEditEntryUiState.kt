package com.raindropstudio.coshare.feature.ledger.entry

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalSettlementPreview
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.RecordMoneyAction
import java.math.BigDecimal
import java.time.LocalDate

enum class AddEditEntrySheet {
  ACTION,
  SOURCE,
  REPAY_MODE,
  ROUND,
  PARTNER,
  ENTRY_TARGET,
  RECEIPT_SOURCE,
  DATE_PICKER,
}

data class EntryTargetOption(
  val key: String,
  val label: String,
  val subtitle: String? = null,
  val isPlaceholder: Boolean = false,
  val isSelf: Boolean = false,
  val capital: BigDecimal = BigDecimal.ZERO,
)

data class OpenRoundOption(
  val call: CapitalCall,
  val roundIndex: Int,
  val myRemainingDue: BigDecimal?,
)

data class AddEditEntryUiState(
  val projectId: String = "",
  val entryId: String? = null,
  val colorHex: String? = null,
  val currency: String = "BDT",
  val isLoadingInitial: Boolean = false,
  val amountInput: String = "",
  val amountError: UiText? = null,
  val selectedAction: RecordMoneyAction = RecordMoneyAction.PAID_FOR_PROJECT,
  val payDueMode: Boolean = false,
  val lockEntryTarget: Boolean = false,
  val canDistributeProfit: Boolean = false,
  val canRecordForOthers: Boolean = false,
  val selectedCustody: CustodyType = CustodyType.PERSONAL,
  val selectedRepayMode: LedgerEntryType = LedgerEntryType.ADVANCE_REPAYMENT,
  val openCapitalCall: CapitalCall? = null,
  val openRoundIndex: Int = 1,
  val openRoundMyRemainingDue: BigDecimal? = null,
  val availableOpenRounds: List<OpenRoundOption> = emptyList(),
  val linkOpenCapitalCall: Boolean = true,
  val currentUserId: String = "",
  val partnerOptions: List<MemberSummary> = emptyList(),
  val entryTargetOptions: List<EntryTargetOption> = emptyList(),
  /** Null means recording for self (current user). Otherwise an active partner userId or placeholder seat id / `seat-N`. */
  val selectedEntryTargetKey: String? = null,
  val selectedTargetPartnerId: String? = null,
  val partnerError: UiText? = null,
  val settlementPreview: CapitalSettlementPreview? = null,
  val occurredOn: LocalDate = LocalDate.now(),
  val descriptionInput: String = "",
  val descriptionError: UiText? = null,
  val localPhotoPath: String? = null,
  val localPhotoName: String? = null,
  val localPhotoKb: Int = 0,
  val existingPhotoKey: String? = null,
  val existingSignedPhotoUrl: String? = null,
  val isSubmitting: Boolean = false,
  val activeSheet: AddEditEntrySheet? = null,
) {
  val isEditMode: Boolean get() = entryId != null
  val hasAnyPhoto: Boolean get() = !localPhotoPath.isNullOrBlank() || !existingPhotoKey.isNullOrBlank()

  val selectedEntryTarget: EntryTargetOption?
    get() {
      val resolvedKey = selectedEntryTargetKey?.takeIf { it.isNotBlank() } ?: currentUserId
      return entryTargetOptions.firstOrNull { it.key == resolvedKey }
        ?: entryTargetOptions.firstOrNull { it.isSelf }
    }

  fun entryTargetOptionsForCurrentAction(): List<EntryTargetOption> = when (selectedAction) {
    RecordMoneyAction.PUT_MONEY_IN -> entryTargetOptions
    RecordMoneyAction.PAID_FOR_PROJECT -> when (selectedCustody) {
      CustodyType.PERSONAL -> entryTargetOptions
      CustodyType.HELD_CASH -> entryTargetOptions.filter { !it.isPlaceholder }
      CustodyType.VAULT -> emptyList()
    }
    else -> emptyList()
  }

  val showEntryTargetPicker: Boolean
    get() = lockEntryTarget || (canRecordForOthers && entryTargetOptionsForCurrentAction().size > 1)
}

sealed interface AddEditEntryAction {
  data class UpdateAmount(val value: String) : AddEditEntryAction
  data class AddQuickAmount(val delta: BigDecimal) : AddEditEntryAction
  data class OpenSheet(val sheet: AddEditEntrySheet?) : AddEditEntryAction
  data class SelectRecordAction(val action: RecordMoneyAction) : AddEditEntryAction
  data class SelectCustody(val custody: CustodyType) : AddEditEntryAction
  data class SelectRepayMode(val entryType: LedgerEntryType) : AddEditEntryAction
  data class ToggleLinkCapitalCall(val link: Boolean) : AddEditEntryAction
  data class SelectRound(val callId: String) : AddEditEntryAction
  data class SelectEntryTarget(val key: String) : AddEditEntryAction
  data class SelectTargetPartner(val userId: String) : AddEditEntryAction
  data class SelectDate(val date: LocalDate) : AddEditEntryAction
  data class UpdateDescription(val value: String) : AddEditEntryAction
  data object RequestPickCamera : AddEditEntryAction
  data object RequestPickGallery : AddEditEntryAction
  data class PhotoAttached(val filePath: String, val fileName: String, val sizeKb: Int) : AddEditEntryAction
  data object RemovePhoto : AddEditEntryAction
  data object Submit : AddEditEntryAction
}

sealed interface AddEditEntryEvent {
  data class ShowMessage(val message: UiText) : AddEditEntryEvent
  data object LaunchCamera : AddEditEntryEvent
  data object LaunchGallery : AddEditEntryEvent
  data object NavigateBackAfterSave : AddEditEntryEvent
  data class NavigateToEditedEntry(val projectId: String, val newEntryId: String) : AddEditEntryEvent
}
