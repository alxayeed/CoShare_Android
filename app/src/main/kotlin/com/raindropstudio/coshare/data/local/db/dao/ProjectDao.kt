package com.raindropstudio.coshare.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

  @Query("SELECT * FROM projects ORDER BY sort_order ASC")
  fun observeProjects(): Flow<List<ProjectEntity>>

  @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
  fun observeProject(projectId: String): Flow<ProjectEntity?>

  @Query("SELECT * FROM pending_invites")
  fun observePendingInvites(): Flow<List<PendingInviteEntity>>

  @Query("SELECT * FROM pending_invites WHERE project_id = :projectId LIMIT 1")
  suspend fun getPendingInviteByProjectId(projectId: String): PendingInviteEntity?

  @Query("SELECT * FROM portfolio_meta WHERE id = 0 LIMIT 1")
  fun observePortfolioMeta(): Flow<PortfolioMetaEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjects(items: List<ProjectEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPendingInvites(items: List<PendingInviteEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPortfolioMeta(meta: PortfolioMetaEntity)

  @Query("DELETE FROM projects")
  suspend fun clearProjects()

  @Query("DELETE FROM pending_invites")
  suspend fun clearPendingInvites()

  @Query("DELETE FROM portfolio_meta")
  suspend fun clearPortfolioMeta()

  @Query("DELETE FROM pending_invites WHERE member_id = :memberId")
  suspend fun deletePendingInvite(memberId: String)

  @Transaction
  suspend fun replaceDashboard(
    meta: PortfolioMetaEntity,
    projects: List<ProjectEntity>,
    invites: List<PendingInviteEntity>,
  ) {
    clearProjects()
    clearPendingInvites()
    upsertPortfolioMeta(meta)
    if (projects.isNotEmpty()) {
      upsertProjects(projects)
    }
    if (invites.isNotEmpty()) {
      upsertPendingInvites(invites)
    }
  }
}
