package com.raindropstudio.coshare.domain.repository

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
  fun observeDashboard(): Flow<ProjectsDashboard>

  fun observeProjectOverview(projectId: String): Flow<ProjectOverview?>

  suspend fun refreshDashboard(): AppResult<ProjectsDashboard>

  suspend fun getProjectEditable(projectId: String): AppResult<ProjectEditable>

  suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult>

  suspend fun updateProject(projectId: String, input: UpdateProjectInput): AppResult<Unit>

  suspend fun uploadCoverPhoto(
    projectId: String,
    imageBytes: ByteArray,
    fileExtension: String = "jpg",
  ): AppResult<String>

  suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview>

  suspend fun getPendingInvitePreview(projectId: String): AppResult<InvitePreview>

  suspend fun joinByInviteCode(inviteCode: String): AppResult<JoinProjectResult>

  suspend fun respondToInvite(
    projectId: String,
    memberId: String,
    accept: Boolean,
  ): AppResult<Unit>

  suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): AppResult<String>
}
