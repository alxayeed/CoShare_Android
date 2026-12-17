package com.raindropstudio.coshare.feature.tour

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalCallMemberDue
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import com.raindropstudio.coshare.domain.model.CurrencyCatalog
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.PendingEmailInvite
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectMember
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectRole
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.feature.home.HomeUiState
import com.raindropstudio.coshare.feature.chat.conversation.ChatReferencedEntryUi
import com.raindropstudio.coshare.feature.chat.conversation.ChatTimelineItem
import com.raindropstudio.coshare.feature.chat.conversation.ProjectChatUiState
import com.raindropstudio.coshare.feature.project.dashboard.CapitalCallDisplay
import com.raindropstudio.coshare.feature.project.dashboard.DashboardTab
import com.raindropstudio.coshare.feature.project.dashboard.ProjectDashboardUiState
import com.raindropstudio.coshare.feature.project.details.ProjectDetailsUiState
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/**
 * Built-in sample content for the product tour. It is never read from or written to the server, so a
 * brand-new account sees full, realistic screens instead of empty ones.
 */
internal object TourSampleData {

  private const val PROJECT_ID = "tour-project"
  private const val COLOR = "#7C3AED"
  private const val ME = "tour-u-1"

  fun home(
    firstName: String,
    fullName: String,
    currency: String = CurrencyCatalog.DEFAULT_CODE,
  ): HomeUiState = HomeUiState(
    userFirstName = firstName,
    userFullName = fullName,
    isLoading = false,
    portfolioNetPosition = BigDecimal("883901.87"),
    primaryCurrency = currency,
    activeProjectsCount = 3,
    projects = listOf(
      overview("tour-p-1", "Sylhet Eco Cottage", COLOR, "Organizer", 3, "815000", "235000", "366750", currency),
      overview("tour-p-2", "Chattogram Logistics Van", "#D97706", "Organizer", 2, "528000", "185000", "312888.89", currency),
      overview("tour-p-3", "Padma Cold Storage", "#4F46E5", "Partner", 3, "580000", "120000", "124200", currency),
    ),
  )

  private fun overview(
    id: String,
    name: String,
    colorHex: String,
    role: String,
    members: Int,
    cash: String,
    spent: String,
    net: String,
    currency: String = CurrencyCatalog.DEFAULT_CODE,
  ) = ProjectOverview(
    id = id,
    name = name,
    description = null,
    projectType = "shared_business",
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = null,
    targetCapital = null,
    targetEndDate = null,
    status = ProjectStatus.ACTIVE,
    roleName = role,
    memberCount = members,
    vaultBalance = BigDecimal(cash),
    totalExpenses = BigDecimal(spent),
    myNetPosition = BigDecimal(net),
  )

  private fun member(id: String, name: String, role: String, capital: String, net: String) = MemberSummary(
    memberId = "m-$id",
    userId = id,
    fullName = name,
    avatarUrl = null,
    status = MembershipStatus.ACTIVE,
    roleName = role,
    capital = BigDecimal(capital),
    profitShare = BigDecimal.ZERO,
    drawings = BigDecimal.ZERO,
    advancesOwed = BigDecimal.ZERO,
    cashHeld = BigDecimal.ZERO,
    netPosition = BigDecimal(net),
    capitalGap = BigDecimal.ZERO,
  )

  private fun entry(
    id: String,
    type: LedgerEntryType,
    custody: CustodyType,
    description: String,
    day: Int,
    by: String,
    amount: String,
  ) = LedgerEntry(
    id = id,
    projectId = PROJECT_ID,
    entryType = type,
    custody = custody,
    description = description,
    occurredOn = LocalDate.of(2026, 12, day),
    photoKey = null,
    capitalCallId = null,
    createdBy = "tour-$id",
    createdByName = by,
    attributedMemberId = null,
    attributedMemberName = by,
    clientRecordedAt = Instant.EPOCH,
    createdAt = Instant.EPOCH,
    reversesEntryId = null,
    reversedByEntryId = null,
    reversalReason = null,
    reviewFlag = null,
    isVoided = false,
    amount = BigDecimal(amount),
  )

