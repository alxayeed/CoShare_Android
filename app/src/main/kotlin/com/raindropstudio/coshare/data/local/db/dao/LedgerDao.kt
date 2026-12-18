package com.raindropstudio.coshare.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.raindropstudio.coshare.data.local.db.entity.CapitalCallEntity
import com.raindropstudio.coshare.data.local.db.entity.EntrySubmissionEntity
import com.raindropstudio.coshare.data.local.db.entity.LedgerEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.OutboxEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectSummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

  @Query("SELECT * FROM project_summaries WHERE project_id = :projectId LIMIT 1")
  fun observeProjectSummary(projectId: String): Flow<ProjectSummaryEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjectSummary(summary: ProjectSummaryEntity)

  @Query("SELECT * FROM capital_calls WHERE project_id = :projectId ORDER BY sort_order ASC")
  fun observeCapitalCalls(projectId: String): Flow<List<CapitalCallEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCapitalCalls(calls: List<CapitalCallEntity>)

  @Query("DELETE FROM capital_calls WHERE project_id = :projectId")
  suspend fun clearCapitalCalls(projectId: String)

  @Transaction
  suspend fun replaceCapitalCalls(projectId: String, calls: List<CapitalCallEntity>) {
    clearCapitalCalls(projectId)
    if (calls.isNotEmpty()) {
      upsertCapitalCalls(calls)
    }
  }

  @Query("SELECT * FROM ledger_entries WHERE project_id = :projectId ORDER BY sort_order ASC")
  fun observeLedgerEntries(projectId: String): Flow<List<LedgerEntryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLedgerEntries(entries: List<LedgerEntryEntity>)

  @Query("DELETE FROM ledger_entries WHERE project_id = :projectId")
  suspend fun clearLedgerEntries(projectId: String)

  @Transaction
  suspend fun replaceLedgerEntries(projectId: String, entries: List<LedgerEntryEntity>) {
    clearLedgerEntries(projectId)
    if (entries.isNotEmpty()) {
      upsertLedgerEntries(entries)
    }
  }

  @Query("SELECT * FROM outbox_entries WHERE project_id = :projectId ORDER BY created_at_epoch_ms DESC")
  fun observeOutboxEntriesForProject(projectId: String): Flow<List<OutboxEntryEntity>>

  @Query("SELECT * FROM outbox_entries WHERE sync_status != 'FAILED' ORDER BY created_at_epoch_ms ASC")
  suspend fun getPendingOutboxEntries(): List<OutboxEntryEntity>

  @Query("SELECT COUNT(*) FROM outbox_entries")
  suspend fun getTotalOutboxCount(): Int

  @Query("SELECT * FROM outbox_entries WHERE local_photo_path IS NOT NULL AND uploaded_photo_key IS NULL AND sync_status != 'FAILED' ORDER BY created_at_epoch_ms ASC")
  suspend fun getPendingPhotoUploads(): List<OutboxEntryEntity>

  @Query("SELECT * FROM outbox_entries WHERE idempotency_key = :idempotencyKey LIMIT 1")
  suspend fun getOutboxEntry(idempotencyKey: String): OutboxEntryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOutboxEntry(entry: OutboxEntryEntity)

  @Query("UPDATE outbox_entries SET sync_status = :status, error_message = :errorMessage WHERE idempotency_key = :idempotencyKey")
  suspend fun updateOutboxStatus(idempotencyKey: String, status: String, errorMessage: String?)

  @Query("UPDATE outbox_entries SET uploaded_photo_key = :photoKey, local_photo_path = NULL, sync_status = 'QUEUED', error_message = NULL WHERE idempotency_key = :idempotencyKey")
  suspend fun markPhotoUploaded(idempotencyKey: String, photoKey: String)

  @Query("DELETE FROM outbox_entries WHERE idempotency_key = :idempotencyKey")
  suspend fun deleteOutboxEntry(idempotencyKey: String)

  @Query("SELECT * FROM entry_submissions WHERE project_id = :projectId ORDER BY sort_order ASC")
  fun observeEntrySubmissions(projectId: String): Flow<List<EntrySubmissionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntrySubmissions(items: List<EntrySubmissionEntity>)

  @Query("DELETE FROM entry_submissions WHERE project_id = :projectId")
  suspend fun clearEntrySubmissions(projectId: String)

  @Transaction
  suspend fun replaceEntrySubmissions(projectId: String, items: List<EntrySubmissionEntity>) {
    clearEntrySubmissions(projectId)
    if (items.isNotEmpty()) {
      upsertEntrySubmissions(items)
    }
  }
}
