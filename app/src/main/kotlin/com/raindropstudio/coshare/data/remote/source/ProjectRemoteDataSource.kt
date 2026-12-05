package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.data.remote.CoShareApiClient
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.CreateProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.InvitePreviewDto
import com.raindropstudio.coshare.data.remote.dto.JoinProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.PresignUploadRequest
import com.raindropstudio.coshare.data.remote.dto.PresignUploadResponseDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRowDto
import com.raindropstudio.coshare.data.remote.dto.ProjectsOverviewDto
import com.raindropstudio.coshare.data.remote.dto.RespondMembershipRequest
import com.raindropstudio.coshare.data.remote.dto.SignedUrlResponseDto
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRequest
import io.ktor.http.ContentType
import io.ktor.http.encodeURLPathPart
import javax.inject.Inject
import javax.inject.Singleton

interface ProjectRemoteDataSource {
  suspend fun getProjectsOverview(): ProjectsOverviewDto

  suspend fun getProjectDetailsRaw(projectId: String): ProjectRowDto

  suspend fun createProject(request: CreateProjectRequest): CreateProjectResponseDto

  suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ProjectRowDto

  suspend fun getInvitePreview(inviteCode: String): InvitePreviewDto

  suspend fun joinByInviteCode(inviteCode: String): JoinProjectResponseDto

  suspend fun respondToMembership(
    projectId: String,
    memberId: String,
    accept: Boolean,
  )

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

  override suspend fun respondToMembership(
    projectId: String,
    memberId: String,
    accept: Boolean,
  ) {
    apiClient.postUnit(
      "/v1/projects/$projectId/members/$memberId/respond",
      RespondMembershipRequest(accept = accept),
    )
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
