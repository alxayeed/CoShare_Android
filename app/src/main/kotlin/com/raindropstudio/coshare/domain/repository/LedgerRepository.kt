package com.raindropstudio.coshare.domain.repository

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CloseCapitalCallInput
import com.raindropstudio.coshare.domain.model.CreateCapitalCallInput
import com.raindropstudio.coshare.domain.model.CreateLedgerEntryInput
import com.raindropstudio.coshare.domain.model.DecideSubmissionResult
import com.raindropstudio.coshare.domain.model.EditLedgerEntryResult
import com.raindropstudio.coshare.domain.model.HeldSubmission
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.LedgerFeedFilter
import com.raindropstudio.coshare.domain.model.LedgerFeedPage
import com.raindropstudio.coshare.domain.model.PostEntryResult
import com.raindropstudio.coshare.domain.model.ProjectSummary
import kotlinx.coroutines.flow.Flow

interface LedgerRepository {
  fun observeProjectSummary(projectId: String): Flow<ProjectSummary?>

  suspend fun refreshProjectSummary(projectId: String): AppResult<ProjectSummary>

  fun observeCapitalCalls(projectId: String): Flow<List<CapitalCall>>

  suspend fun refreshCapitalCalls(projectId: String): AppResult<List<CapitalCall>>

  suspend fun createCapitalCall(projectId: String, input: CreateCapitalCallInput): AppResult<String>

  suspend fun closeCapitalCall(
    projectId: String,
    callId: String,
    input: CloseCapitalCallInput = CloseCapitalCallInput(),
  ): AppResult<Unit>

  suspend fun updateCapitalCall(projectId: String, callId: String, input: CreateCapitalCallInput): AppResult<Unit>

  suspend fun deleteCapitalCall(projectId: String, callId: String): AppResult<Unit>

  fun observePendingOutboxEntries(projectId: String): Flow<List<LedgerEntry>>

  fun observeCachedFeedEntries(projectId: String): Flow<List<LedgerEntry>>

  suspend fun getProjectEntries(
    projectId: String,
    filter: LedgerFeedFilter,
    limit: Int = 50,
    offset: Int = 0,
  ): AppResult<LedgerFeedPage>

  suspend fun getEntryDetail(projectId: String, entryId: String): AppResult<LedgerEntryDetail>

  suspend fun createOrQueueEntry(
    projectId: String,
    actorUserId: String,
    actorName: String,
    input: CreateLedgerEntryInput,
  ): AppResult<PostEntryResult>

  suspend fun editEntry(
    projectId: String,
    entryId: String,
    input: CreateLedgerEntryInput,
  ): AppResult<EditLedgerEntryResult>

  suspend fun reverseEntry(
    projectId: String,
    entryId: String,
    reason: String,
  ): AppResult<String>

  suspend fun retryOutboxEntry(idempotencyKey: String): AppResult<Unit>

  suspend fun discardOutboxEntry(idempotencyKey: String): AppResult<Unit>

  suspend fun getTotalOutboxCount(): Int = 0

  fun observeEntrySubmissions(projectId: String): Flow<List<HeldSubmission>>

  suspend fun refreshEntrySubmissions(projectId: String): AppResult<List<HeldSubmission>>

  suspend fun decideSubmission(
    projectId: String,
    submissionId: String,
    approve: Boolean,
    reason: String? = null,
  ): AppResult<DecideSubmissionResult>
}
