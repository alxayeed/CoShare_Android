package com.raindropstudio.coshare.feature.home

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatReplySummary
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
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.model.User
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
class HomeViewModelTest {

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
  fun loadsUserAndProjectsIntoUiState() = runTest {
    val authRepo = FakeAuthRepository()
    val projectRepo = FakeProjectRepository(
      initialDashboard = ProjectsDashboard(
        portfolioNetPosition = BigDecimal("80900"),
        projects = listOf(
          ProjectOverview(
            id = "p-1",
            name = "Bogra Agro Batch 01",
            description = null,
            projectType = "shared_business",
            currency = "BDT",
            colorHex = "#0891B2",
            coverPhotoKey = null,
            targetCapital = null,
            targetEndDate = null,
            status = ProjectStatus.ACTIVE,
            roleName = "Organizer",
            memberCount = 4,
            vaultBalance = BigDecimal("48500"),
            myNetPosition = BigDecimal("26400"),
          ),
        ),
        pendingInvites = emptyList(),
      ),
    )

    val viewModel = HomeViewModel(projectRepo, authRepo, FakeChatRepository(), FakePreferencesRepository())
    val state = viewModel.uiState.value

    assertEquals("Tanvir", state.userFirstName)
    assertEquals(BigDecimal("26400"), state.portfolioNetPosition)
    assertEquals(1, state.projects.size)
    assertFalse(state.isLoading)
  }

  @Test
  fun submitEmptyJoinCode_setsValidationError() = runTest {
    val viewModel = HomeViewModel(FakeProjectRepository(), FakeAuthRepository(), FakeChatRepository(), FakePreferencesRepository())
    viewModel.onAction(HomeAction.OpenJoinCodeSheet)
    viewModel.onAction(HomeAction.SubmitJoinCodeLookup)

    assertNotNull(viewModel.uiState.value.joinCodeError)
  }

  @Test
  fun submitValidJoinCode_emitsNavigateToInviteByCode() = runTest {
    val viewModel = HomeViewModel(FakeProjectRepository(), FakeAuthRepository(), FakeChatRepository(), FakePreferencesRepository())
    viewModel.onAction(HomeAction.OpenJoinCodeSheet)
    viewModel.onAction(HomeAction.UpdateJoinCode("csh-abc123"))
    viewModel.onAction(HomeAction.SubmitJoinCodeLookup)

    val event = viewModel.events.first()
    assertEquals(HomeEvent.NavigateToInviteByCode("CSH-ABC123"), event)
    assertFalse(viewModel.uiState.value.showJoinCodeSheet)
  }

  @Test
  fun openProfileOrSettings_emitsNavigateToSettings() = runTest {
    val viewModel = HomeViewModel(FakeProjectRepository(), FakeAuthRepository(), FakeChatRepository(), FakePreferencesRepository())
    viewModel.onAction(HomeAction.OpenProfileOrSettings)

    val event = viewModel.events.first()
    assertEquals(HomeEvent.NavigateToSettings, event)
  }

  @Test
  fun combinesUnreadChatAndMentionCountsAcrossProjects_andOpensInbox() = runTest {
    val chatRepo = FakeChatRepository(
      listOf(
        ChatInboxItem(
          projectId = "p-1",
          projectName = "Agro 01",
          lastMessageId = "m-1",
          lastSenderId = "u-2",
          lastSenderName = "Rahim",
          lastMessageType = ChatMessageType.TEXT,
          lastContent = "Check receipt",
          lastCreatedAt = Instant.parse("2026-12-12T10:00:00Z"),
          unreadCount = 3,
          unreadMentionCount = 1,
        ),
        ChatInboxItem(
          projectId = "p-2",
          projectName = "Dairy 02",
          lastMessageId = "m-2",
          lastSenderId = "u-3",
          lastSenderName = "Karim",
          lastMessageType = ChatMessageType.TEXT,
          lastContent = "@All update",
          lastCreatedAt = Instant.parse("2026-12-12T11:00:00Z"),
          unreadCount = 4,
          unreadMentionCount = 2,
        ),
      ),
    )

    val viewModel = HomeViewModel(FakeProjectRepository(), FakeAuthRepository(), chatRepo, FakePreferencesRepository())
    assertEquals(7, viewModel.uiState.value.unreadChatCount)
    assertEquals(3, viewModel.uiState.value.unreadMentionCount)

    viewModel.onAction(HomeAction.OpenChatInbox)
    assertEquals(HomeEvent.NavigateToChatInbox, viewModel.events.first())
  }

