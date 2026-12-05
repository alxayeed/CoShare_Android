package com.raindropstudio.coshare.feature.project.details

import androidx.compose.runtime.Immutable
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.AuditLogItem

@Immutable
data class AuditLogUiState(
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val isLoadingMore: Boolean = false,
  val canLoadMore: Boolean = false,
  val colorHex: String? = null,
  val items: List<AuditLogItem> = emptyList(),
  val errorMessage: UiText? = null,
)

sealed interface AuditLogAction {
  data object Back : AuditLogAction
  data object Refresh : AuditLogAction
  data object LoadMore : AuditLogAction
}

sealed interface AuditLogEvent {
  data object NavigateBack : AuditLogEvent
  data class ShowError(val message: UiText) : AuditLogEvent
}
