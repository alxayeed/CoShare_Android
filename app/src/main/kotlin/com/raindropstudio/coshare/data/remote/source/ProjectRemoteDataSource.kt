package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.data.remote.CoShareApiClient
import com.raindropstudio.coshare.data.remote.dto.AssignMemberRoleRequest
import com.raindropstudio.coshare.data.remote.dto.AuditLogDto
import com.raindropstudio.coshare.data.remote.dto.CreateInviteRequest
import com.raindropstudio.coshare.data.remote.dto.CreateInviteResponseDto
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.CreateProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRoleRequest
import com.raindropstudio.coshare.data.remote.dto.InvitePreviewDto
import com.raindropstudio.coshare.data.remote.dto.JoinProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.PresignUploadRequest
import com.raindropstudio.coshare.data.remote.dto.PresignUploadResponseDto
import com.raindropstudio.coshare.data.remote.dto.ProjectCapitalSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectDetailsDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRoleDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRowDto
import com.raindropstudio.coshare.data.remote.dto.ProjectsOverviewDto
import com.raindropstudio.coshare.data.remote.dto.RespondMembershipRequest
import com.raindropstudio.coshare.data.remote.dto.SignedUrlResponseDto
import com.raindropstudio.coshare.data.remote.dto.TransferOwnershipRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRoleRequest
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.http.encodeURLPathPart
import javax.inject.Inject
import javax.inject.Singleton

interface ProjectRemoteDataSource {
  suspend fun getProjectsOverview(): ProjectsOverviewDto

  suspend fun getProjectDetailsRaw(projectId: String): ProjectRowDto

  suspend fun getProjectDetails(projectId: String): ProjectDetailsDto

  suspend fun getProjectCapitalSummary(projectId: String): ProjectCapitalSummaryDto

  suspend fun createProject(request: CreateProjectRequest): CreateProjectResponseDto

  suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ProjectRowDto

  suspend fun getInvitePreview(inviteCode: String): InvitePreviewDto

  suspend fun joinByInviteCode(inviteCode: String): JoinProjectResponseDto

  suspend fun createInvite(projectId: String, request: CreateInviteRequest): CreateInviteResponseDto

  suspend fun respondToMembership(
    projectId: String,
    memberId: String,
    accept: Boolean,
    placeholderSeatId: String? = null,
  )

  suspend fun removeOrLeaveMember(projectId: String, memberId: String)

  suspend fun cancelEmailInvite(projectId: String, emailInviteId: String)

  suspend fun transferOwnership(projectId: String, newOwnerUserId: String)

  suspend fun createRole(projectId: String, request: CreateProjectRoleRequest): ProjectRoleDto

  suspend fun updateRole(projectId: String, roleId: String, request: UpdateProjectRoleRequest): ProjectRoleDto

  suspend fun deleteRole(projectId: String, roleId: String, fallbackRoleId: String? = null)

  suspend fun assignMemberRole(projectId: String, memberId: String, roleId: String)

  suspend fun archiveProject(projectId: String)

  suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int): List<AuditLogDto>

  suspend fun presignUpload(projectId: String, objectKey: String): PresignUploadResponseDto

  suspend fun uploadToSignedUrl(
    signedUrl: String,
    bytes: ByteArray,
    contentType: ContentType,
  )

  suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): SignedUrlResponseDto
}

