package com.raindropstudio.coshare.feature.chat.inbox

import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatReplySummary
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.model.User
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.feature.ledger.FakeLedgerProjectRepo
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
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
class ChatInboxViewModelTest {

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
  fun loadsNonEmptyProjects_sumsCounts_filtersUnreadAndMentions_andNavigates() = runTest {
    val chatRepo = FakeInboxChatRepository(
      listOf(
        ChatInboxItem(
          projectId = "p-1",
          projectName = "Bogra Agro",
          lastMessageId = "m-1",
          lastSenderId = "u-2",
          lastSenderName = "Rahim Uddin",
          lastMessageType = ChatMessageType.TEXT,
          lastContent = "Check fertilizer receipt",
          lastMentionedMe = true,
          lastCreatedAt = Instant.parse("2026-12-12T10:00:00Z"),
          unreadCount = 3,
          unreadMentionCount = 1,
        ),
        ChatInboxItem(
          projectId = "p-2",
          projectName = "Sylhet Cottage",
          lastMessageId = "m-2",
          lastSenderId = "u-1",
          lastSenderName = "Tanvir Rahman",
          lastMessageType = ChatMessageType.TEXT,
          lastContent = "",
          lastHasPhoto = true,
          lastCreatedAt = Instant.parse("2026-12-11T10:00:00Z"),
          unreadCount = 0,
          unreadMentionCount = 0,
        ),
        ChatInboxItem(
          projectId = "p-3",
          projectName = "Dhaka Cold Storage",
          projectStatus = ProjectStatus.ARCHIVED,
          lastMessageId = "m-3",
          lastSenderId = "u-3",
          lastSenderName = "Karim Mia",
          lastMessageType = ChatMessageType.LEDGER_EVENT,
          lastContent = "Fuel (4500)",
          lastCreatedAt = Instant.parse("2026-12-10T10:00:00Z"),
          unreadCount = 2,
          unreadMentionCount = 0,
        ),
        ChatInboxItem(
          projectId = "p-empty",
          projectName = "No Messages Project",
          lastMessageId = "",
          lastSenderId = "",
          lastSenderName = "",
          lastMessageType = ChatMessageType.TEXT,
          lastContent = "",
          lastCreatedAt = Instant.parse("2026-12-09T10:00:00Z"),
        ),
      ),
    )

    val viewModel = ChatInboxViewModel(
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      authRepository = FakeAuthRepo(),
    )

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertEquals(listOf("p-1", "p-2", "p-3"), state.items.map { it.projectId })
    assertEquals(5, state.totalUnreadCount)
    assertEquals(1, state.totalUnreadMentionCount)
    assertEquals(UiText.DynamicString("Rahim: Check fertilizer receipt"), state.items[0].previewText)
    assertEquals(
      R.string.chat_inbox_you_photo,
      (state.items[1].previewText as UiText.StringResource).resId,
    )
    assertEquals(UiText.DynamicString("Karim · Fuel (4500)"), state.items[2].previewText)

    viewModel.onAction(ChatInboxAction.SelectFilter(ChatInboxFilter.UNREAD))
    assertEquals(listOf("p-1", "p-3"), viewModel.uiState.value.visibleItems.map { it.projectId })

    viewModel.onAction(ChatInboxAction.SelectFilter(ChatInboxFilter.MENTIONS))
    assertEquals(listOf("p-1"), viewModel.uiState.value.visibleItems.map { it.projectId })

    viewModel.onAction(ChatInboxAction.OpenProjectChat("p-1"))
    assertEquals(ChatInboxEvent.NavigateToProjectChat("p-1"), viewModel.events.first())
  }

  private class FakeAuthRepo : AuthRepository {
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
    override suspend fun registerWithEmail(email: String, password: String, fullName: String) = error("unused")
    override suspend fun signInWithEmail(email: String, password: String) = error("unused")
    override suspend fun resendConfirmation(email: String) = error("unused")
    override suspend fun forgotPassword(email: String) = error("unused")
    override suspend fun refreshProfile() = error("unused")
    override suspend fun updateProfile(
      fullName: String?,
      phoneCountryCode: String?,
      phone: String?,
      bio: String?,
      avatarUrl: String?,
    ) = error("unused")
    override suspend fun registerDeviceToken(fcmToken: String) = AppResult.Success(Unit)
    override suspend fun markTourCompleted() = AppResult.Success(Unit)
    override suspend fun signOut() = AppResult.Success(Unit)
    override suspend fun deleteAccount() = AppResult.Success(Unit)
  }

  private class FakeInboxChatRepository(
    initialItems: List<ChatInboxItem>,
  ) : ChatRepository {
    val inboxFlow = MutableStateFlow(initialItems)

    override fun observeChatInbox(): Flow<List<ChatInboxItem>> = inboxFlow

    override suspend fun refreshChatInbox(): AppResult<List<ChatInboxItem>> =
      AppResult.Success(inboxFlow.value)

    override fun observeMessages(projectId: String): Flow<List<ChatMessage>> = emptyFlow()
    override fun observeRealtimeSignals(projectId: String): Flow<Unit> = emptyFlow()
    override suspend fun refreshMessages(projectId: String, afterMessageId: String?, limit: Int) =
      AppResult.Success(emptyList<ChatMessage>())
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
    override suspend fun retryFailedMessage(projectId: String, localMessageId: String) =
      AppResult.Error(AppError.NotFound())
    override suspend fun markMessagesRead(projectId: String, lastReadMessageId: String) =
      AppResult.Success(Unit)
    override suspend fun markMessagesDelivered(projectId: String, lastDeliveredMessageId: String) =
      AppResult.Success(Unit)
  }
}
