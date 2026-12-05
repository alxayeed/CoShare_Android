package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.CreateProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.InvitePartnerDto
import com.raindropstudio.coshare.data.remote.dto.InvitePreviewDto
import com.raindropstudio.coshare.data.remote.dto.JoinProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.PendingInviteDto
import com.raindropstudio.coshare.data.remote.dto.PresignUploadResponseDto
import com.raindropstudio.coshare.data.remote.dto.ProjectOverviewDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRowDto
import com.raindropstudio.coshare.data.remote.dto.ProjectsOverviewDto
import com.raindropstudio.coshare.data.remote.dto.SignedUrlResponseDto
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRequest
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import io.ktor.http.ContentType
import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectRepositoryImplTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun refreshDashboard_cachesProjectsAndInvitesInDao() = runTest {
    val dao = FakeProjectDao()
    val remote = FakeProjectRemoteDataSource()
    val repo = ProjectRepositoryImpl(dao, remote, json)

    val result = repo.refreshDashboard()
    assertTrue(result is AppResult.Success)

    val dashboard = repo.observeDashboard().first()
    assertEquals(BigDecimal("26400.00"), dashboard.portfolioNetPosition)
    assertEquals(1, dashboard.projects.size)
    assertEquals("Bogra Agro Batch 01", dashboard.projects.single().name)
    assertEquals(1, dashboard.pendingInvites.size)
    assertEquals("Gazipur Dairy Pool", dashboard.pendingInvites.single().projectName)
  }

  @Test
  fun respondToInvite_deletesInviteAndRefreshesProjects() = runTest {
    val dao = FakeProjectDao()
    val remote = FakeProjectRemoteDataSource()
    val repo = ProjectRepositoryImpl(dao, remote, json)

    repo.refreshDashboard()
    val respond = repo.respondToInvite(projectId = "p-invite", memberId = "m-invite", accept = true)
    assertTrue(respond is AppResult.Success)

    val dashboard = repo.observeDashboard().first()
    assertTrue(dashboard.pendingInvites.isEmpty())
    assertEquals(2, dashboard.projects.size)
  }

  @Test
  fun createProject_uploadsRequestAndRefreshesDashboard() = runTest {
    val dao = FakeProjectDao()
    val remote = FakeProjectRemoteDataSource()
    val repo = ProjectRepositoryImpl(dao, remote, json)

    val created = repo.createProject(
      CreateProjectInput(
        name = "Mango Season 2026",
        colorHex = "#D97706",
        targetCapital = BigDecimal("100000"),
      ),
    )
    assertTrue(created is AppResult.Success)
    assertEquals("CSH-MANGO1", (created as AppResult.Success).data.inviteCode)

    val dashboard = repo.observeDashboard().first()
    assertTrue(dashboard.projects.any { it.name == "Mango Season 2026" })
  }

  private class FakeProjectDao : ProjectDao {
    private val projects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    private val invites = MutableStateFlow<List<PendingInviteEntity>>(emptyList())
    private val meta = MutableStateFlow<PortfolioMetaEntity?>(null)

    override fun observeProjects(): Flow<List<ProjectEntity>> = projects
    override fun observeProject(projectId: String): Flow<ProjectEntity?> =
      projects.map { list -> list.firstOrNull { it.id == projectId } }

    override fun observePendingInvites(): Flow<List<PendingInviteEntity>> = invites
    override suspend fun getPendingInviteByProjectId(projectId: String): PendingInviteEntity? =
      invites.value.firstOrNull { it.projectId == projectId }

    override fun observePortfolioMeta(): Flow<PortfolioMetaEntity?> = meta

    override suspend fun upsertProjects(items: List<ProjectEntity>) {
      projects.value = items
    }

    override suspend fun upsertPendingInvites(items: List<PendingInviteEntity>) {
      invites.value = items
    }

    override suspend fun upsertPortfolioMeta(meta: PortfolioMetaEntity) {
      this.meta.value = meta
    }

    override suspend fun clearProjects() {
      projects.value = emptyList()
    }

    override suspend fun clearPendingInvites() {
      invites.value = emptyList()
    }

    override suspend fun clearPortfolioMeta() {
      meta.value = null
    }

    override suspend fun deletePendingInvite(memberId: String) {
      invites.value = invites.value.filterNot { it.memberId == memberId }
    }
  }

  private class FakeProjectRemoteDataSource : ProjectRemoteDataSource {
    private val projectList = mutableListOf(
      ProjectOverviewDto(
        id = "p-1",
        name = "Bogra Agro Batch 01",
        currency = "BDT",
        colorHex = "#0891B2",
        roleName = "Organizer",
        memberCount = 4,
        vaultBalance = "48500",
        myNetPosition = "26400",
      ),
    )
    private val inviteList = mutableListOf(
      PendingInviteDto(
        memberId = "m-invite",
        projectId = "p-invite",
        projectName = "Gazipur Dairy Pool",
        currency = "BDT",
        colorHex = "#0D9488",
        memberCount = 5,
        partners = listOf(InvitePartnerDto("u-2", "Rahim Uddin", roleName = "Organizer")),
      ),
    )

    override suspend fun getProjectsOverview(): ProjectsOverviewDto = ProjectsOverviewDto(
      portfolioNetPosition = "26400",
      projects = projectList.toList(),
      pendingInvites = inviteList.toList(),
    )

    override suspend fun getProjectDetailsRaw(projectId: String): ProjectRowDto = ProjectRowDto(
      id = projectId,
      name = "Bogra Agro Batch 01",
    )

    override suspend fun createProject(request: CreateProjectRequest): CreateProjectResponseDto {
      projectList.add(
        0,
        ProjectOverviewDto(
          id = "p-new",
          name = request.name,
          description = request.description,
          currency = request.currency,
          colorHex = request.colorHex,
          roleName = "Organizer",
          memberCount = 1,
          vaultBalance = "0",
          myNetPosition = "0",
        ),
      )
      return CreateProjectResponseDto(id = "p-new", inviteCode = "CSH-MANGO1")
    }

    override suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ProjectRowDto =
      ProjectRowDto(id = projectId, name = request.name ?: "Updated")

    override suspend fun getInvitePreview(inviteCode: String): InvitePreviewDto = InvitePreviewDto(
      projectId = "p-invite",
      projectName = "Gazipur Dairy Pool",
    )

    override suspend fun joinByInviteCode(inviteCode: String): JoinProjectResponseDto =
      JoinProjectResponseDto(
        projectId = "p-invite",
        projectName = "Gazipur Dairy Pool",
        memberId = "m-joined",
      )

    override suspend fun respondToMembership(projectId: String, memberId: String, accept: Boolean) {
      inviteList.removeAll { it.memberId == memberId }
      if (accept) {
        projectList.add(
          ProjectOverviewDto(
            id = projectId,
            name = "Gazipur Dairy Pool",
            currency = "BDT",
            colorHex = "#0D9488",
            roleName = "Partner",
            memberCount = 6,
            vaultBalance = "0",
            myNetPosition = "0",
          ),
        )
      }
    }

    override suspend fun presignUpload(projectId: String, objectKey: String): PresignUploadResponseDto =
      PresignUploadResponseDto(uploadUrl = "http://localhost/upload", objectKey = objectKey)

    override suspend fun uploadToSignedUrl(signedUrl: String, bytes: ByteArray, contentType: ContentType) = Unit

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): SignedUrlResponseDto =
      SignedUrlResponseDto(url = "http://localhost/photo")
  }
}
