package com.raindropstudio.coshare.data.remote.dto

import com.raindropstudio.coshare.data.remote.DecimalStringSerializer
import com.raindropstudio.coshare.data.remote.NullableDecimalStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ProjectMemberDto(
  @SerialName("member_id") val memberId: String,
  @SerialName("user_id") val userId: String,
  @SerialName("full_name") val fullName: String,
  val email: String? = null,
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @SerialName("role_id") val roleId: String = "",
  @SerialName("role_name") val roleName: String = "Partner",
  val status: String = "active",
  @SerialName("joined_at") val joinedAt: String? = null,
  @SerialName("invite_expires_at") val inviteExpiresAt: String? = null,
)

@Serializable
data class PendingEmailInviteDto(
  val id: String,
  val email: String,
  @SerialName("role_name") val roleName: String = "Partner",
  @SerialName("expires_at") val expiresAt: String,
  @SerialName("created_at") val createdAt: String,
  @SerialName("placeholder_seat_id") val placeholderSeatId: String? = null,
)

@Serializable
data class UnclaimedPlaceholderSeatDto(
  val id: String,
  @SerialName("seat_number") val seatNumber: Int,
  val label: String,
  @Serializable(with = DecimalStringSerializer::class)
  val capital: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("waived_amount") val waivedAmount: String = "0",
)

@Serializable
data class ProjectRoleDto(
  val id: String,
  val name: String,
  @SerialName("is_system_default") val isSystemDefault: Boolean = false,
  val permissions: List<String> = emptyList(),
)

@Serializable
data class CreateProjectRoleRequest(
  val name: String,
  @SerialName("permission_keys") val permissionKeys: List<String>,
)

@Serializable
data class UpdateProjectRoleRequest(
  val name: String? = null,
  @SerialName("permission_keys") val permissionKeys: List<String>? = null,
)

@Serializable
data class AssignMemberRoleRequest(
  @SerialName("role_id") val roleId: String,
)

@Serializable
data class PermissionInfoDto(
  val key: String,
  val description: String,
  val module: String,
)

@Serializable
data class ProjectDetailsDto(
  val id: String,
  val name: String,
  val description: String? = null,
  @SerialName("project_type") val projectType: String = "shared_business",
  val currency: String = "BDT",
  @SerialName("color_hex") val colorHex: String = "#0891B2",
  @SerialName("cover_photo_key") val coverPhotoKey: String? = null,
  @Serializable(with = NullableDecimalStringSerializer::class)
  @SerialName("target_capital") val targetCapital: String? = null,
  @SerialName("target_end_date") val targetEndDate: String? = null,
  @SerialName("partner_count") val partnerCount: Int? = null,
  @SerialName("invite_code") val inviteCode: String = "",
  @SerialName("invite_code_expires_at") val inviteCodeExpiresAt: String? = null,
  val status: String = "active",
  @SerialName("created_by") val createdBy: String = "",
  @SerialName("my_user_id") val myUserId: String = "",
  @SerialName("my_permissions") val myPermissions: List<String> = emptyList(),
  val members: List<ProjectMemberDto> = emptyList(),
  @SerialName("email_invites") val emailInvites: List<PendingEmailInviteDto> = emptyList(),
  @SerialName("unclaimed_seats") val unclaimedSeats: List<UnclaimedPlaceholderSeatDto> = emptyList(),
  val roles: List<ProjectRoleDto> = emptyList(),
  @SerialName("all_permissions") val allPermissions: List<PermissionInfoDto> = emptyList(),
)

@Serializable
data class CreateInviteRequest(
  val email: String? = null,
  @SerialName("refresh_code") val refreshCode: Boolean = false,
  @SerialName("placeholder_seat_id") val placeholderSeatId: String? = null,
)

@Serializable
data class CreateInviteResponseDto(
  @SerialName("invite_code") val inviteCode: String,
  @SerialName("invite_code_expires_at") val inviteCodeExpiresAt: String? = null,
  @SerialName("invited_user_id") val invitedUserId: String? = null,
  @SerialName("pending_registration") val pendingRegistration: Boolean = false,
  @SerialName("email_invite_id") val emailInviteId: String? = null,
  @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class TransferOwnershipRequest(
  @SerialName("new_owner_user_id") val newOwnerUserId: String,
)

@Serializable
data class AuditLogDto(
  val id: String,
  @SerialName("actor_id") val actorId: String,
  @SerialName("actor_name") val actorName: String = "Partner",
  val action: String,
  @SerialName("entity_type") val entityType: String,
  @SerialName("entity_id") val entityId: String,
  @SerialName("before_state") val beforeState: JsonObject? = null,
  @SerialName("after_state") val afterState: JsonObject? = null,
  @SerialName("created_at") val createdAt: String,
)

@Serializable
data class ProjectMemberCapitalSummaryDto(
  @SerialName("member_id") val memberId: String,
  @SerialName("user_id") val userId: String,
  @Serializable(with = DecimalStringSerializer::class)
  val capital: String = "0",
)

@Serializable
data class ProjectCapitalSummaryDto(
  @SerialName("total_capital")
  @Serializable(with = DecimalStringSerializer::class)
  val totalCapital: String = "0",
  val members: List<ProjectMemberCapitalSummaryDto> = emptyList(),
)
