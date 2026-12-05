package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.mapper.toDomain
import com.raindropstudio.coshare.data.mapper.toEditableDomain
import com.raindropstudio.coshare.data.mapper.toEntity
import com.raindropstudio.coshare.data.mapper.toInvitePreview
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRequest
import com.raindropstudio.coshare.data.remote.safeCall
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import io.ktor.http.ContentType
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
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
        ),
      )
      Unit
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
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

  override suspend fun respondToInvite(
    projectId: String,
    memberId: String,
    accept: Boolean,
  ): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.respondToMembership(
        projectId = projectId,
        memberId = memberId,
        accept = accept,
      )
      projectDao.deletePendingInvite(memberId)
    }.also { result ->
      if (result is AppResult.Success) {
        refreshDashboard()
      }
    }

  override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): AppResult<String> =
    safeCall(json) {
      remoteDataSource.getSignedPhotoUrl(projectId = projectId, photoKey = photoKey).url
    }
}
