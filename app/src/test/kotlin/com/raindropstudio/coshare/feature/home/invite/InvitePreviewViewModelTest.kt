package com.raindropstudio.coshare.feature.home.invite

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePartner
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.feature.ledger.FakeLedgerPreferencesRepo
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InvitePreviewViewModelTest {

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
  fun loadByCode_fetchesPreviewAndSignedCoverPhoto() = runTest {
    val repo = FakeInviteProjectRepository(
      previewByCodeResult = AppResult.Success(
        samplePreview(
          status = null,
          coverPhotoKey = "covers/p-inv/cover.jpg",
          memberId = null,
        ),
      ),
    )

    val viewModel = InvitePreviewViewModel(repo, FakeLedgerPreferencesRepo())
    viewModel.load(inviteCode = "CSH-JOIN99", projectId = null)

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals("Gazipur Dairy Pool", state.preview?.projectName)
    assertEquals("http://localhost/signed/covers/p-inv/cover.jpg", state.coverPhotoUrl)
  }

  @Test
  fun acceptInvitedProject_navigatesToProject() = runTest {
    val repo = FakeInviteProjectRepository(
      pendingPreviewResult = AppResult.Success(
        samplePreview(
          status = MembershipStatus.INVITED,
          coverPhotoKey = null,
          memberId = "m-1",
        ),
      ),
    )

    val viewModel = InvitePreviewViewModel(repo, FakeLedgerPreferencesRepo())
    viewModel.load(inviteCode = null, projectId = "p-inv")
    viewModel.onAction(InvitePreviewAction.AcceptOrRequestJoin)

    assertEquals(InvitePreviewEvent.NavigateToProject("p-inv"), viewModel.events.first())
    assertEquals(Triple("p-inv", "m-1", true), repo.respondedCall)
  }

  @Test
  fun declineInvitedProject_emitsShowMessageAndClose() = runTest {
    val repo = FakeInviteProjectRepository(
      pendingPreviewResult = AppResult.Success(
        samplePreview(
          status = MembershipStatus.INVITED,
          coverPhotoKey = null,
          memberId = "m-1",
        ),
      ),
    )

    val viewModel = InvitePreviewViewModel(repo, FakeLedgerPreferencesRepo())
    viewModel.load(inviteCode = null, projectId = "p-inv")
    viewModel.onAction(InvitePreviewAction.DeclineInvite)

    val event = viewModel.events.first()
    assertNotNull(event as? InvitePreviewEvent.ShowMessageAndClose)
    assertEquals(Triple("p-inv", "m-1", false), repo.respondedCall)
  }

  private fun samplePreview(
    status: MembershipStatus?,
    coverPhotoKey: String?,
    memberId: String?,
  ) = InvitePreview(
    projectId = "p-inv",
    projectName = "Gazipur Dairy Pool",
    description = "Joint farm batch",
    currency = "BDT",
    colorHex = "#0D9488",
    coverPhotoKey = coverPhotoKey,
    targetCapital = BigDecimal("100000"),
    targetEndDate = null,
    myMembershipStatus = status,
    partners = listOf(InvitePartner("u-1", "Rahim Uddin", null, "Organizer")),
    memberId = memberId,
  )

  private class FakeInviteProjectRepository(
    private val previewByCodeResult: AppResult<InvitePreview> = AppResult.Error(AppError.NotFound()),
    private val pendingPreviewResult: AppResult<InvitePreview> = AppResult.Error(AppError.NotFound()),
  ) : ProjectRepository {

    var respondedCall: Triple<String, String, Boolean>? = null

    override fun observeDashboard(): Flow<ProjectsDashboard> = emptyFlow()
    override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> = emptyFlow()
    override fun observeProjectDetails(projectId: String) = emptyFlow<com.raindropstudio.coshare.domain.model.ProjectDetails?>()
    override suspend fun refreshDashboard() = AppResult.Error(AppError.Unknown)
    override suspend fun refreshProjectDetails(projectId: String) = AppResult.Error(AppError.NotFound())
    override suspend fun getProjectEditable(projectId: String): AppResult<ProjectEditable> =
      AppResult.Error(AppError.NotFound())

    override suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult> =
      AppResult.Error(AppError.Unknown)

    override suspend fun updateProject(projectId: String, input: UpdateProjectInput) = AppResult.Success(Unit)
    override suspend fun uploadCoverPhoto(projectId: String, imageBytes: ByteArray, fileExtension: String) =
      AppResult.Success("key")

    override suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview> =
      previewByCodeResult

    override suspend fun getPendingInvitePreview(projectId: String): AppResult<InvitePreview> =
      pendingPreviewResult

    override suspend fun joinByInviteCode(inviteCode: String) = AppResult.Success(
      JoinProjectResult(projectId = "p-inv", projectName = "Gazipur Dairy Pool", memberId = "m-1"),
    )

    override suspend fun createInvite(
      projectId: String,
      email: String?,
      refreshCode: Boolean,
      placeholderSeatId: String?,
    ) =
      AppResult.Error(AppError.Unknown)

    override suspend fun respondToInvite(
      projectId: String,
      memberId: String,
      accept: Boolean,
      placeholderSeatId: String?,
    ): AppResult<Unit> {
      respondedCall = Triple(projectId, memberId, accept)
      return AppResult.Success(Unit)
    }

    override suspend fun removeOrLeaveMember(projectId: String, memberId: String) = AppResult.Success(Unit)
    override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String) = AppResult.Success(Unit)
    override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) = AppResult.Success(Unit)
    override suspend fun archiveProject(projectId: String) = AppResult.Success(Unit)
    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int) =
      AppResult.Success(emptyList<com.raindropstudio.coshare.domain.model.AuditLogItem>())

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String) =
      AppResult.Success("http://localhost/signed/$photoKey")
  }
}
