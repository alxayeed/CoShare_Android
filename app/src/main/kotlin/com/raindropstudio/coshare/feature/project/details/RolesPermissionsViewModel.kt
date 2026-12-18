package com.raindropstudio.coshare.feature.project.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class RolesPermissionsViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(RolesPermissionsUiState())
  val uiState: StateFlow<RolesPermissionsUiState> = _uiState.asStateFlow()

  private val _events = Channel<RolesPermissionsEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private var currentProjectId: String? = null
  private var observeJob: Job? = null

  fun load(projectId: String) {
    if (currentProjectId == projectId) return
    currentProjectId = projectId

    observeJob?.cancel()
    observeJob = viewModelScope.launch {
      projectRepository.observeProjectDetails(projectId).collectLatest { details ->
        if (details != null) {
          _uiState.update { prev ->
            val resolvedRoleId = prev.selectedRoleId?.takeIf { id ->
              details.roles.any { it.id == id }
            } ?: details.roles.firstOrNull()?.id
            val canManage = details.status == ProjectStatus.ACTIVE &&
              ProjectPermissionKey.ROLE_MANAGE in details.myPermissions
            prev.copy(
              isLoading = false,
              colorHex = details.colorHex,
              canManageRoles = canManage,
              roles = details.roles,
              allPermissions = details.allPermissions,
              selectedRoleId = resolvedRoleId,
              errorMessage = null,
            )
          }
        }
      }
    }

    refresh()
  }

  fun onAction(action: RolesPermissionsAction) {
    when (action) {
      RolesPermissionsAction.Back -> viewModelScope.launch {
        _events.send(RolesPermissionsEvent.NavigateBack)
      }
      RolesPermissionsAction.Retry -> refresh()
      is RolesPermissionsAction.SelectRole -> {
        _uiState.update { it.copy(selectedRoleId = action.roleId) }
      }
      is RolesPermissionsAction.TogglePermission -> togglePermission(action.permissionKey, action.enabled)
      is RolesPermissionsAction.OpenCreateDialog -> {
        _uiState.update {
          it.copy(
            showCreateDialog = action.open,
            newRoleName = if (action.open) "" else it.newRoleName,
            newRoleError = null,
          )
        }
      }
      is RolesPermissionsAction.UpdateNewRoleName -> {
        _uiState.update { it.copy(newRoleName = action.name, newRoleError = null) }
      }
      RolesPermissionsAction.SubmitCreateRole -> submitCreateRole()
      is RolesPermissionsAction.OpenDeleteConfirm -> {
        _uiState.update { it.copy(showDeleteConfirm = action.open) }
      }
      RolesPermissionsAction.ConfirmDeleteRole -> confirmDeleteRole()
    }
  }

  private fun togglePermission(permissionKey: String, enabled: Boolean) {
    val projectId = currentProjectId ?: return
    val state = _uiState.value
    val role = state.selectedRole ?: return
    if (!state.canManageRoles || state.isSaving || role.name.equals("Organizer", ignoreCase = true)) return

    val updated = if (enabled) {
      role.permissions + permissionKey
    } else {
      role.permissions - permissionKey
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      when (val res = projectRepository.updateRole(projectId, role.id, permissionKeys = updated)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSaving = false) }
          _events.send(RolesPermissionsEvent.ShowMessage(UiText.StringResource(R.string.roles_updated_success)))
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isSaving = false) }
          _events.send(RolesPermissionsEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun submitCreateRole() {
    val projectId = currentProjectId ?: return
    val state = _uiState.value
    val cleanName = state.newRoleName.trim()
    if (cleanName.isEmpty()) {
      _uiState.update { it.copy(newRoleError = UiText.DynamicString("Enter a role name.")) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, newRoleError = null) }
      val defaultPerms = setOf(
        ProjectPermissionKey.SUMMARY_VIEW,
        ProjectPermissionKey.LEDGER_VIEW,
        ProjectPermissionKey.CHAT_VIEW,
      )
      when (val res = projectRepository.createRole(projectId, cleanName, defaultPerms)) {
        is AppResult.Success -> {
          _uiState.update {
            it.copy(
              isSaving = false,
              showCreateDialog = false,
              newRoleName = "",
              selectedRoleId = res.data.id,
            )
          }
          _events.send(RolesPermissionsEvent.ShowMessage(UiText.StringResource(R.string.roles_created_success)))
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isSaving = false, newRoleError = res.error.toUiText()) }
        }
      }
    }
  }

  private fun confirmDeleteRole() {
    val projectId = currentProjectId ?: return
    val role = _uiState.value.selectedRole ?: return
    if (role.isSystemDefault) return
    _uiState.update { it.copy(showDeleteConfirm = false, isSaving = true) }
    viewModelScope.launch {
      when (val res = projectRepository.deleteRole(projectId, role.id)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSaving = false, selectedRoleId = null) }
          _events.send(RolesPermissionsEvent.ShowMessage(UiText.StringResource(R.string.roles_deleted_success)))
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isSaving = false) }
          _events.send(RolesPermissionsEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun refresh() {
    val projectId = currentProjectId ?: return
    viewModelScope.launch {
      if (_uiState.value.roles.isEmpty()) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      }
      when (val result = projectRepository.refreshProjectDetails(projectId)) {
        is AppResult.Success -> {
          val details = result.data
          _uiState.update { prev ->
            val resolvedRoleId = prev.selectedRoleId?.takeIf { id ->
              details.roles.any { it.id == id }
            } ?: details.roles.firstOrNull()?.id
            val canManage = details.status == ProjectStatus.ACTIVE &&
              ProjectPermissionKey.ROLE_MANAGE in details.myPermissions
            prev.copy(
              isLoading = false,
              colorHex = details.colorHex,
              canManageRoles = canManage,
              roles = details.roles,
              allPermissions = details.allPermissions,
              selectedRoleId = resolvedRoleId,
              errorMessage = null,
            )
          }
        }
        is AppResult.Error -> {
          if (_uiState.value.roles.isEmpty()) {
            _uiState.update {
              it.copy(isLoading = false, errorMessage = result.error.toUiText())
            }
          }
        }
      }
    }
  }
}