  fun dashboard(
    tab: DashboardTab,
    currency: String = CurrencyCatalog.DEFAULT_CODE,
  ): ProjectDashboardUiState {
    val members = listOf(
      member(ME, "Al Xayeed", "Organizer", "450000", "366750"),
      member("tour-u-2", "Tanvir Hasan", "Partner", "300000", "244500"),
      member("tour-u-3", "Karim Ahmed", "Partner", "250000", "203750"),
    )
    val call = CapitalCall(
      id = "tour-cc-1",
      projectId = PROJECT_ID,
      title = "Round 2",
      amountPerMember = BigDecimal("8000"),
      dueOn = LocalDate.of(2026, 12, 20),
      status = CapitalCallStatus.OPEN,
      createdBy = ME,
      createdAt = Instant.EPOCH,
      members = listOf(
        CapitalCallMemberDue(ME, "Al Xayeed", null, BigDecimal("450000"), BigDecimal("8000"), BigDecimal("8000"), BigDecimal.ZERO),
        CapitalCallMemberDue("tour-u-2", "Tanvir Hasan", null, BigDecimal("300000"), BigDecimal("8000"), BigDecimal.ZERO, BigDecimal("8000")),
        CapitalCallMemberDue("tour-u-3", "Karim Ahmed", null, BigDecimal("250000"), BigDecimal("8000"), BigDecimal.ZERO, BigDecimal("8000")),
      ),
    )
    return ProjectDashboardUiState(
      projectId = PROJECT_ID,
      projectName = "Sylhet Eco Cottage",
      currency = currency,
      colorHex = COLOR,
      memberCount = 3,
      roleName = "Organizer",
      isOrganizer = true,
      canManageCapitalCalls = true,
      canDistributeProfit = true,
      currentUserId = ME,
      activeTab = tab,
      isSummaryLoading = false,
      summary = ProjectSummary(
        projectId = PROJECT_ID,
        currency = currency,
        vaultBalance = BigDecimal("815000"),
        isVaultDeficit = false,
        totalCapital = BigDecimal("1000000"),
        targetCapital = null,
        totalRevenue = BigDecimal.ZERO,
        totalExpenses = BigDecimal("185000"),
        netProfit = BigDecimal("-185000"),
        averageActiveCapital = BigDecimal("333333.33"),
        members = members,
      ),
      mySummary = members.first(),
      myProfitSharePercentLabel = "45",
      goalDisplay = null,
      capitalCalls = listOf(
        CapitalCallDisplay(
          call = call,
          roundIndex = 1,
          totalCollected = BigDecimal("8000"),
          totalDue = BigDecimal("24000"),
          progressFraction = 0.33f,
          myRemainingDue = BigDecimal.ZERO,
        ),
      ),
      isFeedLoading = false,
      feedEntries = listOf(
        entry("e1", LedgerEntryType.EXPENSE, CustodyType.VAULT, "Site grading & bamboo/timber advance", 5, "Al Xayeed", "185000"),
        entry("e2", LedgerEntryType.CAPITAL_DEPOSIT, CustodyType.VAULT, "Solar & interior capital (Karim)", 4, "Karim Ahmed", "250000"),
        entry("e3", LedgerEntryType.CAPITAL_DEPOSIT, CustodyType.VAULT, "Timber & foundation capital (Tanvir)", 3, "Tanvir Hasan", "300000"),
      ),
      feedTotalIn = BigDecimal("1000000"),
      feedTotalOut = BigDecimal("185000"),
    )
  }

