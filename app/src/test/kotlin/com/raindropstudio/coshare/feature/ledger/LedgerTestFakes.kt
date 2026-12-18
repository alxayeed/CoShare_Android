package com.raindropstudio.coshare.feature.ledger

import android.net.Uri
import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.core.media.StoredReceiptPhoto
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuditLogItem
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalCallMemberDue
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.CloseCapitalCallInput
import com.raindropstudio.coshare.domain.model.CreateCapitalCallInput
import com.raindropstudio.coshare.domain.model.CreateLedgerEntryInput
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.DecideSubmissionResult
import com.raindropstudio.coshare.domain.model.EditLedgerEntryResult
import com.raindropstudio.coshare.domain.model.EntrySubmissionStatus
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.HeldSubmission
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.JournalEntryLine
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.LedgerFeedFilter
import com.raindropstudio.coshare.domain.model.LedgerFeedPage
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.PostEntryResult
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectInviteResult
import com.raindropstudio.coshare.domain.model.ProjectMember
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.ProjectsDashboard
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.model.User
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

internal open class FakeLedgerRepo : LedgerRepository {
  open var totalOutboxCount: Int = 0
  override suspend fun getTotalOutboxCount(): Int = totalOutboxCount
  val summaryFlow = MutableStateFlow<ProjectSummary?>(sampleProjectSummary())
  val callsFlow = MutableStateFlow(listOf(sampleOpenCapitalCall()))
  val submissionsFlow = MutableStateFlow<List<HeldSubmission>>(emptyList())
  val outboxFlow = MutableStateFlow<List<LedgerEntry>>(emptyList())
  val cachedFeedFlow = MutableStateFlow(listOf(sampleLedgerEntry()))

  var feedResult: AppResult<LedgerFeedPage> = AppResult.Success(
    LedgerFeedPage(
      entries = listOf(sampleLedgerEntry()),
      totalIn = BigDecimal("4000.00"),
      totalOut = BigDecimal("1200.00"),
      hasMore = false,
    ),
  )
  var lastFeedFilter: LedgerFeedFilter? = null
  var getEntriesCallCount: Int = 0
  var entryDetailResult: AppResult<LedgerEntryDetail> = AppResult.Success(
    LedgerEntryDetail(
      entry = sampleLedgerEntry(),
      lines = listOf(
        JournalEntryLine("l-1", "5010", "Project Expenses", null, null, BigDecimal("1200.00"), BigDecimal.ZERO),
        JournalEntryLine("l-2", "2010", "Partner Advances Payable", "m-1", "Rahim Uddin", BigDecimal.ZERO, BigDecimal("1200.00")),
      ),
    ),
  )
  var createEntryResult: AppResult<PostEntryResult> = AppResult.Success(PostEntryResult.Posted("e-new"))
  var lastCreateInput: CreateLedgerEntryInput? = null
  var editEntryResult: AppResult<EditLedgerEntryResult> = AppResult.Success(EditLedgerEntryResult("e-rev", "e-new"))
  var lastEditInput: CreateLedgerEntryInput? = null
  var reverseResult: AppResult<String> = AppResult.Success("e-rev")
  var lastReverseReason: String? = null
  var lastCapitalCallInput: CreateCapitalCallInput? = null
  var closedCallId: String? = null
  var lastCloseInput: CloseCapitalCallInput? = null
  var decidedSubmission: Pair<String, Boolean>? = null

  override fun observeProjectSummary(projectId: String): Flow<ProjectSummary?> = summaryFlow
  override suspend fun refreshProjectSummary(projectId: String): AppResult<ProjectSummary> =
    summaryFlow.value?.let { AppResult.Success(it) } ?: AppResult.Error(AppError.NotFound())

  override fun observeCapitalCalls(projectId: String): Flow<List<CapitalCall>> = callsFlow
  override suspend fun refreshCapitalCalls(projectId: String): AppResult<List<CapitalCall>> =
    AppResult.Success(callsFlow.value)

