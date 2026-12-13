package com.raindropstudio.coshare.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.raindropstudio.coshare.data.local.db.entity.ChatInboxEntity
import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

  @Query(
    """
    SELECT * FROM chat_inbox_items
    WHERE last_message_id != ''
    ORDER BY last_created_at_iso DESC, last_message_id DESC
    """,
  )
  fun observeChatInbox(): Flow<List<ChatInboxEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertInboxItems(items: List<ChatInboxEntity>)

  @Query("DELETE FROM chat_inbox_items")
  suspend fun clearChatInbox()

  @Transaction
  suspend fun replaceChatInbox(items: List<ChatInboxEntity>) {
    clearChatInbox()
    if (items.isNotEmpty()) {
      upsertInboxItems(items)
    }
  }

  @Query("UPDATE chat_inbox_items SET unread_count = 0, unread_mention_count = 0 WHERE project_id = :projectId")
  suspend fun markInboxProjectRead(projectId: String)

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

  @Query("UPDATE chat_messages SET is_bookmarked = :isBookmarked WHERE id = :messageId")
  suspend fun updateBookmark(messageId: String, isBookmarked: Boolean)

  @Query("UPDATE chat_messages SET pinned_at_iso = :pinnedAtIso, pinned_by = :pinnedBy, pinned_by_name = :pinnedByName WHERE id = :messageId")
  suspend fun updatePin(messageId: String, pinnedAtIso: String?, pinnedBy: String?, pinnedByName: String?)

  @Query("UPDATE chat_messages SET reactions_json = :reactionsJson WHERE id = :messageId")
  suspend fun updateReactions(messageId: String, reactionsJson: String)
}
