package com.raindropstudio.coshare.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.data.local.db.dao.LedgerDao
import com.raindropstudio.coshare.data.remote.CoShareHttpException
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.SyncStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.ktor.http.ContentType
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock

@HiltWorker
class PhotoUploadWorker @AssistedInject constructor(
  @Assisted appContext: Context,
  @Assisted workerParams: WorkerParameters,
  private val ledgerDao: LedgerDao,
  private val projectRemoteDataSource: ProjectRemoteDataSource,
  private val receiptFileStorage: ReceiptFileStorage,
  private val outboxSyncCoordinator: OutboxSyncCoordinator,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result = outboxSyncCoordinator.workerMutex.withLock {
    val pending = ledgerDao.getPendingPhotoUploads()
    var shouldRetry = false

    for (entry in pending) {
      if (outboxSyncCoordinator.isForegroundActive(entry.idempotencyKey)) continue
      val path = entry.localPhotoPath ?: continue
      val bytes = receiptFileStorage.readPhotoBytes(path)
      if (bytes == null) {
        ledgerDao.updateOutboxStatus(
          idempotencyKey = entry.idempotencyKey,
          status = SyncStatus.FAILED.name,
          errorMessage = "Receipt image file is missing from device storage.",
        )
        continue
      }

      ledgerDao.updateOutboxStatus(
        idempotencyKey = entry.idempotencyKey,
        status = SyncStatus.UPLOADING_PHOTO.name,
        errorMessage = null,
      )

      try {
        val objectKey = "receipts/${entry.idempotencyKey}.jpg"
        val presign = projectRemoteDataSource.presignUpload(
          projectId = entry.projectId,
          objectKey = objectKey,
        )
        projectRemoteDataSource.uploadToSignedUrl(
          signedUrl = presign.uploadUrl,
          bytes = bytes,
          contentType = ContentType.Image.JPEG,
        )
        ledgerDao.markPhotoUploaded(
          idempotencyKey = entry.idempotencyKey,
          photoKey = presign.objectKey,
        )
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

    if (shouldRetry) Result.retry() else Result.success()
  }

  private companion object {
    val PERMANENT_CLIENT_ERROR_CODES = setOf(400, 403, 404, 409, 422)
  }
}
