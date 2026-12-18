package com.raindropstudio.coshare.feature.project.details

import androidx.compose.runtime.Immutable
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.PermissionInfo
import com.raindropstudio.coshare.domain.model.ProjectRole

@Immutable
data class RolesPermissionsUiState(
  val isLoading: Boolean = true,
  val isSaving: Boolean = false,
  val colorHex: String? = null,
  val canManageRoles: Boolean = false,
  val roles: List<ProjectRole> = emptyList(),
  val allPermissions: List<PermissionInfo> = emptyList(),
  val selectedRoleId: String? = null,
  val showCreateDialog: Boolean = false,
  val newRoleName: String = "",
  val newRoleError: UiText? = null,
  val showDeleteConfirm: Boolean = false,
  val errorMessage: UiText? = null,
) {
  val selectedRole: ProjectRole?
    get() = roles.firstOrNull { it.id == selectedRoleId } ?: roles.firstOrNull()
}

sealed interface RolesPermissionsAction {
  data object Back : RolesPermissionsAction
  data object Retry : RolesPermissionsAction
  data class SelectRole(val roleId: String) : RolesPermissionsAction
  data class TogglePermission(val permissionKey: String, val enabled: Boolean) : RolesPermissionsAction
  data class OpenCreateDialog(val open: Boolean) : RolesPermissionsAction
  data class UpdateNewRoleName(val name: String) : RolesPermissionsAction
  data object SubmitCreateRole : RolesPermissionsAction
  data class OpenDeleteConfirm(val open: Boolean) : RolesPermissionsAction
  data object ConfirmDeleteRole : RolesPermissionsAction
}

sealed interface RolesPermissionsEvent {
  data object NavigateBack : RolesPermissionsEvent
  data class ShowMessage(val message: UiText) : RolesPermissionsEvent
}
