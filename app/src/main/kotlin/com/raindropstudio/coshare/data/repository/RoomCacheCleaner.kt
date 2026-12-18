package com.raindropstudio.coshare.data.repository

import android.content.Context
import com.raindropstudio.coshare.data.local.db.CoShareDatabase
import com.raindropstudio.coshare.domain.repository.LocalCacheCleaner
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class RoomCacheCleaner @Inject constructor(
  private val database: CoShareDatabase,
  @param:ApplicationContext private val context: Context,
) : LocalCacheCleaner {
  override suspend fun clearAll() {
    withContext(Dispatchers.IO) {
      database.clearAllTables()
      File(context.filesDir, "pending_receipts").deleteRecursively()
      File(context.cacheDir, "chat_docs").deleteRecursively()
    }
  }

  override suspend fun clearCachedDataPreservingOutbox() {
    withContext(Dispatchers.IO) {
      database.runInTransaction {
        val db = database.openHelper.writableDatabase
        listOf(
          "projects",
          "pending_invites",
          "portfolio_meta",
          "project_details",
          "project_members",
          "project_summary",
          "capital_calls",
          "ledger_entries",
          "entry_submissions",
          "chat_messages",
          "chat_inbox",
        ).forEach { table ->
          db.execSQL("DELETE FROM $table")
        }
      }
    }
  }
}
