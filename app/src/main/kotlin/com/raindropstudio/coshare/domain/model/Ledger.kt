package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class LedgerEntryType(val wireValue: String) {
  CAPITAL_DEPOSIT("capital_deposit"),
  EXPENSE("expense"),
  INCOME("income"),
  HANDOVER("handover"),
  ADVANCE_REPAYMENT("advance_repayment"),
  ADVANCE_TO_CAPITAL("advance_to_capital"),
  CAPITAL_SETTLEMENT("capital_settlement"),
  PROFIT_DISTRIBUTION("profit_distribution"),
  SEAT_CLAIM("seat_claim"),
  REVERSAL("reversal");

  companion object {
    fun fromWire(value: String?): LedgerEntryType =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: EXPENSE
  }
}

enum class CustodyType(val wireValue: String) {
  VAULT("vault"),
  PERSONAL("personal"),
  HELD_CASH("held_cash");

  companion object {
    fun fromWire(value: String?): CustodyType? =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) }
  }
}

enum class RecordMoneyAction(
  val key: String,
  val entryType: LedgerEntryType,
  val badge: String,
  val requiresDistributePermission: Boolean = false,
) {
  PUT_MONEY_IN("deposit", LedgerEntryType.CAPITAL_DEPOSIT, "↓"),
  PAID_FOR_PROJECT("expense", LedgerEntryType.EXPENSE, "↑"),
  SOLD_EARNED("income", LedgerEntryType.INCOME, "★"),
  GAVE_CASH_TO_POOL("handover", LedgerEntryType.HANDOVER, "⇄"),
  GOT_PAID_BACK("repay", LedgerEntryType.ADVANCE_REPAYMENT, "↩"),
  PARTNER_PAID_ME("settlement", LedgerEntryType.CAPITAL_SETTLEMENT, "🤝"),
  SHARE_PROFIT("profit", LedgerEntryType.PROFIT_DISTRIBUTION, "✦", requiresDistributePermission = true);

  companion object {
    fun fromInitialType(raw: String?): RecordMoneyAction = when (raw?.lowercase()) {
      "deposit", "capital_deposit" -> PUT_MONEY_IN
      "expense" -> PAID_FOR_PROJECT
      "income" -> SOLD_EARNED
      "handover" -> GAVE_CASH_TO_POOL
      "repay", "advance_repayment", "advance_to_capital" -> GOT_PAID_BACK
      "settlement", "capital_settlement" -> PARTNER_PAID_ME
      "profit", "profit_distribution" -> SHARE_PROFIT
      else -> PAID_FOR_PROJECT
    }
  }
}

enum class CapitalCallStatus(val wireValue: String) {
  OPEN("open"),
  CLOSED("closed");

  companion object {
    fun fromWire(value: String?): CapitalCallStatus =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: OPEN
  }
}

enum class EntrySubmissionStatus(val wireValue: String) {
  PENDING("pending"),
  APPROVED("approved"),
  DECLINED("declined");

  companion object {
    fun fromWire(value: String?): EntrySubmissionStatus =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PENDING
  }
}

enum class FeedTimePeriod(val key: String) {
  TODAY("today"),
  THIS_WEEK("week"),
  THIS_MONTH("month"),
  ALL_TIME("all"),
  CUSTOM("custom"),
}

data class MemberSummary(
  val memberId: String,
  val userId: String,
  val fullName: String,
  val avatarUrl: String?,
  val status: MembershipStatus,
  val roleName: String,
  val capital: BigDecimal,
  val profitShare: BigDecimal,
  val drawings: BigDecimal,
  val advancesOwed: BigDecimal,
  val cashHeld: BigDecimal,
  val netPosition: BigDecimal,
  val capitalGap: BigDecimal,
)

data class ProjectSummary(
  val projectId: String,
  val currency: String,
  val vaultBalance: BigDecimal,
  val isVaultDeficit: Boolean,
  val totalCapital: BigDecimal,
  val targetCapital: BigDecimal?,
  val totalRevenue: BigDecimal,
  val totalExpenses: BigDecimal,
  val netProfit: BigDecimal,
  val averageActiveCapital: BigDecimal,
  val members: List<MemberSummary>,
)

data class CapitalCallMemberDue(
  val userId: String,
  val fullName: String,
  val avatarUrl: String?,
  val capitalBefore: BigDecimal,
  val due: BigDecimal,
  val paid: BigDecimal,
  val remaining: BigDecimal,
  /** Still owed from earlier rounds (paid oldest-first). */
  val carriedIn: BigDecimal = BigDecimal.ZERO,
  /** What this partner should pay now: this round's remaining plus anything carried in. */
  val toPayNow: BigDecimal = remaining,
  /** Credit left after all rounds are covered; applied automatically to the next round. */
  val extra: BigDecimal = BigDecimal.ZERO,
  /** A partner seat nobody has taken yet; shown as "Partner #n". */
  val isPlaceholder: Boolean = false,
  /** Amount waived (not carried forward) when the round was closed. */
  val waived: BigDecimal = BigDecimal.ZERO,
)

