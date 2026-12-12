package com.raindropstudio.coshare.domain.model

data class ChatMentionMember(
  val userId: String,
  val fullName: String,
  val avatarUrl: String? = null,
  val roleName: String = "",
)

data class ActiveMentionQuery(
  val atIndex: Int,
  val cursorIndex: Int,
  val query: String,
)

data class ResolvedMentions(
  val mentionedUserIds: List<String>,
  val mentionsAll: Boolean,
)

data class MentionTextSpan(
  val start: Int,
  val end: Int,
  val isSelfOrAll: Boolean,
)

object ChatMentions {
  const val ALL_HANDLE = "@All"
  private val ALL_MENTION_REGEX = Regex("(?i)(?:^|\\s)(@All)(?=$|[\\s.,!?;:)])")

  /**
   * Returns the active `@query` immediately preceding [cursorIndex], or null when the cursor is not
   * inside a mention token. Excludes [currentUserId] from candidate matching so users never mention themselves.
   */
  fun extractActiveQuery(
    text: String,
    cursorIndex: Int,
    members: List<ChatMentionMember>,
    currentUserId: String,
  ): ActiveMentionQuery? {
    val cursor = cursorIndex.coerceIn(0, text.length)
    var idx = cursor - 1
    while (idx >= 0) {
      val ch = text[idx]
      if (ch == '\n' || ch == '\r') return null
      if (ch == '@') {
        val validStart = idx == 0 || text[idx - 1].isWhitespace()
        if (!validStart) return null
        val rawQuery = text.substring(idx + 1, cursor)
        if (rawQuery.isEmpty()) return ActiveMentionQuery(atIndex = idx, cursorIndex = cursor, query = "")
        val hasWhitespace = rawQuery.any { it.isWhitespace() }
        if (!hasWhitespace) return ActiveMentionQuery(atIndex = idx, cursorIndex = cursor, query = rawQuery)
        val (includeAll, matchedMembers) = filterCandidates(rawQuery, members, currentUserId)
        return if (includeAll || matchedMembers.isNotEmpty()) {
          ActiveMentionQuery(atIndex = idx, cursorIndex = cursor, query = rawQuery)
        } else {
          null
        }
      }
      idx--
    }
    return null
  }

  /**
   * Filters mention candidates by [query], excluding [currentUserId].
   * Returns `(includeAll, matchingMembers)`.
   */
  fun filterCandidates(
    query: String,
    members: List<ChatMentionMember>,
    currentUserId: String,
  ): Pair<Boolean, List<ChatMentionMember>> {
    val eligible = members.filter { it.userId != currentUserId && it.fullName.isNotBlank() }
    if (eligible.isEmpty()) return false to emptyList()

    val q = query.trim()
    val includeAll = q.isEmpty() ||
      "all".startsWith(q, ignoreCase = true) ||
      "everyone".startsWith(q, ignoreCase = true)

    if (q.isEmpty()) {
      return includeAll to eligible
    }

    val prefixMatches = mutableListOf<ChatMentionMember>()
    val tokenMatches = mutableListOf<ChatMentionMember>()
    eligible.forEach { member ->
      val name = member.fullName.trim()
      when {
        name.startsWith(q, ignoreCase = true) -> prefixMatches += member
        name.split(Regex("\\s+")).any { it.startsWith(q, ignoreCase = true) } ||
          name.contains(q, ignoreCase = true) -> tokenMatches += member
      }
    }
    return includeAll to (prefixMatches + tokenMatches)
  }

  /**
   * Replaces the active `@query` slice with [insertToken] + single space and returns the updated text
   * along with the new cursor index immediately after the inserted mention.
   */
  fun applyMentionInsertion(
    text: String,
    activeQuery: ActiveMentionQuery,
    insertToken: String,
  ): Pair<String, Int> {
    val start = activeQuery.atIndex.coerceIn(0, text.length)
    val end = activeQuery.cursorIndex.coerceIn(start, text.length)
    val prefix = text.substring(0, start)
    val suffix = text.substring(end)
    val hasTrailingSpace = suffix.startsWith(" ")
    val inserted = if (hasTrailingSpace) insertToken else "$insertToken "
    val newText = prefix + inserted + suffix
    val newCursor = prefix.length + insertToken.length + 1
    return newText to newCursor.coerceAtMost(newText.length)
  }

