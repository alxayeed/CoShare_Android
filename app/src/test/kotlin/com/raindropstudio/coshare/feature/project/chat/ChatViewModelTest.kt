package com.raindropstudio.coshare.feature.project.chat

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatViewStyle
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import com.raindropstudio.coshare.feature.ledger.FakeLedgerAuthRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerProjectRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerRepo
import com.raindropstudio.coshare.feature.ledger.sampleLedgerEntry
import com.raindropstudio.coshare.feature.ledger.sampleProjectDetails
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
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
class ChatViewModelTest {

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

  private class FakeChatRepository(
    initialMessages: List<ChatMessage> = emptyList(),
  ) : ChatRepository {
    val messagesFlow = MutableStateFlow(initialMessages)
    var sentContent: String? = null
    var sentReferencedEntryId: String? = null
    val markedReadIds = mutableListOf<String>()

    override fun observeMessages(projectId: String): Flow<List<ChatMessage>> = messagesFlow

    override fun observeRealtimeSignals(projectId: String): Flow<Unit> = emptyFlow()

    override suspend fun refreshMessages(
      projectId: String,
      afterMessageId: String?,
      limit: Int,
    ): AppResult<List<ChatMessage>> = AppResult.Success(messagesFlow.value)

    override suspend fun sendMessage(
      projectId: String,
      content: String,
      referencedEntryId: String?,
      actorUserId: String,
      actorName: String,
      referencedEntry: ReferencedEntrySummary?,
    ): AppResult<ChatMessage> {
      sentContent = content
      sentReferencedEntryId = referencedEntryId
      val message = ChatMessage(
        id = "msg-new-${messagesFlow.value.size + 1}",
        projectId = projectId,
        senderId = actorUserId,
        senderName = actorName,
        messageType = ChatMessageType.TEXT,
        content = content,
        referencedEntryId = referencedEntryId,
        referencedEntry = referencedEntry,
        createdAt = Instant.parse("2026-12-06T12:15:00Z"),
      )
      messagesFlow.update { it + message }
      return AppResult.Success(message)
    }

    override suspend fun retryFailedMessage(
      projectId: String,
      localMessageId: String,
    ): AppResult<ChatMessage> = AppResult.Success(messagesFlow.value.last())

    override suspend fun markMessagesRead(
      projectId: String,
      lastReadMessageId: String,
    ): AppResult<Unit> {
      markedReadIds += lastReadMessageId
      return AppResult.Success(Unit)
    }
  }

  private class FakeChatPrefsRepository(
    initialStyle: ChatViewStyle = ChatViewStyle.BLENDED,
  ) : PreferencesRepository {
    val prefsFlow = MutableStateFlow(UserPreferences(chatStyle = initialStyle))
    val styleUpdates = mutableListOf<ChatViewStyle>()

    override val preferences: Flow<UserPreferences> = prefsFlow

    override suspend fun setThemePreference(theme: ThemePreference) = Unit
    override suspend fun setFontSizeScale(scale: FontSizeScale) = Unit
    override suspend fun setPushNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
    override suspend fun setDefaultFeedView(style: FeedViewStyle) = Unit
    override suspend fun setChatStyle(style: ChatViewStyle) {
      styleUpdates += style
      prefsFlow.update { it.copy(chatStyle = style) }
    }

    override suspend fun markOnboardingCompleted(userId: String) = Unit
  }

  private fun sampleMessages(): List<ChatMessage> = listOf(
    ChatMessage(
      id = "m-evt-1",
      projectId = "p-1",
      senderId = "u-2",
      senderName = "Rahim Uddin",
      messageType = ChatMessageType.LEDGER_EVENT,
      content = "paid Urea Fertilizer",
      referencedEntryId = "e-1",
      referencedEntry = ReferencedEntrySummary(
        id = "e-1",
        entryType = LedgerEntryType.EXPENSE,
        description = "Urea Fertilizer",
        amount = BigDecimal("1200.00"),
      ),
      createdAt = Instant.parse("2026-12-06T10:00:00Z"),
    ),
    ChatMessage(
      id = "m-txt-1",
      projectId = "p-1",
      senderId = "u-1",
      senderName = "Tanvir Rahman",
      messageType = ChatMessageType.TEXT,
      content = "Receipt looks good!",
      createdAt = Instant.parse("2026-12-06T10:05:00Z"),
    ),
  )

