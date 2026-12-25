package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.local.db.entity.CapitalCallEntity
import com.raindropstudio.coshare.data.local.db.entity.EntrySubmissionEntity
import com.raindropstudio.coshare.data.local.db.entity.LedgerEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.OutboxEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectSummaryEntity
import com.raindropstudio.coshare.data.remote.dto.CapitalCallDto
import com.raindropstudio.coshare.data.remote.dto.CapitalCallMemberDueDto
import com.raindropstudio.coshare.data.remote.dto.EntrySubmissionDto
import com.raindropstudio.coshare.data.remote.dto.JournalEntryLineDto
import com.raindropstudio.coshare.data.remote.dto.LedgerEntryDetailDto
import com.raindropstudio.coshare.data.remote.dto.LedgerEntryDto
import com.raindropstudio.coshare.data.remote.dto.MemberSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectSummaryDto
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalCallMemberDue
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.EntrySubmissionStatus
import com.raindropstudio.coshare.domain.model.HeldSubmission
import com.raindropstudio.coshare.domain.model.JournalEntryLine
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.domain.model.SyncStatus
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.json.Json

fun MemberSummaryDto.toDomain(): MemberSummary = MemberSummary(
  memberId = memberId,
  userId = userId,
  fullName = fullName,
  avatarUrl = avatarUrl,
  status = MembershipStatus.fromWire(status) ?: MembershipStatus.ACTIVE,
  roleName = roleName,
  capital = MoneyFormatter.parseOrZero(capital),
  profitShare = MoneyFormatter.parseOrZero(profitShare),
  drawings = MoneyFormatter.parseOrZero(drawings),
  advancesOwed = MoneyFormatter.parseOrZero(advancesOwed),
  cashHeld = MoneyFormatter.parseOrZero(cashHeld),
  netPosition = MoneyFormatter.parseOrZero(netPosition),
  capitalGap = MoneyFormatter.parseOrZero(capitalGap),
)

fun ProjectSummaryDto.toDomain(): ProjectSummary = ProjectSummary(
  projectId = projectId,
  currency = currency,
  vaultBalance = MoneyFormatter.parseOrZero(vaultBalance),
  isVaultDeficit = isVaultDeficit,
  totalCapital = MoneyFormatter.parseOrZero(totalCapital),
  targetCapital = MoneyFormatter.parseOrNull(targetCapital),
  totalRevenue = MoneyFormatter.parseOrZero(totalRevenue),
  totalExpenses = MoneyFormatter.parseOrZero(totalExpenses),
  netProfit = MoneyFormatter.parseOrZero(netProfit),
  averageActiveCapital = MoneyFormatter.parseOrZero(averageActiveCapital),
  members = members.map { it.toDomain() },
)

fun ProjectSummaryDto.toEntity(json: Json, syncedAtEpochMs: Long): ProjectSummaryEntity =
  ProjectSummaryEntity(
    projectId = projectId,
    currency = currency,
    vaultBalance = vaultBalance,
    isVaultDeficit = isVaultDeficit,
    totalCapital = totalCapital,
    targetCapital = targetCapital,
    totalRevenue = totalRevenue,
    totalExpenses = totalExpenses,
    netProfit = netProfit,
    averageActiveCapital = averageActiveCapital,
    membersJson = json.encodeToString(members),
    syncedAtEpochMs = syncedAtEpochMs,
  )

fun ProjectSummaryEntity.toDomain(json: Json): ProjectSummary {
  val memberDtos = runCatching { json.decodeFromString<List<MemberSummaryDto>>(membersJson) }
    .getOrDefault(emptyList())
  return ProjectSummary(
    projectId = projectId,
    currency = currency,
    vaultBalance = MoneyFormatter.parseOrZero(vaultBalance),
    isVaultDeficit = isVaultDeficit,
    totalCapital = MoneyFormatter.parseOrZero(totalCapital),
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    totalRevenue = MoneyFormatter.parseOrZero(totalRevenue),
    totalExpenses = MoneyFormatter.parseOrZero(totalExpenses),
    netProfit = MoneyFormatter.parseOrZero(netProfit),
    averageActiveCapital = MoneyFormatter.parseOrZero(averageActiveCapital),
    members = memberDtos.map { it.toDomain() },
  )
}

fun CapitalCallMemberDueDto.toDomain(): CapitalCallMemberDue = CapitalCallMemberDue(
  userId = userId,
  fullName = fullName,
  avatarUrl = avatarUrl,
  capitalBefore = MoneyFormatter.parseOrZero(capitalBefore),
  due = MoneyFormatter.parseOrZero(due),
  paid = MoneyFormatter.parseOrZero(paid),
  remaining = MoneyFormatter.parseOrZero(remaining),
  carriedIn = MoneyFormatter.parseOrZero(carriedIn),
  toPayNow = toPayNow?.let { MoneyFormatter.parseOrZero(it) } ?: MoneyFormatter.parseOrZero(remaining),
  extra = MoneyFormatter.parseOrZero(extra),
  isPlaceholder = isPlaceholder,
  waived = MoneyFormatter.parseOrZero(waived),
)

