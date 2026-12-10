package com.raindropstudio.coshare.feature.project.createedit

import com.raindropstudio.coshare.core.ui.error.UiText
import java.time.LocalDate

data class CreateEditProjectUiState(
  val isEditMode: Boolean = false,
  val projectId: String? = null,
  val isLoading: Boolean = false,
  val isSaving: Boolean = false,
  val name: String = "",
  val nameError: UiText? = null,
  val description: String = "",
  val currency: String = "BDT",
  val colorHex: String = "#0891B2",
  val existingCoverPhotoKey: String? = null,
  val existingCoverPhotoUrl: String? = null,
  val pendingCoverUriString: String? = null,
  val targetCapitalInput: String = "",
  val targetCapitalError: UiText? = null,
  val targetEndDate: LocalDate? = null,
  val partnerCountInput: String = "",
  val partnerCountError: UiText? = null,
  val showCurrencyPicker: Boolean = false,
  val showDatePicker: Boolean = false,
  val showCustomColorDialog: Boolean = false,
  val customColorInput: String = "#0891B2",
  val customColorError: UiText? = null,
  val loadError: UiText? = null,
)

sealed interface CreateEditProjectAction {
  data object Back : CreateEditProjectAction
  data object RetryLoad : CreateEditProjectAction
  data class UpdateName(val value: String) : CreateEditProjectAction
  data class UpdateDescription(val value: String) : CreateEditProjectAction
  data object OpenCurrencyPicker : CreateEditProjectAction
  data object DismissCurrencyPicker : CreateEditProjectAction
  data class SelectCurrency(val currency: String) : CreateEditProjectAction
  data class UpdateTargetCapital(val value: String) : CreateEditProjectAction
  data class UpdatePartnerCount(val value: String) : CreateEditProjectAction
  data object OpenDatePicker : CreateEditProjectAction
  data object DismissDatePicker : CreateEditProjectAction
  data class SelectTargetEndDate(val date: LocalDate) : CreateEditProjectAction
  data object ClearTargetEndDate : CreateEditProjectAction
  data class SelectPresetColor(val hex: String) : CreateEditProjectAction
  data object OpenCustomColorDialog : CreateEditProjectAction
  data object DismissCustomColorDialog : CreateEditProjectAction
  data class UpdateCustomColorHex(val value: String) : CreateEditProjectAction
  data object ConfirmCustomColor : CreateEditProjectAction
  data class CoverPhotoPicked(val uriString: String, val bytes: ByteArray) : CreateEditProjectAction
  data object ClearPickedCoverPhoto : CreateEditProjectAction
  data object Submit : CreateEditProjectAction
}

sealed interface CreateEditProjectEvent {
  data object NavigateBack : CreateEditProjectEvent
  data class NavigateToProject(val projectId: String, val isNewProject: Boolean) : CreateEditProjectEvent
  data class ShowMessage(val message: UiText) : CreateEditProjectEvent
}