  fun chat(currency: String = CurrencyCatalog.DEFAULT_CODE): ProjectChatUiState = ProjectChatUiState(
    projectId = PROJECT_ID,
    projectName = "Sylhet Eco Cottage",
    memberCount = 3,
    colorHex = COLOR,
    currency = currency,
    isLoading = false,
    items = listOf(
      ChatTimelineItem.DateSeparator("tour-d1", UiText.DynamicString("Today")),
      ChatTimelineItem.LedgerEventPill(
        stableKey = "tour-ev1",
        entryId = null,
        actorName = "Al",
        summary = "Land & architectural planning capital",
        amountText = MoneyFormatter.format(BigDecimal("450000"), currency),
        isPositive = true,
        timeLabel = "1:23 AM",
      ),
      ChatTimelineItem.LedgerEventPill(
        stableKey = "tour-ev2",
        entryId = null,
        actorName = "Tanvir",
        summary = "Timber & foundation capital",
        amountText = MoneyFormatter.format(BigDecimal("300000"), currency),
        isPositive = true,
        timeLabel = "1:23 AM",
      ),
      ChatTimelineItem.MessageItem(
        stableKey = "tour-m1",
        id = "tour-m1",
        senderName = "Karim Ahmed",
        senderShortName = "Karim",
        senderAvatarUrl = null,
        isOrganizerSender = false,
        isMine = false,
        content = "Timber delivery starts Monday. I will send the receipt.",
        timeLabel = "9:58 AM",
        deliveryStatus = ChatDeliveryStatus.SENT,
        seenByNames = null,
        referencedEntry = ChatReferencedEntryUi(
          id = "tour-e1",
          title = "Site grading & bamboo/timber advance",
          subtitle = "Expense",
          amountText = MoneyFormatter.format(BigDecimal("-185000"), currency),
          isPositive = false,
        ),
      ),
      ChatTimelineItem.MessageItem(
        stableKey = "tour-m2",
        id = "tour-m2",
        senderName = "Al Xayeed",
        senderShortName = "Al",
        senderAvatarUrl = null,
        isOrganizerSender = true,
        isMine = true,
        content = "Great, thank you. Round 2 is open now.",
        timeLabel = "10:01 AM",
        deliveryStatus = ChatDeliveryStatus.DELIVERED,
        seenByNames = null,
        referencedEntry = null,
      ),
    ),
  )

  fun details(currency: String = CurrencyCatalog.DEFAULT_CODE): ProjectDetailsUiState {
    val members = listOf(
      projectMember("m-1", ME, "Al Xayeed", "Organizer", "450000", "45"),
      projectMember("m-2", "tour-u-2", "Tanvir Hasan", "Partner", "300000", "30"),
      projectMember("m-3", "tour-u-3", "Karim Ahmed", "Partner", "250000", "25"),
    )
    return ProjectDetailsUiState(
      isLoading = false,
      details = ProjectDetails(
        id = PROJECT_ID,
        name = "Sylhet Eco Cottage",
        description = "Boutique hillside A-frame eco stay near Sreemangal tea gardens.",
        projectType = "shared_business",
        currency = currency,
        colorHex = COLOR,
        coverPhotoKey = null,
        targetCapital = BigDecimal("1500000"),
        targetEndDate = LocalDate.of(2028, 1, 15),
        inviteCode = "CSH-9FA833",
        inviteCodeExpiresAt = Instant.now().plusSeconds(6 * 86400),
        status = ProjectStatus.ACTIVE,
        createdBy = ME,
        myUserId = ME,
        myPermissions = setOf(
          ProjectPermissionKey.PROJECT_UPDATE,
          ProjectPermissionKey.MEMBER_INVITE,
          ProjectPermissionKey.MEMBER_APPROVE,
          ProjectPermissionKey.AUDIT_VIEW,
        ),
        members = members,
        pendingEmailInvites = emptyList<PendingEmailInvite>(),
        roles = listOf(
          ProjectRole("r-1", "Organizer", true, emptySet()),
          ProjectRole("r-2", "Partner", true, emptySet()),
        ),
        allPermissions = emptyList(),
      ),
      activeMembers = members,
      pendingRequests = emptyList(),
      pendingEmailInvites = emptyList(),
      canEditProject = true,
      canInviteMembers = true,
      canCancelEmailInvites = true,
      canApproveRequests = true,
      canViewAuditLog = true,
      canArchiveProject = true,
      removableMemberIds = emptySet(),
      transferEligibleUserIds = emptySet(),
    )
  }

  private fun projectMember(
    memberId: String,
    userId: String,
    name: String,
    role: String,
    capital: String,
    share: String,
  ) = ProjectMember(
    memberId = memberId,
    userId = userId,
    fullName = name,
    email = null,
    avatarUrl = null,
    roleId = if (role == "Organizer") "r-1" else "r-2",
    roleName = role,
    status = MembershipStatus.ACTIVE,
    joinedAt = Instant.parse("2026-12-01T08:00:00Z"),
    capital = BigDecimal(capital),
    sharePercent = BigDecimal(share),
  )
}
