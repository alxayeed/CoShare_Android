package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.core.sync.NetworkConnectivityChecker
import com.raindropstudio.coshare.core.sync.OutboxSyncCoordinator
import com.raindropstudio.coshare.core.sync.SyncScheduler
import com.raindropstudio.coshare.data.local.db.dao.LedgerDao
import com.raindropstudio.coshare.data.local.db.entity.OutboxEntryEntity
import com.raindropstudio.coshare.data.mapper.toDomain
import com.raindropstudio.coshare.data.mapper.toEntity
import com.raindropstudio.coshare.data.remote.dto.CloseCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.CloseCapitalCallResolutionDto
import com.raindropstudio.coshare.data.remote.dto.CreateCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.DecideSubmissionRequest
import com.raindropstudio.coshare.data.remote.dto.EditLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.PostLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.ReverseLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.safeCall
import com.raindropstudio.coshare.data.remote.source.LedgerRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CloseCapitalCallInput
import com.raindropstudio.coshare.domain.model.CreateCapitalCallInput
import com.raindropstudio.coshare.domain.model.CreateLedgerEntryInput
import com.raindropstudio.coshare.domain.model.DecideSubmissionResult
import com.raindropstudio.coshare.domain.model.EditLedgerEntryResult
import com.raindropstudio.coshare.domain.model.EntrySubmissionStatus
import com.raindropstudio.coshare.domain.model.FeedTimePeriod
import com.raindropstudio.coshare.domain.model.HeldSubmission
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.LedgerFeedFilter
import com.raindropstudio.coshare.domain.model.LedgerFeedPage
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.PostEntryResult
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.domain.model.SyncStatus
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import io.ktor.http.ContentType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@Singleton
class LedgerRepositoryImpl @Inject constructor(
  private val ledgerDao: LedgerDao,
  private val ledgerRemoteDataSource: LedgerRemoteDataSource,
  private val projectRemoteDataSource: ProjectRemoteDataSource,
  private val receiptFileStorage: ReceiptFileStorage,
  private val syncScheduler: SyncScheduler,
  private val json: Json,
  private val outboxSyncCoordinator: OutboxSyncCoordinator = OutboxSyncCoordinator(),
  private val connectivityChecker: NetworkConnectivityChecker = NetworkConnectivityChecker { true },
) : LedgerRepository {

  override fun observeProjectSummary(projectId: String): Flow<ProjectSummary?> =
    ledgerDao.observeProjectSummary(projectId).map { it?.toDomain(json) }

  override suspend fun refreshProjectSummary(projectId: String): AppResult<ProjectSummary> =
    safeCall(json) {
      val dto = ledgerRemoteDataSource.getProjectSummary(projectId)
      ledgerDao.upsertProjectSummary(dto.toEntity(json = json, syncedAtEpochMs = System.currentTimeMillis()))
      dto.toDomain()
    }

  override fun observeCapitalCalls(projectId: String): Flow<List<CapitalCall>> =
    ledgerDao.observeCapitalCalls(projectId).map { list -> list.map { it.toDomain(json) } }

  override suspend fun refreshCapitalCalls(projectId: String): AppResult<List<CapitalCall>> =
    safeCall(json) {
      val dtos = ledgerRemoteDataSource.getCapitalCalls(projectId)
      val entities = dtos.mapIndexed { idx, dto -> dto.toEntity(json = json, sortOrder = idx) }
      ledgerDao.replaceCapitalCalls(projectId = projectId, calls = entities)
      dtos.map { it.toDomain() }
    }

  override suspend fun createCapitalCall(
    projectId: String,
    input: CreateCapitalCallInput,
  ): AppResult<String> =
    safeCall(json) {
      val response = ledgerRemoteDataSource.createCapitalCall(
        projectId = projectId,
        request = CreateCapitalCallRequest(
          title = input.title.trim(),
          amountPerMember = input.amountPerMember.toPlainString(),
          dueOn = input.dueOn?.toString(),
          startedOn = input.startedOn?.toString(),
          alreadyClosed = input.alreadyClosed,
        ),
      )
      response.id
    }.also { result ->
      if (result is AppResult.Success) {
        refreshCapitalCalls(projectId)
      }
    }

  override suspend fun closeCapitalCall(
    projectId: String,
    callId: String,
    input: CloseCapitalCallInput,
  ): AppResult<Unit> =
    safeCall(json) {
      ledgerRemoteDataSource.closeCapitalCall(
        projectId = projectId,
        callId = callId,
        request = CloseCapitalCallRequest(
          resolutions = input.resolutions.map { res ->
            CloseCapitalCallResolutionDto(
              memberKey = res.memberKey,
              isPlaceholder = res.isPlaceholder,
              action = res.action.wireValue,
              carryForward = res.carryForward,
              amount = res.amount?.toPlainString(),
            )
          },
          spendRemainingPool = input.spendRemainingPool,
        ),
      )
    }.also { result ->
      if (result is AppResult.Success) {
        refreshCapitalCalls(projectId)
        refreshProjectSummary(projectId)
      }
    }

  override suspend fun updateCapitalCall(
    projectId: String,
    callId: String,
    input: CreateCapitalCallInput,
  ): AppResult<Unit> =
    safeCall(json) {
      ledgerRemoteDataSource.updateCapitalCall(
        projectId = projectId,
        callId = callId,
        request = UpdateCapitalCallRequest(
          title = input.title.trim(),
          amountPerMember = input.amountPerMember.toPlainString(),
          dueOn = input.dueOn?.toString(),
        ),
      )
    }.also { result ->
      if (result is AppResult.Success) {
        refreshCapitalCalls(projectId)
        refreshProjectSummary(projectId)
      }
    }

  override suspend fun deleteCapitalCall(projectId: String, callId: String): AppResult<Unit> =
    safeCall(json) {
      ledgerRemoteDataSource.deleteCapitalCall(projectId = projectId, callId = callId)
    }.also { result ->
      if (result is AppResult.Success) {
        refreshCapitalCalls(projectId)
      }
    }

  override fun observePendingOutboxEntries(projectId: String): Flow<List<LedgerEntry>> =
    ledgerDao.observeOutboxEntriesForProject(projectId).map { list -> list.map { it.toDomain() } }

  override fun observeCachedFeedEntries(projectId: String): Flow<List<LedgerEntry>> =
    ledgerDao.observeLedgerEntries(projectId).map { list -> list.map { it.toDomain() } }

  override suspend fun getProjectEntries(
    projectId: String,
    filter: LedgerFeedFilter,
    limit: Int,
    offset: Int,
  ): AppResult<LedgerFeedPage> =
    safeCall(json) {
      val (fromDate, toDate) = resolveDateRange(filter)
      val response = ledgerRemoteDataSource.getProjectEntries(
        projectId = projectId,
        from = fromDate?.toString(),
        to = toDate?.toString(),
        memberId = filter.memberUserId,
        entryType = filter.entryType?.wireValue,
        custody = filter.custody?.wireValue,
        capitalCallId = filter.capitalCallId,
        includeVoided = filter.includeVoided,
        limit = limit,
        offset = offset,
      )
      if (offset == 0 && filter == LedgerFeedFilter()) {
        val entities = response.entries.mapIndexed { idx, dto ->
          dto.toEntity(projectId = projectId, sortOrder = idx)
        }
        ledgerDao.replaceLedgerEntries(projectId = projectId, entries = entities)
      }
      val mappedEntries = response.entries.map { it.toDomain(projectId) }
      LedgerFeedPage(
        entries = mappedEntries,
        totalIn = MoneyFormatter.parseOrZero(response.totalIn),
        totalOut = MoneyFormatter.parseOrZero(response.totalOut),
        hasMore = response.hasMore,
      )
    }

  override suspend fun getEntryDetail(
    projectId: String,
    entryId: String,
  ): AppResult<LedgerEntryDetail> =
    safeCall(json) {
      ledgerRemoteDataSource.getEntryDetail(projectId = projectId, entryId = entryId).toDomain()
    }

  override suspend fun createOrQueueEntry(
    projectId: String,
    actorUserId: String,
    actorName: String,
    input: CreateLedgerEntryInput,
  ): AppResult<PostEntryResult> {
    val idempotencyKey = UUID.randomUUID().toString()
    val nowInstant = Instant.now()
    val isOnlineNow = connectivityChecker.isOnline()
    val outboxEntity = OutboxEntryEntity(
      idempotencyKey = idempotencyKey,
      projectId = projectId,
      actorUserId = actorUserId,
      actorName = actorName,
      entryType = input.entryType.wireValue,
      custody = input.custody?.wireValue,
      amount = input.amount.toPlainString(),
      description = input.description.trim(),
      occurredOnIso = input.occurredOn.toString(),
      clientRecordedAtIso = nowInstant.toString(),
      localPhotoPath = input.localPhotoPath,
      uploadedPhotoKey = input.existingPhotoKey,
      capitalCallId = input.capitalCallId,
      targetMemberId = input.targetMemberId,
      placeholderSeatId = input.placeholderSeatId,
      syncStatus = when {
        !isOnlineNow -> SyncStatus.QUEUED.name
        input.localPhotoPath != null -> SyncStatus.UPLOADING_PHOTO.name
        else -> SyncStatus.SYNCING.name
      },
      errorMessage = null,
      createdAtEpochMs = nowInstant.toEpochMilli(),
    )
    ledgerDao.upsertOutboxEntry(outboxEntity)

    if (!isOnlineNow) {
      syncScheduler.enqueueOutboxSync(
        hasPendingPhoto = input.existingPhotoKey == null && !input.localPhotoPath.isNullOrBlank(),
      )
      return AppResult.Success(PostEntryResult.QueuedOffline(idempotencyKey))
    }

    outboxSyncCoordinator.markForegroundActive(idempotencyKey)
    try {
      var resolvedPhotoKey = input.existingPhotoKey
      if (resolvedPhotoKey == null && !input.localPhotoPath.isNullOrBlank()) {
        when (val uploadResult = uploadReceiptPhoto(projectId, idempotencyKey, input.localPhotoPath)) {
          is AppResult.Success -> {
            resolvedPhotoKey = uploadResult.data
            ledgerDao.markPhotoUploaded(idempotencyKey, resolvedPhotoKey)
          }
          is AppResult.Error -> {
            if (uploadResult.error.isRetryableOffline()) {
              ledgerDao.updateOutboxStatus(idempotencyKey, SyncStatus.QUEUED.name, null)
              syncScheduler.enqueueOutboxSync(hasPendingPhoto = true)
              return AppResult.Success(PostEntryResult.QueuedOffline(idempotencyKey))
            } else {
              ledgerDao.deleteOutboxEntry(idempotencyKey)
              receiptFileStorage.deleteIfExists(input.localPhotoPath)
              return uploadResult
            }
          }
        }
      }

      ledgerDao.updateOutboxStatus(idempotencyKey, SyncStatus.SYNCING.name, null)
      val postResult = safeCall(json) {
        ledgerRemoteDataSource.postLedgerEntry(
          projectId = projectId,
          request = PostLedgerEntryRequest(
            idempotencyKey = idempotencyKey,
            entryType = outboxEntity.entryType,
            custody = outboxEntity.custody,
            amount = outboxEntity.amount,
            description = outboxEntity.description,
            occurredOn = outboxEntity.occurredOnIso,
            clientRecordedAt = outboxEntity.clientRecordedAtIso,
            photoKey = resolvedPhotoKey,
            capitalCallId = outboxEntity.capitalCallId,
            targetMemberId = outboxEntity.targetMemberId,
            placeholderSeatId = outboxEntity.placeholderSeatId,
          ),
        )
      }

      return when (postResult) {
        is AppResult.Success -> {
          ledgerDao.deleteOutboxEntry(idempotencyKey)
          receiptFileStorage.deleteIfExists(input.localPhotoPath)
          refreshProjectSummary(projectId)
          refreshCapitalCalls(projectId)
          if (postResult.data.status.equals("held", ignoreCase = true)) {
            refreshEntrySubmissions(projectId)
            AppResult.Success(
              PostEntryResult.Held(
                submissionId = postResult.data.submissionId.orEmpty(),
                holdReason = postResult.data.holdReason,
              ),
            )
          } else {
            AppResult.Success(PostEntryResult.Posted(entryId = postResult.data.entryId.orEmpty()))
          }
        }
        is AppResult.Error -> {
          if (postResult.error.isRetryableOffline()) {
            ledgerDao.updateOutboxStatus(idempotencyKey, SyncStatus.QUEUED.name, null)
            syncScheduler.enqueueOutboxSync(hasPendingPhoto = false)
            AppResult.Success(PostEntryResult.QueuedOffline(idempotencyKey))
          } else {
            ledgerDao.deleteOutboxEntry(idempotencyKey)
            receiptFileStorage.deleteIfExists(input.localPhotoPath)
            postResult
          }
        }
      }
    } finally {
      outboxSyncCoordinator.markForegroundFinished(idempotencyKey)
    }
  }

  override suspend fun editEntry(
    projectId: String,
    entryId: String,
    input: CreateLedgerEntryInput,
  ): AppResult<EditLedgerEntryResult> {
    var resolvedPhotoKey = input.existingPhotoKey
    if (resolvedPhotoKey == null && !input.localPhotoPath.isNullOrBlank()) {
      val uploadResult = uploadReceiptPhoto(projectId, UUID.randomUUID().toString(), input.localPhotoPath)
      when (uploadResult) {
        is AppResult.Success -> {
          resolvedPhotoKey = uploadResult.data
          receiptFileStorage.deleteIfExists(input.localPhotoPath)
        }
        is AppResult.Error -> return uploadResult
      }
    }

    val newKey = UUID.randomUUID().toString()
    return safeCall(json) {
      val dto = ledgerRemoteDataSource.editLedgerEntry(
        projectId = projectId,
        entryId = entryId,
        request = EditLedgerEntryRequest(
          newIdempotencyKey = newKey,
          entryType = input.entryType.wireValue,
          custody = input.custody?.wireValue,
          amount = input.amount.toPlainString(),
          description = input.description.trim(),
          occurredOn = input.occurredOn.toString(),
          photoKey = resolvedPhotoKey,
          capitalCallId = input.capitalCallId,
          targetMemberId = input.targetMemberId,
          placeholderSeatId = input.placeholderSeatId,
        ),
      )
      EditLedgerEntryResult(
        reversalEntryId = dto.reversalEntryId,
        newEntryId = dto.newEntryId,
      )
    }.also { result ->
      if (result is AppResult.Success) {
        refreshProjectSummary(projectId)
        refreshCapitalCalls(projectId)
      }
    }
  }

  override suspend fun reverseEntry(
    projectId: String,
    entryId: String,
    reason: String,
  ): AppResult<String> =
    safeCall(json) {
      val response = ledgerRemoteDataSource.reverseLedgerEntry(
        projectId = projectId,
        entryId = entryId,
        request = ReverseLedgerEntryRequest(
          reason = reason.trim(),
          idempotencyKey = UUID.randomUUID().toString(),
        ),
      )
      response.reversalEntryId
    }.also { result ->
      if (result is AppResult.Success) {
        refreshProjectSummary(projectId)
        refreshCapitalCalls(projectId)
      }
    }

  override suspend fun retryOutboxEntry(idempotencyKey: String): AppResult<Unit> {
    val existing = ledgerDao.getOutboxEntry(idempotencyKey)
      ?: return AppResult.Error(AppError.NotFound())
    ledgerDao.updateOutboxStatus(
      idempotencyKey = idempotencyKey,
      status = SyncStatus.QUEUED.name,
      errorMessage = null,
    )
    syncScheduler.enqueueOutboxSync(
      hasPendingPhoto = existing.localPhotoPath != null && existing.uploadedPhotoKey == null,
    )
    return AppResult.Success(Unit)
  }

  override suspend fun discardOutboxEntry(idempotencyKey: String): AppResult<Unit> {
    val existing = ledgerDao.getOutboxEntry(idempotencyKey)
    receiptFileStorage.deleteIfExists(existing?.localPhotoPath)
    ledgerDao.deleteOutboxEntry(idempotencyKey)
    return AppResult.Success(Unit)
  }

  override suspend fun getTotalOutboxCount(): Int = ledgerDao.getTotalOutboxCount()

  override fun observeEntrySubmissions(projectId: String): Flow<List<HeldSubmission>> =
    ledgerDao.observeEntrySubmissions(projectId).map { list -> list.map { it.toDomain() } }

  override suspend fun refreshEntrySubmissions(projectId: String): AppResult<List<HeldSubmission>> =
    safeCall(json) {
      val dtos = ledgerRemoteDataSource.getEntrySubmissions(projectId)
      val entities = dtos.mapIndexed { idx, dto -> dto.toEntity(sortOrder = idx) }
      ledgerDao.replaceEntrySubmissions(projectId = projectId, items = entities)
      dtos.map { it.toDomain() }
    }

  override suspend fun decideSubmission(
    projectId: String,
    submissionId: String,
    approve: Boolean,
    reason: String?,
  ): AppResult<DecideSubmissionResult> =
    safeCall(json) {
      val response = ledgerRemoteDataSource.decideEntrySubmission(
        projectId = projectId,
        submissionId = submissionId,
        request = DecideSubmissionRequest(
          approve = approve,
          reason = reason?.trim()?.takeIf { it.isNotEmpty() },
        ),
      )
      DecideSubmissionResult(
        status = EntrySubmissionStatus.fromWire(response.status),
        entryId = response.entryId,
      )
    }.also { result ->
      if (result is AppResult.Success) {
        refreshEntrySubmissions(projectId)
        refreshProjectSummary(projectId)
        refreshCapitalCalls(projectId)
      }
    }

  private suspend fun uploadReceiptPhoto(
    projectId: String,
    idempotencyKey: String,
    localPhotoPath: String,
  ): AppResult<String> = safeCall(json) {
    val bytes = receiptFileStorage.readPhotoBytes(localPhotoPath)
      ?: throw IllegalStateException("Receipt file not found")
    val presign = projectRemoteDataSource.presignUpload(
      projectId = projectId,
      objectKey = "receipts/$idempotencyKey.jpg",
    )
    projectRemoteDataSource.uploadToSignedUrl(
      signedUrl = presign.uploadUrl,
      bytes = bytes,
      contentType = ContentType.Image.JPEG,
    )
    presign.objectKey
  }

  private fun resolveDateRange(filter: LedgerFeedFilter): Pair<LocalDate?, LocalDate?> {
    val today = LocalDate.now()
    return when (filter.timePeriod) {
      FeedTimePeriod.TODAY -> today to today
      FeedTimePeriod.THIS_WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) to today
      FeedTimePeriod.THIS_MONTH -> today.withDayOfMonth(1) to today
      FeedTimePeriod.ALL_TIME -> null to null
      FeedTimePeriod.CUSTOM -> filter.customFrom to filter.customTo
    }
  }

  private fun AppError.isRetryableOffline(): Boolean = when (this) {
    AppError.NetworkUnavailable -> true
    is AppError.Server -> code >= 500
    else -> false
  }
}
