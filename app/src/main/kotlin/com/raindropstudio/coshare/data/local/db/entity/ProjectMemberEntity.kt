package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "project_members",
  indices = [Index(value = ["project_id"])],
)
data class ProjectMemberEntity(
  @PrimaryKey
  @ColumnInfo(name = "member_id")
  val memberId: String,
  @ColumnInfo(name = "project_id")
  val projectId: String,
  @ColumnInfo(name = "user_id")
  val userId: String,
  @ColumnInfo(name = "full_name")
  val fullName: String,
  val email: String?,
  @ColumnInfo(name = "avatar_url")
  val avatarUrl: String?,
  @ColumnInfo(name = "role_id")
  val roleId: String,
  @ColumnInfo(name = "role_name")
  val roleName: String,
  val status: String,
  @ColumnInfo(name = "joined_at_iso")
  val joinedAtIso: String?,
  @ColumnInfo(name = "invite_expires_at_iso")
  val inviteExpiresAtIso: String? = null,
  val capital: String?,
  @ColumnInfo(name = "share_percent")
  val sharePercent: String?,
  @ColumnInfo(name = "sort_order")
  val sortOrder: Int,
)
