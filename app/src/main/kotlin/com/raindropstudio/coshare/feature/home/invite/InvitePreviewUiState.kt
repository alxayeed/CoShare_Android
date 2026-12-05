package com.raindropstudio.coshare.feature.home.invite

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.InvitePreview

data class InvitePreviewUiState(
  val isLoading: Boolean = true,
  val isSubmitting: Boolean = false,
  val preview: InvitePreview? = null,
  val coverPhotoUrl: String? = null,
  val inviteCode: String? = null,
  val errorMessage: UiText? = null,
)

sealed interface InvitePreviewAction {
  data object Back : InvitePreviewAction
  data object Retry : InvitePreviewAction
  data object AcceptOrRequestJoin : InvitePreviewAction
  data object DeclineInvite : InvitePreviewAction
  data object OpenProject : InvitePreviewAction
}

sealed interface InvitePreviewEvent {
  data object NavigateBack : InvitePreviewEvent
  data class NavigateToProject(val projectId: String) : InvitePreviewEvent
  data class ShowMessageAndClose(val message: UiText) : InvitePreviewEvent
  data class ShowError(val message: UiText) : InvitePreviewEvent
}