  @Test
  fun styleSwitching_blendedShowsEvents_bubblesAndThreadHideEventsAndPersistPreference() = runTest {
    val chatRepo = FakeChatRepository(sampleMessages())
    val prefsRepo = FakeChatPrefsRepository(ChatViewStyle.BLENDED)

    val viewModel = ChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = prefsRepo,
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
    )

    // Blended shows DateSeparator + LedgerEventPill + MessageItem
    val blendedItems = viewModel.uiState.value.items
    assertTrue(blendedItems.any { it is ChatTimelineItem.DateSeparator })
    assertTrue(blendedItems.any { it is ChatTimelineItem.LedgerEventPill })
    assertTrue(blendedItems.any { it is ChatTimelineItem.MessageItem })

    // Switch to Bubbles -> filters out LedgerEventPill and persists preference
    viewModel.onAction(ChatAction.SelectStyle(ChatViewStyle.BUBBLES))
    assertEquals(listOf(ChatViewStyle.BUBBLES), prefsRepo.styleUpdates)
    assertEquals(ChatViewStyle.BUBBLES, viewModel.uiState.value.chatStyle)
    assertFalse(viewModel.uiState.value.items.any { it is ChatTimelineItem.LedgerEventPill })
    assertEquals(1, viewModel.uiState.value.items.count { it is ChatTimelineItem.MessageItem })

    // Switch to Thread -> filters out LedgerEventPill and persists preference
    viewModel.onAction(ChatAction.SelectStyle(ChatViewStyle.THREAD))
    assertEquals(listOf(ChatViewStyle.BUBBLES, ChatViewStyle.THREAD), prefsRepo.styleUpdates)
    assertFalse(viewModel.uiState.value.items.any { it is ChatTimelineItem.LedgerEventPill })
    assertEquals(1, viewModel.uiState.value.items.count { it is ChatTimelineItem.MessageItem })
  }

  @Test
  fun sendMessage_trimsClearsComposer_passesReferencedEntryId_andMarksRead() = runTest {
    val chatRepo = FakeChatRepository(sampleMessages())
    val prefsRepo = FakeChatPrefsRepository()

    val viewModel = ChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      preferencesRepository = prefsRepo,
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
    )

    // Initial load already marks latest synced message as read
    assertTrue(chatRepo.markedReadIds.contains("m-txt-1"))

    val entryOption = viewModel.uiState.value.recentEntries.first()
    viewModel.onAction(ChatAction.SelectAttachment(entryOption))
    viewModel.onAction(ChatAction.UpdateComposer("  Settling this tonight  "))
    viewModel.onAction(ChatAction.SendMessage)

    assertEquals("Settling this tonight", chatRepo.sentContent)
    assertEquals(entryOption.id, chatRepo.sentReferencedEntryId)
    assertEquals("", viewModel.uiState.value.composerText)
    assertNull(viewModel.uiState.value.selectedAttachment)
    assertTrue(chatRepo.markedReadIds.last().startsWith("msg-new-"))
  }

  @Test
  fun initialReferencedEntryId_preAttachesEntryInComposer_andRespectsChatPermission() = runTest {
    val entry = sampleLedgerEntry(id = "e-discuss").copy(description = "Dairy Shed Nails")
    val ledgerRepo = FakeLedgerRepo().apply {
      cachedFeedFlow.value = listOf(entry)
    }
    val projectRepo = FakeLedgerProjectRepo(
      details = sampleProjectDetails(
        myUserId = "u-1",
        isOrganizer = false,
        permissions = emptySet(), // missing CHAT_SEND
      ),
    )

    val viewModel = ChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = "e-discuss",
      chatRepository = FakeChatRepository(sampleMessages()),
      projectRepository = projectRepo,
      ledgerRepository = ledgerRepo,
      preferencesRepository = FakeChatPrefsRepository(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
    )

    assertNotNull(viewModel.uiState.value.selectedAttachment)
    assertEquals("e-discuss", viewModel.uiState.value.selectedAttachment?.id)
    assertEquals("Dairy Shed Nails", viewModel.uiState.value.selectedAttachment?.title)
    assertFalse(viewModel.uiState.value.canSend)

    // Grant CHAT_SEND dynamically -> composer unlocks
    projectRepo.detailsFlow.value = sampleProjectDetails(
      myUserId = "u-1",
      isOrganizer = false,
      permissions = setOf(ProjectPermissionKey.CHAT_SEND),
    )
    assertTrue(viewModel.uiState.value.canSend)
  }
}