@Singleton
class CoShareProjectRemoteDataSource @Inject constructor(
  private val apiClient: CoShareApiClient,
) : ProjectRemoteDataSource {

  override suspend fun getProjectsOverview(): ProjectsOverviewDto =
    apiClient.get("/v1/projects")

  override suspend fun getProjectDetailsRaw(projectId: String): ProjectRowDto =
    apiClient.get("/v1/projects/$projectId")

  override suspend fun getProjectDetails(projectId: String): ProjectDetailsDto =
    apiClient.get("/v1/projects/$projectId")

  override suspend fun getProjectCapitalSummary(projectId: String): ProjectCapitalSummaryDto =
    apiClient.get("/v1/projects/$projectId/summary")

  override suspend fun createProject(request: CreateProjectRequest): CreateProjectResponseDto =
    apiClient.post("/v1/projects", request)

  override suspend fun updateProject(
    projectId: String,
    request: UpdateProjectRequest,
  ): ProjectRowDto =
    apiClient.patch("/v1/projects/$projectId", request)

  override suspend fun getInvitePreview(inviteCode: String): InvitePreviewDto =
    apiClient.get("/v1/projects/invite-preview/${inviteCode.trim().encodeURLPathPart()}")

  override suspend fun joinByInviteCode(inviteCode: String): JoinProjectResponseDto =
    apiClient.postEmpty("/v1/projects/join/${inviteCode.trim().encodeURLPathPart()}")

  override suspend fun createInvite(
    projectId: String,
    request: CreateInviteRequest,
  ): CreateInviteResponseDto =
    apiClient.post("/v1/projects/$projectId/invites", request)

  override suspend fun respondToMembership(
    projectId: String,
    memberId: String,
    accept: Boolean,
    placeholderSeatId: String?,
  ) {
    apiClient.postUnit(
      "/v1/projects/$projectId/members/$memberId/respond",
      RespondMembershipRequest(accept = accept, placeholderSeatId = placeholderSeatId),
    )
  }

  override suspend fun removeOrLeaveMember(projectId: String, memberId: String) {
    apiClient.deleteUnit("/v1/projects/$projectId/members/$memberId")
  }

  override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String) {
    apiClient.deleteUnit("/v1/projects/$projectId/email-invites/$emailInviteId")
  }

  override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) {
    apiClient.postUnit(
      "/v1/projects/$projectId/transfer-ownership",
      TransferOwnershipRequest(newOwnerUserId = newOwnerUserId),
    )
  }

  override suspend fun createRole(
    projectId: String,
    request: CreateProjectRoleRequest,
  ): ProjectRoleDto =
    apiClient.post("/v1/projects/$projectId/roles", request)

  override suspend fun updateRole(
    projectId: String,
    roleId: String,
    request: UpdateProjectRoleRequest,
  ): ProjectRoleDto =
    apiClient.patch("/v1/projects/$projectId/roles/$roleId", request)

  override suspend fun deleteRole(projectId: String, roleId: String, fallbackRoleId: String?) {
    val suffix = fallbackRoleId?.let { "?fallback_role_id=${it.encodeURLPathPart()}" }.orEmpty()
    apiClient.deleteUnit("/v1/projects/$projectId/roles/$roleId$suffix")
  }

  override suspend fun assignMemberRole(projectId: String, memberId: String, roleId: String) {
    apiClient.patchUnit(
      "/v1/projects/$projectId/members/$memberId/role",
      AssignMemberRoleRequest(roleId = roleId),
    )
  }

  override suspend fun archiveProject(projectId: String) {
    apiClient.postEmptyUnit("/v1/projects/$projectId/archive")
  }

  override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int): List<AuditLogDto> =
    apiClient.get("/v1/projects/$projectId/audit-logs") {
      parameter("limit", limit)
      parameter("offset", offset)
    }

  override suspend fun presignUpload(
    projectId: String,
    objectKey: String,
  ): PresignUploadResponseDto =
    apiClient.post(
      "/v1/uploads/presign",
      PresignUploadRequest(projectId = projectId, objectKey = objectKey),
    )

  override suspend fun uploadToSignedUrl(
    signedUrl: String,
    bytes: ByteArray,
    contentType: ContentType,
  ) {
    apiClient.putBinary(signedUrl = signedUrl, bytes = bytes, contentType = contentType)
  }

  override suspend fun getSignedPhotoUrl(
    projectId: String,
    photoKey: String,
  ): SignedUrlResponseDto =
    apiClient.get("/v1/projects/$projectId/photos/${photoKey.trimStart('/').encodeURLPathPart()}")
}
