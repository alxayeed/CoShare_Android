package com.raindropstudio.coshare.data.remote.dto

import com.raindropstudio.coshare.data.remote.DecimalStringSerializer
import com.raindropstudio.coshare.data.remote.NullableDecimalStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProjectsOverviewDto(
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("portfolio_net_position") val portfolioNetPosition: String = "0",
  val projects: List<ProjectOverviewDto> = emptyList(),
  @SerialName("pending_invites") val pendingInvites: List<PendingInviteDto> = emptyList(),
)

@Serializable
data class ProjectOverviewDto(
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
  val status: String = "active",
  @SerialName("role_name") val roleName: String = "Partner",
  @SerialName("member_count") val memberCount: Int = 1,
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("vault_balance") val vaultBalance: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("total_expenses") val totalExpenses: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("my_net_position") val myNetPosition: String = "0",
)

@Serializable
data class InvitePartnerDto(
  @SerialName("user_id") val userId: String,
  @SerialName("full_name") val fullName: String,
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @SerialName("role_name") val roleName: String = "Partner",
)

@Serializable
data class PendingInviteDto(
  @SerialName("member_id") val memberId: String,
  @SerialName("project_id") val projectId: String,
  @SerialName("project_name") val projectName: String,
  val description: String? = null,
  val currency: String = "BDT",
  @SerialName("color_hex") val colorHex: String = "#0891B2",
  @SerialName("cover_photo_key") val coverPhotoKey: String? = null,
  @Serializable(with = NullableDecimalStringSerializer::class)
  @SerialName("target_capital") val targetCapital: String? = null,
  @SerialName("target_end_date") val targetEndDate: String? = null,
  @SerialName("expires_at") val expiresAt: String? = null,
  @SerialName("member_count") val memberCount: Int = 1,
  val partners: List<InvitePartnerDto> = emptyList(),
)

@Serializable
data class InvitePreviewDto(
  @SerialName("project_id") val projectId: String,
  @SerialName("project_name") val projectName: String,
  val description: String? = null,
  val currency: String = "BDT",
  @SerialName("color_hex") val colorHex: String = "#0891B2",
  @SerialName("cover_photo_key") val coverPhotoKey: String? = null,
  @Serializable(with = NullableDecimalStringSerializer::class)
  @SerialName("target_capital") val targetCapital: String? = null,
  @SerialName("target_end_date") val targetEndDate: String? = null,
  @SerialName("invite_code_expires_at") val inviteCodeExpiresAt: String? = null,
  @SerialName("my_membership_status") val myMembershipStatus: String? = null,
  val partners: List<InvitePartnerDto> = emptyList(),
)

@Serializable
data class ProjectRowDto(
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
  val status: String = "active",
  @SerialName("created_by") val createdBy: String = "",
)

@Serializable
data class CreateProjectRequest(
  val name: String,
  val description: String? = null,
  @SerialName("project_type") val projectType: String = "shared_business",
  val currency: String = "BDT",
  @SerialName("color_hex") val colorHex: String = "#0891B2",
  @SerialName("cover_photo_key") val coverPhotoKey: String? = null,
  @SerialName("target_capital") val targetCapital: String? = null,
  @SerialName("target_end_date") val targetEndDate: String? = null,
  @SerialName("partner_count") val partnerCount: Int? = null,
)

@Serializable
data class CreateProjectResponseDto(
  val id: String,
  @SerialName("invite_code") val inviteCode: String,
)

@Serializable
data class UpdateProjectRequest(
  val name: String? = null,
  val description: String? = null,
  @SerialName("color_hex") val colorHex: String? = null,
  @SerialName("cover_photo_key") val coverPhotoKey: String? = null,
  @SerialName("target_capital") val targetCapital: String? = null,
  @SerialName("target_end_date") val targetEndDate: String? = null,
  @SerialName("partner_count") val partnerCount: Int? = null,
)

@Serializable
data class JoinProjectResponseDto(
  @SerialName("project_id") val projectId: String,
  @SerialName("project_name") val projectName: String,
  @SerialName("member_id") val memberId: String,
)

@Serializable
data class RespondMembershipRequest(
  val accept: Boolean,
  @SerialName("placeholder_seat_id") val placeholderSeatId: String? = null,
)

@Serializable
data class PresignUploadRequest(
  @SerialName("project_id") val projectId: String,
  @SerialName("object_key") val objectKey: String,
)

@Serializable
data class PresignUploadResponseDto(
  @SerialName("upload_url") val uploadUrl: String,
  @SerialName("object_key") val objectKey: String,
  val token: String? = null,
  @SerialName("expires_in") val expiresIn: Long = 7200L,
)

@Serializable
data class SignedUrlResponseDto(
  val url: String,
  @SerialName("expires_in") val expiresIn: Long = 300L,
)
