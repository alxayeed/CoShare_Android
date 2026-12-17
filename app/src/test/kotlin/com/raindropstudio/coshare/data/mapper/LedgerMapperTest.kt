package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.remote.dto.CapitalCallDto
import com.raindropstudio.coshare.data.remote.dto.CapitalCallMemberDueDto
import com.raindropstudio.coshare.data.remote.dto.EntrySubmissionDto
import com.raindropstudio.coshare.data.remote.dto.EntrySubmissionPayloadDto
import com.raindropstudio.coshare.data.remote.dto.JournalEntryLineDto
import com.raindropstudio.coshare.data.remote.dto.LedgerEntryDetailDto
import com.raindropstudio.coshare.data.remote.dto.LedgerEntryDto
import com.raindropstudio.coshare.data.remote.dto.MemberSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectSummaryDto
import com.raindropstudio.coshare.data.remote.dto.UnclaimedPlaceholderSeatDto
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.EntrySubmissionStatus
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerMapperTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun summaryRoundTripPreservesBigDecimalsAndGaps() {
    val dto = ProjectSummaryDto(
      projectId = "p-1",
      currency = "BDT",
      vaultBalance = "48500",
      isVaultDeficit = false,
      totalCapital = "60000",
      targetCapital = "100000",
      totalRevenue = "32000",
      totalExpenses = "18500",
      netProfit = "13500",
      averageActiveCapital = "20000",
      members = listOf(
        MemberSummaryDto(
          memberId = "m-1",
          userId = "u-1",
          fullName = "Tanvir Rahman",
          capital = "21500",
          profitShare = "3700",
          drawings = "0",
          advancesOwed = "1200",
          cashHeld = "0",
          netPosition = "26400",
          capitalGap = "1500",
        ),
      ),
    )

    val entity = dto.toEntity(json = json, syncedAtEpochMs = 1234L)
    val domain = entity.toDomain(json)

    assertEquals(BigDecimal("48500.00"), domain.vaultBalance)
    assertEquals(BigDecimal("100000.00"), domain.targetCapital)
    assertEquals(BigDecimal("1500.00"), domain.members.single().capitalGap)
  }

  @Test
  fun capitalCallAndEntrySubmissionMapTimestampsCorrectly() {
    val callDto = CapitalCallDto(
      id = "cc-1",
      projectId = "p-1",
      title = "Round #2",
      amountPerMember = "5000",
      dueOn = "2026-12-15",
      status = "open",
      createdBy = "u-1",
      createdAt = "2026-12-05T10:15:30.123+00:00",
      unspentVaultAmount = "21440.00",
      members = listOf(
        CapitalCallMemberDueDto(
          userId = "u-2",
          fullName = "Rahim Uddin",
          capitalBefore = "15000",
          due = "6500",
          waived = "1000",
          paid = "0",
          remaining = "6500",
        ),
      ),
    )

    val callDomain = callDto.toEntity(json = json, sortOrder = 0).toDomain(json)
    assertEquals(CapitalCallStatus.OPEN, callDomain.status)
    assertEquals(LocalDate.of(2026, 12, 15), callDomain.dueOn)
    assertEquals(BigDecimal("21440.00"), callDomain.unspentVaultAmount)
    assertEquals(BigDecimal("6500.00"), callDomain.members.single().remaining)
    assertEquals(BigDecimal("1000.00"), callDomain.members.single().waived)
    assertEquals(Instant.parse("2026-12-05T10:15:30.123Z"), callDomain.createdAt)

    val seatDomain = UnclaimedPlaceholderSeatDto(
      id = "seat-id-1",
      seatNumber = 4,
      label = "Partner #4",
      capital = "7500",
      waivedAmount = "5300",
    ).toDomain()
    assertEquals(4, seatDomain.seatNumber)
    assertEquals(BigDecimal("7500.00"), seatDomain.capital)
    assertEquals(BigDecimal("5300.00"), seatDomain.waivedAmount)

    val subDto = EntrySubmissionDto(
      id = "sub-1",
      projectId = "p-1",
      submittedBy = "u-2",
      submittedByName = "Rahim Uddin",
      payload = EntrySubmissionPayloadDto(
        entryType = "expense",
        custody = "personal",
        amount = "1200",
        description = "Offline urea",
        occurredOn = null,
      ),
      clientRecordedAt = "2026-12-05T11:00:00+00:00",
      holdReason = "author_inactive",
      status = "pending",
      createdAt = "2026-12-05T11:05:00Z",
    )

    val subDomain = subDto.toEntity(0).toDomain()
    assertEquals(LedgerEntryType.EXPENSE, subDomain.entryType)
    assertEquals(CustodyType.PERSONAL, subDomain.custody)
    assertEquals(EntrySubmissionStatus.PENDING, subDomain.status)
    assertNull(subDomain.occurredOn)

    val entryDto = LedgerEntryDto(
      id = "e-1",
      entryType = "expense",
      custody = "personal",
      description = "Urea",
      occurredOn = "2026-12-04",
      createdBy = "u-2",
      createdByName = "Rahim",
      clientRecordedAt = "2026-12-04T09:00:00+00:00",
      createdAt = "2026-12-04T09:01:00+00:00",
      reviewFlag = "vault_overdrawn",
      isVoided = false,
      amount = "1200",
    )
    val entryDomain = entryDto.toDomain("p-1")
    assertEquals("vault_overdrawn", entryDomain.reviewFlag)
    assertTrue(entryDomain.amount == BigDecimal("1200.00"))
  }

  @Test
  fun entryDetailPopulatesAttributedMemberFromJournalLines() {
    val detailDto = LedgerEntryDetailDto(
      id = "e-2",
      projectId = "p-1",
      entryType = "capital_settlement",
      custody = null,
      description = "Partner balance settlement",
      occurredOn = "2026-12-05",
      createdBy = "u-1",
      createdByName = "Tanvir Rahman",
      clientRecordedAt = "2026-12-05T10:00:00Z",
      createdAt = "2026-12-05T10:00:00Z",
      amount = "1500",
      lines = listOf(
        JournalEntryLineDto(
          id = "l-1",
          accountCode = "3010",
          accountName = "Partner Capital",
          memberId = "u-1",
          memberName = "Tanvir Rahman",
          debit = "1500",
          credit = "0",
        ),
        JournalEntryLineDto(
          id = "l-2",
          accountCode = "3010",
          accountName = "Partner Capital",
          memberId = "u-2",
          memberName = "Rahim Uddin",
          debit = "0",
          credit = "1500",
        ),
      ),
    )

    val detail = detailDto.toDomain()
    assertEquals("u-2", detail.entry.attributedMemberId)
    assertEquals("Rahim Uddin", detail.entry.attributedMemberName)
    assertEquals(2, detail.lines.size)
  }
}
