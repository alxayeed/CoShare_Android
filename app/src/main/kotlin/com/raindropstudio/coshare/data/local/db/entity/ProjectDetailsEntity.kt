package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "project_details")
data class ProjectDetailsEntity(
  @PrimaryKey
  @ColumnInfo(name = "project_id")
  val projectId: String,
  val name: String,
  val description: String?,
  @ColumnInfo(name = "project_type")
  val projectType: String,
  val currency: String,
  @ColumnInfo(name = "color_hex")
  val colorHex: String,
  @ColumnInfo(name = "partner_count")
  val partnerCount: Int? = null,
  @ColumnInfo(name = "cover_photo_key")
  val coverPhotoKey: String?,
  @ColumnInfo(name = "target_capital")
  val targetCapital: String?,
  @ColumnInfo(name = "target_end_date")
  val targetEndDate: String?,
  @ColumnInfo(name = "invite_code")
  val inviteCode: String,
  @ColumnInfo(name = "invite_code_expires_at_iso")
  val inviteCodeExpiresAtIso: String? = null,
  val status: String,
  @ColumnInfo(name = "created_by")
  val createdBy: String,
  @ColumnInfo(name = "my_user_id")
  val myUserId: String,
  @ColumnInfo(name = "my_permissions_json")
  val myPermissionsJson: String,
  @ColumnInfo(name = "email_invites_json")
  val emailInvitesJson: String = "[]",
  @ColumnInfo(name = "unclaimed_seats_json")
  val unclaimedSeatsJson: String = "[]",
  @ColumnInfo(name = "roles_json")
  val rolesJson: String,
  @ColumnInfo(name = "all_permissions_json")
  val allPermissionsJson: String,
  @ColumnInfo(name = "updated_at_epoch_ms")
  val updatedAtEpochMs: Long,
)