  override suspend fun createCapitalCall(projectId: String, input: CreateCapitalCallInput): AppResult<String> {
    lastCapitalCallInput = input
    return AppResult.Success("cc-new")
  }

  override suspend fun closeCapitalCall(
    projectId: String,
    callId: String,
    input: CloseCapitalCallInput,
  ): AppResult<Unit> {
    closedCallId = callId
    lastCloseInput = input
    return AppResult.Success(Unit)
  }

  override suspend fun updateCapitalCall(
    projectId: String,
    callId: String,
    input: CreateCapitalCallInput,
  ): AppResult<Unit> = AppResult.Success(Unit)

  override suspend fun deleteCapitalCall(projectId: String, callId: String): AppResult<Unit> =
    AppResult.Success(Unit)

  override fun observePendingOutboxEntries(projectId: String): Flow<List<LedgerEntry>> = outboxFlow
  override fun observeCachedFeedEntries(projectId: String): Flow<List<LedgerEntry>> = cachedFeedFlow

  override suspend fun getProjectEntries(
    projectId: String,
    filter: LedgerFeedFilter,
    limit: Int,
    offset: Int,
  ): AppResult<LedgerFeedPage> {
    getEntriesCallCount++
    lastFeedFilter = filter
    return feedResult
  }

  override suspend fun getEntryDetail(projectId: String, entryId: String): AppResult<LedgerEntryDetail> =
    entryDetailResult

  override suspend fun createOrQueueEntry(
    projectId: String,
    actorUserId: String,
    actorName: String,
    input: CreateLedgerEntryInput,
  ): AppResult<PostEntryResult> {
    lastCreateInput = input
    return createEntryResult
  }

  override suspend fun editEntry(
    projectId: String,
    entryId: String,
    input: CreateLedgerEntryInput,
  ): AppResult<EditLedgerEntryResult> {
    lastEditInput = input
    return editEntryResult
  }

  override suspend fun reverseEntry(projectId: String, entryId: String, reason: String): AppResult<String> {
    lastReverseReason = reason
    return reverseResult
  }

  override suspend fun retryOutboxEntry(idempotencyKey: String): AppResult<Unit> = AppResult.Success(Unit)
  override suspend fun discardOutboxEntry(idempotencyKey: String): AppResult<Unit> = AppResult.Success(Unit)
  override fun observeEntrySubmissions(projectId: String): Flow<List<HeldSubmission>> = submissionsFlow
  override suspend fun refreshEntrySubmissions(projectId: String): AppResult<List<HeldSubmission>> =
    AppResult.Success(submissionsFlow.value)

  override suspend fun decideSubmission(
    projectId: String,
    submissionId: String,
    approve: Boolean,
    reason: String?,
  ): AppResult<DecideSubmissionResult> {
    decidedSubmission = submissionId to approve
    return AppResult.Success(DecideSubmissionResult(EntrySubmissionStatus.APPROVED, "e-approved"))
  }
}