  /**
   * Resolves which valid member IDs and whether `@All` are referenced in the outgoing [content].
   * Always excludes [currentUserId].
   */
  fun resolveMentionsForSend(
    content: String,
    trackedMentions: Map<String, String>,
    members: List<ChatMentionMember>,
    currentUserId: String,
  ): ResolvedMentions {
    if (content.isBlank()) return ResolvedMentions(emptyList(), mentionsAll = false)
    val mentionsAll = ALL_MENTION_REGEX.containsMatchIn(content)

    val ids = linkedSetOf<String>()
    trackedMentions.forEach { (userId, token) ->
      if (userId != currentUserId && token.isNotBlank() && hasExactMentionToken(content, token)) {
        ids += userId
      }
    }
    members.forEach { member ->
      if (member.userId != currentUserId && member.fullName.isNotBlank()) {
        val token = "@${member.fullName.trim()}"
        if (hasExactMentionToken(content, token)) {
          ids += member.userId
        }
      }
    }
    return ResolvedMentions(
      mentionedUserIds = ids.toList(),
      mentionsAll = mentionsAll,
    )
  }

  /**
   * Finds non-overlapping `@Full Name` and `@All` spans inside [content] for rich bubble styling.
   */
  fun findMentionSpans(
    content: String,
    knownNames: List<String>,
    selfNames: Set<String> = emptySet(),
    highlightAll: Boolean = true,
  ): List<MentionTextSpan> {
    if (content.isBlank()) return emptyList()
    val candidates = mutableListOf<MentionTextSpan>()

    if (highlightAll) {
      ALL_MENTION_REGEX.findAll(content).forEach { match ->
        val group = match.groups[1] ?: return@forEach
        candidates += MentionTextSpan(
          start = group.range.first,
          end = group.range.last + 1,
          isSelfOrAll = true,
        )
      }
    }

    val normalizedSelf = selfNames.map { it.trim().lowercase() }.toSet()
    val sortedNames = knownNames
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
      .sortedByDescending { it.length }

    sortedNames.forEach { name ->
      val token = "@$name"
      val isSelf = name.lowercase() in normalizedSelf
      var searchFrom = 0
      while (searchFrom < content.length) {
        val idx = content.indexOf(token, startIndex = searchFrom, ignoreCase = true)
        if (idx < 0) break
        val endIdx = idx + token.length
        if (isValidBoundary(content, idx, endIdx)) {
          candidates += MentionTextSpan(start = idx, end = endIdx, isSelfOrAll = isSelf)
        }
        searchFrom = endIdx
      }
    }

    // Prefer longer spans when two names overlap at the same start index.
    val ordered = candidates.sortedWith(
      compareBy<MentionTextSpan> { it.start }.thenByDescending { it.end - it.start },
    )
    val accepted = mutableListOf<MentionTextSpan>()
    var cursor = 0
    ordered.forEach { span ->
      if (span.start >= cursor) {
        accepted += span
        cursor = span.end
      }
    }
    return accepted
  }

  private fun hasExactMentionToken(content: String, token: String): Boolean {
    var searchFrom = 0
    while (searchFrom < content.length) {
      val idx = content.indexOf(token, startIndex = searchFrom, ignoreCase = true)
      if (idx < 0) return false
      val endIdx = idx + token.length
      if (isValidBoundary(content, idx, endIdx)) return true
      searchFrom = endIdx
    }
    return false
  }

  private fun isValidBoundary(content: String, start: Int, end: Int): Boolean {
    val validStart = start == 0 || content[start - 1].isWhitespace()
    val validEnd = end == content.length || content[end].let { it.isWhitespace() || it in ".,!?;:)" }
    return validStart && validEnd
  }
}
