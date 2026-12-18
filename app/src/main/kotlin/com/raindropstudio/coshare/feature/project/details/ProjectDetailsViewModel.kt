package com.raindropstudio.coshare.feature.project.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class ProjectDetailsViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
  private val checkPermission: CheckPermissionUseCase,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ProjectDetailsUiState())
  val uiState: StateFlow<ProjectDetailsUiState> = _uiState.asStateFlow()

  private val _events = Channel<ProjectDetailsEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private var currentProjectId: String? = null
  private var observeJob: Job? = null
  private var copiedResetJob: Job? = null
  private var lastResolvedCoverKey: String? = null

  fun load(projectId: String) {
    if (currentProjectId == projectId) return
    currentProjectId = projectId
    lastResolvedCoverKey = null

    observeJob?.cancel()
    observeJob = viewModelScope.launch {
      projectRepository.observeProjectDetails(projectId)
        .collectLatest { details ->
          if (details != null) {
            applyDetails(details)
            resolveCoverPhotoIfNeeded(projectId, details.coverPhotoKey)
          }
        }
    }
    refresh(showRefreshing = false)
  }

  fun onAction(action: ProjectDetailsAction) {
    val projectId = currentProjectId ?: return
    when (action) {
      ProjectDetailsAction.Back -> emitEvent(ProjectDetailsEvent.NavigateBack)
      ProjectDetailsAction.Refresh -> refresh(showRefreshing = true)
      ProjectDetailsAction.OpenEdit -> emitEvent(ProjectDetailsEvent.NavigateToEdit(projectId))
      ProjectDetailsAction.OpenRolesPermissions -> emitEvent(ProjectDetailsEvent.NavigateToRoles(projectId))
      ProjectDetailsAction.OpenAuditLog -> emitEvent(ProjectDetailsEvent.NavigateToAuditLog(projectId))
      ProjectDetailsAction.CopyInviteCode -> copyInviteCode()
      ProjectDetailsAction.RefreshInviteCode -> refreshInviteCode(projectId)
      ProjectDetailsAction.ToggleInviteEmailBox -> {
        _uiState.update {
          it.copy(
            showInviteEmailBox = !it.showInviteEmailBox,
            inviteEmailError = null,
            inviteSentTo = null,
            invitePendingRegistration = false,
          )
        }
      }
      ProjectDetailsAction.DismissInviteBanner -> {
        _uiState.update { it.copy(inviteSentTo = null, invitePendingRegistration = false) }
      }
      is ProjectDetailsAction.InviteEmailChanged -> {
        _uiState.update { it.copy(inviteEmail = action.value, inviteEmailError = null) }
      }
      ProjectDetailsAction.SubmitEmailInvite -> submitEmailInvite(projectId)
      is ProjectDetailsAction.RespondToJoinRequest -> {
        respondToJoinRequest(projectId = projectId, memberId = action.memberId, accept = action.accept)
      }
      is ProjectDetailsAction.RequestRemoveMember -> {
        _uiState.update { it.copy(pendingConfirmDialog = ProjectDetailsDialog.RemoveMember(action.member)) }
      }
      is ProjectDetailsAction.RequestCancelEmailInvite -> {
        _uiState.update { it.copy(pendingConfirmDialog = ProjectDetailsDialog.CancelEmailInvite(action.invite)) }
      }
      is ProjectDetailsAction.RequestTransferOwnership -> {
        _uiState.update { it.copy(pendingConfirmDialog = ProjectDetailsDialog.TransferOwnership(action.member)) }
      }
      is ProjectDetailsAction.RequestChangeMemberRole -> {
        _uiState.update {
          it.copy(
            pendingConfirmDialog = ProjectDetailsDialog.ChangeMemberRole(
              member = action.member,
              selectedRoleId = action.member.roleId,
            ),
          )
        }
      }
      is ProjectDetailsAction.SelectMemberRole -> {
        _uiState.update { state ->
          val current = state.pendingConfirmDialog as? ProjectDetailsDialog.ChangeMemberRole
            ?: return@update state
          state.copy(pendingConfirmDialog = current.copy(selectedRoleId = action.roleId))
        }
      }
      ProjectDetailsAction.RequestArchiveProject -> {
        _uiState.update { it.copy(pendingConfirmDialog = ProjectDetailsDialog.ArchiveProject) }
      }
      ProjectDetailsAction.RequestLeaveProject -> {
        _uiState.update { it.copy(pendingConfirmDialog = ProjectDetailsDialog.LeaveProject) }
      }
      is ProjectDetailsAction.SelectClaimSeat -> {
        _uiState.update { state ->
          val current = state.pendingConfirmDialog as? ProjectDetailsDialog.ClaimUnclaimedSeat
            ?: return@update state
          state.copy(pendingConfirmDialog = current.copy(selectedSeatId = action.seatId))
        }
      }
      ProjectDetailsAction.DismissDialog -> {
        _uiState.update { it.copy(pendingConfirmDialog = null) }
      }
      ProjectDetailsAction.ConfirmDialog -> confirmPendingDialog(projectId)
    }
  }

  private fun refresh(showRefreshing: Boolean) {
    val projectId = currentProjectId ?: return
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = it.details == null && !showRefreshing,
          isRefreshing = showRefreshing,
          errorMessage = if (it.details == null) null else it.errorMessage,
        )
      }
      when (val result = projectRepository.refreshProjectDetails(projectId)) {
        is AppResult.Success -> {
          applyDetails(result.data)
          _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = null) }
          resolveCoverPhotoIfNeeded(projectId, result.data.coverPhotoKey)
        }
        is AppResult.Error -> {
          val hasDetails = _uiState.value.details != null
          _uiState.update {
            it.copy(
              isLoading = false,
              isRefreshing = false,
              errorMessage = if (!hasDetails) result.error.toUiText() else null,
            )
          }
          if (hasDetails) {
            _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
          }
        }
      }
    }
  }

  private fun applyDetails(details: ProjectDetails) {
    val active = details.members.filter { it.status == MembershipStatus.ACTIVE }
    val pending = details.members.filter { it.status == MembershipStatus.PENDING_APPROVAL }
    val invited = details.members.filter { it.status == MembershipStatus.INVITED }

    val removableIds = details.members
      .filter { member ->
        (member.status == MembershipStatus.ACTIVE || member.status == MembershipStatus.INVITED) &&
          checkPermission.canRemoveMember(
            permissions = details.myPermissions,
            projectStatus = details.status,
            targetUserId = member.userId,
            currentUserId = details.myUserId,
            targetRoleName = member.roleName,
          )
      }
      .map { it.memberId }
      .toSet()

    val canManageRoles = checkPermission.canManageRoles(details.myPermissions, details.status)
    val canTransferOwnership = checkPermission.canTransferOwnership(details.myPermissions, details.status)
    val transferUserIds = if (canTransferOwnership) {
      active.filter { it.userId != details.myUserId }.map { it.userId }.toSet()
    } else {
      emptySet()
    }
    val roleChangeMemberIds = if (canManageRoles) {
      active.filter { member ->
        member.userId != details.myUserId && !member.roleName.equals("Organizer", ignoreCase = true)
      }.map { it.memberId }.toSet()
    } else {
      emptySet()
    }

    val canInvite = checkPermission.canInviteMembers(details.myPermissions, details.status)
    val canCancelEmail = details.status == ProjectStatus.ACTIVE && (
      checkPermission(details.myPermissions, ProjectPermissionKey.INVITE_CANCEL) ||
        checkPermission(details.myPermissions, ProjectPermissionKey.MEMBER_INVITE) ||
        checkPermission(details.myPermissions, ProjectPermissionKey.MEMBER_REMOVE)
      )

    _uiState.update {
      it.copy(
        isLoading = false,
        details = details,
        errorMessage = null,
        activeMembers = active,
        pendingRequests = pending,
        invitedMembers = invited,
        pendingEmailInvites = details.pendingEmailInvites,
        unclaimedSeats = details.unclaimedSeats,
        canEditProject = checkPermission.canEditProject(details.myPermissions, details.status),
        canInviteMembers = canInvite,
        canCancelEmailInvites = canCancelEmail,
        canApproveRequests = checkPermission.canApproveJoinRequests(details.myPermissions, details.status),
        canViewAuditLog = checkPermission(details.myPermissions, ProjectPermissionKey.AUDIT_VIEW),
        canManageRoles = canManageRoles,
        canArchiveProject = details.status == ProjectStatus.ACTIVE &&
          checkPermission(details.myPermissions, ProjectPermissionKey.PROJECT_ARCHIVE),
        canLeaveProject = details.status == ProjectStatus.ACTIVE &&
          !details.isMyRoleOrganizer &&
          details.myMemberId != null,
        removableMemberIds = removableIds,
        transferEligibleUserIds = transferUserIds,
        roleChangeEligibleMemberIds = roleChangeMemberIds,
      )
    }
  }

  private fun resolveCoverPhotoIfNeeded(projectId: String, coverPhotoKey: String?) {
    if (coverPhotoKey.isNullOrBlank()) {
      lastResolvedCoverKey = null
      _uiState.update { it.copy(coverPhotoUrl = null) }
      return
    }
    if (coverPhotoKey == lastResolvedCoverKey && _uiState.value.coverPhotoUrl != null) return
    lastResolvedCoverKey = coverPhotoKey
    viewModelScope.launch {
      when (val signed = projectRepository.getSignedPhotoUrl(projectId, coverPhotoKey)) {
        is AppResult.Success -> _uiState.update { it.copy(coverPhotoUrl = signed.data) }
        // Forget the key so the next refresh tries again (a failed fetch must not be remembered as done).
        is AppResult.Error -> if (lastResolvedCoverKey == coverPhotoKey) lastResolvedCoverKey = null
      }
    }
  }

  private fun copyInviteCode() {
    val code = _uiState.value.details?.inviteCode?.takeIf { it.isNotBlank() } ?: return
    emitEvent(ProjectDetailsEvent.CopyToClipboard(code))
    _uiState.update { it.copy(copiedCode = true) }
    copiedResetJob?.cancel()
    copiedResetJob = viewModelScope.launch {
      delay(2.2.seconds)
      _uiState.update { it.copy(copiedCode = false) }
    }
  }

  private fun refreshInviteCode(projectId: String) {
    if (_uiState.value.isSubmittingAction) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingAction = true) }
      when (val result = projectRepository.createInvite(projectId = projectId, refreshCode = true)) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSubmittingAction = false) }
          _events.send(ProjectDetailsEvent.ShowMessage(UiText.StringResource(R.string.details_invite_code_refreshed)))
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isSubmittingAction = false) }
          _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
        }
      }
    }
  }

  private fun submitEmailInvite(projectId: String) {
    val trimmed = _uiState.value.inviteEmail.trim()
    if (trimmed.isEmpty()) {
      _uiState.update {
        it.copy(inviteEmailError = UiText.StringResource(R.string.details_invite_email_empty))
      }
      return
    }
    if (!EMAIL_REGEX.matches(trimmed)) {
      _uiState.update {
        it.copy(inviteEmailError = UiText.StringResource(R.string.details_invite_email_invalid))
      }
      return
    }
    val unclaimed = _uiState.value.unclaimedSeats
    if (unclaimed.isNotEmpty()) {
      _uiState.update {
        it.copy(
          pendingConfirmDialog = ProjectDetailsDialog.ClaimUnclaimedSeat(
            target = SeatClaimTarget.EmailInvite(trimmed),
            seats = unclaimed,
            selectedSeatId = unclaimed.first().id,
          ),
        )
      }
      return
    }
    performEmailInvite(projectId = projectId, email = trimmed, placeholderSeatId = null)
  }

  private fun performEmailInvite(
    projectId: String,
    email: String,
    placeholderSeatId: String?,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingAction = true, inviteEmailError = null) }
      when (
        val result = projectRepository.createInvite(
          projectId = projectId,
          email = email,
          placeholderSeatId = placeholderSeatId,
        )
      ) {
        is AppResult.Success -> {
          _uiState.update {
            it.copy(
              isSubmittingAction = false,
              inviteEmail = "",
              showInviteEmailBox = false,
              inviteSentTo = email,
              invitePendingRegistration = result.data.pendingRegistration,
            )
          }
        }
        is AppResult.Error -> {
          _uiState.update {
            it.copy(
              isSubmittingAction = false,
              inviteEmailError = result.error.toUiText(),
            )
          }
        }
      }
    }
  }

  private fun respondToJoinRequest(projectId: String, memberId: String, accept: Boolean) {
    val requester = _uiState.value.pendingRequests.firstOrNull { it.memberId == memberId }
    val unclaimed = _uiState.value.unclaimedSeats
    if (accept && requester != null && unclaimed.isNotEmpty()) {
      _uiState.update {
        it.copy(
          pendingConfirmDialog = ProjectDetailsDialog.ClaimUnclaimedSeat(
            target = SeatClaimTarget.JoinRequest(requester),
            seats = unclaimed,
            selectedSeatId = unclaimed.first().id,
          ),
        )
      }
      return
    }
    performRespondToJoinRequest(
      projectId = projectId,
      memberId = memberId,
      memberName = requester?.fullName.orEmpty(),
      accept = accept,
      placeholderSeatId = null,
    )
  }

  private fun performRespondToJoinRequest(
    projectId: String,
    memberId: String,
    memberName: String,
    accept: Boolean,
    placeholderSeatId: String?,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingAction = true) }
      when (
        val result = projectRepository.respondToInvite(
          projectId = projectId,
          memberId = memberId,
          accept = accept,
          placeholderSeatId = placeholderSeatId,
        )
      ) {
        is AppResult.Success -> {
          _uiState.update { it.copy(isSubmittingAction = false) }
          val msg = if (accept) {
            UiText.StringResource(R.string.details_request_approved, memberName)
          } else {
            UiText.StringResource(R.string.details_request_declined)
          }
          _events.send(ProjectDetailsEvent.ShowMessage(msg))
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isSubmittingAction = false) }
          _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
        }
      }
    }
  }

  private fun confirmPendingDialog(projectId: String) {
    val dialog = _uiState.value.pendingConfirmDialog ?: return
    _uiState.update { it.copy(pendingConfirmDialog = null) }
    if (dialog is ProjectDetailsDialog.ClaimUnclaimedSeat) {
      when (val target = dialog.target) {
        is SeatClaimTarget.EmailInvite -> {
          performEmailInvite(
            projectId = projectId,
            email = target.email,
            placeholderSeatId = dialog.selectedSeatId,
          )
        }
        is SeatClaimTarget.JoinRequest -> {
          performRespondToJoinRequest(
            projectId = projectId,
            memberId = target.member.memberId,
            memberName = target.member.fullName,
            accept = true,
            placeholderSeatId = dialog.selectedSeatId,
          )
        }
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingAction = true) }
      when (dialog) {
        is ProjectDetailsDialog.RemoveMember -> {
          when (val result = projectRepository.removeOrLeaveMember(projectId, dialog.member.memberId)) {
            is AppResult.Success -> {
              projectRepository.refreshProjectDetails(projectId)
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(UiText.StringResource(R.string.details_member_removed)))
            }
            is AppResult.Error -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
            }
          }
        }
        is ProjectDetailsDialog.CancelEmailInvite -> {
          when (val result = projectRepository.cancelEmailInvite(projectId, dialog.invite.id)) {
            is AppResult.Success -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(UiText.StringResource(R.string.details_email_invite_cancelled)))
            }
            is AppResult.Error -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
            }
          }
        }
        is ProjectDetailsDialog.TransferOwnership -> {
          when (val result = projectRepository.transferOwnership(projectId, dialog.member.userId)) {
            is AppResult.Success -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(UiText.StringResource(R.string.details_ownership_transferred)))
            }
            is AppResult.Error -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
            }
          }
        }
        is ProjectDetailsDialog.ChangeMemberRole -> {
          when (val result = projectRepository.assignMemberRole(projectId, dialog.member.memberId, dialog.selectedRoleId)) {
            is AppResult.Success -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(UiText.StringResource(R.string.details_role_updated)))
            }
            is AppResult.Error -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
            }
          }
        }
        ProjectDetailsDialog.ArchiveProject -> {
          when (val result = projectRepository.archiveProject(projectId)) {
            is AppResult.Success -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(UiText.StringResource(R.string.details_project_archived)))
            }
            is AppResult.Error -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
            }
          }
        }
        ProjectDetailsDialog.LeaveProject -> {
          val myMemberId = _uiState.value.details?.myMemberId
          if (myMemberId == null) {
            _uiState.update { it.copy(isSubmittingAction = false) }
            return@launch
          }
          when (val result = projectRepository.removeOrLeaveMember(projectId, myMemberId)) {
            is AppResult.Success -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(UiText.StringResource(R.string.details_left_project)))
              _events.send(ProjectDetailsEvent.NavigateHomeAfterLeave)
            }
            is AppResult.Error -> {
              _uiState.update { it.copy(isSubmittingAction = false) }
              _events.send(ProjectDetailsEvent.ShowMessage(result.error.toUiText()))
            }
          }
        }
      }
    }
  }

  private fun emitEvent(event: ProjectDetailsEvent) {
    viewModelScope.launch { _events.send(event) }
  }

  private companion object {
    val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
  }
}
