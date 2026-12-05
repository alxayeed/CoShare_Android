package com.raindropstudio.coshare.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.PortfolioMetaEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectDetailsEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectMemberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

  @Query("SELECT * FROM projects ORDER BY sort_order ASC")
  fun observeProjects(): Flow<List<ProjectEntity>>

  @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
  fun observeProject(projectId: String): Flow<ProjectEntity?>

  @Query("SELECT * FROM project_details WHERE project_id = :projectId LIMIT 1")
  fun observeProjectDetails(projectId: String): Flow<ProjectDetailsEntity?>

  @Query("SELECT * FROM project_members WHERE project_id = :projectId ORDER BY sort_order ASC")
  fun observeProjectMembers(projectId: String): Flow<List<ProjectMemberEntity>>

  @Query("SELECT * FROM pending_invites")
  fun observePendingInvites(): Flow<List<PendingInviteEntity>>

  @Query("SELECT * FROM pending_invites WHERE project_id = :projectId LIMIT 1")
  suspend fun getPendingInviteByProjectId(projectId: String): PendingInviteEntity?

  @Query("SELECT * FROM portfolio_meta WHERE id = 0 LIMIT 1")
  fun observePortfolioMeta(): Flow<PortfolioMetaEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjects(items: List<ProjectEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjectDetails(details: ProjectDetailsEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjectMembers(members: List<ProjectMemberEntity>)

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

  @Query("DELETE FROM project_members WHERE project_id = :projectId")
  suspend fun clearProjectMembers(projectId: String)

  @Query("DELETE FROM project_details WHERE project_id = :projectId")
  suspend fun deleteProjectDetails(projectId: String)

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

  @Transaction
  suspend fun replaceProjectDetails(
    details: ProjectDetailsEntity,
    members: List<ProjectMemberEntity>,
  ) {
    upsertProjectDetails(details)
    clearProjectMembers(details.projectId)
    if (members.isNotEmpty()) {
      upsertProjectMembers(members)
    }
  }
}
