package com.raindropstudio.coshare.feature.project.details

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
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuditLogViewModelTest {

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
  fun loadAndLoadMore_paginatesAndDeduplicates() = runTest {
    val page1 = (1..AuditLogViewModel.PAGE_SIZE).map { idx ->
      AuditLogItem(
        id = "al-$idx",
        actorId = "u-1",
        actorName = "Tanvir",
        action = "entry.created",
        entityType = "ledger_entry",
        entityId = "e-$idx",
        beforeStateSummary = null,
        afterStateSummary = "amount: 500",
        createdAt = Instant.parse("2026-12-01T10:00:00Z"),
      )
    }
    val page2 = listOf(
      page1.last(),
      AuditLogItem(
        id = "al-extra",
        actorId = "u-1",
        actorName = "Tanvir",
        action = "project.created",
        entityType = "project",
        entityId = "p-1",
        beforeStateSummary = null,
        afterStateSummary = "name: Bogra",
        createdAt = Instant.parse("2026-11-12T10:00:00Z"),
      ),
    )

    val repo = FakeAuditRepository(page1 = page1, page2 = page2)
    val viewModel = AuditLogViewModel(repo)
    viewModel.load("p-1")

    assertFalse(viewModel.uiState.value.isLoading)
    assertEquals(AuditLogViewModel.PAGE_SIZE, viewModel.uiState.value.items.size)
    assertTrue(viewModel.uiState.value.canLoadMore)

    viewModel.onAction(AuditLogAction.LoadMore)
    assertEquals(AuditLogViewModel.PAGE_SIZE + 1, viewModel.uiState.value.items.size)
    assertFalse(viewModel.uiState.value.canLoadMore)
  }

  private class FakeAuditRepository(
    private val page1: List<AuditLogItem>,
    private val page2: List<AuditLogItem>,
  ) : ProjectRepository {
    override fun observeDashboard(): Flow<ProjectsDashboard> = emptyFlow()
    override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> = emptyFlow()
    override fun observeProjectDetails(projectId: String): Flow<ProjectDetails?> = emptyFlow()
    override suspend fun refreshDashboard() = AppResult.Error(AppError.Unknown)
    override suspend fun refreshProjectDetails(projectId: String) = AppResult.Error(AppError.NotFound())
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
      AppResult.Success(ProjectInviteResult("CSH-1", null))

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

    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int): AppResult<List<AuditLogItem>> =
      AppResult.Success(if (offset == 0) page1 else page2)

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String) =
      AppResult.Success("http://localhost/$photoKey")
  }
}
