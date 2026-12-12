package com.raindropstudio.coshare.feature.chat.conversation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.ActiveMentionQuery
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.ChatMentionMember
import com.raindropstudio.coshare.domain.model.ChatMentions
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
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

  init {
    observeStreams()
    observeRealtime()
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
      is ProjectChatAction.PhotoAttached -> {
        _uiState.update { it.copy(pendingPhotoPath = action.filePath) }
      }
      ProjectChatAction.RemovePendingPhoto -> {
        _uiState.update { it.copy(pendingPhotoPath = null) }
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
      combine(
        chatRepository.observeMessages(projectId),
        projectRepository.observeProjectDetails(projectId),
        ledgerRepository.observeCachedFeedEntries(projectId),
        authRepository.authState,
        anchor,
      ) { messages, details, feedEntries, auth, unreadAnchor ->
        StreamSnapshot(messages, details, feedEntries, auth, unreadAnchor)
      }.collect { snap ->
        latestMessages = snap.messages
        latestCachedEntries = snap.feedEntries
        val authUser = (snap.auth as? AuthState.Authenticated)?.user
        currentUserId = snap.details?.myUserId?.takeIf { it.isNotBlank() }
          ?: authUser?.id.orEmpty()
        currentUserName = authUser?.fullName?.takeIf { it.isNotBlank() }
          ?: snap.details?.members?.firstOrNull { it.userId == currentUserId }?.fullName
          ?: "Partner"
        latestCurrency = snap.details?.currency ?: "BDT"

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

          state.copy(
            projectName = snap.details?.name ?: state.projectName,
            memberCount = if (activeMemberCount > 0) activeMemberCount else state.memberCount,
            colorHex = snap.details?.colorHex ?: state.colorHex,
            currency = latestCurrency,
            items = timeline,
            mentionSuggestions = refreshedSuggestions,
            mentionHighlightNames = mentionHighlightNames,
            unreadMentionMessageIds = unreadMentionIds,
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

  /** When each photo link was last requested. Links expire after 5 minutes, so old ones are renewed. */
  private val requestedPhotoKeys = mutableMapOf<String, Long>()

  private fun resolvePhotoUrls(messages: List<ChatMessage>) {
    messages.mapNotNull { it.photoKey }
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
      // A signal may be a new message or a receipt change on an older one, so re-sync the
      // recent window instead of only fetching messages after the newest one.
      chatRepository.observeRealtimeSignals(projectId).collect {
        refreshReceipts()
      }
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

  private fun sendMessage() {
    val state = _uiState.value
    if (!state.canSend) return
    val text = state.composerText.trim()
    val photoPath = state.pendingPhotoPath
    if (text.isEmpty() && photoPath == null) return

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
      )
    }

    viewModelScope.launch {
      val result = chatRepository.sendMessage(
        projectId = projectId,
        content = text,
        referencedEntryId = attachment?.id,
        actorUserId = currentUserId,
        actorName = currentUserName,
        referencedEntry = refSummary,
        photoPath = photoPath,
        mentionedUserIds = resolvedMentions.mentionedUserIds,
        mentionsAll = resolvedMentions.mentionsAll,
      )
      if (result is AppResult.Error) {
        _events.tryEmit(
          ProjectChatEvent.ShowMessage(UiText.StringResource(R.string.chat_send_failed)),
        )
      }
    }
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
    if (latestSynced.id == lastMarkedReadMessageId) return
    lastMarkedReadMessageId = latestSynced.id
    viewModelScope.launch {
      val result = chatRepository.markMessagesRead(projectId = projectId, lastReadMessageId = latestSynced.id)
      if (result is AppResult.Success) {
        // Pull the new receipts so the project screen's unread badge clears.
        chatRepository.refreshMessages(projectId = projectId, afterMessageId = null)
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
