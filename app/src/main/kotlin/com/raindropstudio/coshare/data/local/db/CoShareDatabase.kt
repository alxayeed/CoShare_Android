package com.raindropstudio.coshare.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity

@Database(
  entities = [
    ProjectEntity::class,
    PendingInviteEntity::class,
    PortfolioMetaEntity::class,
  ],
  version = 1,
  exportSchema = true,
)
abstract class CoShareDatabase : RoomDatabase() {
  abstract fun projectDao(): ProjectDao
}
