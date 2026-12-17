package com.raindropstudio.coshare.feature.home.invite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class InvitePreviewViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(InvitePreviewUiState())
  val uiState: StateFlow<InvitePreviewUiState> = _uiState.asStateFlow()

  private val _events = Channel<InvitePreviewEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private var targetCode: String? = null
  private var targetProjectId: String? = null

  fun load(inviteCode: String?, projectId: String?) {
    if (targetCode == inviteCode && targetProjectId == projectId && _uiState.value.preview != null) {
      return
    }
    targetCode = inviteCode?.trim()?.takeIf { it.isNotEmpty() }
    targetProjectId = projectId?.trim()?.takeIf { it.isNotEmpty() }
    fetchPreview()
  }

  fun onAction(action: InvitePreviewAction) {
    when (action) {
      InvitePreviewAction.Back -> {
        viewModelScope.launch { _events.send(InvitePreviewEvent.NavigateBack) }
      }
      InvitePreviewAction.Retry -> fetchPreview()
      InvitePreviewAction.AcceptOrRequestJoin -> submitAcceptOrJoin()
      InvitePreviewAction.DeclineInvite -> submitDecline()
      InvitePreviewAction.OpenProject -> {
        val projectId = _uiState.value.preview?.projectId ?: return
        viewModelScope.launch { _events.send(InvitePreviewEvent.NavigateToProject(projectId)) }
      }
    }
  }

  private fun fetchPreview() {
    val code = targetCode
    val projectId = targetProjectId
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null, inviteCode = code) }
      val result = when {
        code != null -> projectRepository.getInvitePreviewByCode(code)
        projectId != null -> projectRepository.getPendingInvitePreview(projectId)
        else -> {
          _uiState.update {
            it.copy(isLoading = false, errorMessage = UiText.StringResource(R.string.error_not_found))
          }
          return@launch
        }
      }

      when (result) {
        is AppResult.Success -> {
          val preferredCurrency = preferencesRepository.preferences.first().defaultCurrency
          _uiState.update {
            it.copy(
              isLoading = false,
              preview = result.data.copy(currency = preferredCurrency),
              errorMessage = null,
            )
          }
          val photoKey = result.data.coverPhotoKey
          if (!photoKey.isNullOrBlank()) {
            val signed = projectRepository.getSignedPhotoUrl(result.data.projectId, photoKey)
            if (signed is AppResult.Success) {
              _uiState.update { it.copy(coverPhotoUrl = signed.data) }
            }
          }
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = result.error.toUiText()) }
        }
      }
    }
  }

  private fun submitAcceptOrJoin() {
    val preview = _uiState.value.preview ?: return
    val memberId = preview.memberId
    val code = targetCode
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      if (preview.myMembershipStatus == MembershipStatus.INVITED && memberId != null) {
        when (val result = projectRepository.respondToInvite(preview.projectId, memberId, accept = true)) {
          is AppResult.Success -> {
            _uiState.update { it.copy(isSubmitting = false) }
            _events.send(InvitePreviewEvent.NavigateToProject(preview.projectId))
          }
          is AppResult.Error -> {
            _uiState.update { it.copy(isSubmitting = false) }
            _events.send(InvitePreviewEvent.ShowError(result.error.toUiText()))
          }
        }
      } else if (code != null) {
        when (val result = projectRepository.joinByInviteCode(code)) {
          is AppResult.Success -> {
            _uiState.update { it.copy(isSubmitting = false) }
            if (preview.myMembershipStatus == MembershipStatus.INVITED) {
              _events.send(InvitePreviewEvent.NavigateToProject(result.data.projectId))
            } else {
              _events.send(
                InvitePreviewEvent.ShowMessageAndClose(
                  UiText.StringResource(R.string.invite_request_sent, result.data.projectName),
                ),
              )
            }
          }
          is AppResult.Error -> {
            _uiState.update { it.copy(isSubmitting = false) }
            _events.send(InvitePreviewEvent.ShowError(result.error.toUiText()))
          }
        }
      } else {
        _uiState.update { it.copy(isSubmitting = false) }
      }
    }
  }

  private fun submitDecline() {
    val preview = _uiState.value.preview ?: return
    val memberId = preview.memberId
    if (preview.myMembershipStatus != MembershipStatus.INVITED || memberId == null) {
      viewModelScope.launch { _events.send(InvitePreviewEvent.NavigateBack) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val result = projectRepository.respondToInvite(preview.projectId, memberId, accept = false)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSubmitting = false) }
          _events.send(
            InvitePreviewEvent.ShowMessageAndClose(
              UiText.StringResource(R.string.invite_declined_success),
            ),
          )
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isSubmitting = false) }
          _events.send(InvitePreviewEvent.ShowError(result.error.toUiText()))
        }
      }
    }
  }
}
