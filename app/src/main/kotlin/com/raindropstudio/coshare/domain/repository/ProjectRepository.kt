package com.raindropstudio.coshare.domain.repository

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuditLogItem
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectInviteResult
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectRole
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
  fun observeDashboard(): Flow<ProjectsDashboard>

  fun observeProjectOverview(projectId: String): Flow<ProjectOverview?>

  fun observeProjectDetails(projectId: String): Flow<ProjectDetails?>

  suspend fun refreshDashboard(): AppResult<ProjectsDashboard>

  suspend fun refreshProjectDetails(projectId: String): AppResult<ProjectDetails>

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

  suspend fun createInvite(
    projectId: String,
    email: String? = null,
    refreshCode: Boolean = false,
    placeholderSeatId: String? = null,
  ): AppResult<ProjectInviteResult>

  suspend fun respondToInvite(
    projectId: String,
    memberId: String,
    accept: Boolean,
    placeholderSeatId: String? = null,
  ): AppResult<Unit>

  suspend fun removeOrLeaveMember(
    projectId: String,
    memberId: String,
  ): AppResult<Unit>

  suspend fun cancelEmailInvite(
    projectId: String,
    emailInviteId: String,
  ): AppResult<Unit>

  suspend fun transferOwnership(
    projectId: String,
    newOwnerUserId: String,
  ): AppResult<Unit>

  suspend fun createRole(
    projectId: String,
    name: String,
    permissionKeys: Set<String>,
  ): AppResult<ProjectRole> = AppResult.Error(AppError.Unknown)

  suspend fun updateRole(
    projectId: String,
    roleId: String,
    name: String? = null,
    permissionKeys: Set<String>? = null,
  ): AppResult<ProjectRole> = AppResult.Error(AppError.Unknown)

  suspend fun deleteRole(
    projectId: String,
    roleId: String,
    fallbackRoleId: String? = null,
  ): AppResult<Unit> = AppResult.Error(AppError.Unknown)

  suspend fun assignMemberRole(
    projectId: String,
    memberId: String,
    roleId: String,
  ): AppResult<Unit> = AppResult.Error(AppError.Unknown)

  suspend fun archiveProject(projectId: String): AppResult<Unit>

  suspend fun getAuditLogs(
    projectId: String,
    limit: Int = 50,
    offset: Int = 0,
  ): AppResult<List<AuditLogItem>>

  suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): AppResult<String>
}
