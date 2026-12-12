package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "chat_messages",
  indices = [
    Index(value = ["project_id", "created_at_iso"]),
  ],
)
data class ChatMessageEntity(
  @PrimaryKey
  val id: String,
  @ColumnInfo(name = "project_id")
  val projectId: String,
  @ColumnInfo(name = "sender_id")
  val senderId: String,
  @ColumnInfo(name = "sender_name")
  val senderName: String,
  @ColumnInfo(name = "sender_avatar_url")
  val senderAvatarUrl: String?,
  @ColumnInfo(name = "message_type")
  val messageType: String,
  val content: String,
  @ColumnInfo(name = "referenced_entry_id")
  val referencedEntryId: String?,
  @ColumnInfo(name = "referenced_entry_json")
  val referencedEntryJson: String?,
  @ColumnInfo(name = "read_by_json")
  val readByJson: String,
  @ColumnInfo(name = "delivered_to_json", defaultValue = "[]")
  val deliveredToJson: String = "[]",
  @ColumnInfo(name = "recipient_count", defaultValue = "0")
  val recipientCount: Int = 0,
  @ColumnInfo(name = "created_at_iso")
  val createdAtIso: String,
  @ColumnInfo(name = "is_pending_local")
  val isPendingLocal: Boolean = false,
  @ColumnInfo(name = "is_failed_local")
  val isFailedLocal: Boolean = false,
  @ColumnInfo(name = "photo_key")
  val photoKey: String? = null,
  @ColumnInfo(name = "local_photo_path")
  val localPhotoPath: String? = null,
  @ColumnInfo(name = "mentioned_user_ids_json", defaultValue = "[]")
  val mentionedUserIdsJson: String = "[]",
  @ColumnInfo(name = "mentions_all", defaultValue = "0")
  val mentionsAll: Boolean = false,
)
