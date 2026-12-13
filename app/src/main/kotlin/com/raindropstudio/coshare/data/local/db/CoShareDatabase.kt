package com.raindropstudio.coshare.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.raindropstudio.coshare.data.local.db.dao.ChatDao
import com.raindropstudio.coshare.data.local.db.dao.LedgerDao
import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import com.raindropstudio.coshare.data.local.db.entity.CapitalCallEntity
import com.raindropstudio.coshare.data.local.db.entity.ChatInboxEntity
import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import com.raindropstudio.coshare.data.local.db.entity.EntrySubmissionEntity
import com.raindropstudio.coshare.data.local.db.entity.LedgerEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.OutboxEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectDetailsEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectMemberEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectSummaryEntity

@Database(
  entities = [
    ProjectEntity::class,
    PendingInviteEntity::class,
    PortfolioMetaEntity::class,
    ProjectDetailsEntity::class,
    ProjectMemberEntity::class,
    ProjectSummaryEntity::class,
    CapitalCallEntity::class,
    LedgerEntryEntity::class,
    OutboxEntryEntity::class,
    EntrySubmissionEntity::class,
    ChatMessageEntity::class,
    ChatInboxEntity::class,
  ],
  version = 11,
  exportSchema = true,
)
abstract class CoShareDatabase : RoomDatabase() {
  abstract fun projectDao(): ProjectDao
  abstract fun ledgerDao(): LedgerDao
  abstract fun chatDao(): ChatDao
}
