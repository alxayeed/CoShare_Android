package com.raindropstudio.coshare.feature.settings

import com.raindropstudio.coshare.core.notifications.DevicePushRegistrar
import com.raindropstudio.coshare.core.security.BiometricCapabilityChecker
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuditLogItem
import com.raindropstudio.coshare.domain.model.AuthState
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
import com.raindropstudio.coshare.domain.model.User
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.feature.ledger.FakeLedgerRepo
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
class SettingsViewModelTest {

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
  fun loadsProfilePreferencesAndProjectCount() = runTest {
    val authRepo = FakeAuthRepository()
    val projectRepo = FakeProjectRepository(projectCount = 2)
    val prefsRepo = FakePreferencesRepository()
    val vm = SettingsViewModel(
      authRepository = authRepo,
      projectRepository = projectRepo,
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = prefsRepo,
      biometricCapabilityChecker = FakeBiometricChecker(true),
      devicePushRegistrar = FakePushRegistrar(),
    )

    val state = vm.uiState.value
    assertEquals("Tanvir Rahman", state.fullName)
    assertEquals("tanvir@gmail.com", state.email)
    assertTrue(state.isGoogleAccount)
    assertEquals(2, state.projectsCount)
    assertEquals("+880", state.phoneCountryCode)
    assertEquals("1711-000000", state.phone)
    assertEquals(ThemePreference.SYSTEM, state.themePreference)
  }

  @Test
  fun saveProfile_validatesBlankFullNameAndUpdatesRepository() = runTest {
    val authRepo = FakeAuthRepository()
    val vm = SettingsViewModel(
      authRepository = authRepo,
      projectRepository = FakeProjectRepository(),
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = FakePreferencesRepository(),
      biometricCapabilityChecker = FakeBiometricChecker(true),
      devicePushRegistrar = FakePushRegistrar(),
    )

    vm.onAction(SettingsAction.EnterEditMode)
    assertTrue(vm.uiState.value.isEditingProfile)

    vm.onAction(SettingsAction.UpdateFullName("   "))
    vm.onAction(SettingsAction.SaveProfile)
    assertNotNull(vm.uiState.value.fullNameError)
    assertNull(authRepo.lastUpdatedName)

    vm.onAction(SettingsAction.UpdateFullName("Tanvir Ahmed"))
    vm.onAction(SettingsAction.SelectCountryCode("+971"))
    vm.onAction(SettingsAction.UpdatePhone("501234567"))
    vm.onAction(SettingsAction.UpdateBio("Cold storage venture"))
    vm.onAction(SettingsAction.SaveProfile)

    assertFalse(vm.uiState.value.isEditingProfile)
    assertEquals("Tanvir Ahmed", authRepo.lastUpdatedName)
    assertEquals("+971", authRepo.lastUpdatedCode)
    assertEquals("501234567", authRepo.lastUpdatedPhone)
    assertEquals("Cold storage venture", authRepo.lastUpdatedBio)
  }

  @Test
  fun preferencesActions_persistAndTellPushService() = runTest {
    val prefsRepo = FakePreferencesRepository()
    val pushRegistrar = FakePushRegistrar()
    val vm = SettingsViewModel(
      authRepository = FakeAuthRepository(),
      projectRepository = FakeProjectRepository(),
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = prefsRepo,
      biometricCapabilityChecker = FakeBiometricChecker(true),
      devicePushRegistrar = pushRegistrar,
    )

    val events = mutableListOf<SettingsEvent>()
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      vm.events.collect { events.add(it) }
    }

    vm.onAction(SettingsAction.SelectTheme(ThemePreference.DARK))
    vm.onAction(SettingsAction.SelectFontSize(FontSizeScale.LARGE))
    vm.onAction(SettingsAction.OpenCurrencyPicker(true))
    assertTrue(vm.uiState.value.showCurrencyPicker)
    vm.onAction(SettingsAction.SelectDefaultCurrency("EUR"))
    vm.onAction(SettingsAction.TogglePushNotifications(true))

    val state = vm.uiState.value
    assertEquals(ThemePreference.DARK, state.themePreference)
    assertEquals(FontSizeScale.LARGE, state.fontSizeScale)
    assertEquals("EUR", state.defaultCurrency)
    assertFalse(state.showCurrencyPicker)
    assertTrue(state.pushNotificationsEnabled)
    assertEquals(listOf(true), pushRegistrar.enabledCalls)
    assertTrue(events.contains(SettingsEvent.RequestPushPermissionIfNeeded))

