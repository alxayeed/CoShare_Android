package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.mapper.toDetailsEntity
import com.raindropstudio.coshare.data.mapper.toDomain
import com.raindropstudio.coshare.data.mapper.toEditableDomain
import com.raindropstudio.coshare.data.mapper.toEntity
import com.raindropstudio.coshare.data.mapper.toInvitePreview
import com.raindropstudio.coshare.data.mapper.toMemberEntities
import com.raindropstudio.coshare.data.remote.dto.AssignMemberRoleRequest
import com.raindropstudio.coshare.data.remote.dto.CreateInviteRequest
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRoleRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRoleRequest
import com.raindropstudio.coshare.data.remote.safeCall
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuditLogItem
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectInviteResult
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import io.ktor.http.ContentType
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@Singleton
class ProjectRepositoryImpl @Inject constructor(
  private val projectDao: ProjectDao,
  private val remoteDataSource: ProjectRemoteDataSource,
  private val json: Json,
) : ProjectRepository {

  override fun observeDashboard(): Flow<ProjectsDashboard> =
    combine(
      projectDao.observePortfolioMeta(),
      projectDao.observeProjects(),
      projectDao.observePendingInvites(),
    ) { meta, projectEntities, inviteEntities ->
      ProjectsDashboard(
        portfolioNetPosition = MoneyFormatter.parseOrZero(meta?.portfolioNetPosition),
        projects = projectEntities.map { it.toDomain() },
        pendingInvites = inviteEntities.map { it.toDomain(json) },
      )
    }

  override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> =
    projectDao.observeProject(projectId).map { it?.toDomain() }

  override fun observeProjectDetails(projectId: String): Flow<ProjectDetails?> =
    combine(
      projectDao.observeProjectDetails(projectId),
      projectDao.observeProjectMembers(projectId),
    ) { detailsEntity, memberEntities ->
      detailsEntity?.toDomain(members = memberEntities, json = json)
    }

  override suspend fun refreshDashboard(): AppResult<ProjectsDashboard> =
    safeCall(json) {
      val overviewDto = remoteDataSource.getProjectsOverview()
      val nowMs = System.currentTimeMillis()
      val meta = PortfolioMetaEntity(
        portfolioNetPosition = overviewDto.portfolioNetPosition,
        syncedAtEpochMs = nowMs,
      )
      val projectEntities = overviewDto.projects.mapIndexed { index, dto ->
        dto.toEntity(sortOrder = index, syncedAtMs = nowMs)
      }
      val inviteEntities = overviewDto.pendingInvites.map { it.toEntity(json) }
      projectDao.replaceDashboard(meta = meta, projects = projectEntities, invites = inviteEntities)

      ProjectsDashboard(
        portfolioNetPosition = MoneyFormatter.parseOrZero(overviewDto.portfolioNetPosition),
        projects = overviewDto.projects.map { it.toDomain() },
        pendingInvites = overviewDto.pendingInvites.map { it.toDomain() },
      )
    }

  override suspend fun refreshProjectDetails(projectId: String): AppResult<ProjectDetails> =
    safeCall(json) {
      val detailsDto = remoteDataSource.getProjectDetails(projectId)
      val summaryDto = try {
        remoteDataSource.getProjectCapitalSummary(projectId)
      } catch (e: CancellationException) {
        throw e
      } catch (_: Throwable) {
        null
      }
      val nowMs = System.currentTimeMillis()
      val detailsEntity = detailsDto.toDetailsEntity(json = json, syncedAtMs = nowMs)
      val memberEntities = detailsDto.toMemberEntities(summaryDto)
      projectDao.replaceProjectDetails(details = detailsEntity, members = memberEntities)
      detailsDto.toDomain(summaryDto)
    }

  override suspend fun getProjectEditable(projectId: String): AppResult<ProjectEditable> =
    safeCall(json) {
      remoteDataSource.getProjectDetailsRaw(projectId).toEditableDomain()
    }

  override suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult> =
    safeCall(json) {
      val created = remoteDataSource.createProject(
        CreateProjectRequest(
          name = input.name.trim(),
          description = input.description?.trim()?.takeIf { it.isNotEmpty() },
          projectType = input.projectType,
          currency = input.currency,
          colorHex = input.colorHex,
          coverPhotoKey = input.coverPhotoKey,
          targetCapital = input.targetCapital?.toPlainString(),
          targetEndDate = input.targetEndDate?.toString(),
          partnerCount = input.partnerCount,
        ),
      )
      created.toDomain()
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
      }
    }

  override suspend fun updateProject(projectId: String, input: UpdateProjectInput): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.updateProject(
        projectId = projectId,
        request = UpdateProjectRequest(
          name = input.name?.trim(),
          description = input.description?.trim(),
          colorHex = input.colorHex,
          coverPhotoKey = input.coverPhotoKey,
          targetCapital = input.targetCapital?.toPlainString(),
          targetEndDate = input.targetEndDate?.toString(),
          partnerCount = input.partnerCount,
        ),
      )
      Unit
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun uploadCoverPhoto(
    projectId: String,
    imageBytes: ByteArray,
    fileExtension: String,
  ): AppResult<String> =
    safeCall(json) {
      val cleanExt = fileExtension.lowercase().trimStart('.').ifBlank { "jpg" }
      val objectKey = "covers/${UUID.randomUUID()}.$cleanExt"
      val presign = remoteDataSource.presignUpload(projectId = projectId, objectKey = objectKey)
      val contentType = when (cleanExt) {
        "png" -> ContentType.Image.PNG
        else -> ContentType.Image.JPEG
      }
      remoteDataSource.uploadToSignedUrl(
        signedUrl = presign.uploadUrl,
        bytes = imageBytes,
        contentType = contentType,
      )
      presign.objectKey
    }

  override suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview> =
    safeCall(json) {
      remoteDataSource.getInvitePreview(inviteCode).toDomain()
    }

  override suspend fun getPendingInvitePreview(projectId: String): AppResult<InvitePreview> {
    val cached = projectDao.getPendingInviteByProjectId(projectId)
    if (cached != null) {
      return AppResult.Success(cached.toDomain(json).toInvitePreview())
    }
    return when (val refreshed = refreshDashboard()) {
      is AppResult.Error -> refreshed
      is AppResult.Success -> {
        val found = refreshed.data.pendingInvites.firstOrNull { it.projectId == projectId }
        if (found != null) {
          AppResult.Success(found.toInvitePreview())
        } else {
          AppResult.Error(AppError.NotFound())
        }
      }
    }
  }

  override suspend fun joinByInviteCode(inviteCode: String): AppResult<JoinProjectResult> =
    safeCall(json) {
      remoteDataSource.joinByInviteCode(inviteCode).toDomain()
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
      }
    }

  override suspend fun createInvite(
    projectId: String,
    email: String?,
    refreshCode: Boolean,
    placeholderSeatId: String?,
  ): AppResult<ProjectInviteResult> =
    safeCall(json) {
      remoteDataSource.createInvite(
        projectId = projectId,
        request = CreateInviteRequest(
          email = email?.trim()?.takeIf { it.isNotEmpty() },
          refreshCode = refreshCode,
          placeholderSeatId = placeholderSeatId,
        ),
      ).toDomain()
    }.also { result ->
      if (result is AppResult.Success) {
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun respondToInvite(
    projectId: String,
    memberId: String,
    accept: Boolean,
    placeholderSeatId: String?,
  ): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.respondToMembership(
        projectId = projectId,
        memberId = memberId,
        accept = accept,
        placeholderSeatId = placeholderSeatId,
      )
      projectDao.deletePendingInvite(memberId)
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun removeOrLeaveMember(
    projectId: String,
    memberId: String,
  ): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.removeOrLeaveMember(projectId = projectId, memberId = memberId)
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
      }
    }

  override suspend fun cancelEmailInvite(
    projectId: String,
    emailInviteId: String,
  ): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.cancelEmailInvite(projectId = projectId, emailInviteId = emailInviteId)
    }.also { result ->
      if (result is AppResult.Success) {
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun transferOwnership(
    projectId: String,
    newOwnerUserId: String,
  ): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.transferOwnership(projectId = projectId, newOwnerUserId = newOwnerUserId)
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun createRole(
    projectId: String,
    name: String,
    permissionKeys: Set<String>,
  ): AppResult<com.raindropstudio.coshare.domain.model.ProjectRole> =
    safeCall(json) {
      remoteDataSource.createRole(
        projectId = projectId,
        request = CreateProjectRoleRequest(
          name = name.trim(),
          permissionKeys = permissionKeys.sorted(),
        ),
      ).toDomain()
    }.also { result ->
      if (result is AppResult.Success) {
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun updateRole(
    projectId: String,
    roleId: String,
    name: String?,
    permissionKeys: Set<String>?,
  ): AppResult<com.raindropstudio.coshare.domain.model.ProjectRole> =
    safeCall(json) {
      remoteDataSource.updateRole(
        projectId = projectId,
        roleId = roleId,
        request = UpdateProjectRoleRequest(
          name = name?.trim()?.takeIf { it.isNotEmpty() },
          permissionKeys = permissionKeys?.sorted(),
        ),
      ).toDomain()
    }.also { result ->
      if (result is AppResult.Success) {
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun deleteRole(
    projectId: String,
    roleId: String,
    fallbackRoleId: String?,
  ): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.deleteRole(
        projectId = projectId,
        roleId = roleId,
        fallbackRoleId = fallbackRoleId,
      )
    }.also { result ->
      if (result is AppResult.Success) {
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun assignMemberRole(
    projectId: String,
    memberId: String,
    roleId: String,
  ): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.assignMemberRole(
        projectId = projectId,
        memberId = memberId,
        roleId = roleId,
      )
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun archiveProject(projectId: String): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.archiveProject(projectId = projectId)
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
        refreshProjectDetails(projectId)
      }
    }

  override suspend fun getAuditLogs(
    projectId: String,
    limit: Int,
    offset: Int,
  ): AppResult<List<AuditLogItem>> =
    safeCall(json) {
      remoteDataSource.getAuditLogs(projectId = projectId, limit = limit, offset = offset)
        .map { it.toDomain() }
    }

  override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): AppResult<String> =
    safeCall(json) {
      remoteDataSource.getSignedPhotoUrl(projectId = projectId, photoKey = photoKey).url
    }
}
