package com.raindropstudio.coshare.feature.project.details

import androidx.compose.runtime.Immutable
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.PermissionInfo
import com.raindropstudio.coshare.domain.model.ProjectRole

@Immutable
data class RolesPermissionsUiState(
  val isLoading: Boolean = true,
  val colorHex: String? = null,
  val roles: List<ProjectRole> = emptyList(),
  val allPermissions: List<PermissionInfo> = emptyList(),
  val selectedRoleId: String? = null,
  val errorMessage: UiText? = null,
) {
  val selectedRole: ProjectRole?
    get() = roles.firstOrNull { it.id == selectedRoleId } ?: roles.firstOrNull()
}

sealed interface RolesPermissionsAction {
  data object Back : RolesPermissionsAction
  data object Retry : RolesPermissionsAction
  data class SelectRole(val roleId: String) : RolesPermissionsAction
}

sealed interface RolesPermissionsEvent {
  data object NavigateBack : RolesPermissionsEvent
}
