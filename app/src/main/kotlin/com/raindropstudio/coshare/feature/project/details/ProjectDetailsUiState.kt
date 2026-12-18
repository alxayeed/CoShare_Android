package com.raindropstudio.coshare.feature.project.details

import androidx.compose.runtime.Immutable
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.PendingEmailInvite
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectMember
import com.raindropstudio.coshare.domain.model.UnclaimedPlaceholderSeat

@Immutable
data class ProjectDetailsUiState(
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val isSubmittingAction: Boolean = false,
  val details: ProjectDetails? = null,
  val coverPhotoUrl: String? = null,
  val errorMessage: UiText? = null,
  val activeMembers: List<ProjectMember> = emptyList(),
  val pendingRequests: List<ProjectMember> = emptyList(),
  val invitedMembers: List<ProjectMember> = emptyList(),
  val pendingEmailInvites: List<PendingEmailInvite> = emptyList(),
  val unclaimedSeats: List<UnclaimedPlaceholderSeat> = emptyList(),
  val canEditProject: Boolean = false,
  val canInviteMembers: Boolean = false,
  val canCancelEmailInvites: Boolean = false,
  val canApproveRequests: Boolean = false,
  val canViewAuditLog: Boolean = false,
  val canManageRoles: Boolean = false,
  val canArchiveProject: Boolean = false,
  val canLeaveProject: Boolean = false,
  val removableMemberIds: Set<String> = emptySet(),
  val transferEligibleUserIds: Set<String> = emptySet(),
  val roleChangeEligibleMemberIds: Set<String> = emptySet(),
  val showInviteEmailBox: Boolean = false,
  val inviteEmail: String = "",
  val inviteEmailError: UiText? = null,
  val inviteSentTo: String? = null,
  val invitePendingRegistration: Boolean = false,
  val copiedCode: Boolean = false,
  val pendingConfirmDialog: ProjectDetailsDialog? = null,
)

sealed interface SeatClaimTarget {
  data class EmailInvite(val email: String) : SeatClaimTarget
  data class JoinRequest(val member: ProjectMember) : SeatClaimTarget
}

sealed interface ProjectDetailsDialog {
  data class RemoveMember(val member: ProjectMember) : ProjectDetailsDialog
  data class CancelEmailInvite(val invite: PendingEmailInvite) : ProjectDetailsDialog
  data class TransferOwnership(val member: ProjectMember) : ProjectDetailsDialog
  data class ChangeMemberRole(val member: ProjectMember, val selectedRoleId: String) : ProjectDetailsDialog
  data class ClaimUnclaimedSeat(
    val target: SeatClaimTarget,
    val seats: List<UnclaimedPlaceholderSeat>,
    val selectedSeatId: String?,
  ) : ProjectDetailsDialog
  data object ArchiveProject : ProjectDetailsDialog
  data object LeaveProject : ProjectDetailsDialog
}

sealed interface ProjectDetailsAction {
  data object Back : ProjectDetailsAction
  data object Refresh : ProjectDetailsAction
  data object OpenEdit : ProjectDetailsAction
  data object CopyInviteCode : ProjectDetailsAction
  data object RefreshInviteCode : ProjectDetailsAction
  data object ToggleInviteEmailBox : ProjectDetailsAction
  data object DismissInviteBanner : ProjectDetailsAction
  data class InviteEmailChanged(val value: String) : ProjectDetailsAction
  data object SubmitEmailInvite : ProjectDetailsAction
  data class RespondToJoinRequest(val memberId: String, val accept: Boolean) : ProjectDetailsAction
  data class RequestRemoveMember(val member: ProjectMember) : ProjectDetailsAction
  data class RequestCancelEmailInvite(val invite: PendingEmailInvite) : ProjectDetailsAction
  data class RequestTransferOwnership(val member: ProjectMember) : ProjectDetailsAction
  data class RequestChangeMemberRole(val member: ProjectMember) : ProjectDetailsAction
  data class SelectMemberRole(val roleId: String) : ProjectDetailsAction
  data object RequestArchiveProject : ProjectDetailsAction
  data object RequestLeaveProject : ProjectDetailsAction
  data class SelectClaimSeat(val seatId: String?) : ProjectDetailsAction
  data object DismissDialog : ProjectDetailsAction
  data object ConfirmDialog : ProjectDetailsAction
  data object OpenRolesPermissions : ProjectDetailsAction
  data object OpenAuditLog : ProjectDetailsAction
}

sealed interface ProjectDetailsEvent {
  data object NavigateBack : ProjectDetailsEvent
  data object NavigateHomeAfterLeave : ProjectDetailsEvent
  data class NavigateToEdit(val projectId: String) : ProjectDetailsEvent
  data class NavigateToRoles(val projectId: String) : ProjectDetailsEvent
  data class NavigateToAuditLog(val projectId: String) : ProjectDetailsEvent
  data class CopyToClipboard(val code: String) : ProjectDetailsEvent
  data class ShowMessage(val message: UiText) : ProjectDetailsEvent
}
