package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_invites")
data class PendingInviteEntity(
  @PrimaryKey
  @ColumnInfo(name = "member_id")
  val memberId: String,
  @ColumnInfo(name = "project_id")
  val projectId: String,
  @ColumnInfo(name = "project_name")
  val projectName: String,
  val description: String?,
  val currency: String,
  @ColumnInfo(name = "color_hex")
  val colorHex: String,
  @ColumnInfo(name = "cover_photo_key")
  val coverPhotoKey: String?,
  @ColumnInfo(name = "target_capital")
  val targetCapital: String?,
  @ColumnInfo(name = "target_end_date")
  val targetEndDate: String?,
  @ColumnInfo(name = "expires_at_iso")
  val expiresAtIso: String? = null,
  @ColumnInfo(name = "member_count")
  val memberCount: Int,
  @ColumnInfo(name = "partners_json")
  val partnersJson: String,
)