internal class FakeLedgerProjectRepo(
  details: ProjectDetails = sampleProjectDetails(),
) : ProjectRepository {
  val detailsFlow = MutableStateFlow<ProjectDetails?>(details)
  val overviewFlow = MutableStateFlow<ProjectOverview?>(sampleProjectOverview())
  var signedUrlResult: AppResult<String> = AppResult.Success("https://signed.local/receipt.jpg")

  override fun observeDashboard(): Flow<ProjectsDashboard> = emptyFlow()
  override fun observeProjectOverview(projectId: String): Flow<ProjectOverview?> = overviewFlow
  override fun observeProjectDetails(projectId: String): Flow<ProjectDetails?> = detailsFlow
  override suspend fun refreshDashboard(): AppResult<ProjectsDashboard> = AppResult.Error(AppError.NotFound())
  override suspend fun refreshProjectDetails(projectId: String): AppResult<ProjectDetails> =
    detailsFlow.value?.let { AppResult.Success(it) } ?: AppResult.Error(AppError.NotFound())

  override suspend fun getProjectEditable(projectId: String): AppResult<ProjectEditable> =
    AppResult.Error(AppError.NotFound())

  override suspend fun createProject(input: CreateProjectInput): AppResult<CreatedProjectResult> =
    AppResult.Error(AppError.NotFound())

  override suspend fun updateProject(projectId: String, input: UpdateProjectInput): AppResult<Unit> =
    AppResult.Success(Unit)

  override suspend fun uploadCoverPhoto(projectId: String, imageBytes: ByteArray, fileExtension: String): AppResult<String> =
    AppResult.Success("key")

  override suspend fun getInvitePreviewByCode(inviteCode: String): AppResult<InvitePreview> =
    AppResult.Error(AppError.NotFound())

  override suspend fun getPendingInvitePreview(projectId: String): AppResult<InvitePreview> =
    AppResult.Error(AppError.NotFound())

  override suspend fun joinByInviteCode(inviteCode: String): AppResult<JoinProjectResult> =
    AppResult.Error(AppError.NotFound())

  override suspend fun createInvite(
    projectId: String,
    email: String?,
    refreshCode: Boolean,
    placeholderSeatId: String?,
  ): AppResult<ProjectInviteResult> =
    AppResult.Error(AppError.NotFound())

  override suspend fun respondToInvite(
    projectId: String,
    memberId: String,
    accept: Boolean,
    placeholderSeatId: String?,
  ): AppResult<Unit> =
    AppResult.Success(Unit)

  override suspend fun removeOrLeaveMember(projectId: String, memberId: String): AppResult<Unit> =
    AppResult.Success(Unit)

  override suspend fun cancelEmailInvite(projectId: String, emailInviteId: String): AppResult<Unit> =
    AppResult.Success(Unit)

  override suspend fun transferOwnership(projectId: String, newOwnerUserId: String): AppResult<Unit> =
    AppResult.Success(Unit)

  override suspend fun archiveProject(projectId: String): AppResult<Unit> = AppResult.Success(Unit)
  override suspend fun getAuditLogs(projectId: String, limit: Int, offset: Int): AppResult<List<AuditLogItem>> =
    AppResult.Success(emptyList())

  override suspend fun getSignedPhotoUrl(projectId: String, photoKey: String): AppResult<String> =
    signedUrlResult
}

internal class FakeLedgerAuthRepo(
  userId: String = "u-1",
  fullName: String = "Tanvir Rahman",
) : AuthRepository {
  override val authState: StateFlow<AuthState> = MutableStateFlow(
    AuthState.Authenticated(
      User(
        id = userId,
        email = "tanvir@coshare.test",
        phoneCountryCode = "+880",
        phone = null,
        fullName = fullName,
        bio = null,
        avatarUrl = null,
        createdAt = Instant.EPOCH,
      ),
    ),
  )

  override suspend fun signInWithGoogle(idToken: String, nonce: String?): AppResult<User> =
    AppResult.Error(AppError.NotFound())

  override suspend fun registerWithEmail(email: String, password: String, fullName: String): AppResult<User?> = error("unused")
  override suspend fun signInWithEmail(email: String, password: String): AppResult<User> = error("unused")
  override suspend fun resendConfirmation(email: String): AppResult<Unit> = error("unused")
  override suspend fun forgotPassword(email: String): AppResult<Unit> = error("unused")

  override suspend fun signInDev(email: String, fullName: String): AppResult<User> =
    AppResult.Error(AppError.NotFound())

  override suspend fun refreshProfile(): AppResult<User> = AppResult.Error(AppError.NotFound())

  override suspend fun updateProfile(
    fullName: String?,
    phoneCountryCode: String?,
    phone: String?,
    bio: String?,
    avatarUrl: String?,
  ): AppResult<User> = AppResult.Error(AppError.NotFound())

  override suspend fun registerDeviceToken(fcmToken: String): AppResult<Unit> = AppResult.Success(Unit)
  override suspend fun markTourCompleted(): AppResult<Unit> = AppResult.Success(Unit)
  override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
  override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)
}

