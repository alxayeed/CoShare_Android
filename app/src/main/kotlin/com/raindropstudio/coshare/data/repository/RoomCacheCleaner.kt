package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.data.local.db.CoShareDatabase
import com.raindropstudio.coshare.domain.repository.LocalCacheCleaner
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class RoomCacheCleaner @Inject constructor(
  private val database: CoShareDatabase,
) : LocalCacheCleaner {
  override suspend fun clearAll() {
    withContext(Dispatchers.IO) {
      database.clearAllTables()
    }
  }
}
