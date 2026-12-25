package com.raindropstudio.coshare.data.remote.dto

import com.raindropstudio.coshare.data.remote.DecimalStringSerializer
import com.raindropstudio.coshare.data.remote.NullableDecimalStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MemberSummaryDto(
  @SerialName("member_id") val memberId: String,
  @SerialName("user_id") val userId: String,
  @SerialName("full_name") val fullName: String,
  @SerialName("avatar_url") val avatarUrl: String? = null,
  val status: String = "active",
  @SerialName("role_name") val roleName: String = "Partner",
  @Serializable(with = DecimalStringSerializer::class)
  val capital: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("profit_share") val profitShare: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  val drawings: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("advances_owed") val advancesOwed: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("cash_held") val cashHeld: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("net_position") val netPosition: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("capital_gap") val capitalGap: String = "0",
)

@Serializable
data class ProjectSummaryDto(
  @SerialName("project_id") val projectId: String,
  val currency: String = "BDT",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("vault_balance") val vaultBalance: String = "0",
  @SerialName("is_vault_deficit") val isVaultDeficit: Boolean = false,
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("total_capital") val totalCapital: String = "0",
  @Serializable(with = NullableDecimalStringSerializer::class)
  @SerialName("target_capital") val targetCapital: String? = null,
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("total_revenue") val totalRevenue: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("total_expenses") val totalExpenses: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("net_profit") val netProfit: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("average_active_capital") val averageActiveCapital: String = "0",
  val members: List<MemberSummaryDto> = emptyList(),
)

@Serializable
data class CapitalCallMemberDueDto(
  @SerialName("member_id") val userId: String,
  @SerialName("full_name") val fullName: String = "Partner",
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("capital_before") val capitalBefore: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  val due: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  val waived: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  val paid: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  val remaining: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("carried_in") val carriedIn: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("to_pay_now") val toPayNow: String? = null,
  @Serializable(with = DecimalStringSerializer::class)
  val extra: String = "0",
  @SerialName("is_placeholder") val isPlaceholder: Boolean = false,
)

@Serializable
data class CapitalCallDto(
  val id: String,
  @SerialName("project_id") val projectId: String,
  val title: String,
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("amount_per_member") val amountPerMember: String = "0",
  @SerialName("due_on") val dueOn: String? = null,
  val status: String = "open",
  @SerialName("created_by") val createdBy: String = "",
  @SerialName("created_at") val createdAt: String,
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("unspent_vault_amount") val unspentVaultAmount: String = "0",
  val members: List<CapitalCallMemberDueDto> = emptyList(),
)

@Serializable
data class CloseCapitalCallResolutionDto(
  @SerialName("member_key") val memberKey: String,
  @SerialName("is_placeholder") val isPlaceholder: Boolean = false,
  val action: String,
  @SerialName("carry_forward") val carryForward: Boolean = true,
  val amount: String? = null,
)

@Serializable
data class CloseCapitalCallRequest(
  val resolutions: List<CloseCapitalCallResolutionDto> = emptyList(),
  @SerialName("spend_remaining_pool") val spendRemainingPool: Boolean = false,
)

@Serializable
data class CreateCapitalCallRequest(
  val title: String,
  @SerialName("amount_per_member") val amountPerMember: String,
  @SerialName("due_on") val dueOn: String? = null,
  @SerialName("started_on") val startedOn: String? = null,
  @SerialName("already_closed") val alreadyClosed: Boolean = false,
)

@Serializable
data class UpdateCapitalCallRequest(
  val title: String,
  @SerialName("amount_per_member") val amountPerMember: String,
  @SerialName("due_on") val dueOn: String? = null,
)

@Serializable
data class CreateCapitalCallResponseDto(
  val id: String,
)

@Serializable
data class LedgerEntryDto(
  val id: String,
  @SerialName("entry_type") val entryType: String,
  val custody: String? = null,
  val description: String,
  @SerialName("occurred_on") val occurredOn: String,
  @SerialName("photo_key") val photoKey: String? = null,
  @SerialName("capital_call_id") val capitalCallId: String? = null,
  @SerialName("created_by") val createdBy: String,
  @SerialName("created_by_name") val createdByName: String = "Partner",
  @SerialName("attributed_member_id") val attributedMemberId: String? = null,
  @SerialName("attributed_placeholder_seat_id") val attributedPlaceholderSeatId: String? = null,
  @SerialName("attributed_member_name") val attributedMemberName: String? = null,
  @SerialName("client_recorded_at") val clientRecordedAt: String,
  @SerialName("created_at") val createdAt: String,
  @SerialName("reverses_entry_id") val reversesEntryId: String? = null,
  @SerialName("reversed_by_entry_id") val reversedByEntryId: String? = null,
  @SerialName("reversal_reason") val reversalReason: String? = null,
  @SerialName("review_flag") val reviewFlag: String? = null,
  @SerialName("is_voided") val isVoided: Boolean = false,
  @Serializable(with = DecimalStringSerializer::class)
  val amount: String = "0",
)