  @Test
  fun selectingDefaultCurrency_doesNotOverwriteExistingProjectCurrency() = runTest {
    val projectRepo = FakeProjectRepository(
      initialDashboard = ProjectsDashboard(
        portfolioNetPosition = BigDecimal("26400"),
        projects = listOf(
          ProjectOverview(
            id = "p-1",
            name = "Bogra Agro Batch 01",
            description = null,
            projectType = "shared_business",
            currency = "BDT",
            colorHex = "#0891B2",
            coverPhotoKey = null,
            targetCapital = null,
            targetEndDate = null,
            status = ProjectStatus.ACTIVE,
            roleName = "Organizer",
            memberCount = 4,
            vaultBalance = BigDecimal("48500"),
            myNetPosition = BigDecimal("26400"),
          ),
        ),
        pendingInvites = emptyList(),
      ),
    )
    val prefsRepo = FakePreferencesRepository()
    val viewModel = HomeViewModel(projectRepo, FakeAuthRepository(), FakeChatRepository(), prefsRepo)

    assertEquals("BDT", viewModel.uiState.value.primaryCurrency)
    assertEquals("BDT", viewModel.uiState.value.projects.single().currency)

    prefsRepo.setDefaultCurrency("USD")

    assertEquals("BDT", viewModel.uiState.value.primaryCurrency)
    assertEquals("BDT", viewModel.uiState.value.projects.single().currency)
  }

  @Test
  fun multiCurrencyProjects_keepSeparateTotalsByCurrency() = runTest {
    val projectRepo = FakeProjectRepository(
      initialDashboard = ProjectsDashboard(
        portfolioNetPosition = BigDecimal("26500"),
        projects = listOf(
          ProjectOverview(
            id = "p-bdt",
            name = "BDT Farm",
            description = null,
            projectType = "shared_business",
            currency = "BDT",
            colorHex = "#0891B2",
            coverPhotoKey = null,
            targetCapital = null,
            targetEndDate = null,
            status = ProjectStatus.ACTIVE,
            roleName = "Organizer",
            memberCount = 3,
            vaultBalance = BigDecimal("50000"),
            myNetPosition = BigDecimal("26400"),
          ),
          ProjectOverview(
            id = "p-usd",
            name = "USD Venture",
            description = null,
            projectType = "shared_business",
            currency = "USD",
            colorHex = "#0891B2",
            coverPhotoKey = null,
            targetCapital = null,
            targetEndDate = null,
            status = ProjectStatus.ACTIVE,
            roleName = "Organizer",
            memberCount = 2,
            vaultBalance = BigDecimal("100"),
            myNetPosition = BigDecimal("100"),
          ),
        ),
        pendingInvites = emptyList(),
      ),
    )
    val viewModel = HomeViewModel(projectRepo, FakeAuthRepository(), FakeChatRepository(), FakePreferencesRepository())
    val grouped = viewModel.uiState.value.portfolioPositionsByCurrency

    assertEquals(listOf("BDT" to BigDecimal("26400"), "USD" to BigDecimal("100")), grouped)
  }

  private class FakeAuthRepository : AuthRepository {
    override val authState: StateFlow<AuthState> = MutableStateFlow(
      AuthState.Authenticated(
        User(
          id = "u-1",
          email = "tanvir@coshare.test",
          phoneCountryCode = null,
          phone = null,
          fullName = "Tanvir Rahman",
          bio = null,
          avatarUrl = null,
          createdAt = Instant.EPOCH,
        ),
      ),
    )

    override suspend fun signInWithGoogle(idToken: String, nonce: String?) = error("unused")
    override suspend fun signInDev(email: String, fullName: String) = error("unused")
    override suspend fun registerWithEmail(email: String, password: String, fullName: String): AppResult<User?> = error("unused")
    override suspend fun signInWithEmail(email: String, password: String): AppResult<User> = error("unused")
    override suspend fun resendConfirmation(email: String): AppResult<Unit> = error("unused")
    override suspend fun forgotPassword(email: String): AppResult<Unit> = error("unused")
    override suspend fun refreshProfile() = error("unused")
    override suspend fun updateProfile(
      fullName: String?,
      phoneCountryCode: String?,
      phone: String?,
      bio: String?,
      avatarUrl: String?,
    ) = error("unused")

