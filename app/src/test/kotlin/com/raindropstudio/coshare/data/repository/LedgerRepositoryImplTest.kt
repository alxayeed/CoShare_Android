package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.core.media.StoredReceiptPhoto
import com.raindropstudio.coshare.core.sync.SyncScheduler
import com.raindropstudio.coshare.data.local.db.dao.LedgerDao
import com.raindropstudio.coshare.data.local.db.entity.CapitalCallEntity
import com.raindropstudio.coshare.data.local.db.entity.EntrySubmissionEntity
import com.raindropstudio.coshare.data.local.db.entity.LedgerEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.OutboxEntryEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectSummaryEntity
import com.raindropstudio.coshare.data.remote.CoShareHttpException
import com.raindropstudio.coshare.data.remote.dto.AuditLogDto
import com.raindropstudio.coshare.data.remote.dto.CapitalCallDto
import com.raindropstudio.coshare.data.remote.dto.CloseCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.CreateCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.CreateCapitalCallResponseDto
import com.raindropstudio.coshare.data.remote.dto.UpdateCapitalCallRequest
import com.raindropstudio.coshare.data.remote.dto.CreateInviteRequest
import com.raindropstudio.coshare.data.remote.dto.CreateInviteResponseDto
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.CreateProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.CreateProjectRoleRequest
import com.raindropstudio.coshare.data.remote.dto.DecideSubmissionRequest
import com.raindropstudio.coshare.data.remote.dto.DecideSubmissionResponseDto
import com.raindropstudio.coshare.data.remote.dto.EditLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.EditLedgerEntryResponseDto
import com.raindropstudio.coshare.data.remote.dto.EntrySubmissionDto
import com.raindropstudio.coshare.data.remote.dto.EntrySubmissionPayloadDto
import com.raindropstudio.coshare.data.remote.dto.InvitePreviewDto
import com.raindropstudio.coshare.data.remote.dto.JoinProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.LedgerEntryDetailDto
import com.raindropstudio.coshare.data.remote.dto.LedgerFeedResponseDto
import com.raindropstudio.coshare.data.remote.dto.PostLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.PostLedgerEntryResponseDto
import com.raindropstudio.coshare.data.remote.dto.PresignUploadResponseDto
import com.raindropstudio.coshare.data.remote.dto.ProjectCapitalSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectDetailsDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRoleDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRowDto
import com.raindropstudio.coshare.data.remote.dto.ProjectSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectsOverviewDto
import com.raindropstudio.coshare.data.remote.dto.ReverseLedgerEntryRequest
import com.raindropstudio.coshare.data.remote.dto.ReverseLedgerEntryResponseDto
import com.raindropstudio.coshare.data.remote.dto.SignedUrlResponseDto
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProjectRoleRequest
import com.raindropstudio.coshare.data.remote.source.LedgerRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateLedgerEntryInput
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.PostEntryResult
import com.raindropstudio.coshare.domain.model.SyncStatus
import io.ktor.http.ContentType
import java.io.File
import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerRepositoryImplTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun createOrQueueEntry_onlinePostsAndDeletesOutbox() = runTest {
    val dao = FakeLedgerDao()
    val remote = FakeLedgerRemoteDataSource()
    val projectRemote = FakeProjectUploadDataSource()
    val files = FakeReceiptFileStorage(mapOf("/tmp/receipt.jpg" to byteArrayOf(1, 2, 3)))
    val scheduler = FakeSyncScheduler()
    val repo = LedgerRepositoryImpl(dao, remote, projectRemote, files, scheduler, json)

    val result = repo.createOrQueueEntry(
      projectId = "p-1",
      actorUserId = "u-1",
      actorName = "Tanvir",
      input = CreateLedgerEntryInput(
        entryType = LedgerEntryType.EXPENSE,
        custody = CustodyType.PERSONAL,
        amount = BigDecimal("1200.00"),
        description = "Urea Fertilizer",
        occurredOn = LocalDate.of(2026, 12, 5),
        localPhotoPath = "/tmp/receipt.jpg",
      ),
    )

    assertTrue(result is AppResult.Success)
    assertTrue((result as AppResult.Success).data is PostEntryResult.Posted)
    assertTrue(repo.observePendingOutboxEntries("p-1").first().isEmpty())
    assertTrue(remote.lastPostedRequest?.photoKey?.startsWith("receipts/") == true)
    assertEquals(0, scheduler.enqueuedCount)
  }

  @Test
  fun createOrQueueEntry_offlineQueuesAndSchedulesWorker() = runTest {
    val dao = FakeLedgerDao()
    val remote = FakeLedgerRemoteDataSource().apply { throwIoOnPost = true }
    val projectRemote = FakeProjectUploadDataSource()
    val files = FakeReceiptFileStorage()
    val scheduler = FakeSyncScheduler()
    val repo = LedgerRepositoryImpl(dao, remote, projectRemote, files, scheduler, json)

    val result = repo.createOrQueueEntry(
      projectId = "p-1",
      actorUserId = "u-2",
      actorName = "Rahim",
      input = CreateLedgerEntryInput(
        entryType = LedgerEntryType.CAPITAL_DEPOSIT,
        custody = CustodyType.VAULT,
        amount = BigDecimal("5000.00"),
        description = "Round #2",
        occurredOn = LocalDate.of(2026, 12, 5),
      ),
    )

    assertTrue(result is AppResult.Success)
    assertTrue((result as AppResult.Success).data is PostEntryResult.QueuedOffline)
    assertEquals(1, scheduler.enqueuedCount)

    val queued = repo.observePendingOutboxEntries("p-1").first()
    assertEquals(1, queued.size)
    assertEquals(SyncStatus.QUEUED, queued.single().syncStatus)
  }

  @Test
  fun createOrQueueEntry_heldReturnsHeldAndRefreshesSubmissions() = runTest {
    val dao = FakeLedgerDao()
    val remote = FakeLedgerRemoteDataSource().apply { returnHeldOnPost = true }
    val projectRemote = FakeProjectUploadDataSource()
    val files = FakeReceiptFileStorage()
    val scheduler = FakeSyncScheduler()
    val repo = LedgerRepositoryImpl(dao, remote, projectRemote, files, scheduler, json)

    val result = repo.createOrQueueEntry(
      projectId = "p-1",
      actorUserId = "u-2",
      actorName = "Rahim",
      input = CreateLedgerEntryInput(
        entryType = LedgerEntryType.EXPENSE,
        custody = CustodyType.PERSONAL,
        amount = BigDecimal("900.00"),
        description = "Late claim",
        occurredOn = LocalDate.of(2026, 12, 5),
      ),
    )

    assertTrue(result is AppResult.Success)
    val held = (result as AppResult.Success).data as PostEntryResult.Held
    assertEquals("sub-1", held.submissionId)
    assertEquals("author_inactive", held.holdReason)
    assertEquals(1, repo.observeEntrySubmissions("p-1").first().size)
  }

  @Test
  fun createOrQueueEntry_validationErrorRemovesDraftOutboxAndReturnsError() = runTest {
    val dao = FakeLedgerDao()
    val remote = FakeLedgerRemoteDataSource().apply { throwValidationOnPost = true }
    val projectRemote = FakeProjectUploadDataSource()
    val files = FakeReceiptFileStorage()
    val scheduler = FakeSyncScheduler()
    val repo = LedgerRepositoryImpl(dao, remote, projectRemote, files, scheduler, json)

    val result = repo.createOrQueueEntry(
      projectId = "p-1",
      actorUserId = "u-1",
      actorName = "Tanvir",
      input = CreateLedgerEntryInput(
        entryType = LedgerEntryType.EXPENSE,
        custody = CustodyType.VAULT,
        amount = BigDecimal("100"),
        description = "Bad",
        occurredOn = LocalDate.of(2026, 12, 5),
      ),
    )

    assertTrue(result is AppResult.Error)
    assertTrue(repo.observePendingOutboxEntries("p-1").first().isEmpty())
    assertEquals(0, scheduler.enqueuedCount)
  }

  private class FakeSyncScheduler : SyncScheduler {
    var enqueuedCount = 0
    override fun enqueueOutboxSync(hasPendingPhoto: Boolean) {
      enqueuedCount++
    }
  }

  private class FakeReceiptFileStorage(
    seed: Map<String, ByteArray> = emptyMap(),
  ) : ReceiptFileStorage {
    private val files: MutableMap<String, ByteArray> = seed.toMutableMap()

    override fun createCameraCaptureFile(): File = File("/tmp/capture.jpg")

    override suspend fun persistCompressedFromUri(uri: android.net.Uri): StoredReceiptPhoto? = null

    override suspend fun readPhotoBytes(filePath: String): ByteArray? = files[filePath]

    override suspend fun deleteIfExists(filePath: String?) {
      if (filePath != null) files.remove(filePath)
    }
  }

  private class FakeLedgerDao : LedgerDao {
    private val summaries = MutableStateFlow<Map<String, ProjectSummaryEntity>>(emptyMap())
    private val calls = MutableStateFlow<Map<String, List<CapitalCallEntity>>>(emptyMap())
    private val entries = MutableStateFlow<Map<String, List<LedgerEntryEntity>>>(emptyMap())
    private val outbox = MutableStateFlow<Map<String, OutboxEntryEntity>>(emptyMap())
    private val submissions = MutableStateFlow<Map<String, List<EntrySubmissionEntity>>>(emptyMap())

    override fun observeProjectSummary(projectId: String): Flow<ProjectSummaryEntity?> =
      summaries.map { it[projectId] }

    override suspend fun upsertProjectSummary(summary: ProjectSummaryEntity) {
        summaries.value += (summary.projectId to summary)
    }

    override fun observeCapitalCalls(projectId: String): Flow<List<CapitalCallEntity>> =
      calls.map { it[projectId].orEmpty() }

    override suspend fun upsertCapitalCalls(calls: List<CapitalCallEntity>) {
      val pid = calls.firstOrNull()?.projectId ?: return
        this.calls.value += (pid to calls)
    }

    override suspend fun clearCapitalCalls(projectId: String) {
        calls.value -= projectId
    }

    override fun observeLedgerEntries(projectId: String): Flow<List<LedgerEntryEntity>> =
      entries.map { it[projectId].orEmpty() }

    override suspend fun upsertLedgerEntries(entries: List<LedgerEntryEntity>) {
      val pid = entries.firstOrNull()?.projectId ?: return
        this.entries.value += (pid to entries)
    }

    override suspend fun clearLedgerEntries(projectId: String) {
        entries.value -= projectId
    }

    override fun observeOutboxEntriesForProject(projectId: String): Flow<List<OutboxEntryEntity>> =
      outbox.map { map -> map.values.filter { it.projectId == projectId } }

    override suspend fun getPendingOutboxEntries(): List<OutboxEntryEntity> =
      outbox.value.values.filter { it.syncStatus != SyncStatus.FAILED.name }

    override suspend fun getTotalOutboxCount(): Int = outbox.value.size

    override suspend fun getPendingPhotoUploads(): List<OutboxEntryEntity> =
      outbox.value.values.filter { it.localPhotoPath != null && it.uploadedPhotoKey == null }

    override suspend fun getOutboxEntry(idempotencyKey: String): OutboxEntryEntity? =
      outbox.value[idempotencyKey]

    override suspend fun upsertOutboxEntry(entry: OutboxEntryEntity) {
      outbox.value = outbox.value + (entry.idempotencyKey to entry)
    }

    override suspend fun updateOutboxStatus(idempotencyKey: String, status: String, errorMessage: String?) {
      val existing = outbox.value[idempotencyKey] ?: return
      outbox.value = outbox.value + (
        idempotencyKey to existing.copy(syncStatus = status, errorMessage = errorMessage)
      )
    }

    override suspend fun markPhotoUploaded(idempotencyKey: String, photoKey: String) {
      val existing = outbox.value[idempotencyKey] ?: return
      outbox.value = outbox.value + (
        idempotencyKey to existing.copy(
          uploadedPhotoKey = photoKey,
          localPhotoPath = null,
          syncStatus = SyncStatus.QUEUED.name,
        )
      )
    }

    override suspend fun deleteOutboxEntry(idempotencyKey: String) {
      outbox.value = outbox.value - idempotencyKey
    }

    override fun observeEntrySubmissions(projectId: String): Flow<List<EntrySubmissionEntity>> =
      submissions.map { it[projectId].orEmpty() }

    override suspend fun upsertEntrySubmissions(items: List<EntrySubmissionEntity>) {
      val pid = items.firstOrNull()?.projectId ?: return
      submissions.value = submissions.value + (pid to items)
    }

    override suspend fun clearEntrySubmissions(projectId: String) {
      submissions.value = submissions.value - projectId
    }
  }

  private class FakeLedgerRemoteDataSource : LedgerRemoteDataSource {
    var throwIoOnPost = false
    var returnHeldOnPost = false
    var throwValidationOnPost = false
    var lastPostedRequest: PostLedgerEntryRequest? = null

    override suspend fun getProjectSummary(projectId: String): ProjectSummaryDto =
      ProjectSummaryDto(projectId = projectId, vaultBalance = "48500")

    override suspend fun getCapitalCalls(projectId: String): List<CapitalCallDto> = emptyList()

    override suspend fun createCapitalCall(projectId: String, request: CreateCapitalCallRequest) =
      CreateCapitalCallResponseDto("cc-new")

    override suspend fun closeCapitalCall(
      projectId: String,
      callId: String,
      request: CloseCapitalCallRequest,
    ) = Unit

    override suspend fun updateCapitalCall(projectId: String, callId: String, request: UpdateCapitalCallRequest) = Unit

    override suspend fun deleteCapitalCall(projectId: String, callId: String) = Unit

    override suspend fun getProjectEntries(
      projectId: String,
      from: String?,
      to: String?,
      memberId: String?,
      entryType: String?,
      custody: String?,
      capitalCallId: String?,
      includeVoided: Boolean,
      limit: Int,
      offset: Int,
    ): LedgerFeedResponseDto = LedgerFeedResponseDto()

    override suspend fun getEntryDetail(projectId: String, entryId: String): LedgerEntryDetailDto =
      LedgerEntryDetailDto(
        id = entryId,
        projectId = projectId,
        entryType = "expense",
        description = "Test",
        occurredOn = "2026-12-05",
        createdBy = "u-1",
        clientRecordedAt = "2026-12-05T10:00:00Z",
        createdAt = "2026-12-05T10:00:00Z",
      )

    override suspend fun postLedgerEntry(
      projectId: String,
      request: PostLedgerEntryRequest,
    ): PostLedgerEntryResponseDto {
      lastPostedRequest = request
      if (throwIoOnPost) throw IOException("No network")
      if (throwValidationOnPost) throw CoShareHttpException(400, "validation_error", "Bad amount")
      return if (returnHeldOnPost) {
        PostLedgerEntryResponseDto(
          status = "held",
          submissionId = "sub-1",
          holdReason = "author_inactive",
        )
      } else {
        PostLedgerEntryResponseDto(status = "posted", entryId = "e-1")
      }
    }

    override suspend fun editLedgerEntry(
      projectId: String,
      entryId: String,
      request: EditLedgerEntryRequest,
    ): EditLedgerEntryResponseDto = EditLedgerEntryResponseDto("e-rev", "e-new")

    override suspend fun reverseLedgerEntry(
      projectId: String,
      entryId: String,
      request: ReverseLedgerEntryRequest,
    ): ReverseLedgerEntryResponseDto = ReverseLedgerEntryResponseDto("e-rev")

    override suspend fun getEntrySubmissions(projectId: String): List<EntrySubmissionDto> = listOf(
      EntrySubmissionDto(
        id = "sub-1",
        projectId = projectId,
        submittedBy = "u-2",
        submittedByName = "Rahim",
        payload = EntrySubmissionPayloadDto(amount = "900", description = "Late claim"),
        clientRecordedAt = "2026-12-05T10:00:00Z",
        holdReason = "author_inactive",
        createdAt = "2026-12-05T10:01:00Z",
      ),
    )

    override suspend fun decideEntrySubmission(
      projectId: String,
      submissionId: String,
      request: DecideSubmissionRequest,
    ): DecideSubmissionResponseDto = DecideSubmissionResponseDto("approved", "e-99")
  }

  private class FakeProjectUploadDataSource : ProjectRemoteDataSource {
    override suspend fun getProjectsOverview(): ProjectsOverviewDto = ProjectsOverviewDto()
    override suspend fun getProjectDetailsRaw(projectId: String): ProjectRowDto = ProjectRowDto(projectId, "Bogra")
    override suspend fun getProjectDetails(projectId: String): ProjectDetailsDto = ProjectDetailsDto(projectId, "Bogra")
    override suspend fun getProjectCapitalSummary(projectId: String): ProjectCapitalSummaryDto = ProjectCapitalSummaryDto()
    override suspend fun createProject(request: CreateProjectRequest): CreateProjectResponseDto = CreateProjectResponseDto("p", "C")
    override suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ProjectRowDto = ProjectRowDto(projectId, "Bogra")
    override suspend fun getInvitePreview(inviteCode: String): InvitePreviewDto = InvitePreviewDto("p", "Bogra")
    override suspend fun joinByInviteCode(inviteCode: String): JoinProjectResponseDto = JoinProjectResponseDto("p", "Bogra", "m")
    override suspend fun createInvite(projectId: String, request: CreateInviteRequest): CreateInviteResponseDto = CreateInviteResponseDto("C")
    override suspend fun respondToMembership(
      projectId: String,
      memberId: String,
      accept: Boolean,
      placeholderSeatId: String?,
    ) = Unit
    override suspend fun removeOrLeaveMember(projectId: String, memberId: String) = Unit
    override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String) = Unit
    override suspend fun transferOwnership(projectId: String, newOwnerUserId: String) = Unit
    override suspend fun archiveProject(projectId: String) = Unit
    override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int): List<AuditLogDto> = emptyList()
    override suspend fun presignUpload(projectId: String, objectKey: String): PresignUploadResponseDto =
      PresignUploadResponseDto(uploadUrl = "http://localhost/upload", objectKey = objectKey)
    override suspend fun uploadToSignedUrl(signedUrl: String, bytes: ByteArray, contentType: ContentType) = Unit
    override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): SignedUrlResponseDto =
      SignedUrlResponseDto("http://localhost/photo")
    override suspend fun createRole(projectId: String, request: CreateProjectRoleRequest): ProjectRoleDto =
      ProjectRoleDto("r-new", request.name, false, request.permissionKeys)
    override suspend fun updateRole(projectId: String, roleId: String, request: UpdateProjectRoleRequest): ProjectRoleDto =
      ProjectRoleDto(roleId, request.name ?: "Custom", false, request.permissionKeys ?: emptyList())
    override suspend fun deleteRole(projectId: String, roleId: String, fallbackRoleId: String?) = Unit
    override suspend fun assignMemberRole(projectId: String, memberId: String, roleId: String) = Unit
  }
}
