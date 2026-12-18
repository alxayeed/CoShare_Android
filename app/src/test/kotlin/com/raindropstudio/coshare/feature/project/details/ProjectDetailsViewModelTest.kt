package com.raindropstudio.coshare.feature.project.details

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuditLogItem
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.PendingEmailInvite
import com.raindropstudio.coshare.domain.model.PermissionInfo
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectInviteResult
import com.raindropstudio.coshare.domain.model.ProjectMember
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectRole
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.UnclaimedPlaceholderSeat
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import java.math.BigDecimal
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import com.raindropstudio.coshare.feature.ledger.FakeLedgerPreferencesRepo
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectDetailsViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()
  private val checkPermission = CheckPermissionUseCase()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun loadAsOrganizer_computesRbacCapabilitiesAndPartitionsMembers() = runTest {
    val repo = FakeDetailsProjectRepository(sampleDetails(asOrganizer = true))
    val viewModel = ProjectDetailsViewModel(repo, checkPermission, FakeLedgerPreferencesRepo())

    viewModel.load("p-1")

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertTrue(state.canEditProject)
    assertTrue(state.canInviteMembers)
    assertTrue(state.canCancelEmailInvites)
    assertTrue(state.canApproveRequests)
    assertTrue(state.canViewAuditLog)
    assertTrue(state.canArchiveProject)
    assertFalse(state.canLeaveProject)
    assertEquals(2, state.activeMembers.size)
    assertEquals(1, state.pendingRequests.size)
    assertEquals(1, state.invitedMembers.size)
    assertEquals(1, state.pendingEmailInvites.size)
    assertEquals(setOf("m-2", "m-4"), state.removableMemberIds)
    assertEquals(setOf("u-2"), state.transferEligibleUserIds)
  }

  @Test
  fun loadAsPartner_allowsLeavingAndDisallowsGovernanceMutations() = runTest {
    val repo = FakeDetailsProjectRepository(sampleDetails(asOrganizer = false))
    val viewModel = ProjectDetailsViewModel(repo, checkPermission, FakeLedgerPreferencesRepo())

    viewModel.load("p-1")

    val state = viewModel.uiState.value
    assertFalse(state.canEditProject)
    assertFalse(state.canInviteMembers)
    assertFalse(state.canApproveRequests)
    assertFalse(state.canArchiveProject)
    assertTrue(state.canLeaveProject)
    assertTrue(state.removableMemberIds.isEmpty())
    assertTrue(state.transferEligibleUserIds.isEmpty())
  }

  @Test
  fun submitEmailInvite_validatesAndQueuesInvite() = runTest {
    val repo = FakeDetailsProjectRepository(sampleDetails(asOrganizer = true))
    val viewModel = ProjectDetailsViewModel(repo, checkPermission, FakeLedgerPreferencesRepo())
    viewModel.load("p-1")

    viewModel.onAction(ProjectDetailsAction.ToggleInviteEmailBox)
    viewModel.onAction(ProjectDetailsAction.InviteEmailChanged("invalid-email"))
    viewModel.onAction(ProjectDetailsAction.SubmitEmailInvite)
    assertNotNull(viewModel.uiState.value.inviteEmailError)

    viewModel.onAction(ProjectDetailsAction.InviteEmailChanged("rahim@coshare.test"))
    viewModel.onAction(ProjectDetailsAction.SubmitEmailInvite)
    assertNull(viewModel.uiState.value.inviteEmailError)
    assertEquals("rahim@coshare.test", viewModel.uiState.value.inviteSentTo)
    assertFalse(viewModel.uiState.value.invitePendingRegistration)
    assertEquals("rahim@coshare.test", repo.lastInvitedEmail)

    repo.nextInvitePendingRegistration = true
    viewModel.onAction(ProjectDetailsAction.ToggleInviteEmailBox)
    viewModel.onAction(ProjectDetailsAction.InviteEmailChanged("future@coshare.test"))
    viewModel.onAction(ProjectDetailsAction.SubmitEmailInvite)
    assertEquals("future@coshare.test", viewModel.uiState.value.inviteSentTo)
    assertTrue(viewModel.uiState.value.invitePendingRegistration)
  }

  @Test
  fun approveRequestAndRemoveMemberAndLeaveProject_delegateToRepository() = runTest {
    val repo = FakeDetailsProjectRepository(sampleDetails(asOrganizer = true))
    val orgVm = ProjectDetailsViewModel(repo, checkPermission, FakeLedgerPreferencesRepo())
    orgVm.load("p-1")

    orgVm.onAction(ProjectDetailsAction.RespondToJoinRequest("m-3", accept = true))
    assertEquals(Triple("p-1", "m-3", true), repo.lastRespondCall)

    val partnerMember = orgVm.uiState.value.activeMembers.first { it.memberId == "m-2" }
    orgVm.onAction(ProjectDetailsAction.RequestRemoveMember(partnerMember))
    assertTrue(orgVm.uiState.value.pendingConfirmDialog is ProjectDetailsDialog.RemoveMember)
    orgVm.onAction(ProjectDetailsAction.ConfirmDialog)
    assertEquals("p-1" to "m-2", repo.lastRemovedCall)

    val partnerRepo = FakeDetailsProjectRepository(sampleDetails(asOrganizer = false))
    val partnerVm = ProjectDetailsViewModel(partnerRepo, checkPermission, FakeLedgerPreferencesRepo())
    partnerVm.load("p-1")
    partnerVm.onAction(ProjectDetailsAction.RequestLeaveProject)
    partnerVm.onAction(ProjectDetailsAction.ConfirmDialog)
    assertEquals("p-1" to "m-2", partnerRepo.lastRemovedCall)
    val event1 = partnerVm.events.first()
    val event2 = partnerVm.events.first()
    assertTrue(event1 is ProjectDetailsEvent.ShowMessage)
    assertEquals(ProjectDetailsEvent.NavigateHomeAfterLeave, event2)
  }

  @Test
  fun copyInviteCode_emitsClipboardEventAndSetsCopiedFlag() = runTest {
    val repo = FakeDetailsProjectRepository(sampleDetails(asOrganizer = true))
    val viewModel = ProjectDetailsViewModel(repo, checkPermission, FakeLedgerPreferencesRepo())
    viewModel.load("p-1")

    viewModel.onAction(ProjectDetailsAction.CopyInviteCode)

    assertEquals(ProjectDetailsEvent.CopyToClipboard("CSH-BOGRA1"), viewModel.events.first())
    assertTrue(viewModel.uiState.value.copiedCode)
  }

  @Test
  fun cancelPendingEmailInvite_confirmsDialogAndDelegatesToRepository() = runTest {
    val repo = FakeDetailsProjectRepository(sampleDetails(asOrganizer = true))
    val viewModel = ProjectDetailsViewModel(repo, checkPermission, FakeLedgerPreferencesRepo())
    viewModel.load("p-1")

    val pendingEmail = viewModel.uiState.value.pendingEmailInvites.single()
    viewModel.onAction(ProjectDetailsAction.RequestCancelEmailInvite(pendingEmail))
    assertTrue(viewModel.uiState.value.pendingConfirmDialog is ProjectDetailsDialog.CancelEmailInvite)

    viewModel.onAction(ProjectDetailsAction.ConfirmDialog)
    assertEquals("p-1" to "ei-1", repo.lastCancelledEmailInviteCall)
    assertTrue(viewModel.events.first() is ProjectDetailsEvent.ShowMessage)
  }

  @Test
  fun unclaimedSeats_promptsBeforeEmailInviteAndJoinApproval_andForwardsSelection() = runTest {
    val seat = UnclaimedPlaceholderSeat(
      id = "seat-uuid-4",
      seatNumber = 4,
      label = "Partner #4",
      capital = BigDecimal("7500.00"),
      waivedAmount = BigDecimal("5300.00"),
    )
    val repo = FakeDetailsProjectRepository(
      sampleDetails(asOrganizer = true).copy(unclaimedSeats = listOf(seat)),
    )
    val viewModel = ProjectDetailsViewModel(repo, checkPermission, FakeLedgerPreferencesRepo())
    viewModel.load("p-1")

    // 1. Email invite triggers seat-claim prompt with Partner #4 preselected
    viewModel.onAction(ProjectDetailsAction.ToggleInviteEmailBox)
    viewModel.onAction(ProjectDetailsAction.InviteEmailChanged("newpartner@coshare.test"))
    viewModel.onAction(ProjectDetailsAction.SubmitEmailInvite)

    val emailDialog = viewModel.uiState.value.pendingConfirmDialog as? ProjectDetailsDialog.ClaimUnclaimedSeat
    assertNotNull(emailDialog)
    assertEquals("seat-uuid-4", emailDialog!!.selectedSeatId)
    viewModel.onAction(ProjectDetailsAction.ConfirmDialog)
    assertEquals("newpartner@coshare.test", repo.lastInvitedEmail)
    assertEquals("seat-uuid-4", repo.lastInvitedPlaceholderSeatId)

    // 2. Approving pending join request allows choosing "new partner" (null)
    viewModel.onAction(ProjectDetailsAction.RespondToJoinRequest("m-3", accept = true))
    val joinDialog = viewModel.uiState.value.pendingConfirmDialog as? ProjectDetailsDialog.ClaimUnclaimedSeat
    assertNotNull(joinDialog)
    viewModel.onAction(ProjectDetailsAction.SelectClaimSeat(null))
    viewModel.onAction(ProjectDetailsAction.ConfirmDialog)
    assertEquals(Triple("p-1", "m-3", true), repo.lastRespondCall)
    assertNull(repo.lastRespondPlaceholderSeatId)
  }

  private fun sampleDetails(asOrganizer: Boolean): ProjectDetails {
    val orgPerms = setOf(
      ProjectPermissionKey.PROJECT_UPDATE,
      ProjectPermissionKey.PROJECT_ARCHIVE,
      ProjectPermissionKey.MEMBER_INVITE,
      ProjectPermissionKey.INVITE_CANCEL,
      ProjectPermissionKey.MEMBER_APPROVE,
      ProjectPermissionKey.MEMBER_REMOVE,
      ProjectPermissionKey.ROLE_MANAGE,
      ProjectPermissionKey.PROJECT_TRANSFER_OWNERSHIP,
      ProjectPermissionKey.AUDIT_VIEW,
    )
    val partnerPerms = setOf(ProjectPermissionKey.AUDIT_VIEW)
    return ProjectDetails(
      id = "p-1",
      name = "Bogra Agro Batch 01",
      description = "Shared farm",
      projectType = "shared_business",
      currency = "BDT",
      colorHex = "#0891B2",
      coverPhotoKey = null,
      targetCapital = null,
      targetEndDate = null,
      inviteCode = "CSH-BOGRA1",
      status = ProjectStatus.ACTIVE,
      createdBy = "u-1",
      myUserId = if (asOrganizer) "u-1" else "u-2",
      myPermissions = if (asOrganizer) orgPerms else partnerPerms,
      members = listOf(
        ProjectMember("m-1", "u-1", "Tanvir Rahman", "tanvir@coshare.test", null, "r-1", "Organizer", MembershipStatus.ACTIVE, null),
        ProjectMember("m-2", "u-2", "Rahim Uddin", "rahim@coshare.test", null, "r-2", "Partner", MembershipStatus.ACTIVE, null),
        ProjectMember("m-3", "u-3", "Nabil Hasan", null, null, "r-2", "Partner", MembershipStatus.PENDING_APPROVAL, null),
        ProjectMember("m-4", "u-4", "Karim Mia", "karim@coshare.test", null, "r-2", "Partner", MembershipStatus.INVITED, null),
      ),
      pendingEmailInvites = listOf(
        PendingEmailInvite(
          id = "ei-1",
          email = "unregistered@coshare.test",
          roleName = "Partner",
          expiresAt = Instant.parse("2026-12-13T10:00:00Z"),
          createdAt = Instant.parse("2026-12-06T10:00:00Z"),
        ),
      ),
      roles = listOf(
        ProjectRole("r-1", "Organizer", true, orgPerms),
        ProjectRole("r-2", "Partner", true, partnerPerms),
      ),
      allPermissions = listOf(
        PermissionInfo(ProjectPermissionKey.PROJECT_UPDATE, "Update settings", "project"),
        PermissionInfo(ProjectPermissionKey.AUDIT_VIEW, "View audit log", "audit"),
      ),
    )
  }

  private class FakeDetailsProjectRepository(
    initialDetails: ProjectDetails,
  ) : ProjectRepository {
    private val detailsFlow = MutableStateFlow<ProjectDetails?>(initialDetails)
    var lastInvitedEmail: String? = null
    var lastInvitedPlaceholderSeatId: String? = null
    var nextInvitePendingRegistration: Boolean = false
    var lastRespondCall: Triple<String, String, Boolean>? = null
    var lastRespondPlaceholderSeatId: String? = null
    var lastRemovedCall: Pair<String, String>? = null
    var lastCancelledEmailInviteCall: Pair<String, String>? = null

    override fun observeDashboard(): Flow<ProjectsDashboard> = emptyFlow()
    override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> = emptyFlow()
    override fun observeProjectDetails(projectId: String): Flow<ProjectDetails?> = detailsFlow
    override suspend fun refreshDashboard() = AppResult.Error(AppError.Unknown)
    override suspend fun refreshProjectDetails(projectId: String): AppResult<ProjectDetails> =
      AppResult.Success(detailsFlow.value!!)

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
    ): AppResult<ProjectInviteResult> {
      lastInvitedEmail = email
      lastInvitedPlaceholderSeatId = placeholderSeatId
      return AppResult.Success(
        ProjectInviteResult(
          inviteCode = "CSH-BOGRA1",
          invitedUserId = if (nextInvitePendingRegistration) null else "u-9",
          pendingRegistration = nextInvitePendingRegistration,
          emailInviteId = if (nextInvitePendingRegistration) "ei-new" else null,
        ),
      )
    }

    override suspend fun respondToInvite(
      projectId: String,
      memberId: String,
      accept: Boolean,
      placeholderSeatId: String?,
    ): AppResult<Unit> {
      lastRespondCall = Triple(projectId, memberId, accept)
      lastRespondPlaceholderSeatId = placeholderSeatId
      return AppResult.Success(Unit)
    }

    override suspend fun removeOrLeaveMember(projectId: String, memberId: String): AppResult<Unit> {
      lastRemovedCall = projectId to memberId
      return AppResult.Success(Unit)
    }

    override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String): AppResult<Unit> {
      lastCancelledEmailInviteCall = projectId to emailInviteId
      return AppResult.Success(Unit)
    }

    override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) = AppResult.Success(Unit)
    override suspend fun archiveProject(projectId: String) = AppResult.Success(Unit)
    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int) =
      AppResult.Success(emptyList<AuditLogItem>())

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String) =
      AppResult.Success("http://localhost/$photoKey")
  }
}
