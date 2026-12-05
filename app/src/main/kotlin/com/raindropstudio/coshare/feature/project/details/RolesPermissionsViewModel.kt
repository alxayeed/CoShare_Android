package com.raindropstudio.coshare.feature.project.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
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
            prev.copy(
              isLoading = false,
              colorHex = details.colorHex,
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
            prev.copy(
              isLoading = false,
              colorHex = details.colorHex,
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
