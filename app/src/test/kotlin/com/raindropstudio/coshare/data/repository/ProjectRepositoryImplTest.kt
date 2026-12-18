package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectDetailsEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectMemberEntity
import com.raindropstudio.coshare.data.remote.dto.AuditLogDto
import com.raindropstudio.coshare.data.remote.dto.CreateInviteRequest
import com.raindropstudio.coshare.data.remote.dto.CreateInviteResponseDto
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.CreateProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRoleRequest
import com.raindropstudio.coshare.data.remote.dto.InvitePartnerDto
import com.raindropstudio.coshare.data.remote.dto.InvitePreviewDto
import com.raindropstudio.coshare.data.remote.dto.JoinProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.PendingEmailInviteDto
import com.raindropstudio.coshare.data.remote.dto.PendingInviteDto
import com.raindropstudio.coshare.data.remote.dto.PermissionInfoDto
import com.raindropstudio.coshare.data.remote.dto.PresignUploadResponseDto
import com.raindropstudio.coshare.data.remote.dto.ProjectCapitalSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectDetailsDto
import com.raindropstudio.coshare.data.remote.dto.ProjectMemberCapitalSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectMemberDto
import com.raindropstudio.coshare.data.remote.dto.ProjectOverviewDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRoleDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRowDto
import com.raindropstudio.coshare.data.remote.dto.ProjectsOverviewDto
import com.raindropstudio.coshare.data.remote.dto.SignedUrlResponseDto
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRoleRequest
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import io.ktor.http.ContentType
import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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
    assertEquals(java.time.Instant.parse("2026-12-13T10:00:00Z"), dashboard.pendingInvites.single().expiresAt)
  }

  @Test
  fun refreshProjectDetails_cachesDetailsMembersWithSharePercentAndAuditLogs() = runTest {
    val dao = FakeProjectDao()
    val remote = FakeProjectRemoteDataSource()
    val repo = ProjectRepositoryImpl(dao, remote, json)

    val result = repo.refreshProjectDetails("p-1")
    assertTrue(result is AppResult.Success)

    val details = repo.observeProjectDetails("p-1").first()!!
    assertEquals("CSH-BOGRA1", details.inviteCode)
    assertEquals(java.time.Instant.parse("2026-12-13T10:00:00Z"), details.inviteCodeExpiresAt)
    assertEquals(1, details.pendingEmailInvites.size)
    assertEquals("newpartner@coshare.test", details.pendingEmailInvites.single().email)
    assertTrue(details.myPermissions.contains(ProjectPermissionKey.MEMBER_INVITE))
    assertEquals(2, details.members.size)
    assertEquals(BigDecimal("60000.00"), details.members[0].capital)
    assertEquals(BigDecimal("60.00"), details.members[0].sharePercent)
    assertEquals(BigDecimal("40000.00"), details.members[1].capital)
    assertEquals(BigDecimal("40.00"), details.members[1].sharePercent)

    val logs = repo.getAuditLogs("p-1")
    assertTrue(logs is AppResult.Success)
    val audit = (logs as AppResult.Success).data.single()
    assertEquals("project.updated", audit.action)
    assertEquals(java.time.Instant.parse("2026-12-05T19:45:12.123456Z"), audit.createdAt)
    assertEquals("name: Old Name", audit.beforeStateSummary)
    assertEquals("name: Bogra Agro Batch 01", audit.afterStateSummary)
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

  @Test
  fun createInvite_preRegistrationAndCancelEmailInvite_updatesCachedDetails() = runTest {
    val dao = FakeProjectDao()
    val remote = FakeProjectRemoteDataSource()
    val repo = ProjectRepositoryImpl(dao, remote, json)

    val inviteResult = repo.createInvite(projectId = "p-1", email = "prereg@coshare.test")
    assertTrue(inviteResult is AppResult.Success)
    val data = (inviteResult as AppResult.Success).data
    assertTrue(data.pendingRegistration)
    assertEquals("ei-new", data.emailInviteId)
    assertEquals(java.time.Instant.parse("2026-12-13T10:00:00Z"), data.expiresAt)

    val detailsBeforeCancel = repo.observeProjectDetails("p-1").first()!!
    assertEquals(2, detailsBeforeCancel.pendingEmailInvites.size)

    val cancelResult = repo.cancelEmailInvite(projectId = "p-1", emailInviteId = "ei-new")
    assertTrue(cancelResult is AppResult.Success)

    val detailsAfterCancel = repo.observeProjectDetails("p-1").first()!!
    assertEquals(1, detailsAfterCancel.pendingEmailInvites.size)
  }

  private class FakeProjectDao : ProjectDao {
    private val projects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    private val details = MutableStateFlow<Map<String, ProjectDetailsEntity>>(emptyMap())
    private val members = MutableStateFlow<Map<String, List<ProjectMemberEntity>>>(emptyMap())
    private val invites = MutableStateFlow<List<PendingInviteEntity>>(emptyList())
    private val meta = MutableStateFlow<PortfolioMetaEntity?>(null)

    override fun observeProjects(): Flow<List<ProjectEntity>> = projects
    override fun observeProject(projectId: String): Flow<ProjectEntity?> =
      projects.map { list -> list.firstOrNull { it.id == projectId } }

    override fun observeProjectDetails(projectId: String): Flow<ProjectDetailsEntity?> =
      details.map { it[projectId] }

    override fun observeProjectMembers(projectId: String): Flow<List<ProjectMemberEntity>> =
      members.map { it[projectId].orEmpty() }

    override fun observePendingInvites(): Flow<List<PendingInviteEntity>> = invites
    override suspend fun getPendingInviteByProjectId(projectId: String): PendingInviteEntity? =
      invites.value.firstOrNull { it.projectId == projectId }

    override fun observePortfolioMeta(): Flow<PortfolioMetaEntity?> = meta

    override suspend fun upsertProjects(items: List<ProjectEntity>) {
      projects.value = items
    }

    override suspend fun upsertProjectDetails(details: ProjectDetailsEntity) {
      this.details.value = this.details.value + (details.projectId to details)
    }

    override suspend fun upsertProjectMembers(members: List<ProjectMemberEntity>) {
      val pid = members.firstOrNull()?.projectId ?: return
      this.members.value = this.members.value + (pid to members)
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

    override suspend fun clearProjectMembers(projectId: String) {
      members.value = members.value - projectId
    }

    override suspend fun deleteProjectDetails(projectId: String) {
      details.value = details.value - projectId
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
        expiresAt = "2026-12-13T10:00:00Z",
      ),
    )
    private val emailInvites = mutableListOf(
      PendingEmailInviteDto(
        id = "ei-1",
        email = "newpartner@coshare.test",
        roleName = "Partner",
        expiresAt = "2026-12-13T10:00:00Z",
        createdAt = "2026-12-06T10:00:00Z",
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

    override suspend fun getProjectDetails(projectId: String): ProjectDetailsDto = ProjectDetailsDto(
      id = projectId,
      name = "Bogra Agro Batch 01",
      inviteCode = "CSH-BOGRA1",
      inviteCodeExpiresAt = "2026-12-13T10:00:00Z",
      myUserId = "u-1",
      myPermissions = listOf("project:update", "member:invite", "audit:view"),
      members = listOf(
        ProjectMemberDto("m-1", "u-1", "Tanvir Rahman", "tanvir@coshare.test", null, "r-1", "Organizer", "active", "2026-11-12T10:00:00Z"),
        ProjectMemberDto("m-2", "u-2", "Rahim Uddin", "rahim@coshare.test", null, "r-2", "Partner", "active", "2026-11-12T12:00:00Z"),
      ),
      emailInvites = emailInvites.toList(),
      roles = listOf(
        ProjectRoleDto("r-1", "Organizer", true, listOf("project:update", "member:invite", "audit:view")),
        ProjectRoleDto("r-2", "Partner", true, listOf("audit:view")),
      ),
      allPermissions = listOf(
        PermissionInfoDto("project:update", "Update project settings", "project"),
        PermissionInfoDto("member:invite", "Invite partners", "member"),
        PermissionInfoDto("audit:view", "View audit log", "audit"),
      ),
    )

    override suspend fun getProjectCapitalSummary(projectId: String): ProjectCapitalSummaryDto =
      ProjectCapitalSummaryDto(
        totalCapital = "100000",
        members = listOf(
          ProjectMemberCapitalSummaryDto("m-1", "u-1", "60000"),
          ProjectMemberCapitalSummaryDto("m-2", "u-2", "40000"),
        ),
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

    override suspend fun createInvite(projectId: String, request: CreateInviteRequest): CreateInviteResponseDto {
      val email = request.email
      return if (email != null && email == "prereg@coshare.test") {
        emailInvites.add(
          PendingEmailInviteDto(
            id = "ei-new",
            email = email,
            roleName = "Partner",
            expiresAt = "2026-12-13T10:00:00Z",
            createdAt = "2026-12-06T10:00:00Z",
          ),
        )
        CreateInviteResponseDto(
          inviteCode = "CSH-BOGRA1",
          inviteCodeExpiresAt = "2026-12-13T10:00:00Z",
          invitedUserId = null,
          pendingRegistration = true,
          emailInviteId = "ei-new",
          expiresAt = "2026-12-13T10:00:00Z",
        )
      } else {
        CreateInviteResponseDto(inviteCode = "CSH-BOGRA1", invitedUserId = "u-3")
      }
    }

    override suspend fun respondToMembership(
      projectId: String,
      memberId: String,
      accept: Boolean,
      placeholderSeatId: String?,
    ) {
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

    override suspend fun removeOrLeaveMember(projectId: String, memberId: String) = Unit
    override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String) {
      emailInvites.removeAll { it.id == emailInviteId }
    }
    override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) = Unit
    override suspend fun archiveProject(projectId: String) = Unit

    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int): List<AuditLogDto> =
      listOf(
        AuditLogDto(
          id = "al-1",
          actorId = "u-1",
          actorName = "Tanvir Rahman",
          action = "project.updated",
          entityType = "project",
          entityId = projectId,
          beforeState = buildJsonObject {
            put("name", "Old Name")
            put("currency", "BDT")
          },
          afterState = buildJsonObject {
            put("name", "Bogra Agro Batch 01")
            put("currency", "BDT")
          },
          createdAt = "2026-12-05T19:45:12.123456+00:00",
        ),
      )

    override suspend fun presignUpload(projectId: String, objectKey: String): PresignUploadResponseDto =
      PresignUploadResponseDto(uploadUrl = "http://localhost/upload", objectKey = objectKey)

    override suspend fun uploadToSignedUrl(signedUrl: String, bytes: ByteArray, contentType: ContentType) = Unit

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): SignedUrlResponseDto =
      SignedUrlResponseDto(url = "http://localhost/photo")

    override suspend fun createRole(projectId: String, request: CreateProjectRoleRequest): ProjectRoleDto =
      ProjectRoleDto("r-new", request.name, false, request.permissionKeys)

    override suspend fun updateRole(projectId: String, roleId: String, request: UpdateProjectRoleRequest): ProjectRoleDto =
      ProjectRoleDto(roleId, request.name ?: "Custom", false, request.permissionKeys ?: emptyList())

    override suspend fun deleteRole(projectId: String, roleId: String, fallbackRoleId: String?) = Unit

    override suspend fun assignMemberRole(projectId: String, memberId: String, roleId: String) = Unit
  }
}
