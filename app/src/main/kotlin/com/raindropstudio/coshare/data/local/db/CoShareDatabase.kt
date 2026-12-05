package com.raindropstudio.coshare.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectDetailsEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectMemberEntity

@Database(
  entities = [
    ProjectEntity::class,
    PendingInviteEntity::class,
    PortfolioMetaEntity::class,
    ProjectDetailsEntity::class,
    ProjectMemberEntity::class,
  ],
  version = 2,
  exportSchema = true,
)
abstract class CoShareDatabase : RoomDatabase() {
  abstract fun projectDao(): ProjectDao
}