    override suspend fun registerDeviceToken(fcmToken: String) = AppResult.Success(Unit)
    override suspend fun markTourCompleted(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun signOut() = AppResult.Success(Unit)
    override suspend fun deleteAccount() = AppResult.Success(Unit)
  }

  private class FakeProjectRepository(
    initialDashboard: ProjectsDashboard = ProjectsDashboard(BigDecimal.ZERO, emptyList(), emptyList()),
  ) : ProjectRepository {
    private val dashboardFlow = MutableStateFlow(initialDashboard)

    override fun observeDashboard(): Flow<ProjectsDashboard> = dashboardFlow
    override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> =
      dashboardFlow.map { d -> d.projects.firstOrNull { it.id == projectId } }

    override fun observeProjectDetails(projectId: String) = MutableStateFlow(null)

    override suspend fun refreshDashboard(): AppResult<ProjectsDashboard> =
      AppResult.Success(dashboardFlow.value)

    override suspend fun refreshProjectDetails(projectId: String) =
      AppResult.Error(AppError.NotFound())

    override suspend fun getProjectEditable(projectId: String): AppResult<ProjectEditable> =
      AppResult.Error(AppError.NotFound())

    override suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult> =
      AppResult.Error(AppError.Unknown)

    override suspend fun updateProject(projectId: String, input: UpdateProjectInput) =
      AppResult.Success(Unit)

    override suspend fun uploadCoverPhoto(projectId: String, imageBytes: ByteArray, fileExtension: String) =
      AppResult.Success("covers/test.jpg")

    override suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview> =
      AppResult.Success(
        InvitePreview(
          projectId = "p-inv",
          projectName = "Gazipur Dairy Pool",
          description = null,
          currency = "BDT",
          colorHex = "#0D9488",
          coverPhotoKey = null,
          targetCapital = null,
          targetEndDate = null,
          myMembershipStatus = null,
          partners = emptyList(),
        ),
      )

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

  private class FakeChatRepository(
    initialInbox: List<ChatInboxItem> = emptyList(),
  ) : ChatRepository {
    private val inboxFlow = MutableStateFlow(initialInbox)

    override fun observeChatInbox(): Flow<List<ChatInboxItem>> = inboxFlow

    override suspend fun refreshChatInbox(): AppResult<List<ChatInboxItem>> =
      AppResult.Success(inboxFlow.value)

    override fun observeMessages(projectId: String): Flow<List<ChatMessage>> = emptyFlow()

    override fun observeRealtimeSignals(projectId: String): Flow<Unit> = emptyFlow()

    override suspend fun refreshMessages(
      projectId: String,
      afterMessageId: String?,
      limit: Int,
    ): AppResult<List<ChatMessage>> = AppResult.Success(emptyList())

    override suspend fun sendMessage(
      projectId: String,
      content: String,
      referencedEntryId: String?,
      actorUserId: String,
      actorName: String,
      referencedEntry: ReferencedEntrySummary?,
      photoPath: String?,
      mentionedUserIds: List<String>,
      mentionsAll: Boolean,
      replyToMessageId: String?,
      replyTo: ChatReplySummary?,
      attachmentPath: String?,
      attachmentName: String?,
      attachmentMime: String?,
      attachmentSize: Long?,
    ): AppResult<ChatMessage> = AppResult.Error(AppError.NotFound())

    override suspend fun retryFailedMessage(
      projectId: String,
      localMessageId: String,
    ): AppResult<ChatMessage> = AppResult.Error(AppError.NotFound())

    override suspend fun markMessagesRead(
      projectId: String,
      lastReadMessageId: String,
    ): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun markMessagesDelivered(
      projectId: String,
      lastDeliveredMessageId: String,
    ): AppResult<Unit> = AppResult.Success(Unit)
  }

  private class FakePreferencesRepository : PreferencesRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = state
    override suspend fun setThemePreference(theme: ThemePreference) = Unit
    override suspend fun setFontSizeScale(scale: FontSizeScale) = Unit
    override suspend fun setPushNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
    override suspend fun setDefaultFeedView(style: FeedViewStyle) = Unit
    override suspend fun setDefaultCurrency(currencyCode: String) {
      state.value = state.value.copy(defaultCurrency = currencyCode)
    }
    override suspend fun markOnboardingCompleted(userId: String) = Unit
    override suspend fun markTourCompleted(userId: String) = Unit
  }
}