internal class FakeLedgerPreferencesRepo(
  initialFeedView: FeedViewStyle = FeedViewStyle.MEMO,
  initialDefaultCurrency: String = "BDT",
) : PreferencesRepository {
  private val state = MutableStateFlow(
    UserPreferences(
      defaultFeedView = initialFeedView,
      defaultCurrency = initialDefaultCurrency,
    ),
  )
  override val preferences: Flow<UserPreferences> = state

  override suspend fun setThemePreference(theme: ThemePreference) = Unit
  override suspend fun setFontSizeScale(scale: FontSizeScale) = Unit
  override suspend fun setPushNotificationsEnabled(enabled: Boolean) = Unit
  override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
  override suspend fun setDefaultFeedView(style: FeedViewStyle) = Unit
  override suspend fun setDefaultCurrency(currencyCode: String) {
    state.value = state.value.copy(defaultCurrency = currencyCode)
  }
  override suspend fun markOnboardingCompleted(userId: String) = Unit

  override suspend fun markTourCompleted(userId: String) = Unit
}

internal class FakeTestReceiptStorage : ReceiptFileStorage {
  val deletedPaths = mutableListOf<String>()
  override fun createCameraCaptureFile(): File = File("/tmp/capture.jpg")
  override suspend fun persistCompressedFromUri(uri: Uri): StoredReceiptPhoto? = null
  override suspend fun readPhotoBytes(filePath: String): ByteArray? = null
  override suspend fun deleteIfExists(filePath: String?) {
    filePath?.let { deletedPaths += it }
  }
}

internal fun sampleProjectOverview(): ProjectOverview = ProjectOverview(
  id = "p-1",
  name = "Bogra Agro Batch 01",
  description = null,
  projectType = "agro",
  currency = "BDT",
  colorHex = "#0891B2",
  coverPhotoKey = null,
  targetCapital = BigDecimal("100000.00"),
  targetEndDate = LocalDate.of(2027, 4, 30),
  status = ProjectStatus.ACTIVE,
  roleName = "Organizer",
  memberCount = 2,
  vaultBalance = BigDecimal("48500.00"),
  myNetPosition = BigDecimal("21500.00"),
)

internal fun sampleProjectDetails(
  myUserId: String = "u-1",
  isOrganizer: Boolean = true,
  permissions: Set<String> = setOf(
    ProjectPermissionKey.CAPITAL_CALL_MANAGE,
    ProjectPermissionKey.CAPITAL_CALL_CLOSE,
    ProjectPermissionKey.CAPITAL_CALL_DELETE,
    ProjectPermissionKey.ENTRY_DISTRIBUTE,
    ProjectPermissionKey.ENTRY_APPROVE_HELD,
    ProjectPermissionKey.ENTRY_REVERSE_OWN,
    ProjectPermissionKey.ENTRY_REVERSE_ANY,
    ProjectPermissionKey.SUMMARY_VIEW,
    ProjectPermissionKey.LEDGER_VIEW,
    ProjectPermissionKey.CHAT_VIEW,
    ProjectPermissionKey.CHAT_SEND,
    ProjectPermissionKey.CHAT_MENTION_ALL,
  ),
): ProjectDetails = ProjectDetails(
  id = "p-1",
  name = "Bogra Agro Batch 01",
  description = null,
  projectType = "agro",
  currency = "BDT",
  colorHex = "#0891B2",
  coverPhotoKey = null,
  targetCapital = BigDecimal("100000.00"),
  targetEndDate = LocalDate.of(2027, 4, 30),
  inviteCode = "INV123",
  status = ProjectStatus.ACTIVE,
  createdBy = "u-1",
  myUserId = myUserId,
  myPermissions = permissions,
  members = listOf(
    ProjectMember("m-1", "u-1", "Tanvir Rahman", null, null, "r-1", if (isOrganizer) "Organizer" else "Partner", MembershipStatus.ACTIVE, Instant.EPOCH, capital = BigDecimal("21500"), sharePercent = BigDecimal("53.75")),
    ProjectMember("m-2", "u-2", "Rahim Uddin", null, null, "r-2", "Partner", MembershipStatus.ACTIVE, Instant.EPOCH, capital = BigDecimal("18500"), sharePercent = BigDecimal("46.25")),
  ),
  roles = emptyList(),
  allPermissions = emptyList(),
)

