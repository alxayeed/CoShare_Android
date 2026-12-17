package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class ProjectStatus {
  ACTIVE,
  ARCHIVED,
}

enum class MembershipStatus(val wireValue: String) {
  PENDING_APPROVAL("pending_approval"),
  INVITED("invited"),
  ACTIVE("active"),
  REJECTED("rejected"),
  LEFT("left"),
  REMOVED("removed");

  companion object {
    fun fromWire(value: String?): MembershipStatus? =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) }
  }
}

data class ProjectOverview(
  val id: String,
  val name: String,
  val description: String?,
  val projectType: String,
  val currency: String,
  val colorHex: String,
  val coverPhotoKey: String?,
  val targetCapital: BigDecimal?,
  val targetEndDate: LocalDate?,
  val status: ProjectStatus,
  val roleName: String,
  val memberCount: Int,
  val vaultBalance: BigDecimal,
  val totalExpenses: BigDecimal = BigDecimal.ZERO,
  val myNetPosition: BigDecimal,
)

data class InvitePartner(
  val userId: String,
  val fullName: String,
  val avatarUrl: String?,
  val roleName: String,
)

data class PendingInvite(
  val memberId: String,
  val projectId: String,
  val projectName: String,
  val description: String?,
  val currency: String,
  val colorHex: String,
  val coverPhotoKey: String?,
  val targetCapital: BigDecimal?,
  val targetEndDate: LocalDate?,
  val memberCount: Int,
  val partners: List<InvitePartner>,
  val expiresAt: Instant? = null,
)

data class ProjectsDashboard(
  val portfolioNetPosition: BigDecimal,
  val projects: List<ProjectOverview>,
  val pendingInvites: List<PendingInvite>,
)

data class InvitePreview(
  val projectId: String,
  val projectName: String,
  val description: String?,
  val currency: String,
  val colorHex: String,
  val coverPhotoKey: String?,
  val targetCapital: BigDecimal?,
  val targetEndDate: LocalDate?,
  val myMembershipStatus: MembershipStatus?,
  val partners: List<InvitePartner>,
  val memberId: String? = null,
  val inviteCodeExpiresAt: Instant? = null,
  val expiresAt: Instant? = null,
)

data class ProjectEditable(
  val id: String,
  val name: String,
  val description: String?,
  val projectType: String,
  val currency: String,
  val colorHex: String,
  val coverPhotoKey: String?,
  val targetCapital: BigDecimal?,
  val targetEndDate: LocalDate?,
  val status: ProjectStatus,
  val partnerCount: Int? = null,
)

data class CreateProjectInput(
  val name: String,
  val description: String? = null,
  val projectType: String = "shared_business",
  val currency: String = "BDT",
  val colorHex: String = "#0891B2",
  val coverPhotoKey: String? = null,
  val targetCapital: BigDecimal? = null,
  val targetEndDate: LocalDate? = null,
  val partnerCount: Int? = null,
)

data class UpdateProjectInput(
  val name: String? = null,
  val description: String? = null,
  val colorHex: String? = null,
  val coverPhotoKey: String? = null,
  val targetCapital: BigDecimal? = null,
  val targetEndDate: LocalDate? = null,
  val partnerCount: Int? = null,
)

data class CreatedProjectResult(
  val id: String,
  val inviteCode: String,
)

data class JoinProjectResult(
  val projectId: String,
  val projectName: String,
  val memberId: String,
)