    job.cancel()
  }

  @Test
  fun biometricToggle_checksHardwareAndRequestsPrompt() = runTest {
    val unavailableVm = SettingsViewModel(
      authRepository = FakeAuthRepository(),
      projectRepository = FakeProjectRepository(),
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = FakePreferencesRepository(),
      biometricCapabilityChecker = FakeBiometricChecker(false),
      devicePushRegistrar = FakePushRegistrar(),
    )
    val unavailableEvents = mutableListOf<SettingsEvent>()
    val unavailableJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      unavailableVm.events.collect { unavailableEvents.add(it) }
    }
    unavailableVm.onAction(SettingsAction.ToggleBiometricLock(true))
    assertTrue(unavailableEvents.single() is SettingsEvent.ShowMessage)
    unavailableJob.cancel()

    val availableVm = SettingsViewModel(
      authRepository = FakeAuthRepository(),
      projectRepository = FakeProjectRepository(),
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = FakePreferencesRepository(),
      biometricCapabilityChecker = FakeBiometricChecker(true),
      devicePushRegistrar = FakePushRegistrar(),
    )
    val availableEvents = mutableListOf<SettingsEvent>()
    val availableJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      availableVm.events.collect { availableEvents.add(it) }
    }
    availableVm.onAction(SettingsAction.ToggleBiometricLock(true))
    assertEquals(SettingsEvent.RequestBiometricEnablePrompt, availableEvents.single())
    availableJob.cancel()

    availableVm.onAction(SettingsAction.ConfirmBiometricLockSetting(true))
    assertTrue(availableVm.uiState.value.biometricLockEnabled)
  }

  @Test
  fun signOutAndDeleteAccount_requireDeleteWordAndInvokeRepository() = runTest {
    val authRepo = FakeAuthRepository()
    val vm = SettingsViewModel(
      authRepository = authRepo,
      projectRepository = FakeProjectRepository(),
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = FakePreferencesRepository(),
      biometricCapabilityChecker = FakeBiometricChecker(true),
      devicePushRegistrar = FakePushRegistrar(),
    )

    vm.onAction(SettingsAction.OpenDeleteDialog(true))
    vm.onAction(SettingsAction.UpdateDeleteConfirmInput("delete"))
    vm.onAction(SettingsAction.ConfirmDeleteAccount)
    assertNotNull(vm.uiState.value.deleteError)
    assertFalse(authRepo.deleted)

    vm.onAction(SettingsAction.UpdateDeleteConfirmInput("DELETE"))
    vm.onAction(SettingsAction.ConfirmDeleteAccount)
    assertTrue(authRepo.deleted)
    assertFalse(vm.uiState.value.showDeleteDialog)

    vm.onAction(SettingsAction.SignOut)
    assertTrue(authRepo.signedOut)
  }

  @Test
  fun signOut_warnsWhenPendingOutboxEntriesExist() = runTest {
    val authRepo = FakeAuthRepository()
    val outboxLedgerRepo = FakeLedgerRepo().apply { totalOutboxCount = 2 }
    val vm = SettingsViewModel(
      authRepository = authRepo,
      projectRepository = FakeProjectRepository(),
      ledgerRepository = outboxLedgerRepo,
      preferencesRepository = FakePreferencesRepository(),
      biometricCapabilityChecker = FakeBiometricChecker(true),
      devicePushRegistrar = FakePushRegistrar(),
    )

    vm.onAction(SettingsAction.SignOut)
    assertTrue(vm.uiState.value.showSignOutOutboxWarning)
    assertEquals(2, vm.uiState.value.pendingOutboxCount)
    assertFalse(authRepo.signedOut)

    vm.onAction(SettingsAction.DismissSignOutWarning)
    assertFalse(vm.uiState.value.showSignOutOutboxWarning)
    assertFalse(authRepo.signedOut)

    vm.onAction(SettingsAction.SignOut)
    vm.onAction(SettingsAction.ConfirmSignOutForce)
    assertFalse(vm.uiState.value.showSignOutOutboxWarning)
    assertTrue(authRepo.signedOut)
  }

  private class FakeBiometricChecker(private val available: Boolean) : BiometricCapabilityChecker {
    override fun canAuthenticate(): Boolean = available
  }

  private class FakePushRegistrar : DevicePushRegistrar {
    var syncCount = 0
    val enabledCalls = mutableListOf<Boolean>()
    override suspend fun syncPush() {
      syncCount++
    }
    override fun setPushEnabled(enabled: Boolean) {
      enabledCalls += enabled
    }
  }

  private class FakePreferencesRepository : PreferencesRepository {
    private val flow = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = flow

    override suspend fun setThemePreference(theme: ThemePreference) {
      flow.update { it.copy(themePreference = theme) }
    }

    override suspend fun setFontSizeScale(scale: FontSizeScale) {
      flow.update { it.copy(fontSizeScale = scale) }
    }

    override suspend fun setPushNotificationsEnabled(enabled: Boolean) {
      flow.update { it.copy(pushNotificationsEnabled = enabled) }
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
      flow.update { it.copy(biometricLockEnabled = enabled) }
    }

    override suspend fun setDefaultFeedView(style: FeedViewStyle) {
      flow.update { it.copy(defaultFeedView = style) }
    }

    override suspend fun setDefaultCurrency(currencyCode: String) {
      flow.update { it.copy(defaultCurrency = currencyCode) }
    }

    override suspend fun markOnboardingCompleted(userId: String) {
      flow.update {
        it.copy(
          hasCompletedOnboarding = true,
          completedOnboardingUserIds = it.completedOnboardingUserIds + userId,
        )
      }
    }

    override suspend fun markTourCompleted(userId: String) {
      flow.update { it.copy(completedTourUserIds = it.completedTourUserIds + userId) }
    }
  }

  private class FakeAuthRepository : AuthRepository {
    private val user = User(
      id = "u-1",
      email = "tanvir@gmail.com",
      phoneCountryCode = "+880",
      phone = "1711-000000",
      fullName = "Tanvir Rahman",
      bio = "Agro partner",
      avatarUrl = null,
      createdAt = Instant.parse("2026-11-01T00:00:00Z"),
    )
    private val stateFlow = MutableStateFlow<AuthState>(AuthState.Authenticated(user))
    override val authState: StateFlow<AuthState> = stateFlow

    var lastUpdatedName: String? = null
    var lastUpdatedCode: String? = null
    var lastUpdatedPhone: String? = null
    var lastUpdatedBio: String? = null
    var signedOut = false
    var deleted = false

    override suspend fun signInWithGoogle(idToken: String, nonce: String?) = error("unused")
    override suspend fun signInDev(email: String, fullName: String) = error("unused")
    override suspend fun registerWithEmail(email: String, password: String, fullName: String): AppResult<User?> = error("unused")
    override suspend fun signInWithEmail(email: String, password: String): AppResult<User> = error("unused")
    override suspend fun resendConfirmation(email: String): AppResult<Unit> = error("unused")
    override suspend fun forgotPassword(email: String): AppResult<Unit> = error("unused")
    override suspend fun refreshProfile(): AppResult<User> = AppResult.Success(user)

    override suspend fun updateProfile(
      fullName: String?,
      phoneCountryCode: String?,
      phone: String?,
      bio: String?,
      avatarUrl: String?,
    ): AppResult<User> {
      lastUpdatedName = fullName
      lastUpdatedCode = phoneCountryCode
      lastUpdatedPhone = phone
      lastUpdatedBio = bio
      val updated = user.copy(
        fullName = fullName ?: user.fullName,
        phoneCountryCode = phoneCountryCode,
        phone = phone,
        bio = bio,
        avatarUrl = avatarUrl?.takeIf { it.isNotBlank() },
      )
      stateFlow.value = AuthState.Authenticated(updated)
      return AppResult.Success(updated)
    }

    override suspend fun registerDeviceToken(fcmToken: String) = AppResult.Success(Unit)
    override suspend fun markTourCompleted(): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun signOut(): AppResult<Unit> {
      signedOut = true
      stateFlow.value = AuthState.Unauthenticated
      return AppResult.Success(Unit)
    }

    override suspend fun deleteAccount(): AppResult<Unit> {
      deleted = true
      stateFlow.value = AuthState.Unauthenticated
      return AppResult.Success(Unit)
    }
  }

  private class FakeProjectRepository(projectCount: Int = 1) : ProjectRepository {
    private val projects = (1..projectCount).map { idx ->
      ProjectOverview(
        id = "p-$idx",
        name = "Venture $idx",
        description = null,
        projectType = "shared_business",
        currency = "BDT",
        colorHex = "#0891B2",
        coverPhotoKey = null,
        targetCapital = null,
        targetEndDate = null,
        status = ProjectStatus.ACTIVE,
        roleName = "Organizer",
        memberCount = 2,
        vaultBalance = BigDecimal("1000"),
        myNetPosition = BigDecimal("500"),
      )
    }
    private val dashboard = MutableStateFlow(
      ProjectsDashboard(
        portfolioNetPosition = BigDecimal("500"),
        projects = projects,
        pendingInvites = emptyList(),
      ),
    )

    override fun observeDashboard(): Flow<ProjectsDashboard> = dashboard
    override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> =
      dashboard.map { d -> d.projects.firstOrNull { it.id == projectId } }

    override fun observeProjectDetails(projectId: String) = MutableStateFlow(null)
    override suspend fun refreshDashboard() = AppResult.Success(dashboard.value)
    override suspend fun refreshProjectDetails(projectId: String) = AppResult.Error(AppError.NotFound())
    override suspend fun getProjectEditable(projectId: String): AppResult<ProjectEditable> =
      AppResult.Error(AppError.NotFound())

    override suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult> =
      AppResult.Error(AppError.Unknown)

    override suspend fun updateProject(projectId: String, input: UpdateProjectInput) = AppResult.Success(Unit)
    override suspend fun uploadCoverPhoto(projectId: String, imageBytes: ByteArray, fileExtension: String) =
      AppResult.Success("key")

    override suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview> =
      AppResult.Error(AppError.NotFound())

    override suspend fun getPendingInvitePreview(projectId: String): AppResult<InvitePreview> =
      AppResult.Error(AppError.NotFound())

    override suspend fun joinByInviteCode(inviteCode: String): AppResult<JoinProjectResult> =
      AppResult.Error(AppError.Unknown)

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

    override suspend fun removeOrLeaveMember(projectId: String, memberId: String) = AppResult.Success(Unit)
    override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String) = AppResult.Success(Unit)
    override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) = AppResult.Success(Unit)
    override suspend fun archiveProject(projectId: String) = AppResult.Success(Unit)
    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int) =
      AppResult.Success(emptyList<AuditLogItem>())

    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String) = AppResult.Success("url")
  }
}
