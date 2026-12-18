package com.raindropstudio.coshare.feature.chat.conversation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.data.remote.source.ChatRealtimeEvent
import com.raindropstudio.coshare.domain.model.ActiveMentionQuery
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.ChatAttachmentLimits
import com.raindropstudio.coshare.domain.model.ChatLinks
import com.raindropstudio.coshare.domain.model.ChatLocalFileUpload
import com.raindropstudio.coshare.domain.model.ChatMentionMember
import com.raindropstudio.coshare.domain.model.ChatMentions
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatReplySummary
import com.raindropstudio.coshare.domain.model.ChatTypingState
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ProjectChatViewModel.Factory::class)
class ProjectChatViewModel @AssistedInject constructor(
  @Assisted("projectId") private val projectId: String,
  @Assisted("initialReferencedEntryId") private val initialReferencedEntryId: String?,
  private val chatRepository: ChatRepository,
  private val projectRepository: ProjectRepository,
  private val ledgerRepository: LedgerRepository,
  private val authRepository: AuthRepository,
  private val checkPermissionUseCase: CheckPermissionUseCase,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  @AssistedFactory
  interface Factory {
    fun create(
      @Assisted("projectId") projectId: String,
      @Assisted("initialReferencedEntryId") initialReferencedEntryId: String?,
    ): ProjectChatViewModel
  }

  private val _uiState = MutableStateFlow(ProjectChatUiState(projectId = projectId, isReady = false))
  val uiState: StateFlow<ProjectChatUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<ProjectChatEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<ProjectChatEvent> = _events.asSharedFlow()

  private var latestMessages: List<ChatMessage> = emptyList()
  private var latestCachedEntries: List<LedgerEntry> = emptyList()
  private var latestMembers: List<ChatMentionMember> = emptyList()
  private var latestCurrency: String = "BDT"
  private var currentUserId: String = ""
  private var currentUserName: String = "Partner"
  private var lastMarkedReadMessageId: String? = null
  private var activeMentionQuery: ActiveMentionQuery? = null
  private val trackedMentions = mutableMapOf<String, String>()

  /** Which message was the first unread one when this chat was opened, and how many were unread. */
  private data class UnreadAnchor(val firstUnreadMessageId: String?, val count: Int)
  private val anchor = MutableStateFlow<UnreadAnchor?>(null)
  private var appliedInitialEntryId: String? = null
  private var skipNextResumeRefresh = true
  private var lastTypingSentAtMs: Long = 0L
  private var typingStopJob: Job? = null
  private val remoteTypers = mutableMapOf<String, Pair<String, Job>>()
  /** When each photo link was last requested. Links expire after 5 minutes, so old ones are renewed. */
  private val requestedPhotoKeys = mutableMapOf<String, Long>()

  init {
    observeStreams()
    observeRealtime()
    viewModelScope.launch {
      projectRepository.refreshProjectDetails(projectId)
    }
    refresh(isManual = false)
    resolveInitialReferencedEntry(initialReferencedEntryId)
  }

  fun onAction(action: ProjectChatAction) {
    when (action) {
      ProjectChatAction.Refresh -> refresh(isManual = true)
      ProjectChatAction.ScreenResumed -> {
        if (skipNextResumeRefresh) {
          skipNextResumeRefresh = false
        } else {
          refreshIncremental()
        }
        resolvePhotoUrls(latestMessages)
      }
      ProjectChatAction.MarkVisibleRead -> markLatestMessageReadIfNeeded()
      is ProjectChatAction.MarkMessageRead -> markMessageReadById(action.messageId)
      is ProjectChatAction.PhotoLoadFailed -> renewPhotoUrl(action.photoKey)
      is ProjectChatAction.UpdateComposer -> updateComposer(action.text, action.cursorPosition)
      is ProjectChatAction.SelectMention -> selectMention(action.suggestion)
      ProjectChatAction.SendMessage -> sendMessage()
      is ProjectChatAction.RetryFailedMessage -> retryFailedMessage(action.messageId)
      is ProjectChatAction.OpenAttachSheet -> {
        _uiState.update { it.copy(showAttachSheet = action.show) }
      }
      is ProjectChatAction.SelectAttachment -> {
        _uiState.update { it.copy(selectedAttachment = action.entry, showAttachSheet = false) }
      }
      ProjectChatAction.AttachFromCamera -> {
        _uiState.update { it.copy(showAttachSheet = false) }
        _events.tryEmit(ProjectChatEvent.LaunchCamera)
      }
      ProjectChatAction.AttachFromGallery -> {
        _uiState.update { it.copy(showAttachSheet = false) }
        _events.tryEmit(ProjectChatEvent.LaunchGallery)
      }
      ProjectChatAction.AttachDocument -> {
        _uiState.update { it.copy(showAttachSheet = false) }
        _events.tryEmit(ProjectChatEvent.LaunchDocumentPicker)
      }
      is ProjectChatAction.PhotoAttached -> appendPendingPhotos(listOf(action.filePath))
      is ProjectChatAction.PhotosAttached -> appendPendingPhotos(action.filePaths)
      ProjectChatAction.RemovePendingPhoto -> {
        _uiState.update { it.copy(pendingPhotoPath = null, pendingPhotoPaths = emptyList()) }
      }
      is ProjectChatAction.RemovePendingPhotoAt -> {
        _uiState.update { state ->
          val next = state.pendingPhotoPaths.filterIndexed { i, _ -> i != action.index }
          state.copy(pendingPhotoPaths = next, pendingPhotoPath = next.firstOrNull())
        }
      }
      is ProjectChatAction.FileAttached -> {
        appendPendingFiles(
          listOf(
            PendingFileAttachmentUi(
              filePath = action.filePath,
              name = action.name,
              mime = action.mime,
              sizeBytes = action.sizeBytes,
              sizeLabel = ChatLinks.formatFileSize(action.sizeBytes),
            ),
          ),
        )
      }
      is ProjectChatAction.FilesAttached -> appendPendingFiles(action.files)
      ProjectChatAction.RemovePendingFile -> {
        _uiState.update { it.copy(pendingFile = null, pendingFiles = emptyList()) }
      }
      is ProjectChatAction.RemovePendingFileAt -> {
        _uiState.update { state ->
          val next = state.pendingFiles.filterIndexed { i, _ -> i != action.index }
          state.copy(pendingFiles = next, pendingFile = next.firstOrNull())
        }
      }
      is ProjectChatAction.StartReply -> startReply(action.messageId)
      ProjectChatAction.CancelReply -> {
        _uiState.update { it.copy(replyingTo = null) }
      }
      is ProjectChatAction.ToggleBookmark -> toggleBookmark(action.messageId)
      is ProjectChatAction.TogglePin -> togglePin(action.messageId)
      is ProjectChatAction.ToggleReaction -> toggleReaction(action.messageId, action.emoji)
      is ProjectChatAction.OpenFileAttachment -> openFileAttachment(action.attachment)
      is ProjectChatAction.ToggleSearch -> {
        _uiState.update {
          if (action.open) {
            it.copy(
              isSearchOpen = true,
              isSearchDropdownOpen = it.searchQuery.isNotBlank() && it.searchMatches.isNotEmpty(),
            )
          } else {
            it.copy(
              isSearchOpen = false,
              searchQuery = "",
              searchMatchIds = emptyList(),
              searchMatches = emptyList(),
              activeSearchMatchIndex = 0,
              isSearchDropdownOpen = false,
              searchJumpTargetId = null,
            )
          }
        }
      }
      is ProjectChatAction.UpdateSearchQuery -> updateSearchQuery(action.query)
      is ProjectChatAction.SelectSearchMatch -> selectSearchMatch(action.index)
      ProjectChatAction.DismissSearchDropdown -> {
        _uiState.update { it.copy(isSearchDropdownOpen = false) }
      }
      ProjectChatAction.NextSearchMatch -> stepSearchMatch(delta = 1)
      ProjectChatAction.PrevSearchMatch -> stepSearchMatch(delta = -1)
      is ProjectChatAction.OpenMediaHub -> {
        _uiState.update {
          it.copy(
            showMediaHub = action.show,
            mediaHubTab = action.initialTab ?: it.mediaHubTab,
          )
        }
      }
      is ProjectChatAction.SelectMediaHubTab -> {
        _uiState.update { it.copy(mediaHubTab = action.tab) }
      }
      is ProjectChatAction.ClickEntry -> {
        _events.tryEmit(ProjectChatEvent.NavigateToEntryDetail(projectId = projectId, entryId = action.entryId))
      }
    }
  }

  fun applyExternalReferencedEntry(entryId: String?) {
    resolveInitialReferencedEntry(entryId)
  }

  private fun observeStreams() {
    viewModelScope.launch {
      val chatDataFlow = combine(
        chatRepository.observeMessages(projectId),
        projectRepository.observeProjectDetails(projectId),
        ledgerRepository.observeCachedFeedEntries(projectId),
        authRepository.authState,
        anchor,
      ) { messages, details, feedEntries, auth, unreadAnchor ->
        StreamSnapshot(messages, details, feedEntries, auth, unreadAnchor)
      }
      combine(chatDataFlow, preferencesRepository.preferences) { snap, prefs ->
        snap to prefs.defaultCurrency
      }.collect { (snap, preferredCurrency) ->
        latestMessages = snap.messages
        latestCachedEntries = snap.feedEntries
        val authUser = (snap.auth as? AuthState.Authenticated)?.user
        currentUserId = snap.details?.myUserId?.takeIf { it.isNotBlank() }
          ?: authUser?.id.orEmpty()
        currentUserName = authUser?.fullName?.takeIf { it.isNotBlank() }
          ?: snap.details?.members?.firstOrNull { it.userId == currentUserId }?.fullName
          ?: "Partner"
        latestCurrency = snap.details?.currency?.takeIf { it.isNotBlank() } ?: preferredCurrency

        val canSend = snap.details == null ||
          snap.details.isMyRoleOrganizer ||
          checkPermissionUseCase(
            permissions = snap.details.myPermissions,
            requiredPermission = ProjectPermissionKey.CHAT_SEND,
          )

        val organizerIds = snap.details?.members
          ?.asSequence()
          ?.filter { it.roleName.equals("Organizer", ignoreCase = true) }
          ?.map { it.userId }
          ?.toSet()
          .orEmpty()

        val activeMembers = snap.details?.members
          ?.filter { it.status == MembershipStatus.ACTIVE }
          .orEmpty()
        val activeMemberCount = activeMembers.size
        latestMembers = activeMembers.map {
          ChatMentionMember(
            userId = it.userId,
            fullName = it.fullName,
            avatarUrl = it.avatarUrl,
            roleName = it.roleName,
          )
        }
        val memberNamesById = activeMembers.associate { it.userId to it.fullName }

        val recentUiEntries = snap.feedEntries
          .filter { !it.isVoided }
          .take(25)
          .map { it.toAttachmentUi(latestCurrency) }

        val timeline = buildTimelineItems(
          messages = snap.messages,
          currency = latestCurrency,
          currentUserId = currentUserId,
          organizerUserIds = organizerIds,
          memberNamesById = memberNamesById,
          unreadDividerBeforeMessageId = snap.anchor?.firstUnreadMessageId,
          unreadCount = snap.anchor?.count ?: 0,
        )
        val unreadMentionIds = snap.messages
          .filter { it.isUnreadMentionFor(currentUserId) }
          .map { it.id }

        val pinnedBanners = snap.messages
          .filter { it.isPinned }
          .sortedByDescending { it.pinnedAt }
          .map { msg ->
            PinnedMessageBannerUi(
              messageId = msg.id,
              senderName = shortName(msg.senderName),
              snippet = messageSnippet(msg),
              pinnedByName = msg.pinnedByName?.let(::shortName),
            )
          }

        val zone = ZoneId.systemDefault()
        val hubPhotos = snap.messages
          .asReversed()
          .flatMap { msg ->
            msg.allImages.mapIndexed { idx, img ->
              ChatMediaHubItemUi(
                messageId = msg.id,
                itemKey = "${msg.id}:img:$idx",
                senderName = shortName(msg.senderName),
                timeLabel = msg.createdAt.atZone(zone).format(DAY_MONTH_FORMATTER),
                photoKey = img.key.takeIf { it.isNotBlank() },
                localPhotoPath = img.localPath,
                contentSnippet = msg.content,
              )
            }
          }
        val hubDocs = snap.messages
          .asReversed()
          .flatMap { msg ->
            msg.allFiles.mapIndexed { idx, att ->
              ChatMediaHubItemUi(
                messageId = msg.id,
                itemKey = "${msg.id}:doc:$idx",
                senderName = shortName(msg.senderName),
                timeLabel = msg.createdAt.atZone(zone).format(DAY_MONTH_FORMATTER),
                fileAttachment = ChatFileAttachmentUi(
                  key = att.key,
                  name = att.name,
                  mime = att.mime,
                  sizeLabel = ChatLinks.formatFileSize(att.size),
                  localPath = att.localPath ?: msg.localAttachmentPath,
                ),
                contentSnippet = msg.content,
              )
            }
          }
        val hubLinks = snap.messages
          .asReversed()
          .flatMap { msg ->
            ChatLinks.extractSpans(msg.content).mapIndexed { idx, span ->
              ChatMediaHubItemUi(
                messageId = msg.id,
                itemKey = "${msg.id}:link:$idx",
                senderName = shortName(msg.senderName),
                timeLabel = msg.createdAt.atZone(zone).format(DAY_MONTH_FORMATTER),
                linkUrl = span.url,
                linkHost = span.displayHost,
                contentSnippet = msg.content,
              )
            }
          }
        val hubStarred = snap.messages
          .filter { it.isBookmarked }
          .asReversed()
          .map { msg ->
            val firstImage = msg.allImages.firstOrNull()
            val firstFile = msg.allFiles.firstOrNull()
            ChatMediaHubItemUi(
              messageId = msg.id,
              senderName = shortName(msg.senderName),
              timeLabel = msg.createdAt.atZone(zone).format(DAY_MONTH_FORMATTER),
              photoKey = firstImage?.key,
              localPhotoPath = firstImage?.localPath,
              fileAttachment = firstFile?.let { att ->
                ChatFileAttachmentUi(
                  key = att.key,
                  name = att.name,
                  mime = att.mime,
                  sizeLabel = ChatLinks.formatFileSize(att.size),
                  localPath = att.localPath,
                )
              },
              contentSnippet = messageSnippet(msg),
            )
          }

        _uiState.update { state ->
          val initialMatch = if (
            (initialReferencedEntryId != null && appliedInitialEntryId != initialReferencedEntryId) &&
            state.selectedAttachment == null
          ) {
            recentUiEntries.firstOrNull { it.id == initialReferencedEntryId }
          } else {
            null
          }
          if (initialMatch != null) {
            appliedInitialEntryId = initialReferencedEntryId
          }

          val refreshedSuggestions = refreshSuggestionsForCurrentQuery(
            text = state.composerText,
            cursor = state.composerCursorPosition,
          )
          val mentionHighlightNames = activeMembers
            .asSequence()
            .filter { it.userId != currentUserId && it.fullName.isNotBlank() }
            .map { it.fullName }
            .distinct()
            .toList()
          val refreshedMatches = computeSearchMatches(snap.messages, state.searchQuery)
          val refreshedSearchIds = refreshedMatches.map { it.messageId }

          state.copy(
            projectName = snap.details?.name ?: state.projectName,
            memberCount = if (activeMemberCount > 0) activeMemberCount else state.memberCount,
            colorHex = snap.details?.colorHex ?: state.colorHex,
            currency = latestCurrency,
            items = timeline,
            mentionSuggestions = refreshedSuggestions,
            mentionHighlightNames = mentionHighlightNames,
            unreadMentionMessageIds = unreadMentionIds,
            pinnedMessages = pinnedBanners,
            mediaHubPhotos = hubPhotos,
            mediaHubDocs = hubDocs,
            mediaHubLinks = hubLinks,
            mediaHubStarred = hubStarred,
            searchMatchIds = refreshedSearchIds,
            searchMatches = refreshedMatches,
            activeSearchMatchIndex = if (refreshedSearchIds.isEmpty()) {
              0
            } else {
              state.activeSearchMatchIndex.coerceIn(0, refreshedSearchIds.lastIndex)
            },
            isSearchDropdownOpen = refreshedMatches.isNotEmpty() && state.isSearchDropdownOpen,
            recentEntries = recentUiEntries,
            selectedAttachment = initialMatch ?: state.selectedAttachment,
            canSend = canSend,
            isLoading = if (snap.messages.isNotEmpty()) false else state.isLoading,
            isReady = snap.anchor != null,
          )
        }
        resolvePhotoUrls(snap.messages)
      }
    }
  }

  private fun resolvePhotoUrls(messages: List<ChatMessage>) {
    messages
      .flatMap { msg -> msg.allImages.mapNotNull { it.key.takeIf { k -> k.isNotBlank() } } }
      .distinct()
      .filter { System.currentTimeMillis() - (requestedPhotoKeys[it] ?: 0L) > PHOTO_URL_REFRESH_MS }
      .forEach { key ->
        requestedPhotoKeys[key] = System.currentTimeMillis()
        viewModelScope.launch {
          when (val signed = projectRepository.getSignedPhotoUrl(projectId, key)) {
            is AppResult.Success ->
              _uiState.update { it.copy(photoUrls = it.photoUrls + (key to signed.data)) }
            is AppResult.Error -> requestedPhotoKeys.remove(key)
          }
        }
      }
  }

  /** Asks for a fresh link for one photo, at most once every 10 seconds so a broken file cannot loop. */
  private fun renewPhotoUrl(key: String) {
    val last = requestedPhotoKeys[key] ?: 0L
    if (System.currentTimeMillis() - last < PHOTO_RETRY_MIN_MS) return
    requestedPhotoKeys[key] = System.currentTimeMillis()
    viewModelScope.launch {
      when (val signed = projectRepository.getSignedPhotoUrl(projectId, key)) {
        is AppResult.Success ->
          _uiState.update { it.copy(photoUrls = it.photoUrls + (key to signed.data)) }
        is AppResult.Error -> Log.w("ChatPhoto", "Could not get a new link for $key")
      }
    }
  }

  private fun observeRealtime() {
    viewModelScope.launch {
      // A signal may be a new message, pin, reaction, receipt change, or ephemeral typing broadcast.
      chatRepository.observeRealtimeStream(projectId).collect { event ->
        when (event) {
          ChatRealtimeEvent.MessagesChanged -> refreshReceipts()
          is ChatRealtimeEvent.Typing -> handleRemoteTyping(event.state)
        }
      }
    }
  }

  private fun handleRemoteTyping(state: ChatTypingState) {
    if (state.userId == currentUserId) return
    remoteTypers.remove(state.userId)?.second?.cancel()
    if (state.isTyping) {
      val expireJob = viewModelScope.launch {
        delay(TYPING_EXPIRE_MS)
        remoteTypers.remove(state.userId)
        publishTypingNames()
      }
      remoteTypers[state.userId] = shortName(state.userName) to expireJob
    }
    publishTypingNames()
  }

  private fun publishTypingNames() {
    val names = remoteTypers.values.map { it.first }.distinct()
    _uiState.update { it.copy(typingUserNames = names) }
  }

  private fun notifyLocalTyping(text: String) {
    if (currentUserId.isBlank()) return
    typingStopJob?.cancel()
    if (text.isBlank()) {
      if (lastTypingSentAtMs > 0L) {
        lastTypingSentAtMs = 0L
        chatRepository.sendTyping(projectId, currentUserId, currentUserName, false)
      }
      return
    }
    val now = System.currentTimeMillis()
    if (now - lastTypingSentAtMs >= TYPING_THROTTLE_MS) {
      lastTypingSentAtMs = now
      chatRepository.sendTyping(projectId, currentUserId, currentUserName, true)
    }
    typingStopJob = viewModelScope.launch {
      delay(TYPING_IDLE_STOP_MS)
      lastTypingSentAtMs = 0L
      chatRepository.sendTyping(projectId, currentUserId, currentUserName, false)
    }
  }

  private fun stopLocalTypingImmediately() {
    typingStopJob?.cancel()
    if (lastTypingSentAtMs > 0L && currentUserId.isNotBlank()) {
      lastTypingSentAtMs = 0L
      chatRepository.sendTyping(projectId, currentUserId, currentUserName, false)
    }
  }

  private fun refresh(isManual: Boolean) {
    viewModelScope.launch {
      _uiState.update {
        if (isManual) it.copy(isRefreshing = true) else it.copy(isLoading = latestMessages.isEmpty())
      }
      when (val result = chatRepository.refreshMessages(projectId = projectId, afterMessageId = null)) {
        is AppResult.Success -> decideUnreadAnchor(result.data)
        is AppResult.Error -> {
          decideUnreadAnchor(latestMessages)
          if (isManual) {
            _events.tryEmit(ProjectChatEvent.ShowMessage(result.error.toUiText()))
          }
        }
      }
      _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
    }
  }

  private fun refreshIncremental() {
    val latestSyncedId = latestMessages
      .lastOrNull { !it.isPendingLocal && !it.isFailedLocal }
      ?.id
    viewModelScope.launch {
      chatRepository.refreshMessages(projectId = projectId, afterMessageId = latestSyncedId)
    }
  }

  private fun refreshReceipts() {
    viewModelScope.launch {
      chatRepository.refreshMessages(projectId = projectId, afterMessageId = null)
    }
  }

  /** Fixed once per visit, so the divider stays put while the person reads down through it. */
  private fun decideUnreadAnchor(messages: List<ChatMessage>) {
    if (anchor.value != null) return
    val me = currentUserId.ifBlank { (authRepository.authState.value as? AuthState.Authenticated)?.user?.id.orEmpty() }
    val unread = messages.filter { it.isUnreadFor(me) }
    anchor.value = UnreadAnchor(unread.firstOrNull()?.id, unread.size)
  }

  private fun resolveInitialReferencedEntry(entryId: String?) {
    if (entryId.isNullOrBlank() || appliedInitialEntryId == entryId) return
    val cached = latestCachedEntries.firstOrNull { it.id == entryId }
    if (cached != null) {
      appliedInitialEntryId = entryId
      _uiState.update { it.copy(selectedAttachment = cached.toAttachmentUi(latestCurrency)) }
      return
    }
    viewModelScope.launch {
      when (val result = ledgerRepository.getEntryDetail(projectId, entryId)) {
        is AppResult.Success -> {
          appliedInitialEntryId = entryId
          _uiState.update {
            it.copy(selectedAttachment = result.data.entry.toAttachmentUi(latestCurrency))
          }
        }
        is AppResult.Error -> Unit
      }
    }
  }

  private fun updateComposer(text: String, cursorPosition: Int) {
    val clampedCursor = cursorPosition.coerceIn(0, text.length)
    val suggestions = refreshSuggestionsForCurrentQuery(text, clampedCursor)
    _uiState.update {
      it.copy(
        composerText = text,
        composerCursorPosition = clampedCursor,
        mentionSuggestions = suggestions,
      )
    }
    notifyLocalTyping(text)
  }

  private fun refreshSuggestionsForCurrentQuery(
    text: String,
    cursor: Int,
  ): List<ChatMentionSuggestionUi> {
    val query = ChatMentions.extractActiveQuery(
      text = text,
      cursorIndex = cursor,
      members = latestMembers,
      currentUserId = currentUserId,
    )
    activeMentionQuery = query
    if (query == null) return emptyList()
    val (includeAll, matchedMembers) = ChatMentions.filterCandidates(
      query = query.query,
      members = latestMembers,
      currentUserId = currentUserId,
    )
    val partnerCount = latestMembers.count { it.userId != currentUserId }
    return buildList {
      if (includeAll && partnerCount > 0) {
        add(ChatMentionSuggestionUi.All(partnerCount = partnerCount))
      }
      matchedMembers.forEach { member ->
        add(
          ChatMentionSuggestionUi.Member(
            userId = member.userId,
            fullName = member.fullName,
            avatarUrl = member.avatarUrl,
            roleName = member.roleName,
          ),
        )
      }
    }
  }

  private fun selectMention(suggestion: ChatMentionSuggestionUi) {
    val state = _uiState.value
    val currentText = state.composerText
    val query = activeMentionQuery ?: ActiveMentionQuery(
      atIndex = currentText.length,
      cursorIndex = currentText.length,
      query = "",
    )
    val insertToken = when (suggestion) {
      is ChatMentionSuggestionUi.All -> ChatMentions.ALL_HANDLE
      is ChatMentionSuggestionUi.Member -> {
        val token = "@${suggestion.fullName.trim()}"
        trackedMentions[suggestion.userId] = token
        token
      }
    }
    val (newText, newCursor) = ChatMentions.applyMentionInsertion(
      text = currentText,
      activeQuery = query,
      insertToken = insertToken,
    )
    activeMentionQuery = null
    _uiState.update {
      it.copy(
        composerText = newText,
        composerCursorPosition = newCursor,
        composerEditNonce = it.composerEditNonce + 1,
        mentionSuggestions = emptyList(),
      )
    }
  }

  private fun appendPendingPhotos(paths: List<String>) {
    if (paths.isEmpty()) return
    val current = _uiState.value.pendingPhotoPaths
    val remaining = (ChatAttachmentLimits.MAX_IMAGES - current.size).coerceAtLeast(0)
    if (remaining == 0) {
      _events.tryEmit(
        ProjectChatEvent.ShowMessage(
          UiText.DynamicString("You can attach up to ${ChatAttachmentLimits.MAX_IMAGES} images per message."),
        ),
      )
      return
    }
    val toAdd = paths.take(remaining)
    if (paths.size > remaining) {
      _events.tryEmit(
        ProjectChatEvent.ShowMessage(
          UiText.DynamicString("Only the first $remaining image(s) were added (max ${ChatAttachmentLimits.MAX_IMAGES})."),
        ),
      )
    }
    val next = current + toAdd
    _uiState.update { it.copy(pendingPhotoPaths = next, pendingPhotoPath = next.firstOrNull()) }
  }

  private fun appendPendingFiles(files: List<PendingFileAttachmentUi>) {
    if (files.isEmpty()) return
    val current = _uiState.value.pendingFiles
    val remaining = (ChatAttachmentLimits.MAX_FILES - current.size).coerceAtLeast(0)
    if (remaining == 0) {
      _events.tryEmit(
        ProjectChatEvent.ShowMessage(
          UiText.DynamicString("You can attach up to ${ChatAttachmentLimits.MAX_FILES} files per message."),
        ),
      )
      return
    }
    val toAdd = files.take(remaining)
    if (files.size > remaining) {
      _events.tryEmit(
        ProjectChatEvent.ShowMessage(
          UiText.DynamicString("Only the first $remaining file(s) were added (max ${ChatAttachmentLimits.MAX_FILES})."),
        ),
      )
    }
    val next = current + toAdd
    _uiState.update { it.copy(pendingFiles = next, pendingFile = next.firstOrNull()) }
  }

  private fun sendMessage() {
    val state = _uiState.value
    if (!state.canSend) return
    val text = state.composerText.trim()
    val photoPaths = state.pendingPhotoPaths.ifEmpty { listOfNotNull(state.pendingPhotoPath) }
    val pendingFiles = state.pendingFiles.ifEmpty { listOfNotNull(state.pendingFile) }
    if (text.isEmpty() && photoPaths.isEmpty() && pendingFiles.isEmpty()) return

    stopLocalTypingImmediately()

    val resolvedMentions = ChatMentions.resolveMentionsForSend(
      content = text,
      trackedMentions = trackedMentions,
      members = latestMembers,
      currentUserId = currentUserId,
    )

    val attachment = state.selectedAttachment
    val matchedEntry = attachment?.let { att ->
      latestCachedEntries.firstOrNull { it.id == att.id }
    }
    val refSummary = attachment?.let { att ->
      ReferencedEntrySummary(
        id = att.id,
        entryType = matchedEntry?.entryType ?: LedgerEntryType.EXPENSE,
        description = att.title,
        amount = matchedEntry?.amount ?: BigDecimal.ZERO,
      )
    }
    val replyPreview = state.replyingTo
    val replyTargetMsg = replyPreview?.let { rp ->
      latestMessages.firstOrNull { it.id == rp.messageId }
    }
    val replySummary = replyPreview?.let { rp ->
      ChatReplySummary(
        id = rp.messageId,
        senderId = replyTargetMsg?.senderId.orEmpty(),
        senderName = replyTargetMsg?.senderName ?: rp.senderName,
        content = replyTargetMsg?.content ?: rp.snippet,
        hasPhoto = replyTargetMsg?.allImages?.isNotEmpty() == true,
        attachmentName = replyTargetMsg?.allFiles?.firstOrNull()?.name,
      )
    }

    trackedMentions.clear()
    activeMentionQuery = null
    _uiState.update {
      it.copy(
        composerText = "",
        composerCursorPosition = 0,
        composerEditNonce = it.composerEditNonce + 1,
        mentionSuggestions = emptyList(),
        selectedAttachment = null,
        pendingPhotoPath = null,
        pendingPhotoPaths = emptyList(),
        pendingFile = null,
        pendingFiles = emptyList(),
        replyingTo = null,
      )
    }

    viewModelScope.launch {
      val result = chatRepository.sendMessageWithAttachments(
        projectId = projectId,
        content = text,
        referencedEntryId = attachment?.id,
        actorUserId = currentUserId,
        actorName = currentUserName,
        referencedEntry = refSummary,
        photoPaths = photoPaths,
        localFiles = pendingFiles.map {
          ChatLocalFileUpload(
            filePath = it.filePath,
            name = it.name,
            mime = it.mime,
            sizeBytes = it.sizeBytes,
          )
        },
        mentionedUserIds = resolvedMentions.mentionedUserIds,
        mentionsAll = resolvedMentions.mentionsAll,
        replyToMessageId = replyPreview?.messageId,
        replyTo = replySummary,
      )
      if (result is AppResult.Error) {
        _events.tryEmit(
          ProjectChatEvent.ShowMessage(UiText.StringResource(R.string.chat_send_failed)),
        )
      }
    }
  }

  private fun startReply(messageId: String) {
    val msg = latestMessages.firstOrNull { it.id == messageId } ?: return
    _uiState.update {
      it.copy(
        replyingTo = ChatReplyPreviewUi(
          messageId = msg.id,
          senderName = shortName(msg.senderName),
          snippet = messageSnippet(msg),
        ),
      )
    }
  }

  private fun toggleBookmark(messageId: String) {
    viewModelScope.launch {
      when (val result = chatRepository.toggleBookmark(projectId, messageId)) {
        is AppResult.Success -> {
          val msg = if (result.data) "Message bookmarked" else "Removed from bookmarks"
          _events.tryEmit(ProjectChatEvent.ShowMessage(UiText.DynamicString(msg)))
        }
        is AppResult.Error -> {
          _events.tryEmit(ProjectChatEvent.ShowMessage(result.error.toUiText()))
        }
      }
    }
  }

  private fun togglePin(messageId: String) {
    viewModelScope.launch {
      when (val result = chatRepository.togglePin(projectId, messageId)) {
        is AppResult.Success -> {
          val msg = if (result.data) "Message pinned for everyone" else "Message unpinned"
          _events.tryEmit(ProjectChatEvent.ShowMessage(UiText.DynamicString(msg)))
        }
        is AppResult.Error -> {
          _events.tryEmit(ProjectChatEvent.ShowMessage(result.error.toUiText()))
        }
      }
    }
  }

  private fun toggleReaction(messageId: String, emoji: String) {
    viewModelScope.launch {
      val result = chatRepository.toggleReaction(projectId, messageId, emoji)
      if (result is AppResult.Error) {
        _events.tryEmit(ProjectChatEvent.ShowMessage(result.error.toUiText()))
      }
    }
  }

  private fun openFileAttachment(attachment: ChatFileAttachmentUi) {
    if (attachment.key.isBlank()) return
    viewModelScope.launch {
      when (val signed = projectRepository.getSignedPhotoUrl(projectId, attachment.key)) {
        is AppResult.Success -> _events.tryEmit(ProjectChatEvent.OpenExternalUrl(signed.data))
        is AppResult.Error -> _events.tryEmit(ProjectChatEvent.ShowMessage(signed.error.toUiText()))
      }
    }
  }

  private fun updateSearchQuery(query: String) {
    val matches = computeSearchMatches(latestMessages, query)
    val matchIds = matches.map { it.messageId }
    _uiState.update {
      it.copy(
        searchQuery = query,
        searchMatchIds = matchIds,
        searchMatches = matches,
        activeSearchMatchIndex = if (matches.isEmpty()) 0 else matches.lastIndex,
        isSearchDropdownOpen = query.isNotBlank() && matches.isNotEmpty(),
      )
    }
  }

  private fun selectSearchMatch(index: Int) {
    _uiState.update { state ->
      val matches = state.searchMatches
      if (matches.isEmpty()) return@update state
      val safeIndex = index.coerceIn(0, matches.lastIndex)
      state.copy(
        activeSearchMatchIndex = safeIndex,
        isSearchDropdownOpen = false,
        searchJumpTargetId = matches[safeIndex].messageId,
        searchJumpNonce = state.searchJumpNonce + 1,
      )
    }
  }

  private fun stepSearchMatch(delta: Int) {
    _uiState.update { state ->
      val size = state.searchMatchIds.size
      if (size == 0) return@update state
      val next = (state.activeSearchMatchIndex + delta).mod(size)
      state.copy(
        activeSearchMatchIndex = next,
        isSearchDropdownOpen = false,
        searchJumpTargetId = state.searchMatchIds[next],
        searchJumpNonce = state.searchJumpNonce + 1,
      )
    }
  }

  private fun computeSearchMatches(
    messages: List<ChatMessage>,
    query: String,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<ChatSearchMatchUi> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return messages.mapNotNull { msg ->
      if (msg.messageType == ChatMessageType.LEDGER_EVENT) return@mapNotNull null

      val matchedDoc = msg.allFiles.firstOrNull { file ->
        file.name.contains(q, ignoreCase = true)
      }
      val linkSpans = ChatLinks.extractSpans(msg.content)
      val matchedLink = linkSpans.firstOrNull { span ->
        span.url.contains(q, ignoreCase = true) || span.displayHost.contains(q, ignoreCase = true)
      } ?: linkSpans.firstOrNull().takeIf { "link".contains(q, ignoreCase = true) }

      val hasImageMatch = msg.allImages.isNotEmpty() && (
        "photo".contains(q, ignoreCase = true) ||
          "image".contains(q, ignoreCase = true) ||
          msg.allImages.any { img ->
            img.name.contains(q, ignoreCase = true) ||
              img.key.contains(q, ignoreCase = true) ||
              (img.localPath?.contains(q, ignoreCase = true) == true)
          }
        )
      val hasTextMatch = msg.content.contains(q, ignoreCase = true) ||
        msg.senderName.contains(q, ignoreCase = true) ||
        (msg.referencedEntry?.description?.contains(q, ignoreCase = true) == true)

      if (matchedDoc == null && matchedLink == null && !hasImageMatch && !hasTextMatch) {
        return@mapNotNull null
      }

      val (kind, title) = when {
        matchedDoc != null -> ChatSearchMatchKind.DOC to matchedDoc.name
        matchedLink != null -> ChatSearchMatchKind.LINK to matchedLink.displayHost.ifBlank { matchedLink.url }
        hasImageMatch -> ChatSearchMatchKind.IMAGE to (
          msg.content.takeIf { it.isNotBlank() }?.replace('\n', ' ')?.trim()
            ?: if (msg.allImages.size > 1) "Photos (${msg.allImages.size})" else "Photo"
          )
        else -> ChatSearchMatchKind.TEXT to messageSnippet(msg)
      }

      ChatSearchMatchUi(
        messageId = msg.id,
        kind = kind,
        title = title,
        senderShortName = shortName(msg.senderName),
        timeLabel = msg.createdAt.atZone(zoneId).format(TIME_FORMATTER),
      )
    }
  }

  private fun messageSnippet(msg: ChatMessage): String = when {
    msg.content.isNotBlank() -> msg.content.replace('\n', ' ').trim()
    msg.allFiles.isNotEmpty() -> {
      val first = msg.allFiles.first()
      if (msg.allFiles.size > 1) "Files (${msg.allFiles.size}): ${first.name}" else "File: ${first.name}"
    }
    msg.allImages.isNotEmpty() -> {
      if (msg.allImages.size > 1) "Photos (${msg.allImages.size})" else "Photo"
    }
    else -> "Message"
  }

  private fun retryFailedMessage(localMessageId: String) {
    viewModelScope.launch {
      val result = chatRepository.retryFailedMessage(projectId, localMessageId)
      if (result is AppResult.Error) {
        _events.tryEmit(ProjectChatEvent.ShowMessage(result.error.toUiText()))
      }
    }
  }

  private fun markLatestMessageReadIfNeeded(messages: List<ChatMessage> = latestMessages) {
    val latestSynced = messages.lastOrNull { !it.isPendingLocal && !it.isFailedLocal } ?: return
    markMessageReadById(latestSynced.id)
  }

  private fun markMessageReadById(messageId: String) {
    val targetIdx = latestMessages.indexOfFirst { it.id == messageId && !it.isPendingLocal && !it.isFailedLocal }
    if (targetIdx < 0) return
    val prevIdx = lastMarkedReadMessageId?.let { prev -> latestMessages.indexOfFirst { it.id == prev } } ?: -1
    if (targetIdx <= prevIdx) return
    lastMarkedReadMessageId = messageId
    viewModelScope.launch {
      val result = chatRepository.markMessagesRead(projectId = projectId, lastReadMessageId = messageId)
      if (result is AppResult.Success) {
        // Pull the new receipts so the project screen's unread badge clears.
        chatRepository.refreshMessages(projectId = projectId, afterMessageId = null)
        val currentAnchor = anchor.value
        if (currentAnchor != null && currentAnchor.count > 0) {
          val remaining = latestMessages.drop(targetIdx + 1).count { !it.isPendingLocal && !it.isFailedLocal }
          if (remaining < currentAnchor.count) {
            anchor.value = if (remaining == 0) {
              UnreadAnchor(null, 0)
            } else {
              UnreadAnchor(latestMessages.getOrNull(targetIdx + 1)?.id, remaining)
            }
          }
        }
      } else {
        lastMarkedReadMessageId = null
      }
    }
  }

  internal fun buildTimelineItems(
    messages: List<ChatMessage>,
    currency: String,
    currentUserId: String,
    organizerUserIds: Set<String>,
    memberNamesById: Map<String, String> = emptyMap(),
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    unreadDividerBeforeMessageId: String? = null,
    unreadCount: Int = 0,
  ): List<ChatTimelineItem> {
    if (messages.isEmpty()) return emptyList()

    val result = mutableListOf<ChatTimelineItem>()
    var lastDate: LocalDate? = null

    messages.forEach { msg ->
      val localDate = msg.createdAt.atZone(zoneId).toLocalDate()
      if (localDate != lastDate) {
        lastDate = localDate
        result += ChatTimelineItem.DateSeparator(
          stableKey = "date:$localDate",
          label = formatDateLabel(localDate, today),
        )
      }

      if (msg.id == unreadDividerBeforeMessageId) {
        result += ChatTimelineItem.UnreadDivider(count = unreadCount)
      }

      val timeLabel = msg.createdAt.atZone(zoneId).format(TIME_FORMATTER)
      if (msg.messageType == ChatMessageType.LEDGER_EVENT) {
        val ref = msg.referencedEntry
        val isPositive = ref?.entryType in setOf(
          LedgerEntryType.CAPITAL_DEPOSIT,
          LedgerEntryType.INCOME,
          LedgerEntryType.HANDOVER,
        )
        val formattedAmount = ref?.amount?.let { amt ->
          MoneyFormatter.format(amount = amt.abs(), currency = currency)
        }
        result += ChatTimelineItem.LedgerEventPill(
          stableKey = "event:${msg.id}",
          entryId = msg.referencedEntryId ?: ref?.id,
          actorName = shortName(msg.senderName),
          summary = ref?.description ?: msg.content,
          amountText = formattedAmount,
          isPositive = isPositive,
          timeLabel = timeLabel,
        )
      } else {
        val ref = msg.referencedEntry
        val refUi = ref?.let {
          val isPositive = it.entryType in setOf(
            LedgerEntryType.CAPITAL_DEPOSIT,
            LedgerEntryType.INCOME,
            LedgerEntryType.HANDOVER,
          )
          val signedAmount = if (isPositive) it.amount.abs() else it.amount.abs().negate()
          ChatReferencedEntryUi(
            id = it.id,
            title = it.description,
            subtitle = entryTypeLabel(it.entryType),
            amountText = MoneyFormatter.format(
              amount = signedAmount,
              currency = currency,
              includeSign = true,
            ),
            isPositive = isPositive,
          )
        }
        val seenNames = if (msg.readBy.isNotEmpty()) {
          msg.readBy.joinToString(", ") { shortName(it.fullName) }
        } else {
          null
        }
        val mentionNames = buildList {
          msg.mentionedUserIds.mapNotNullTo(this) { memberNamesById[it] }
          memberNamesById.values.forEach { add(it) }
        }.distinct()
        result += ChatTimelineItem.MessageItem(
          stableKey = "msg:${msg.id}",
          id = msg.id,
          senderName = msg.senderName,
          senderShortName = shortName(msg.senderName),
          senderAvatarUrl = msg.senderAvatarUrl,
          isOrganizerSender = msg.senderId in organizerUserIds,
          isMine = currentUserId.isNotBlank() && msg.senderId == currentUserId,
          content = msg.content,
          timeLabel = timeLabel,
          deliveryStatus = msg.deliveryStatus,
          seenByNames = seenNames,
          seenBy = msg.readBy.map { it.fullName },
          deliveredOnlyTo = msg.deliveredTo
            .filter { d -> msg.readBy.none { it.userId == d.userId } }
            .map { it.fullName },
          referencedEntry = refUi,
          photoKey = msg.photoKey,
          localPhotoPath = msg.localPhotoPath,
          photos = msg.allImages.map { img ->
            ChatPhotoAttachmentUi(
              key = img.key.takeIf { it.isNotBlank() },
              localPath = img.localPath,
            )
          },
          fileAttachment = msg.allFiles.firstOrNull()?.let { att ->
            ChatFileAttachmentUi(
              key = att.key,
              name = att.name,
              mime = att.mime,
              sizeLabel = ChatLinks.formatFileSize(att.size),
              localPath = att.localPath ?: msg.localAttachmentPath,
            )
          },
          fileAttachments = msg.allFiles.map { att ->
            ChatFileAttachmentUi(
              key = att.key,
              name = att.name,
              mime = att.mime,
              sizeLabel = ChatLinks.formatFileSize(att.size),
              localPath = att.localPath ?: msg.localAttachmentPath,
            )
          },
          replyTo = msg.replyTo?.let { rp ->
            val snippet = when {
              rp.content.isNotBlank() -> rp.content.replace('\n', ' ').trim()
              !rp.attachmentName.isNullOrBlank() -> "File: ${rp.attachmentName}"
              rp.hasPhoto -> "Photo"
              else -> "Message"
            }
            ChatReplyPreviewUi(
              messageId = rp.id,
              senderName = shortName(rp.senderName),
              snippet = snippet,
            )
          },
          isPinned = msg.isPinned,
          pinnedByName = msg.pinnedByName?.let(::shortName),
          isBookmarked = msg.isBookmarked,
          reactions = msg.reactions.map { rg ->
            ChatReactionUi(
              emoji = rg.emoji,
              count = rg.count,
              reactedByMe = rg.reactedByMe,
            )
          },
          mentionsMe = msg.isMentioning(currentUserId),
          isUnreadMentionForMe = msg.isUnreadMentionFor(currentUserId),
          mentionHighlightNames = mentionNames,
          mentionsAll = msg.mentionsAll,
          myFullName = memberNamesById[currentUserId],
        )
      }
    }

    return result
  }

  private fun formatDateLabel(date: LocalDate, today: LocalDate): UiText {
    val shortDay = date.format(DAY_MONTH_FORMATTER)
    return when (date) {
      today -> UiText.StringResource(R.string.chat_date_today, shortDay)
      today.minusDays(1) -> UiText.StringResource(R.string.chat_date_yesterday, shortDay)
      else -> UiText.DynamicString(date.format(FULL_DATE_FORMATTER))
    }
  }

  private fun LedgerEntry.toAttachmentUi(currency: String): ChatReferencedEntryUi {
    val isPositive = entryType in setOf(
      LedgerEntryType.CAPITAL_DEPOSIT,
      LedgerEntryType.INCOME,
      LedgerEntryType.HANDOVER,
    )
    val custodyLabel = when (custody) {
      CustodyType.VAULT -> "Vault"
      CustodyType.PERSONAL -> "Pocket"
      CustodyType.HELD_CASH -> "Held"
      null -> entryTypeLabel(entryType)
    }
    val signedAmount = if (isPositive) amount.abs() else amount.abs().negate()
    return ChatReferencedEntryUi(
      id = id,
      title = description,
      subtitle = "${occurredOn.format(DAY_MONTH_FORMATTER)} · $custodyLabel",
      amountText = MoneyFormatter.format(
        amount = signedAmount,
        currency = currency,
        includeSign = true,
      ),
      isPositive = isPositive,
    )
  }

  private fun entryTypeLabel(type: LedgerEntryType): String = when (type) {
    LedgerEntryType.CAPITAL_DEPOSIT -> "Deposit"
    LedgerEntryType.EXPENSE -> "Expense"
    LedgerEntryType.INCOME -> "Income"
    LedgerEntryType.HANDOVER -> "Handover"
    LedgerEntryType.ADVANCE_REPAYMENT -> "Payback"
    LedgerEntryType.ADVANCE_TO_CAPITAL -> "Capital Convert"
    LedgerEntryType.CAPITAL_SETTLEMENT -> "Settlement"
    LedgerEntryType.PROFIT_DISTRIBUTION -> "Profit Share"
    LedgerEntryType.SEAT_CLAIM -> "Seat Claim"
    LedgerEntryType.REVERSAL -> "Reversal"
  }

  private fun shortName(fullName: String): String =
    fullName.trim().substringBefore(' ').ifBlank { fullName.ifBlank { "Partner" } }

  private data class StreamSnapshot(
    val messages: List<ChatMessage>,
    val details: ProjectDetails?,
    val feedEntries: List<LedgerEntry>,
    val auth: AuthState,
    val anchor: UnreadAnchor?,
  )

  private companion object {
    val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    val DAY_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    val FULL_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
  }
}

private const val PHOTO_URL_REFRESH_MS = 4 * 60 * 1000L
private const val PHOTO_RETRY_MIN_MS = 10 * 1000L
private const val TYPING_THROTTLE_MS = 2_500L
private const val TYPING_IDLE_STOP_MS = 4_000L
private const val TYPING_EXPIRE_MS = 5_000L
