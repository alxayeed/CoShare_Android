package com.raindropstudio.coshare.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "portfolio_meta")
data class PortfolioMetaEntity(
  @PrimaryKey
  val id: Int = 0,
  @ColumnInfo(name = "portfolio_net_position")
  val portfolioNetPosition: String,
  @ColumnInfo(name = "synced_at_epoch_ms")
  val syncedAtEpochMs: Long,
)
