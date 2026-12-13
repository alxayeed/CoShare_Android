package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "chat_inbox_items",
  indices = [
    Index(value = ["last_created_at_iso", "last_message_id"]),
  ],
)
data class ChatInboxEntity(
  @PrimaryKey
  @ColumnInfo(name = "project_id")
  val projectId: String,
  @ColumnInfo(name = "project_name")
  val projectName: String,
  @ColumnInfo(name = "color_hex")
  val colorHex: String? = null,
  @ColumnInfo(name = "cover_photo_key")
  val coverPhotoKey: String? = null,
  @ColumnInfo(name = "project_status")
  val projectStatus: String = "active",
  @ColumnInfo(name = "member_count")
  val memberCount: Int = 0,
  @ColumnInfo(name = "last_message_id")
  val lastMessageId: String,
  @ColumnInfo(name = "last_sender_id")
  val lastSenderId: String,
  @ColumnInfo(name = "last_sender_name")
  val lastSenderName: String,
  @ColumnInfo(name = "last_message_type")
  val lastMessageType: String,
  @ColumnInfo(name = "last_content")
  val lastContent: String,
  @ColumnInfo(name = "last_has_photo")
  val lastHasPhoto: Boolean = false,
  @ColumnInfo(name = "last_attachment_name")
  val lastAttachmentName: String? = null,
  @ColumnInfo(name = "last_mentioned_me")
  val lastMentionedMe: Boolean = false,
  @ColumnInfo(name = "last_created_at_iso")
  val lastCreatedAtIso: String,
  @ColumnInfo(name = "unread_count")
  val unreadCount: Int = 0,
  @ColumnInfo(name = "unread_mention_count")
  val unreadMentionCount: Int = 0,
)
