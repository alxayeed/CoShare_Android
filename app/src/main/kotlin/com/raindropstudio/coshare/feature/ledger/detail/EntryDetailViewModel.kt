package com.raindropstudio.coshare.feature.ledger.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = EntryDetailViewModel.Factory::class)
class EntryDetailViewModel @AssistedInject constructor(
  @Assisted("projectId") private val projectId: String,
  @Assisted("entryId") private val entryId: String,
  private val ledgerRepository: LedgerRepository,
  private val projectRepository: ProjectRepository,
  private val authRepository: AuthRepository,
  private val checkPermissionUseCase: CheckPermissionUseCase,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  @AssistedFactory
  interface Factory {
    fun create(
      @Assisted("projectId") projectId: String,
      @Assisted("entryId") entryId: String,
    ): EntryDetailViewModel
  }

  private val _uiState = MutableStateFlow(
    EntryDetailUiState(projectId = projectId, entryId = entryId),
  )
  val uiState: StateFlow<EntryDetailUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<EntryDetailEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<EntryDetailEvent> = _events.asSharedFlow()

  private var skipNextResumeRefresh = true

  init {
    observeProjectMetadata()
    loadDetail(isManualRefresh = false)
  }

  fun onAction(action: EntryDetailAction) {
    when (action) {
      EntryDetailAction.Refresh -> loadDetail(isManualRefresh = true)
      EntryDetailAction.ScreenResumed -> {
        if (skipNextResumeRefresh) {
          skipNextResumeRefresh = false
        } else {
          loadDetail(isManualRefresh = true)
        }
      }
      EntryDetailAction.OpenEdit -> {
        if (_uiState.value.canEditOrReverse) {
          _events.tryEmit(EntryDetailEvent.NavigateToEdit(projectId, entryId))
        }
      }
      is EntryDetailAction.ToggleReverseForm -> {
        _uiState.update {
          it.copy(
            showReverseForm = action.show,
            reverseReasonError = null,
            reverseReason = if (!action.show) "" else it.reverseReason,
          )
        }
      }
      is EntryDetailAction.UpdateReverseReason -> {
        _uiState.update { it.copy(reverseReason = action.reason, reverseReasonError = null) }
      }
      EntryDetailAction.ConfirmReverse -> confirmReverse()
      EntryDetailAction.DiscussInChat -> {
        _events.tryEmit(EntryDetailEvent.NavigateToChat(projectId, entryId))
      }
      EntryDetailAction.OpenPhotoZoom -> {
        _uiState.update { it.copy(showZoomPhotoDialog = true) }
      }
      EntryDetailAction.DismissPhotoZoom -> {
        _uiState.update { it.copy(showZoomPhotoDialog = false) }
      }
    }
  }

  private fun observeProjectMetadata() {
    viewModelScope.launch {
      combine(
        projectRepository.observeProjectDetails(projectId),
        preferencesRepository.preferences,
        ledgerRepository.observeCapitalCalls(projectId),
      ) { details, prefs, calls ->
        Triple(details, prefs.defaultCurrency, calls)
      }.collect { (details, preferredCurrency, calls) ->
        _uiState.update { state ->
          val (roundIndex, roundTitle) = resolveRoundLabel(state.detail?.entry?.capitalCallId, calls)
          if (details != null) {
            val currentUserId = details.myUserId.takeIf { it.isNotBlank() }
              ?: (authRepository.authState.value as? AuthState.Authenticated)?.user?.id.orEmpty()
            val canEdit = computeCanEditOrReverse(
              detail = state.detail,
              permissions = details.myPermissions,
              isOrganizer = details.isMyRoleOrganizer,
              currentUserId = currentUserId,
              projectStatus = details.status,
            )
            val projectCurrency = details.currency.ifBlank { preferredCurrency }
            state.copy(
              projectName = details.name,
              colorHex = details.colorHex,
              currency = projectCurrency,
              linkedRoundIndex = roundIndex,
              linkedRoundTitle = roundTitle,
              canEditOrReverse = canEdit,
            )
          } else {
            state.copy(
              currency = preferredCurrency,
              linkedRoundIndex = roundIndex,
              linkedRoundTitle = roundTitle,
            )
          }
        }
      }
    }
  }

  private fun loadDetail(isManualRefresh: Boolean) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = !isManualRefresh && it.detail == null,
          isRefreshing = isManualRefresh,
        )
      }

      var details = projectRepository.observeProjectDetails(projectId).firstOrNull()
      if (details == null) {
        when (val refreshed = projectRepository.refreshProjectDetails(projectId)) {
          is AppResult.Success -> details = refreshed.data
          is AppResult.Error -> Unit
        }
      }

      val fallbackCurrency = preferencesRepository.preferences.first().defaultCurrency
      val projectCurrency = details?.currency?.takeIf { it.isNotBlank() } ?: fallbackCurrency
      when (val res = ledgerRepository.getEntryDetail(projectId, entryId)) {
        is AppResult.Success -> {
          val detail = res.data
          val currentUserId = details?.myUserId?.takeIf { it.isNotBlank() }
            ?: (authRepository.authState.value as? AuthState.Authenticated)?.user?.id.orEmpty()
          val permissions = details?.myPermissions.orEmpty()
          val isOrganizer = details?.isMyRoleOrganizer ?: false

          val calls = ledgerRepository.observeCapitalCalls(projectId).firstOrNull().orEmpty()
          val (roundIndex, roundTitle) = resolveRoundLabel(detail.entry.capitalCallId, calls)

          _uiState.update {
            it.copy(
              isLoading = false,
              isRefreshing = false,
              detail = detail,
              projectName = details?.name ?: it.projectName,
              linkedRoundIndex = roundIndex,
              linkedRoundTitle = roundTitle,
              colorHex = details?.colorHex ?: it.colorHex,
              currency = projectCurrency,
              canEditOrReverse = computeCanEditOrReverse(
                detail = detail,
                permissions = permissions,
                isOrganizer = isOrganizer,
                currentUserId = currentUserId,
                projectStatus = details?.status ?: com.raindropstudio.coshare.domain.model.ProjectStatus.ACTIVE,
              ),
            )
          }

          val photoKey = detail.entry.photoKey
          if (!photoKey.isNullOrBlank()) {
            loadSignedPhotoUrl(photoKey)
          }
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
          _events.tryEmit(EntryDetailEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun loadSignedPhotoUrl(photoKey: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingPhoto = true) }
      when (val res = projectRepository.getSignedPhotoUrl(projectId, photoKey)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(signedPhotoUrl = res.data, isLoadingPhoto = false) }
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isLoadingPhoto = false) }
        }
      }
    }
  }

  private fun confirmReverse() {
    val reason = _uiState.value.reverseReason.trim()
    if (reason.isEmpty()) {
      _uiState.update {
        it.copy(reverseReasonError = UiText.StringResource(R.string.entry_detail_void_reason_error))
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isReversing = true) }
      when (val res = ledgerRepository.reverseEntry(projectId, entryId, reason)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isReversing = false, showReverseForm = false) }
          _events.tryEmit(
            EntryDetailEvent.ShowMessage(
              UiText.StringResource(R.string.entry_detail_voided_success),
            ),
          )
          _events.tryEmit(EntryDetailEvent.NavigateBackAfterReverse)
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isReversing = false) }
          _events.tryEmit(EntryDetailEvent.ShowMessage(res.error.toUiText()))
        }
      }
    }
  }

  private fun resolveRoundLabel(
    capitalCallId: String?,
    calls: List<CapitalCall>,
  ): Pair<Int?, String?> {
    if (capitalCallId.isNullOrBlank() || calls.isEmpty()) return null to null
    val ordered = calls.sortedWith(compareBy({ it.createdAt }, { it.id }))
    val index = ordered.indexOfFirst { it.id == capitalCallId }
    if (index < 0) return null to null
    return (index + 1) to ordered[index].title
  }

  private fun computeCanEditOrReverse(
    detail: LedgerEntryDetail?,
    permissions: Set<String>,
    isOrganizer: Boolean,
    currentUserId: String,
    projectStatus: com.raindropstudio.coshare.domain.model.ProjectStatus = com.raindropstudio.coshare.domain.model.ProjectStatus.ACTIVE,
  ): Boolean {
    if (projectStatus != com.raindropstudio.coshare.domain.model.ProjectStatus.ACTIVE) return false
    val entry = detail?.entry ?: return false
    if (entry.isVoided ||
      entry.entryType == LedgerEntryType.REVERSAL ||
      entry.entryType == LedgerEntryType.SEAT_CLAIM
    ) {
      return false
    }
    return checkPermissionUseCase.canReverseEntry(
      permissions = permissions,
      entryCreatedByUserId = entry.createdBy,
      currentUserId = currentUserId,
      projectStatus = projectStatus,
    )
  }
}