data class CapitalCall(
  val id: String,
  val projectId: String,
  val title: String,
  val amountPerMember: BigDecimal,
  val dueOn: LocalDate?,
  val status: CapitalCallStatus,
  val createdBy: String,
  val createdAt: Instant,
  val members: List<CapitalCallMemberDue>,
  val unspentVaultAmount: BigDecimal = BigDecimal.ZERO,
) {
  val totalDue: BigDecimal
    get() = members.fold(BigDecimal.ZERO) { acc, m -> acc + m.due }

  val totalCollected: BigDecimal
    get() = members.fold(BigDecimal.ZERO) { acc, m -> acc + m.paid }
}

data class LedgerEntry(
  val id: String,
  val projectId: String,
  val entryType: LedgerEntryType,
  val custody: CustodyType?,
  val description: String,
  val occurredOn: LocalDate,
  val photoKey: String?,
  val localPhotoPath: String? = null,
  val capitalCallId: String?,
  val createdBy: String,
  val createdByName: String,
  val attributedMemberId: String?,
  val attributedPlaceholderSeatId: String? = null,
  val attributedMemberName: String?,
  val clientRecordedAt: Instant,
  val createdAt: Instant,
  val reversesEntryId: String?,
  val reversedByEntryId: String?,
  val reversalReason: String?,
  val reviewFlag: String?,
  val isVoided: Boolean,
  val amount: BigDecimal,
  val syncStatus: SyncStatus = SyncStatus.SYNCED,
  val outboxErrorMessage: String? = null,
  val idempotencyKey: String? = null,
)

data class JournalEntryLine(
  val id: String,
  val accountCode: String,
  val accountName: String,
  val memberId: String?,
  val memberName: String?,
  val debit: BigDecimal,
  val credit: BigDecimal,
  val placeholderSeatId: String? = null,
)

data class LedgerEntryDetail(
  val entry: LedgerEntry,
  val lines: List<JournalEntryLine>,
)

data class LedgerFeedPage(
  val entries: List<LedgerEntry>,
  val totalIn: BigDecimal,
  val totalOut: BigDecimal,
  val hasMore: Boolean,
)

data class LedgerFeedFilter(
  val timePeriod: FeedTimePeriod = FeedTimePeriod.ALL_TIME,
  val customFrom: LocalDate? = null,
  val customTo: LocalDate? = null,
  val memberUserId: String? = null,
  val entryType: LedgerEntryType? = null,
  val custody: CustodyType? = null,
  val capitalCallId: String? = null,
  val includeVoided: Boolean = false,
)

data class HeldSubmission(
  val id: String,
  val projectId: String,
  val submittedBy: String,
  val submittedByName: String,
  val entryType: LedgerEntryType,
  val custody: CustodyType?,
  val amount: BigDecimal,
  val description: String,
  val occurredOn: LocalDate?,
  val photoKey: String?,
  val holdReason: String,
  val status: EntrySubmissionStatus,
  val decisionReason: String?,
  val createdAt: Instant,
)

data class CreateLedgerEntryInput(
  val entryType: LedgerEntryType,
  val custody: CustodyType?,
  val amount: BigDecimal,
  val description: String,
  val occurredOn: LocalDate,
  val localPhotoPath: String? = null,
  val existingPhotoKey: String? = null,
  val capitalCallId: String? = null,
  val targetMemberId: String? = null,
  val placeholderSeatId: String? = null,
)

data class CreateCapitalCallInput(
  val title: String,
  val amountPerMember: BigDecimal,
  val dueOn: LocalDate? = null,
  /** Set when recording a round that already happened. */
  val startedOn: LocalDate? = null,
  val alreadyClosed: Boolean = false,
)

enum class RoundMemberCloseAction(val wireValue: String) {
  PAID_ON_BEHALF("paid_on_behalf"),
  NOT_PAID("not_paid"),
}

data class RoundCloseMemberResolution(
  val memberKey: String,
  val isPlaceholder: Boolean,
  val action: RoundMemberCloseAction,
  val carryForward: Boolean = true,
  val amount: BigDecimal? = null,
)

data class CloseCapitalCallInput(
  val resolutions: List<RoundCloseMemberResolution> = emptyList(),
  val spendRemainingPool: Boolean = false,
)

sealed interface PostEntryResult {
  data class Posted(val entryId: String) : PostEntryResult

  data class Held(val submissionId: String, val holdReason: String?) : PostEntryResult

  data class QueuedOffline(val idempotencyKey: String) : PostEntryResult
}

data class EditLedgerEntryResult(
  val reversalEntryId: String,
  val newEntryId: String,
)

data class DecideSubmissionResult(
  val status: EntrySubmissionStatus,
  val entryId: String?,
)

enum class EntryValidationError {
  AMOUNT_NOT_POSITIVE,
  AMOUNT_TOO_LARGE,
  DESCRIPTION_REQUIRED,
  INVALID_EXPENSE_CUSTODY,
  INVALID_INCOME_CUSTODY,
  TARGET_PARTNER_REQUIRED,
  TARGET_PARTNER_CANNOT_BE_SELF,
}

data class CapitalSettlementPreview(
  val receiverName: String,
  val payerName: String,
  val amount: BigDecimal,
  val receiverCapitalBefore: BigDecimal,
  val receiverCapitalAfter: BigDecimal,
  val receiverGapBefore: BigDecimal,
  val receiverGapAfter: BigDecimal,
  val payerCapitalBefore: BigDecimal,
  val payerCapitalAfter: BigDecimal,
  val payerGapBefore: BigDecimal,
  val payerGapAfter: BigDecimal,
)
