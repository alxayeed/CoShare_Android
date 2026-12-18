package com.raindropstudio.coshare.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface SyncScheduler {
  fun enqueueOutboxSync(hasPendingPhoto: Boolean)
}

@Singleton
class WorkManagerSyncScheduler @Inject constructor(
  @param:ApplicationContext private val context: Context,
) : SyncScheduler {

  override fun enqueueOutboxSync(hasPendingPhoto: Boolean) {
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()

    val outboxWork = OneTimeWorkRequestBuilder<OutboxSyncWorker>()
      .setConstraints(constraints)
      .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
      .build()

    val manager = WorkManager.getInstance(context)
    if (hasPendingPhoto) {
      val photoWork = OneTimeWorkRequestBuilder<PhotoUploadWorker>()
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
        .build()

      manager.beginUniqueWork(
        UNIQUE_SYNC_WORK_NAME,
        ExistingWorkPolicy.APPEND_OR_REPLACE,
        photoWork,
      )
        .then(outboxWork)
        .enqueue()
    } else {
      manager.enqueueUniqueWork(
        UNIQUE_SYNC_WORK_NAME,
        ExistingWorkPolicy.KEEP,
        outboxWork,
      )
    }
  }

  private companion object {
    const val UNIQUE_SYNC_WORK_NAME = "coshare_outbox_sync"
  }
}
