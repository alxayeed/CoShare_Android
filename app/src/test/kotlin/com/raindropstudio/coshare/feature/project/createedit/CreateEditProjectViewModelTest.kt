package com.raindropstudio.coshare.feature.project.createedit

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateEditProjectViewModelTest {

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
  fun submitBlankName_setsNameValidationError() = runTest {
    val vm = CreateEditProjectViewModel(RecordingProjectRepository(), FakePreferencesRepository())
    vm.init(null)
    vm.onAction(CreateEditProjectAction.Submit)

    assertNotNull(vm.uiState.value.nameError)
  }

  @Test
  fun initNewProject_defaultsToUserPreferredCurrency_andEditModeLocksCurrency() = runTest {
    val vm = CreateEditProjectViewModel(
      RecordingProjectRepository(),
      FakePreferencesRepository(defaultCurrency = "AED"),
    )
    vm.init(null)
    assertEquals("AED", vm.uiState.value.currency)

    vm.init("proj-1")
    assertEquals("BDT", vm.uiState.value.currency)
    vm.onAction(CreateEditProjectAction.OpenCurrencyPicker)
    assertEquals(false, vm.uiState.value.showCurrencyPicker)
  }

  @Test
  fun confirmInvalidCustomColor_setsHexError_thenValidNormalizesHex() = runTest {
    val vm = CreateEditProjectViewModel(RecordingProjectRepository(), FakePreferencesRepository())
    vm.init(null)
    vm.onAction(CreateEditProjectAction.OpenCustomColorDialog)
    vm.onAction(CreateEditProjectAction.UpdateCustomColorHex("XYZ"))
    vm.onAction(CreateEditProjectAction.ConfirmCustomColor)

    assertNotNull(vm.uiState.value.customColorError)

    vm.onAction(CreateEditProjectAction.UpdateCustomColorHex("#abc"))
    vm.onAction(CreateEditProjectAction.ConfirmCustomColor)

    assertNull(vm.uiState.value.customColorError)
    assertEquals("#AABBCC", vm.uiState.value.colorHex)
  }

  @Test
  fun submitValidCreate_callsRepositoryAndEmitsNavigateToProject() = runTest {
    val repo = RecordingProjectRepository()
    val vm = CreateEditProjectViewModel(repo, FakePreferencesRepository())
    vm.init(null)
    vm.onAction(CreateEditProjectAction.UpdateName("Bogra Agro Batch 01"))
    vm.onAction(CreateEditProjectAction.UpdateTargetCapital("100000"))
    vm.onAction(CreateEditProjectAction.UpdatePartnerCount("3"))
    vm.onAction(CreateEditProjectAction.SelectPresetColor("#4F46E5"))
    vm.onAction(CreateEditProjectAction.SelectTargetEndDate(LocalDate.of(2027, 4, 30)))
    vm.onAction(CreateEditProjectAction.Submit)

    val event = vm.events.first()
    assertEquals(
      CreateEditProjectEvent.NavigateToProject("proj-created-1", isNewProject = true),
      event,
    )
    assertEquals("Bogra Agro Batch 01", repo.lastCreateInput?.name)
    assertEquals(BigDecimal("100000.00"), repo.lastCreateInput?.targetCapital)
    assertEquals("#4F46E5", repo.lastCreateInput?.colorHex)
  }

  private class FakePreferencesRepository(
    defaultCurrency: String = "BDT",
  ) : PreferencesRepository {
    override val preferences: Flow<UserPreferences> = MutableStateFlow(
      UserPreferences(defaultCurrency = defaultCurrency),
    )

    override suspend fun setThemePreference(theme: ThemePreference) = Unit
    override suspend fun setFontSizeScale(scale: FontSizeScale) = Unit
    override suspend fun setPushNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
    override suspend fun setDefaultFeedView(style: FeedViewStyle) = Unit
    override suspend fun setDefaultCurrency(currencyCode: String) = Unit
    override suspend fun markOnboardingCompleted(userId: String) = Unit
    override suspend fun markTourCompleted(userId: String) = Unit
  }

  private class RecordingProjectRepository : ProjectRepository {
    var lastCreateInput: CreateProjectInput? = null

    override fun observeDashboard(): Flow<ProjectsDashboard> =
      MutableStateFlow(ProjectsDashboard(BigDecimal.ZERO, emptyList(), emptyList()))

    override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> =
      MutableStateFlow(null)

    override fun observeProjectDetails(projectId: String) =
      MutableStateFlow<com.raindropstudio.coshare.domain.model.ProjectDetails?>(null)

    override suspend fun refreshDashboard() =
      AppResult.Success(ProjectsDashboard(BigDecimal.ZERO, emptyList(), emptyList()))

    override suspend fun refreshProjectDetails(projectId: String) =
      AppResult.Error(AppError.NotFound())

    override suspend fun getProjectEditable(projectId: String) = AppResult.Success(
      ProjectEditable(
        id = projectId,
        name = "Existing",
        description = null,
        projectType = "shared_business",
        currency = "BDT",
        colorHex = "#0891B2",
        coverPhotoKey = null,
        targetCapital = null,
        targetEndDate = null,
        status = ProjectStatus.ACTIVE,
      ),
    )

    override suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult> {
      lastCreateInput = input
      return AppResult.Success(CreatedProjectResult(id = "proj-created-1", inviteCode = "CSH-123456"))
    }

    override suspend fun updateProject(projectId: String, input: UpdateProjectInput) =
      AppResult.Success(Unit)

    override suspend fun uploadCoverPhoto(projectId: String, imageBytes: ByteArray, fileExtension: String) =
      AppResult.Success("covers/cover.jpg")

    override suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview> =
      AppResult.Error(AppError.NotFound())

    override suspend fun getPendingInvitePreview(projectId: String): AppResult<InvitePreview> =
      AppResult.Error(AppError.NotFound())

    override suspend fun joinByInviteCode(inviteCode: String): AppResult<JoinProjectResult> =
      AppResult.Error(AppError.NotFound())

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
    ) =
      AppResult.Success(Unit)

    override suspend fun removeOrLeaveMember(projectId: String, memberId: String) =
      AppResult.Success(Unit)

    override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String) =
      AppResult.Success(Unit)

    override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) =
      AppResult.Success(Unit)

    override suspend fun archiveProject(projectId: String) = AppResult.Success(Unit)

    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int) =
      AppResult.Success(emptyList<com.raindropstudio.coshare.domain.model.AuditLogItem>())

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String) =
      AppResult.Success("http://localhost/photo")
  }
}
