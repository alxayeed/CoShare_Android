package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

object ProjectPermissionKey {
  const val PROJECT_UPDATE = "project:update"
  const val PROJECT_ARCHIVE = "project:archive"
  const val PROJECT_TRANSFER_OWNERSHIP = "project:transfer_ownership"
  const val MEMBER_INVITE = "member:invite"
  const val MEMBER_APPROVE = "member:approve"
  const val MEMBER_REMOVE = "member:remove"
  const val INVITE_CANCEL = "invite:cancel"
  const val SEAT_MANAGE = "seat:manage"
  const val ROLE_MANAGE = "role:manage"
  const val SUMMARY_VIEW = "summary:view"
  const val LEDGER_VIEW = "ledger:view"
  const val ENTRY_CREATE_PERSONAL = "entry:create:personal"
  const val ENTRY_CREATE_VAULT = "entry:create:vault"
  const val ENTRY_REVERSE_OWN = "entry:reverse:own"
  const val ENTRY_REVERSE_ANY = "entry:reverse:any"
  const val CHAT_VIEW = "chat:view"
  const val CHAT_SEND = "chat:send"
  const val CHAT_PIN = "chat:pin"
  const val CHAT_DELETE_ANY = "chat:delete:any"
  const val CHAT_MENTION_ALL = "chat:mention_all"
  const val AUDIT_VIEW = "audit:view"
  const val ENTRY_APPROVE_HELD = "entry:approve_held"
  const val CAPITAL_CALL_MANAGE = "capital_call:manage"
  const val CAPITAL_CALL_CLOSE = "capital_call:close"
  const val CAPITAL_CALL_DELETE = "capital_call:delete"
  const val ENTRY_DISTRIBUTE = "entry:distribute"
}

data class ProjectMember(
  val memberId: String,
  val userId: String,
  val fullName: String,
  val email: String?,
  val avatarUrl: String?,
  val roleId: String,
  val roleName: String,
  val status: MembershipStatus,
  val joinedAt: Instant?,
  val inviteExpiresAt: Instant? = null,
  val capital: BigDecimal? = null,
  val sharePercent: BigDecimal? = null,
)

data class PendingEmailInvite(
  val id: String,
  val email: String,
  val roleName: String,
  val expiresAt: Instant,
  val createdAt: Instant,
  val placeholderSeatId: String? = null,
)

data class UnclaimedPlaceholderSeat(
  val id: String,
  val seatNumber: Int,
  val label: String,
  val capital: BigDecimal,
  val waivedAmount: BigDecimal,
)

data class ProjectRole(
  val id: String,
  val name: String,
  val isSystemDefault: Boolean,
  val permissions: Set<String>,
)

data class PermissionInfo(
  val key: String,
  val description: String,
  val module: String,
)

data class ProjectDetails(
  val id: String,
  val name: String,
  val description: String?,
  val projectType: String,
  val currency: String,
  val colorHex: String,
  val partnerCount: Int? = null,
  val coverPhotoKey: String?,
  val targetCapital: BigDecimal?,
  val targetEndDate: LocalDate?,
  val inviteCode: String,
  val inviteCodeExpiresAt: Instant? = null,
  val status: ProjectStatus,
  val createdBy: String,
  val myUserId: String,
  val myPermissions: Set<String>,
  val members: List<ProjectMember>,
  val pendingEmailInvites: List<PendingEmailInvite> = emptyList(),
  val unclaimedSeats: List<UnclaimedPlaceholderSeat> = emptyList(),
  val roles: List<ProjectRole>,
  val allPermissions: List<PermissionInfo>,
) {
  val isMyRoleOrganizer: Boolean
    get() = members.firstOrNull { it.userId == myUserId }?.roleName.equals("Organizer", ignoreCase = true)

  val myMemberId: String?
    get() = members.firstOrNull { it.userId == myUserId }?.memberId
}

data class ProjectInviteResult(
  val inviteCode: String,
  val invitedUserId: String?,
  val inviteCodeExpiresAt: Instant? = null,
  val pendingRegistration: Boolean = false,
  val emailInviteId: String? = null,
  val expiresAt: Instant? = null,
)

data class AuditLogItem(
  val id: String,
  val actorId: String,
  val actorName: String,
  val action: String,
  val entityType: String,
  val entityId: String,
  val beforeStateSummary: String?,
  val afterStateSummary: String?,
  val createdAt: Instant,
)
