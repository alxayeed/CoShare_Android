package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
  @PrimaryKey
  val id: String,
  val name: String,
  val description: String?,
  @ColumnInfo(name = "project_type")
  val projectType: String,
  val currency: String,
  @ColumnInfo(name = "color_hex")
  val colorHex: String,
  @ColumnInfo(name = "cover_photo_key")
  val coverPhotoKey: String?,
  @ColumnInfo(name = "target_capital")
  val targetCapital: String?,
  @ColumnInfo(name = "target_end_date")
  val targetEndDate: String?,
  val status: String,
  @ColumnInfo(name = "role_name")
  val roleName: String,
  @ColumnInfo(name = "member_count")
  val memberCount: Int,
  @ColumnInfo(name = "vault_balance")
  val vaultBalance: String,
  @ColumnInfo(name = "total_expenses", defaultValue = "0")
  val totalExpenses: String = "0",
  @ColumnInfo(name = "my_net_position")
  val myNetPosition: String,
  @ColumnInfo(name = "sort_order")
  val sortOrder: Int,
  @ColumnInfo(name = "updated_at_epoch_ms")
  val updatedAtEpochMs: Long,
)
