package com.raindropstudio.coshare.feature.project.details

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuditLogItem
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.PermissionInfo
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectInviteResult
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectRole
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RolesPermissionsViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun loadAndSelectRole_switchesActiveRoleTab() = runTest {
    val details = ProjectDetails(
      id = "p-1",
      name = "Bogra Agro",
      description = null,
      projectType = "shared_business",
      currency = "BDT",
      colorHex = "#0891B2",
      coverPhotoKey = null,
      targetCapital = null,
      targetEndDate = null,
      inviteCode = "CSH-123",
      status = ProjectStatus.ACTIVE,
      createdBy = "u-1",
      myUserId = "u-1",
      myPermissions = setOf(ProjectPermissionKey.PROJECT_UPDATE),
      members = emptyList(),
      roles = listOf(
        ProjectRole("r-1", "Organizer", true, setOf(ProjectPermissionKey.PROJECT_UPDATE, ProjectPermissionKey.CHAT_SEND)),
        ProjectRole("r-2", "Partner", true, setOf(ProjectPermissionKey.CHAT_SEND)),
      ),
      allPermissions = listOf(
        PermissionInfo(ProjectPermissionKey.PROJECT_UPDATE, "Update settings", "project"),
        PermissionInfo(ProjectPermissionKey.CHAT_SEND, "Send messages", "chat"),
      ),
    )

    val viewModel = RolesPermissionsViewModel(FakeRolesRepository(details))
    viewModel.load("p-1")

    assertFalse(viewModel.uiState.value.isLoading)
    assertEquals("Organizer", viewModel.uiState.value.selectedRole?.name)

    viewModel.onAction(RolesPermissionsAction.SelectRole("r-2"))
    assertEquals("Partner", viewModel.uiState.value.selectedRole?.name)
    assertEquals(setOf(ProjectPermissionKey.CHAT_SEND), viewModel.uiState.value.selectedRole?.permissions)
  }

  private class FakeRolesRepository(details: ProjectDetails) : ProjectRepository {
    private val detailsFlow = MutableStateFlow<ProjectDetails?>(details)
    override fun observeDashboard(): Flow<ProjectsDashboard> = emptyFlow()
    override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> = emptyFlow()
    override fun observeProjectDetails(projectId: String): Flow<ProjectDetails?> = detailsFlow
    override suspend fun refreshDashboard() = AppResult.Error(AppError.Unknown)
    override suspend fun refreshProjectDetails(projectId: String) = AppResult.Success(detailsFlow.value!!)
    override suspend fun getProjectEditable(projectId: String): AppResult<ProjectEditable> =
      AppResult.Error(AppError.NotFound())

    override suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult> =
      AppResult.Error(AppError.Unknown)

    override suspend fun updateProject(projectId: String, input: UpdateProjectInput) = AppResult.Success(Unit)
    override suspend fun uploadCoverPhoto(projectId: String, imageBytes: ByteArray, fileExtension: String) =
      AppResult.Success("k")

    override suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview> =
      AppResult.Error(AppError.NotFound())

    override suspend fun getPendingInvitePreview(projectId: String): AppResult<InvitePreview> =
      AppResult.Error(AppError.NotFound())

    override suspend fun joinByInviteCode(inviteCode: String) = AppResult.Success(
      JoinProjectResult("p-1", "Bogra", "m-1"),
    )

    override suspend fun createInvite(
      projectId: String,
      email: String?,
      refreshCode: Boolean,
      placeholderSeatId: String?,
    ) =
      AppResult.Success(ProjectInviteResult("CSH-123", null))

    override suspend fun respondToInvite(
      projectId: String,
      memberId: String,
      accept: Boolean,
      placeholderSeatId: String?,
    ) =
      AppResult.Success(Unit)

    override suspend fun removeOrLeaveMember(projectId: String, memberId: String) = AppResult.Success(Unit)
    override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String) = AppResult.Success(Unit)
    override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) = AppResult.Success(Unit)
    override suspend fun archiveProject(projectId: String) = AppResult.Success(Unit)
    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int) =
      AppResult.Success(emptyList<AuditLogItem>())

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String) =
      AppResult.Success("http://localhost/$photoKey")
  }
}