fun CapitalCallDto.toDomain(): CapitalCall = CapitalCall(
  id = id,
  projectId = projectId,
  title = title,
  amountPerMember = MoneyFormatter.parseOrZero(amountPerMember),
  dueOn = dueOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
  status = CapitalCallStatus.fromWire(status),
  createdBy = createdBy,
  createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
  members = members.map { it.toDomain() },
  unspentVaultAmount = MoneyFormatter.parseOrZero(unspentVaultAmount),
)

fun CapitalCallDto.toEntity(json: Json, sortOrder: Int): CapitalCallEntity = CapitalCallEntity(
  id = id,
  projectId = projectId,
  title = title,
  amountPerMember = amountPerMember,
  dueOnIso = dueOn,
  status = status,
  createdBy = createdBy,
  createdAtIso = createdAt,
  unspentVaultAmount = unspentVaultAmount,
  membersJson = json.encodeToString(members),
  sortOrder = sortOrder,
)

fun CapitalCallEntity.toDomain(json: Json): CapitalCall {
  val memberDtos = runCatching { json.decodeFromString<List<CapitalCallMemberDueDto>>(membersJson) }
    .getOrDefault(emptyList())
  return CapitalCall(
    id = id,
    projectId = projectId,
    title = title,
    amountPerMember = MoneyFormatter.parseOrZero(amountPerMember),
    dueOn = dueOnIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    status = CapitalCallStatus.fromWire(status),
    createdBy = createdBy,
    createdAt = parseInstantOrNull(createdAtIso) ?: Instant.EPOCH,
    members = memberDtos.map { it.toDomain() },
    unspentVaultAmount = MoneyFormatter.parseOrZero(unspentVaultAmount),
  )
}

fun LedgerEntryDto.toDomain(projectId: String): LedgerEntry = LedgerEntry(
  id = id,
  projectId = projectId,
  entryType = LedgerEntryType.fromWire(entryType),
  custody = CustodyType.fromWire(custody),
  description = description,
  occurredOn = runCatching { LocalDate.parse(occurredOn) }.getOrElse { LocalDate.now() },
  photoKey = photoKey,
  capitalCallId = capitalCallId,
  createdBy = createdBy,
  createdByName = createdByName,
  attributedMemberId = attributedMemberId,
  attributedPlaceholderSeatId = attributedPlaceholderSeatId,
  attributedMemberName = attributedMemberName,
  clientRecordedAt = parseInstantOrNull(clientRecordedAt) ?: Instant.EPOCH,
  createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
  reversesEntryId = reversesEntryId,
  reversedByEntryId = reversedByEntryId,
  reversalReason = reversalReason,
  reviewFlag = reviewFlag,
  isVoided = isVoided,
  amount = MoneyFormatter.parseOrZero(amount),
  syncStatus = SyncStatus.SYNCED,
)

fun LedgerEntryDto.toEntity(projectId: String, sortOrder: Int): LedgerEntryEntity = LedgerEntryEntity(
  id = id,
  projectId = projectId,
  entryType = entryType,
  custody = custody,
  description = description,
  occurredOnIso = occurredOn,
  photoKey = photoKey,
  capitalCallId = capitalCallId,
  createdBy = createdBy,
  createdByName = createdByName,
  attributedMemberId = attributedMemberId,
  attributedPlaceholderSeatId = attributedPlaceholderSeatId,
  attributedMemberName = attributedMemberName,
  clientRecordedAtIso = clientRecordedAt,
  createdAtIso = createdAt,
  reversesEntryId = reversesEntryId,
  reversedByEntryId = reversedByEntryId,
  reversalReason = reversalReason,
  reviewFlag = reviewFlag,
  isVoided = isVoided,
  amount = amount,
  sortOrder = sortOrder,
)

fun LedgerEntryEntity.toDomain(): LedgerEntry = LedgerEntry(
  id = id,
  projectId = projectId,
  entryType = LedgerEntryType.fromWire(entryType),
  custody = CustodyType.fromWire(custody),
  description = description,
  occurredOn = runCatching { LocalDate.parse(occurredOnIso) }.getOrElse { LocalDate.now() },
  photoKey = photoKey,
  capitalCallId = capitalCallId,
  createdBy = createdBy,
  createdByName = createdByName,
  attributedMemberId = attributedMemberId,
  attributedPlaceholderSeatId = attributedPlaceholderSeatId,
  attributedMemberName = attributedMemberName,
  clientRecordedAt = parseInstantOrNull(clientRecordedAtIso) ?: Instant.EPOCH,
  createdAt = parseInstantOrNull(createdAtIso) ?: Instant.EPOCH,
  reversesEntryId = reversesEntryId,
  reversedByEntryId = reversedByEntryId,
  reversalReason = reversalReason,
  reviewFlag = reviewFlag,
  isVoided = isVoided,
  amount = MoneyFormatter.parseOrZero(amount),
  syncStatus = SyncStatus.SYNCED,
)