internal fun sampleProjectSummary(): ProjectSummary = ProjectSummary(
  projectId = "p-1",
  currency = "BDT",
  vaultBalance = BigDecimal("48500.00"),
  isVaultDeficit = false,
  totalCapital = BigDecimal("40000.00"),
  targetCapital = BigDecimal("100000.00"),
  totalRevenue = BigDecimal("32000.00"),
  totalExpenses = BigDecimal("18500.00"),
  netProfit = BigDecimal("13500.00"),
  averageActiveCapital = BigDecimal("20000.00"),
  members = listOf(
    MemberSummary(
      memberId = "m-1",
      userId = "u-1",
      fullName = "Tanvir Rahman",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Organizer",
      capital = BigDecimal("21500.00"),
      profitShare = BigDecimal("7256.25"),
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal.ZERO,
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("28756.25"),
      capitalGap = BigDecimal("1500.00"),
    ),
    MemberSummary(
      memberId = "m-2",
      userId = "u-2",
      fullName = "Rahim Uddin",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Partner",
      capital = BigDecimal("18500.00"),
      profitShare = BigDecimal("6243.75"),
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal.ZERO,
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("24743.75"),
      capitalGap = BigDecimal("-1500.00"),
    ),
  ),
)

internal fun sampleOpenCapitalCall(): CapitalCall = CapitalCall(
  id = "cc-1",
  projectId = "p-1",
  title = "Feed & Fertilizer Call",
  amountPerMember = BigDecimal("5000.00"),
  dueOn = LocalDate.of(2026, 12, 15),
  status = CapitalCallStatus.OPEN,
  createdBy = "u-1",
  createdAt = Instant.EPOCH,
  members = listOf(
    CapitalCallMemberDue("u-1", "Tanvir Rahman", null, BigDecimal("21500"), BigDecimal("5000"), BigDecimal("1500"), BigDecimal("3500")),
    CapitalCallMemberDue("u-2", "Rahim Uddin", null, BigDecimal("18500"), BigDecimal("5000"), BigDecimal("1000"), BigDecimal("4000")),
  ),
)

internal fun sampleLedgerEntry(
  id: String = "e-1",
  createdBy: String = "u-1",
  isVoided: Boolean = false,
  photoKey: String? = "receipts/1.jpg",
): LedgerEntry = LedgerEntry(
  id = id,
  projectId = "p-1",
  entryType = LedgerEntryType.EXPENSE,
  custody = CustodyType.PERSONAL,
  description = "Urea Fertilizer",
  occurredOn = LocalDate.of(2026, 12, 4),
  photoKey = photoKey,
  capitalCallId = null,
  createdBy = createdBy,
  createdByName = "Tanvir Rahman",
  attributedMemberId = createdBy,
  attributedMemberName = "Tanvir Rahman",
  clientRecordedAt = Instant.EPOCH,
  createdAt = Instant.EPOCH,
  reversesEntryId = null,
  reversedByEntryId = null,
  reversalReason = null,
  reviewFlag = null,
  isVoided = isVoided,
  amount = BigDecimal("1200.00"),
)
