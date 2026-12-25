package com.raindropstudio.coshare.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.data.local.db.dao.LedgerDao
import com.raindropstudio.coshare.data.remote.CoShareHttpException
import com.raindropstudio.coshare.data.remote.dto.PostLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.source.LedgerRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.SyncStatus
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.ktor.http.ContentType
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock

@HiltWorker
class OutboxSyncWorker @AssistedInject constructor(
  @Assisted appContext: Context,
  @Assisted workerParams: WorkerParameters,
  private val ledgerDao: LedgerDao,
  private val ledgerRemoteDataSource: LedgerRemoteDataSource,
  private val projectRemoteDataSource: ProjectRemoteDataSource,
  private val ledgerRepository: LedgerRepository,
  private val receiptFileStorage: ReceiptFileStorage,
  private val outboxSyncCoordinator: OutboxSyncCoordinator,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result = outboxSyncCoordinator.workerMutex.withLock {
    val pending = ledgerDao.getPendingOutboxEntries()
    if (pending.isEmpty()) return@withLock Result.success()

    var shouldRetry = false
    val refreshedProjects = mutableSetOf<String>()

    for (entry in pending) {
      if (outboxSyncCoordinator.isForegroundActive(entry.idempotencyKey)) continue
      var resolvedPhotoKey = entry.uploadedPhotoKey
      val localPath = entry.localPhotoPath

      if (resolvedPhotoKey == null && !localPath.isNullOrBlank()) {
        val bytes = receiptFileStorage.readPhotoBytes(localPath)
        if (bytes == null) {
          ledgerDao.updateOutboxStatus(
            idempotencyKey = entry.idempotencyKey,
            status = SyncStatus.FAILED.name,
            errorMessage = "Receipt image file is missing from device storage.",
          )
          continue
        }
        try {
          ledgerDao.updateOutboxStatus(
            idempotencyKey = entry.idempotencyKey,
            status = SyncStatus.UPLOADING_PHOTO.name,
            errorMessage = null,
          )
          val presign = projectRemoteDataSource.presignUpload(
            projectId = entry.projectId,
            objectKey = "receipts/${entry.idempotencyKey}.jpg",
          )
          projectRemoteDataSource.uploadToSignedUrl(
            signedUrl = presign.uploadUrl,
            bytes = bytes,
            contentType = ContentType.Image.JPEG,
          )
          resolvedPhotoKey = presign.objectKey
          ledgerDao.markPhotoUploaded(entry.idempotencyKey, resolvedPhotoKey)
        } catch (e: CancellationException) {
          throw e
        } catch (e: CoShareHttpException) {
          if (e.statusCode in PERMANENT_CLIENT_ERROR_CODES) {
            ledgerDao.updateOutboxStatus(entry.idempotencyKey, SyncStatus.FAILED.name, e.message)
          } else {
            ledgerDao.updateOutboxStatus(entry.idempotencyKey, SyncStatus.QUEUED.name, null)
            shouldRetry = true
          }
          continue
        } catch (_: IOException) {
          ledgerDao.updateOutboxStatus(entry.idempotencyKey, SyncStatus.QUEUED.name, null)
          shouldRetry = true
          continue
        }
      }

      ledgerDao.updateOutboxStatus(
        idempotencyKey = entry.idempotencyKey,
        status = SyncStatus.SYNCING.name,
        errorMessage = null,
      )

      try {
        val response = ledgerRemoteDataSource.postLedgerEntry(
          projectId = entry.projectId,
          request = PostLedgerEntryRequest(
            idempotencyKey = entry.idempotencyKey,
            entryType = entry.entryType,
            custody = entry.custody,
            amount = entry.amount,
            description = entry.description,
            occurredOn = entry.occurredOnIso,
            clientRecordedAt = entry.clientRecordedAtIso,
            photoKey = resolvedPhotoKey,
            capitalCallId = entry.capitalCallId,
            targetMemberId = entry.targetMemberId,
            placeholderSeatId = entry.placeholderSeatId,
          ),
        )
        ledgerDao.deleteOutboxEntry(entry.idempotencyKey)
        receiptFileStorage.deleteIfExists(localPath)
        refreshedProjects += entry.projectId
        if (response.status.equals("held", ignoreCase = true)) {
          ledgerRepository.refreshEntrySubmissions(entry.projectId)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: CoShareHttpException) {
        if (e.statusCode in PERMANENT_CLIENT_ERROR_CODES) {
          ledgerDao.updateOutboxStatus(
            idempotencyKey = entry.idempotencyKey,
            status = SyncStatus.FAILED.name,
            errorMessage = e.message,
          )
        } else {
          ledgerDao.updateOutboxStatus(
            idempotencyKey = entry.idempotencyKey,
            status = SyncStatus.QUEUED.name,
            errorMessage = null,
          )
          shouldRetry = true
        }
      } catch (_: IOException) {
        ledgerDao.updateOutboxStatus(
          idempotencyKey = entry.idempotencyKey,
          status = SyncStatus.QUEUED.name,
          errorMessage = null,
        )
        shouldRetry = true
      } catch (t: Throwable) {
        ledgerDao.updateOutboxStatus(
          idempotencyKey = entry.idempotencyKey,
          status = SyncStatus.QUEUED.name,
          errorMessage = t.message,
        )
        shouldRetry = true
      }
    }

    refreshedProjects.forEach { projectId ->
      ledgerRepository.refreshProjectSummary(projectId)
      ledgerRepository.refreshCapitalCalls(projectId)
    }

    if (shouldRetry) Result.retry() else Result.success()
  }

  private companion object {
    val PERMANENT_CLIENT_ERROR_CODES = setOf(400, 403, 404, 409, 422)
  }
}
