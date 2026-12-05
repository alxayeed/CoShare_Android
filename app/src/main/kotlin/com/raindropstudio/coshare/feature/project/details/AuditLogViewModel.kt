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
class AuditLogViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(AuditLogUiState())
  val uiState: StateFlow<AuditLogUiState> = _uiState.asStateFlow()

  private val _events = Channel<AuditLogEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private var currentProjectId: String? = null
  private var observeThemeJob: Job? = null

  fun load(projectId: String) {
    if (currentProjectId == projectId) return
    currentProjectId = projectId

    observeThemeJob?.cancel()
    observeThemeJob = viewModelScope.launch {
      projectRepository.observeProjectDetails(projectId).collectLatest { details ->
        if (details != null) {
          _uiState.update { it.copy(colorHex = details.colorHex) }
        }
      }
    }

    fetchInitial(showRefreshing = false)
  }

  fun onAction(action: AuditLogAction) {
    when (action) {
      AuditLogAction.Back -> viewModelScope.launch {
        _events.send(AuditLogEvent.NavigateBack)
      }
      AuditLogAction.Refresh -> fetchInitial(showRefreshing = true)
      AuditLogAction.LoadMore -> loadMore()
    }
  }

  private fun fetchInitial(showRefreshing: Boolean) {
    val projectId = currentProjectId ?: return
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = it.items.isEmpty() && !showRefreshing,
          isRefreshing = showRefreshing,
          errorMessage = if (it.items.isEmpty()) null else it.errorMessage,
        )
      }
      when (val result = projectRepository.getAuditLogs(projectId = projectId, limit = PAGE_SIZE, offset = 0)) {
        is AppResult.Success -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              isRefreshing = false,
              items = result.data,
              canLoadMore = result.data.size >= PAGE_SIZE,
              errorMessage = null,
            )
          }
        }
        is AppResult.Error -> {
          val hasItems = _uiState.value.items.isNotEmpty()
          _uiState.update {
            it.copy(
              isLoading = false,
              isRefreshing = false,
              errorMessage = if (!hasItems) result.error.toUiText() else null,
            )
          }
          if (hasItems) {
            _events.send(AuditLogEvent.ShowError(result.error.toUiText()))
          }
        }
      }
    }
  }

  private fun loadMore() {
    val projectId = currentProjectId ?: return
    val current = _uiState.value
    if (current.isLoadingMore || !current.canLoadMore) return

    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingMore = true) }
      when (
        val result = projectRepository.getAuditLogs(
          projectId = projectId,
          limit = PAGE_SIZE,
          offset = current.items.size,
        )
      ) {
        is AppResult.Success -> {
          _uiState.update { prev ->
            val existingIds = prev.items.mapTo(HashSet()) { it.id }
            val merged = prev.items + result.data.filterNot { it.id in existingIds }
            prev.copy(
              isLoadingMore = false,
              items = merged,
              canLoadMore = result.data.size >= PAGE_SIZE,
            )
          }
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isLoadingMore = false) }
          _events.send(AuditLogEvent.ShowError(result.error.toUiText()))
        }
      }
    }
  }

  companion object {
    const val PAGE_SIZE = 30
  }
}