fun OutboxEntryEntity.toDomain(): LedgerEntry {
  val status = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.QUEUED)
  val clientInstant = parseInstantOrNull(clientRecordedAtIso) ?: Instant.ofEpochMilli(createdAtEpochMs)
  return LedgerEntry(
    id = "outbox:$idempotencyKey",
    projectId = projectId,
    entryType = LedgerEntryType.fromWire(entryType),
    custody = CustodyType.fromWire(custody),
    description = description,
    occurredOn = runCatching { LocalDate.parse(occurredOnIso) }.getOrElse { LocalDate.now() },
    photoKey = uploadedPhotoKey,
    localPhotoPath = localPhotoPath,
    capitalCallId = capitalCallId,
    createdBy = actorUserId,
    createdByName = actorName,
    attributedMemberId = targetMemberId ?: if (placeholderSeatId == null) actorUserId else null,
    attributedPlaceholderSeatId = placeholderSeatId,
    attributedMemberName = null,
    clientRecordedAt = clientInstant,
    createdAt = clientInstant,
    reversesEntryId = null,
    reversedByEntryId = null,
    reversalReason = null,
    reviewFlag = null,
    isVoided = false,
    amount = MoneyFormatter.parseOrZero(amount),
    syncStatus = status,
    outboxErrorMessage = errorMessage,
    idempotencyKey = idempotencyKey,
  )
}

fun JournalEntryLineDto.toDomain(): JournalEntryLine = JournalEntryLine(
  id = id,
  accountCode = accountCode,
  accountName = accountName,
  memberId = memberId,
  memberName = memberName,
  debit = MoneyFormatter.parseOrZero(debit),
  credit = MoneyFormatter.parseOrZero(credit),
  placeholderSeatId = placeholderSeatId,
)

fun LedgerEntryDetailDto.toDomain(): LedgerEntryDetail {
  val attributedLine = lines
    .filter { !it.memberId.isNullOrBlank() || !it.placeholderSeatId.isNullOrBlank() }
    .sortedWith(
      compareByDescending<JournalEntryLineDto> { MoneyFormatter.parseOrZero(it.credit) }
        .thenByDescending { MoneyFormatter.parseOrZero(it.debit) },
    )
    .firstOrNull()
  return LedgerEntryDetail(
    entry = LedgerEntry(
      id = id,
      projectId = projectId,
      entryType = LedgerEntryType.fromWire(entryType),
      custody = CustodyType.fromWire(custody),
      description = description,
      occurredOn = runCatching { LocalDate.parse(occurredOn) }.getOrElse { LocalDate.now() },
      photoKey = photoKey,
      capitalCallId = capitalCallId,
      createdBy = createdBy,
      createdByName = createdByName,
      attributedMemberId = attributedLine?.memberId,
      attributedPlaceholderSeatId = attributedLine?.placeholderSeatId,
      attributedMemberName = attributedLine?.memberName,
      clientRecordedAt = parseInstantOrNull(clientRecordedAt) ?: Instant.EPOCH,
      createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
      reversesEntryId = reversesEntryId,
      reversedByEntryId = reversedByEntryId,
      reversalReason = reversalReason,
      reviewFlag = reviewFlag,
      isVoided = isVoided,
      amount = MoneyFormatter.parseOrZero(amount),
      syncStatus = SyncStatus.SYNCED,
    ),
    lines = lines.map { it.toDomain() },
  )
}

fun EntrySubmissionDto.toDomain(): HeldSubmission = HeldSubmission(
  id = id,
  projectId = projectId,
  submittedBy = submittedBy,
  submittedByName = submittedByName,
  entryType = LedgerEntryType.fromWire(payload.entryType),
  custody = CustodyType.fromWire(payload.custody),
  amount = MoneyFormatter.parseOrZero(payload.amount),
  description = payload.description,
  occurredOn = payload.occurredOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
  photoKey = payload.photoKey,
  holdReason = holdReason,
  status = EntrySubmissionStatus.fromWire(status),
  decisionReason = decisionReason,
  createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
)

fun EntrySubmissionDto.toEntity(sortOrder: Int): EntrySubmissionEntity = EntrySubmissionEntity(
  id = id,
  projectId = projectId,
  submittedBy = submittedBy,
  submittedByName = submittedByName,
  entryType = payload.entryType,
  custody = payload.custody,
  amount = payload.amount,
  description = payload.description,
  occurredOnIso = payload.occurredOn,
  photoKey = payload.photoKey,
  holdReason = holdReason,
  status = status,
  decisionReason = decisionReason,
  createdAtIso = createdAt,
  sortOrder = sortOrder,
)

fun EntrySubmissionEntity.toDomain(): HeldSubmission = HeldSubmission(
  id = id,
  projectId = projectId,
  submittedBy = submittedBy,
  submittedByName = submittedByName,
  entryType = LedgerEntryType.fromWire(entryType),
  custody = CustodyType.fromWire(custody),
  amount = MoneyFormatter.parseOrZero(amount),
  description = description,
  occurredOn = occurredOnIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
  photoKey = photoKey,
  holdReason = holdReason,
  status = EntrySubmissionStatus.fromWire(status),
  decisionReason = decisionReason,
  createdAt = parseInstantOrNull(createdAtIso) ?: Instant.EPOCH,
)
