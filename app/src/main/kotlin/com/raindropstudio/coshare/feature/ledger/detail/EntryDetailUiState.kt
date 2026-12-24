package com.raindropstudio.coshare.feature.ledger.detail

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail

data class EntryDetailUiState(
  val projectId: String = "",
  val projectName: String = "",
  val entryId: String = "",
  val colorHex: String? = null,
  val currency: String = "BDT",
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val detail: LedgerEntryDetail? = null,
  val linkedRoundIndex: Int? = null,
  val linkedRoundTitle: String? = null,
  val canEditOrReverse: Boolean = false,
  val signedPhotoUrl: String? = null,
  val isLoadingPhoto: Boolean = false,
  val showReverseForm: Boolean = false,
  val reverseReason: String = "",
  val reverseReasonError: UiText? = null,
  val isReversing: Boolean = false,
  val showZoomPhotoDialog: Boolean = false,
)

sealed interface EntryDetailAction {
  data object Refresh : EntryDetailAction
  data object ScreenResumed : EntryDetailAction
  data object OpenEdit : EntryDetailAction
  data class ToggleReverseForm(val show: Boolean) : EntryDetailAction
  data class UpdateReverseReason(val reason: String) : EntryDetailAction
  data object ConfirmReverse : EntryDetailAction
  data object DiscussInChat : EntryDetailAction
  data object OpenPhotoZoom : EntryDetailAction
  data object DismissPhotoZoom : EntryDetailAction
}

sealed interface EntryDetailEvent {
  data class ShowMessage(val message: UiText) : EntryDetailEvent
  data class NavigateToEdit(val projectId: String, val entryId: String) : EntryDetailEvent
  data class NavigateToChat(val projectId: String, val entryId: String? = null) : EntryDetailEvent
  data object NavigateBackAfterReverse : EntryDetailEvent
}
