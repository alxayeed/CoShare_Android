package com.raindropstudio.coshare.domain.model

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMentionsTest {

  private val members = listOf(
    ChatMentionMember(userId = "u1", fullName = "Al Xayeed", roleName = "Organizer"),
    ChatMentionMember(userId = "u2", fullName = "Tanvir Rahman", roleName = "Partner"),
    ChatMentionMember(userId = "u3", fullName = "Rahim Uddin", roleName = "Partner"),
  )

  @Test
  fun `filterCandidates excludes current user and supports @All`() {
    val (includeAll, filtered) = ChatMentions.filterCandidates("", members, currentUserId = "u1")
    assertTrue(includeAll)
    assertEquals(listOf("u2", "u3"), filtered.map { it.userId })
  }

  @Test
  fun `filterCandidates matches full name across spaces and @All prefix`() {
    val (allMatch, tanvirOnly) = ChatMentions.filterCandidates("Tanvir R", members, currentUserId = "u1")
    assertFalse(allMatch)
    assertEquals(listOf("u2"), tanvirOnly.map { it.userId })

    val (allYes, none) = ChatMentions.filterCandidates("al", members, currentUserId = "u1")
    assertTrue(allYes)
    assertTrue(none.isEmpty())
  }

  @Test
  fun `extractActiveQuery detects @ in middle of sentence and ignores email`() {
    val emailText = "send to bob@gmail.com"
    assertNull(ChatMentions.extractActiveQuery(emailText, emailText.length, members, "u1"))

    val msg = "Hey @rah"
    val query = ChatMentions.extractActiveQuery(msg, msg.length, members, "u1")
    assertEquals(4, query?.atIndex)
    assertEquals("rah", query?.query)
  }

  @Test
  fun `applyMentionInsertion replaces query with full name and trailing space`() {
    val text = "Please check @tan later"
    val query = ChatMentions.extractActiveQuery(text, 17, members, "u1")!!
    val (updated, cursor) = ChatMentions.applyMentionInsertion(text, query, "@Tanvir Rahman")
    assertEquals("Please check @Tanvir Rahman later", updated)
    assertEquals(28, cursor)
  }

  @Test
  fun `resolveMentionsForSend resolves tracked and typed mentions and ignores self`() {
    val resolved = ChatMentions.resolveMentionsForSend(
      content = "Hey @Al Xayeed and @Tanvir Rahman and @all please check",
      trackedMentions = mapOf("u1" to "@Al Xayeed", "u2" to "@Tanvir Rahman", "u3" to "@Rahim Uddin"),
      members = members,
      currentUserId = "u1",
    )
    assertTrue(resolved.mentionsAll)
    assertEquals(listOf("u2"), resolved.mentionedUserIds)
  }

  @Test
  fun `findMentionSpans locates @Full Name and @All spans without overlapping`() {
    val text = "Hi @Tanvir Rahman, cc @All and @Rahim Uddin!"
    val spans = ChatMentions.findMentionSpans(
      content = text,
      knownNames = listOf("Tanvir Rahman", "Rahim Uddin"),
      selfNames = setOf("Tanvir Rahman"),
      highlightAll = true,
    )
    assertEquals(3, spans.size)
    assertEquals("@Tanvir Rahman", text.substring(spans[0].start, spans[0].end))
    assertTrue(spans[0].isSelfOrAll)
    assertEquals("@All", text.substring(spans[1].start, spans[1].end))
    assertTrue(spans[1].isSelfOrAll)
    assertEquals("@Rahim Uddin", text.substring(spans[2].start, spans[2].end))
    assertFalse(spans[2].isSelfOrAll)
  }

  @Test
  fun `ChatMessage isMentioning checks recipient and excludes sender`() {
    val msg = ChatMessage(
      id = "m1",
      projectId = "p1",
      senderId = "u1",
      senderName = "Al Xayeed",
      messageType = ChatMessageType.TEXT,
      content = "Check @Tanvir Rahman",
      mentionedUserIds = listOf("u2"),
      mentionsAll = false,
      createdAt = Instant.parse("2026-12-12T10:00:00Z"),
    )
    assertFalse(msg.isMentioning("u1"))
    assertTrue(msg.isMentioning("u2"))
    assertFalse(msg.isMentioning("u3"))

    val allMsg = msg.copy(mentionedUserIds = emptyList(), mentionsAll = true)
    assertFalse(allMsg.isMentioning("u1"))
    assertTrue(allMsg.isMentioning("u2"))
    assertTrue(allMsg.isMentioning("u3"))
  }
}
