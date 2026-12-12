package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.remote.dto.ChatMessageDto
import com.raindropstudio.coshare.data.remote.dto.ChatReaderDto
import com.raindropstudio.coshare.data.remote.dto.ReferencedEntryDto
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import java.math.BigDecimal
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ChatMapperTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun dtoRoundTripPreservesReferencedEntryAndReadReceipts() {
    val dto = ChatMessageDto(
      id = "msg-1",
      projectId = "p-1",
      senderId = "u-1",
      senderName = "Tanvir Rahman",
      senderAvatarUrl = null,
      messageType = "ledger_event",
      content = "Urea Fertilizer (1200)",
      referencedEntryId = "e-1",
      referencedEntry = ReferencedEntryDto(
        id = "e-1",
        entryType = "expense",
        description = "Urea Fertilizer",
        amount = "1200",
      ),
      readBy = listOf(
        ChatReaderDto(userId = "u-2", fullName = "Rahim Uddin", avatarUrl = null),
        ChatReaderDto(userId = "u-3", fullName = "Karim Mia", avatarUrl = null),
      ),
      createdAt = "2026-12-05T10:15:30Z",
    )

    val domain = dto.toEntity(json).toDomain(json)

    assertEquals(ChatMessageType.LEDGER_EVENT, domain.messageType)
    assertEquals("e-1", domain.referencedEntryId)
    assertNotNull(domain.referencedEntry)
    assertEquals(LedgerEntryType.EXPENSE, domain.referencedEntry?.entryType)
    assertEquals(BigDecimal("1200.00"), domain.referencedEntry?.amount)
    assertEquals(2, domain.readBy.size)
    assertEquals("Rahim Uddin", domain.readBy[0].fullName)
    assertEquals(ChatDeliveryStatus.SEEN, domain.deliveryStatus)
    assertEquals(Instant.parse("2026-12-05T10:15:30Z"), domain.createdAt)
  }

  @Test
  fun deliveryStatusProgressesSentDeliveredSeen() {
    fun dto(delivered: List<String>, read: List<String>) = ChatMessageDto(
      id = "m", projectId = "p", senderId = "u-1", content = "hi",
      deliveredTo = delivered.map { ChatReaderDto(it, it) },
      readBy = read.map { ChatReaderDto(it, it) },
      recipientCount = 3,
      createdAt = "2026-12-05T10:15:30Z",
    )

    fun status(d: ChatMessageDto) = d.toEntity(json).toDomain(json).deliveryStatus

    assertEquals(ChatDeliveryStatus.SENT, status(dto(emptyList(), emptyList())))
    // Only some recipients have the message: still Sent.
    assertEquals(ChatDeliveryStatus.SENT, status(dto(listOf("u-2"), emptyList())))
    // All three recipients received it: Delivered.
    assertEquals(ChatDeliveryStatus.DELIVERED, status(dto(listOf("u-2", "u-3", "u-4"), emptyList())))
    // A read by anyone is Seen, even if delivery is only recorded for the others.
    assertEquals(ChatDeliveryStatus.SEEN, status(dto(listOf("u-2", "u-3"), listOf("u-4"))))
    // Anyone seeing it: Seen.
    assertEquals(ChatDeliveryStatus.SEEN, status(dto(listOf("u-2", "u-3", "u-4"), listOf("u-2"))))
  }

  @Test
  fun dtoRoundTripPreservesMentionedUserIdsAndMentionsAll() {
    val dto = ChatMessageDto(
      id = "msg-mention",
      projectId = "p-1",
      senderId = "u-1",
      senderName = "Tanvir Rahman",
      messageType = "text",
      content = "@Rahim Uddin and @All check this",
      mentionedUserIds = listOf("u-2"),
      mentionsAll = true,
      createdAt = "2026-12-12T10:15:30Z",
    )

    val domain = dto.toEntity(json).toDomain(json)

    assertEquals(listOf("u-2"), domain.mentionedUserIds)
    assertEquals(true, domain.mentionsAll)
  }
}
