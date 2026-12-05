package com.raindropstudio.coshare.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

  @Query(
    """
    SELECT * FROM chat_messages
    WHERE project_id = :projectId
    ORDER BY created_at_iso ASC, id ASC
    """,
  )
  fun observeMessages(projectId: String): Flow<List<ChatMessageEntity>>

  @Query("SELECT * FROM chat_messages WHERE id = :id LIMIT 1")
  suspend fun getMessageById(id: String): ChatMessageEntity?

  @Query(
    """
    SELECT id FROM chat_messages
    WHERE project_id = :projectId AND is_pending_local = 0 AND is_failed_local = 0
    ORDER BY created_at_iso DESC, id DESC
    LIMIT 1
    """,
  )
  suspend fun getLatestSyncedMessageId(projectId: String): String?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMessages(messages: List<ChatMessageEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMessage(message: ChatMessageEntity)

  @Query("DELETE FROM chat_messages WHERE id = :id")
  suspend fun deleteMessageById(id: String)

  @Query("DELETE FROM chat_messages WHERE project_id = :projectId AND is_pending_local = 0 AND is_failed_local = 0")
  suspend fun clearSyncedMessages(projectId: String)

  @Transaction
  suspend fun replaceSyncedMessages(projectId: String, messages: List<ChatMessageEntity>) {
    clearSyncedMessages(projectId)
    if (messages.isNotEmpty()) {
      upsertMessages(messages)
    }
  }

  @Transaction
  suspend fun promoteLocalMessage(localId: String, serverMessage: ChatMessageEntity) {
    deleteMessageById(localId)
    upsertMessage(serverMessage)
  }
}
