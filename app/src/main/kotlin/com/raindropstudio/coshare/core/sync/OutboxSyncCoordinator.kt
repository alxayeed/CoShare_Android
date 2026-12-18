package com.raindropstudio.coshare.core.sync

import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex

/**
 * Coordinates foreground outbox submissions and background WorkManager sync workers so both never
 * upload or delete the same receipt photo concurrently.
 */
@Singleton
class OutboxSyncCoordinator @Inject constructor() {
  val workerMutex: Mutex = Mutex()
  private val inFlightForegroundKeys = ConcurrentHashMap.newKeySet<String>()

  fun markForegroundActive(idempotencyKey: String) {
    inFlightForegroundKeys.add(idempotencyKey)
  }

  fun markForegroundFinished(idempotencyKey: String) {
    inFlightForegroundKeys.remove(idempotencyKey)
  }

  fun isForegroundActive(idempotencyKey: String): Boolean =
    inFlightForegroundKeys.contains(idempotencyKey)
}
