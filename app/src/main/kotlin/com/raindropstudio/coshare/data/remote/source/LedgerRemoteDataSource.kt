package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.data.remote.CoShareApiClient
import com.raindropstudio.coshare.data.remote.dto.CapitalCallDto
import com.raindropstudio.coshare.data.remote.dto.CloseCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.CreateCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.CreateCapitalCallResponseDto
import com.raindropstudio.coshare.data.remote.dto.DecideSubmissionRequest
import com.raindropstudio.coshare.data.remote.dto.DecideSubmissionResponseDto
import com.raindropstudio.coshare.data.remote.dto.EditLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.EditLedgerEntryResponseDto
import com.raindropstudio.coshare.data.remote.dto.EntrySubmissionDto
import com.raindropstudio.coshare.data.remote.dto.LedgerEntryDetailDto
import com.raindropstudio.coshare.data.remote.dto.LedgerFeedResponseDto
import com.raindropstudio.coshare.data.remote.dto.PostLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.PostLedgerEntryResponseDto
import com.raindropstudio.coshare.data.remote.dto.ProjectSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ReverseLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.ReverseLedgerEntryResponseDto
import io.ktor.client.request.parameter
import javax.inject.Inject
import javax.inject.Singleton

interface LedgerRemoteDataSource {
  suspend fun getProjectSummary(projectId: String): ProjectSummaryDto

  suspend fun getCapitalCalls(projectId: String): List<CapitalCallDto>

  suspend fun createCapitalCall(
    projectId: String,
    request: CreateCapitalCallRequest,
  ): CreateCapitalCallResponseDto

  suspend fun closeCapitalCall(
    projectId: String,
    callId: String,
    request: CloseCapitalCallRequest = CloseCapitalCallRequest(),
  )

  suspend fun updateCapitalCall(projectId: String, callId: String, request: UpdateCapitalCallRequest)

  suspend fun deleteCapitalCall(projectId: String, callId: String)

  suspend fun getProjectEntries(
    projectId: String,
    from: String? = null,
    to: String? = null,
    memberId: String? = null,
    entryType: String? = null,
    custody: String? = null,
    capitalCallId: String? = null,
    includeVoided: Boolean = false,
    limit: Int = 50,
    offset: Int = 0,
  ): LedgerFeedResponseDto

  suspend fun getEntryDetail(projectId: String, entryId: String): LedgerEntryDetailDto

  suspend fun postLedgerEntry(
    projectId: String,
    request: PostLedgerEntryRequest,
  ): PostLedgerEntryResponseDto

  suspend fun editLedgerEntry(
    projectId: String,
    entryId: String,
    request: EditLedgerEntryRequest,
  ): EditLedgerEntryResponseDto

  suspend fun reverseLedgerEntry(
    projectId: String,
    entryId: String,
    request: ReverseLedgerEntryRequest,
  ): ReverseLedgerEntryResponseDto

  suspend fun getEntrySubmissions(projectId: String): List<EntrySubmissionDto>

  suspend fun decideEntrySubmission(
    projectId: String,
    submissionId: String,
    request: DecideSubmissionRequest,
  ): DecideSubmissionResponseDto
}

@Singleton
class CoShareLedgerRemoteDataSource @Inject constructor(
  private val apiClient: CoShareApiClient,
) : LedgerRemoteDataSource {

  override suspend fun getProjectSummary(projectId: String): ProjectSummaryDto =
    apiClient.get("/v1/projects/$projectId/summary")

  override suspend fun getCapitalCalls(projectId: String): List<CapitalCallDto> =
    apiClient.get("/v1/projects/$projectId/capital-calls")

  override suspend fun createCapitalCall(
    projectId: String,
    request: CreateCapitalCallRequest,
  ): CreateCapitalCallResponseDto =
    apiClient.post("/v1/projects/$projectId/capital-calls", request)

  override suspend fun closeCapitalCall(
    projectId: String,
    callId: String,
    request: CloseCapitalCallRequest,
  ) {
    apiClient.postUnit("/v1/projects/$projectId/capital-calls/$callId/close", request)
  }

  override suspend fun updateCapitalCall(projectId: String, callId: String, request: UpdateCapitalCallRequest) {
    apiClient.patchUnit("/v1/projects/$projectId/capital-calls/$callId", request)
  }

  override suspend fun deleteCapitalCall(projectId: String, callId: String) {
    apiClient.deleteUnit("/v1/projects/$projectId/capital-calls/$callId")
  }

  override suspend fun getProjectEntries(
    projectId: String,
    from: String?,
    to: String?,
    memberId: String?,
    entryType: String?,
    custody: String?,
    capitalCallId: String?,
    includeVoided: Boolean,
    limit: Int,
    offset: Int,
  ): LedgerFeedResponseDto =
    apiClient.get("/v1/projects/$projectId/entries") {
      from?.let { parameter("from", it) }
      to?.let { parameter("to", it) }
      memberId?.let { parameter("member_id", it) }
      entryType?.let { parameter("entry_type", it) }
      custody?.let { parameter("custody", it) }
      capitalCallId?.let { parameter("capital_call_id", it) }
      parameter("include_voided", includeVoided)
      parameter("limit", limit)
      parameter("offset", offset)
    }

  override suspend fun getEntryDetail(projectId: String, entryId: String): LedgerEntryDetailDto =
    apiClient.get("/v1/projects/$projectId/entries/$entryId")

  override suspend fun postLedgerEntry(
    projectId: String,
    request: PostLedgerEntryRequest,
  ): PostLedgerEntryResponseDto =
    apiClient.post("/v1/projects/$projectId/entries", request)

  override suspend fun editLedgerEntry(
    projectId: String,
    entryId: String,
    request: EditLedgerEntryRequest,
  ): EditLedgerEntryResponseDto =
    apiClient.post("/v1/projects/$projectId/entries/$entryId/edit", request)

  override suspend fun reverseLedgerEntry(
    projectId: String,
    entryId: String,
    request: ReverseLedgerEntryRequest,
  ): ReverseLedgerEntryResponseDto =
    apiClient.post("/v1/projects/$projectId/entries/$entryId/reverse", request)

  override suspend fun getEntrySubmissions(projectId: String): List<EntrySubmissionDto> =
    apiClient.get("/v1/projects/$projectId/entry-submissions")

  override suspend fun decideEntrySubmission(
    projectId: String,
    submissionId: String,
    request: DecideSubmissionRequest,
  ): DecideSubmissionResponseDto =
    apiClient.post("/v1/projects/$projectId/entry-submissions/$submissionId/decide", request)
}
