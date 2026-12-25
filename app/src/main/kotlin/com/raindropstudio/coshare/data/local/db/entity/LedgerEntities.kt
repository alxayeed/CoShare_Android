package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "project_summaries")
data class ProjectSummaryEntity(
  @PrimaryKey
  @ColumnInfo(name = "project_id")
  val projectId: String,
  val currency: String,
  @ColumnInfo(name = "vault_balance")
  val vaultBalance: String,
  @ColumnInfo(name = "is_vault_deficit")
  val isVaultDeficit: Boolean,
  @ColumnInfo(name = "total_capital")
  val totalCapital: String,
  @ColumnInfo(name = "target_capital")
  val targetCapital: String?,
  @ColumnInfo(name = "total_revenue")
  val totalRevenue: String,
  @ColumnInfo(name = "total_expenses")
  val totalExpenses: String,
  @ColumnInfo(name = "net_profit")
  val netProfit: String,
  @ColumnInfo(name = "average_active_capital")
  val averageActiveCapital: String,
  @ColumnInfo(name = "members_json")
  val membersJson: String,
  @ColumnInfo(name = "synced_at_epoch_ms")
  val syncedAtEpochMs: Long,
)

@Entity(
  tableName = "capital_calls",
  indices = [Index(value = ["project_id"])],
)
data class CapitalCallEntity(
  @PrimaryKey
  val id: String,
  @ColumnInfo(name = "project_id")
  val projectId: String,
  val title: String,
  @ColumnInfo(name = "amount_per_member")
  val amountPerMember: String,
  @ColumnInfo(name = "due_on_iso")
  val dueOnIso: String?,
  val status: String,
  @ColumnInfo(name = "created_by")
  val createdBy: String,
  @ColumnInfo(name = "created_at_iso")
  val createdAtIso: String,
  @ColumnInfo(name = "unspent_vault_amount")
  val unspentVaultAmount: String = "0",
  @ColumnInfo(name = "members_json")
  val membersJson: String,
  @ColumnInfo(name = "sort_order")
  val sortOrder: Int,
)

@Entity(
  tableName = "ledger_entries",
  indices = [Index(value = ["project_id", "occurred_on_iso"])],
)
data class LedgerEntryEntity(
  @PrimaryKey
  val id: String,
  @ColumnInfo(name = "project_id")
  val projectId: String,
  @ColumnInfo(name = "entry_type")
  val entryType: String,
  val custody: String?,
  val description: String,
  @ColumnInfo(name = "occurred_on_iso")
  val occurredOnIso: String,
  @ColumnInfo(name = "photo_key")
  val photoKey: String?,
  @ColumnInfo(name = "capital_call_id")
  val capitalCallId: String?,
  @ColumnInfo(name = "created_by")
  val createdBy: String,
  @ColumnInfo(name = "created_by_name")
  val createdByName: String,
  @ColumnInfo(name = "attributed_member_id")
  val attributedMemberId: String?,
  @ColumnInfo(name = "attributed_placeholder_seat_id")
  val attributedPlaceholderSeatId: String? = null,
  @ColumnInfo(name = "attributed_member_name")
  val attributedMemberName: String?,
  @ColumnInfo(name = "client_recorded_at_iso")
  val clientRecordedAtIso: String,
  @ColumnInfo(name = "created_at_iso")
  val createdAtIso: String,
  @ColumnInfo(name = "reverses_entry_id")
  val reversesEntryId: String?,
  @ColumnInfo(name = "reversed_by_entry_id")
  val reversedByEntryId: String?,
  @ColumnInfo(name = "reversal_reason")
  val reversalReason: String?,
  @ColumnInfo(name = "review_flag")
  val reviewFlag: String?,
  @ColumnInfo(name = "is_voided")
  val isVoided: Boolean,
  val amount: String,
  @ColumnInfo(name = "sort_order")
  val sortOrder: Int,
)

@Entity(
  tableName = "outbox_entries",
  indices = [Index(value = ["project_id", "created_at_epoch_ms"])],
)
data class OutboxEntryEntity(
  @PrimaryKey
  @ColumnInfo(name = "idempotency_key")
  val idempotencyKey: String,
  @ColumnInfo(name = "project_id")
  val projectId: String,
  @ColumnInfo(name = "actor_user_id")
  val actorUserId: String,
  @ColumnInfo(name = "actor_name")
  val actorName: String,
  @ColumnInfo(name = "entry_type")
  val entryType: String,
  val custody: String?,
  val amount: String,
  val description: String,
  @ColumnInfo(name = "occurred_on_iso")
  val occurredOnIso: String,
  @ColumnInfo(name = "client_recorded_at_iso")
  val clientRecordedAtIso: String,
  @ColumnInfo(name = "local_photo_path")
  val localPhotoPath: String?,
  @ColumnInfo(name = "uploaded_photo_key")
  val uploadedPhotoKey: String?,
  @ColumnInfo(name = "capital_call_id")
  val capitalCallId: String?,
  @ColumnInfo(name = "target_member_id")
  val targetMemberId: String?,
  @ColumnInfo(name = "placeholder_seat_id")
  val placeholderSeatId: String? = null,
  @ColumnInfo(name = "sync_status")
  val syncStatus: String,
  @ColumnInfo(name = "error_message")
  val errorMessage: String?,
  @ColumnInfo(name = "created_at_epoch_ms")
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "entry_submissions",
  indices = [Index(value = ["project_id"])],
)
data class EntrySubmissionEntity(
  @PrimaryKey
  val id: String,
  @ColumnInfo(name = "project_id")
  val projectId: String,
  @ColumnInfo(name = "submitted_by")
  val submittedBy: String,
  @ColumnInfo(name = "submitted_by_name")
  val submittedByName: String,
  @ColumnInfo(name = "entry_type")
  val entryType: String,
  val custody: String?,
  val amount: String,
  val description: String,
  @ColumnInfo(name = "occurred_on_iso")
  val occurredOnIso: String?,
  @ColumnInfo(name = "photo_key")
  val photoKey: String?,
  @ColumnInfo(name = "hold_reason")
  val holdReason: String,
  val status: String,
  @ColumnInfo(name = "decision_reason")
  val decisionReason: String?,
  @ColumnInfo(name = "created_at_iso")
  val createdAtIso: String,
  @ColumnInfo(name = "sort_order")
  val sortOrder: Int,
)