@Serializable
data class LedgerFeedResponseDto(
  val entries: List<LedgerEntryDto> = emptyList(),
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("total_in") val totalIn: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  @SerialName("total_out") val totalOut: String = "0",
  @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
data class JournalEntryLineDto(
  val id: String,
  @SerialName("account_code") val accountCode: String,
  @SerialName("account_name") val accountName: String,
  @SerialName("member_id") val memberId: String? = null,
  @SerialName("placeholder_seat_id") val placeholderSeatId: String? = null,
  @SerialName("member_name") val memberName: String? = null,
  @Serializable(with = DecimalStringSerializer::class)
  val debit: String = "0",
  @Serializable(with = DecimalStringSerializer::class)
  val credit: String = "0",
)

@Serializable
data class LedgerEntryDetailDto(
  val id: String,
  @SerialName("project_id") val projectId: String,
  @SerialName("entry_type") val entryType: String,
  val custody: String? = null,
  val description: String,
  @SerialName("occurred_on") val occurredOn: String,
  @SerialName("photo_key") val photoKey: String? = null,
  @SerialName("capital_call_id") val capitalCallId: String? = null,
  @SerialName("created_by") val createdBy: String,
  @SerialName("created_by_name") val createdByName: String = "Partner",
  @SerialName("client_recorded_at") val clientRecordedAt: String,
  @SerialName("created_at") val createdAt: String,
  @SerialName("reverses_entry_id") val reversesEntryId: String? = null,
  @SerialName("reversed_by_entry_id") val reversedByEntryId: String? = null,
  @SerialName("reversal_reason") val reversalReason: String? = null,
  @SerialName("review_flag") val reviewFlag: String? = null,
  @SerialName("is_voided") val isVoided: Boolean = false,
  @Serializable(with = DecimalStringSerializer::class)
  val amount: String = "0",
  val lines: List<JournalEntryLineDto> = emptyList(),
)

@Serializable
data class PostLedgerEntryRequest(
  @SerialName("idempotency_key") val idempotencyKey: String,
  @SerialName("entry_type") val entryType: String,
  val custody: String? = null,
  val amount: String,
  val description: String,
  @SerialName("occurred_on") val occurredOn: String,
  @SerialName("client_recorded_at") val clientRecordedAt: String,
  @SerialName("photo_key") val photoKey: String? = null,
  @SerialName("capital_call_id") val capitalCallId: String? = null,
  @SerialName("target_member_id") val targetMemberId: String? = null,
  @SerialName("placeholder_seat_id") val placeholderSeatId: String? = null,
)

@Serializable
data class PostLedgerEntryResponseDto(
  val status: String,
  @SerialName("entry_id") val entryId: String? = null,
  @SerialName("submission_id") val submissionId: String? = null,
  @SerialName("hold_reason") val holdReason: String? = null,
)

@Serializable
data class EditLedgerEntryRequest(
  @SerialName("new_idempotency_key") val newIdempotencyKey: String,
  @SerialName("entry_type") val entryType: String,
  val custody: String? = null,
  val amount: String,
  val description: String,
  @SerialName("occurred_on") val occurredOn: String,
  @SerialName("photo_key") val photoKey: String? = null,
  @SerialName("capital_call_id") val capitalCallId: String? = null,
  @SerialName("target_member_id") val targetMemberId: String? = null,
  @SerialName("placeholder_seat_id") val placeholderSeatId: String? = null,
)

@Serializable
data class EditLedgerEntryResponseDto(
  @SerialName("reversal_entry_id") val reversalEntryId: String,
  @SerialName("new_entry_id") val newEntryId: String,
)

@Serializable
data class ReverseLedgerEntryRequest(
  val reason: String,
  @SerialName("idempotency_key") val idempotencyKey: String,
)

@Serializable
data class ReverseLedgerEntryResponseDto(
  @SerialName("reversal_entry_id") val reversalEntryId: String,
)

@Serializable
data class EntrySubmissionPayloadDto(
  @SerialName("entry_type") val entryType: String = "expense",
  val custody: String? = null,
  @Serializable(with = DecimalStringSerializer::class)
  val amount: String = "0",
  val description: String = "",
  @SerialName("occurred_on") val occurredOn: String? = null,
  @SerialName("photo_key") val photoKey: String? = null,
  @SerialName("capital_call_id") val capitalCallId: String? = null,
  @SerialName("target_member_id") val targetMemberId: String? = null,
  @SerialName("placeholder_seat_id") val placeholderSeatId: String? = null,
)

@Serializable
data class EntrySubmissionDto(
  val id: String,
  @SerialName("project_id") val projectId: String,
  @SerialName("submitted_by") val submittedBy: String,
  @SerialName("submitted_by_name") val submittedByName: String = "Partner",
  val payload: EntrySubmissionPayloadDto,
  @SerialName("client_recorded_at") val clientRecordedAt: String,
  @SerialName("hold_reason") val holdReason: String = "",
  val status: String = "pending",
  @SerialName("decided_by") val decidedBy: String? = null,
  @SerialName("decision_reason") val decisionReason: String? = null,
  @SerialName("decided_at") val decidedAt: String? = null,
  @SerialName("created_at") val createdAt: String,
)

@Serializable
data class DecideSubmissionRequest(
  val approve: Boolean,
  val reason: String? = null,
)

@Serializable
data class DecideSubmissionResponseDto(
  val status: String,
  @SerialName("entry_id") val entryId: String? = null,
)
