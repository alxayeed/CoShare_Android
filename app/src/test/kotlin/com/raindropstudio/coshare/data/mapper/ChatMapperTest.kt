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
}
