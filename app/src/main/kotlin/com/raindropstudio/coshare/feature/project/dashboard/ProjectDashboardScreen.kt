package com.raindropstudio.coshare.feature.project.dashboard

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveButtonPair
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveMetricGrid
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.adaptive.LocalWindowSizeClass
import com.raindropstudio.coshare.core.ui.component.CoShareBottomDock
import com.raindropstudio.coshare.core.ui.component.CoShareBottomSheetPicker
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareCircleIconButton
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareDockItem
import com.raindropstudio.coshare.core.ui.component.CoShareFilterPillTrigger
import com.raindropstudio.coshare.core.ui.component.CoShareFormSheet
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareSegmentedControl
import com.raindropstudio.coshare.core.ui.component.CoShareSheetDragHandle
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.EmptyStateVariant
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.MoneyText
import com.raindropstudio.coshare.core.ui.component.MoneyTone
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.PickerOption
import com.raindropstudio.coshare.core.ui.component.ProjectSwitcherSheet
import com.raindropstudio.coshare.core.ui.component.SegmentItem
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.component.SyncStatusBadge
import com.raindropstudio.coshare.core.ui.component.avatarColorForName
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.feature.tour.TourTarget
import com.raindropstudio.coshare.feature.tour.tourTarget
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalCallMemberDue
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.FeedTimePeriod
import com.raindropstudio.coshare.domain.model.HeldSubmission
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.domain.model.SyncStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDashboardScreen(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
  onBackClick: () -> Unit,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors
    val selectedDockItem = when {
      uiState.activeTab == DashboardTab.SUMMARY -> CoShareDockItem.OVERVIEW
      uiState.activeTab == DashboardTab.FEED -> CoShareDockItem.RECEIPTS
      uiState.activeTab == DashboardTab.PEOPLE && uiState.peopleTab == PeopleTab.PARTNERS -> CoShareDockItem.PEOPLE
      else -> null
    }

    Box(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas),
    ) {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.canvas,
        snackbarHost = {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.padding(bottom = 86.dp),
          )
        },
        topBar = {
          DashboardV2TopBar(
            uiState = uiState,
            onBackClick = onBackClick,
            onOpenSwitcher = { onAction(ProjectDashboardAction.SetProjectSwitcherVisible(true)) },
            onProfileClick = { onAction(ProjectDashboardAction.OpenUserProfile) },
          )
        },
      ) { innerPadding ->
        CoShareAdaptiveContainer(
          maxContentWidth = 960.dp,
          modifier = Modifier
            .fillMaxSize()
            .padding(top = innerPadding.calculateTopPadding()),
        ) {
          when (uiState.activeTab) {
            DashboardTab.SUMMARY -> {
              PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { onAction(ProjectDashboardAction.Refresh) },
                modifier = Modifier.fillMaxSize(),
              ) {
                OverviewV2Content(
                  uiState = uiState,
                  onAction = onAction,
                )
              }
            }
            DashboardTab.FEED -> {
              PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { onAction(ProjectDashboardAction.Refresh) },
                modifier = Modifier.fillMaxSize(),
              ) {
                ReceiptsV2Content(
                  uiState = uiState,
                  onAction = onAction,
                )
              }
            }
            DashboardTab.PEOPLE -> {
              PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { onAction(ProjectDashboardAction.Refresh) },
                modifier = Modifier.fillMaxSize(),
              ) {
                PeopleV2Tab(
                  uiState = uiState,
                  onAction = onAction,
                )
              }
            }
          }
        }
      }

      // Floating Glass Bottom Dock (Overview · Receipts · [+] · People · Chat)
      CoShareBottomDock(
        selectedItem = selectedDockItem,
        onSelectItem = { item ->
          when (item) {
            CoShareDockItem.OVERVIEW -> onAction(ProjectDashboardAction.SelectTab(DashboardTab.SUMMARY))
            CoShareDockItem.RECEIPTS -> onAction(ProjectDashboardAction.SelectTab(DashboardTab.FEED))
            CoShareDockItem.PEOPLE -> {
              onAction(ProjectDashboardAction.SelectPeopleTab(PeopleTab.PARTNERS))
              onAction(ProjectDashboardAction.SelectTab(DashboardTab.PEOPLE))
            }
            CoShareDockItem.CHAT -> if (uiState.canViewChat) onAction(ProjectDashboardAction.OpenChat)
          }
        },
        onQuickRecordClick = { onAction(ProjectDashboardAction.OpenAddEntry()) },
        peopleBadgeCount = if (uiState.canApproveHeld) uiState.pendingHeldSubmissions.size else 0,
        chatBadgeCount = uiState.unreadChatCount,
        showQuickRecord = uiState.canRecordMoney,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .tourTarget(TourTarget.RECORD_MONEY),
      )
    }

    if (uiState.showProjectSwitcherSheet) {
      ProjectSwitcherSheet(
        projects = uiState.projectSwitcherItems,
        onSelectProject = { onAction(ProjectDashboardAction.SwitchProject(it)) },
        onOpenProjectDetails = {
          onAction(ProjectDashboardAction.OpenProjectDetails)
        },
        onCreateProject = { onAction(ProjectDashboardAction.CreateNewProject) },
        onDismiss = { onAction(ProjectDashboardAction.SetProjectSwitcherVisible(false)) },
        showAllProjectsOption = true,
        isAllProjectsSelected = false,
        onSelectAllProjects = { onAction(ProjectDashboardAction.SelectAllProjects) },
      )
    }

    FeedFilterPickers(uiState = uiState, onAction = onAction)

    if (uiState.showCreateRoundSheet) {
      CreateCollectionRoundSheet(uiState = uiState, onAction = onAction)
    }

    uiState.deleteRoundConfirmId?.let { id ->
      val round = uiState.capitalCalls.firstOrNull { it.call.id == id }?.call
      val deleteColors = CoShareTheme.colors
      androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!uiState.isDeletingRound) onAction(ProjectDashboardAction.DismissDeleteRound) },
        containerColor = deleteColors.card,
        titleContentColor = deleteColors.textPrimary,
        textContentColor = deleteColors.textMuted,
        title = { Text(text = stringResource(R.string.summary_round_delete_title, round?.title.orEmpty())) },
        text = { Text(text = stringResource(R.string.summary_round_delete_body)) },
        confirmButton = {
          TextButton(
            onClick = { onAction(ProjectDashboardAction.ConfirmDeleteRound) },
            enabled = !uiState.isDeletingRound,
          ) {
            Text(text = stringResource(R.string.summary_round_delete_confirm), color = deleteColors.negative)
          }
        },
        dismissButton = {
          TextButton(
            onClick = { onAction(ProjectDashboardAction.DismissDeleteRound) },
            enabled = !uiState.isDeletingRound,
          ) {
            Text(text = stringResource(R.string.common_cancel))
          }
        },
      )
    }

    uiState.roundDetailsId?.let { id ->
      uiState.capitalCalls.firstOrNull { it.call.id == id }?.let { display ->
        RoundDetailsScreen(
          display = display,
          currency = uiState.currency,
          currentUserId = uiState.currentUserId,
          avatarUrlsByUserId = uiState.summary?.members
            ?.associate { it.userId to it.avatarUrl }
            .orEmpty(),
          entries = uiState.roundDetailEntries,
          isLoadingEntries = uiState.isRoundDetailEntriesLoading,
          canManage = uiState.canManageCapitalCalls,
          canCloseRound = uiState.canCloseRound,
          canDeleteRound = uiState.canDeleteRound,
          canRecordForOthers = uiState.canRecordForOthers,
          isClosing = uiState.closingRoundId == id,
          onEntryClick = { entryId ->
            onAction(ProjectDashboardAction.OpenEntryDetail(entryId))
          },
          onPayDueForMember = { member ->
            onAction(
              ProjectDashboardAction.OpenAddEntry(
                initialType = if (display.isPreviousRound) "expense" else "deposit",
                initialAmount = member.toPayNow
                  .takeIf { it > BigDecimal.ZERO }
                  ?.stripTrailingZeros()
                  ?.toPlainString(),
                initialRoundId = display.call.id,
                initialTargetKey = member.userId.takeIf { it.isNotBlank() },
                lockTarget = true,
                payDueMode = true,
              ),
            )
          },
          onSettleWithPartner = {
            onAction(ProjectDashboardAction.DismissRoundDetails)
            onAction(ProjectDashboardAction.OpenAddEntry("settlement"))
          },
          onViewEntries = {
            onAction(ProjectDashboardAction.FilterFeedByRound(display.call.id))
          },
          onCloseRound = {
            onAction(ProjectDashboardAction.OpenCloseRoundSheet(id))
          },
          onEditRound = { onAction(ProjectDashboardAction.StartEditRound(id)) },
          onDeleteRound = { onAction(ProjectDashboardAction.RequestDeleteRound(id)) },
          onBackClick = { onAction(ProjectDashboardAction.DismissRoundDetails) },
        )
      }
    }

    uiState.closeRoundSheet?.let { sheet ->
      CloseRoundSettlementSheet(
        sheet = sheet,
        currency = uiState.currency,
        isClosing = uiState.closingRoundId == sheet.callId,
        onAction = onAction,
      )
    }

    if (uiState.showHeldSubmissionsSheet) {
      HeldSubmissionsSheet(uiState = uiState, onAction = onAction)
    }
  }
}

@Composable
private fun DashboardHeader(
  uiState: ProjectDashboardUiState,
  onBackClick: () -> Unit,
  onOpenProjectDetails: () -> Unit,
  onSelectTab: (DashboardTab) -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.header)
      .statusBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onBackClick),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_v2_back),
            contentDescription = stringResource(R.string.common_back),
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp),
          )
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onOpenProjectDetails)
            .padding(vertical = 2.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(colors.project.primary),
            )
            Text(
              text = uiState.projectName.ifBlank { stringResource(R.string.app_name) },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = colors.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          val roleText = uiState.roleName.ifBlank { stringResource(R.string.common_role_partner) }
          Text(
            text = pluralStringResource(R.plurals.common_partners_count, uiState.memberCount, uiState.memberCount) + " · " + roleText,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        onClick = onOpenProjectDetails,
        shape = RoundedCornerShape(50),
        color = colors.surfaceSoft,
        border = BorderStroke(1.dp, colors.surfaceBorder),
      ) {
        Row(
          modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.dashboard_details_button),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.project.primaryText,
          )
          if (uiState.pendingHeldSubmissions.isNotEmpty()) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(colors.negative),
            )
          }
          Icon(
            painter = painterResource(R.drawable.ic_v2_chev_right),
            contentDescription = null,
            tint = colors.project.primaryText,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }

    CoShareSegmentedControl(
      items = listOf(
        SegmentItem(DashboardTab.FEED, stringResource(R.string.dashboard_tab_feed)),
        SegmentItem(DashboardTab.SUMMARY, stringResource(R.string.dashboard_tab_summary)),
      ),
      selectedKey = uiState.activeTab,
      onSelect = onSelectTab,
      useProjectAccent = true,
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    )
    CoShareDivider()
  }
}

@Composable
private fun DashboardBottomCta(
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.header)
      .navigationBarsPadding(),
  ) {
    CoShareDivider()
    CoShareAdaptiveContainer(
      maxContentWidth = 960.dp,
      fillHeight = false,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        CoSharePrimaryButton(
          text = stringResource(R.string.dashboard_add_entry_cta),
          onClick = onClick,
          useProjectAccent = true,
          modifier = Modifier.fillMaxWidth().tourTarget(TourTarget.RECORD_MONEY),
        )
      }
    }
  }
}

@Composable
private fun SummaryHubTab(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
) {
  if (uiState.isSummaryLoading && uiState.summary == null) {
    SummaryHubSkeleton()
    return
  }

  val summary = uiState.summary
  val isExpanded = LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Expanded

  if (isExpanded) {
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (summary != null) {
          item(key = "vault_hero") {
            Box(modifier = Modifier.tourTarget(TourTarget.SUMMARY_CASH)) {
VaultHeroCard(
              summary = summary,
              roleName = uiState.roleName.ifBlank { stringResource(R.string.common_role_partner) },
            )
}
          }
        }
        if (uiState.canManageCapitalCalls || uiState.canDistributeProfit) {
          item(key = "organizer_quick_actions") {
            OrganizerQuickActionsRow(
              canManageCapitalCalls = uiState.canManageCapitalCalls,
              canDistributeProfit = uiState.canDistributeProfit,
              onCreateRound = { onAction(ProjectDashboardAction.OpenCreateRoundSheet) },
              onDistributeProfit = { onAction(ProjectDashboardAction.OpenAddEntry("profit")) },
            )
          }
        }
        if (uiState.pendingHeldSubmissions.isNotEmpty()) {
          item(key = "held_banner") {
            HeldSubmissionsBannerCard(
              count = uiState.pendingHeldSubmissions.size,
              onReviewClick = { onAction(ProjectDashboardAction.OpenHeldSubmissionsSheet) },
            )
          }
        }
        if (uiState.pendingOutboxEntries.isNotEmpty()) {
          item(key = "pending_sync_summary_card") {
            PendingOutboxSection(
              entries = uiState.pendingOutboxEntries,
              currency = uiState.currency,
              onRetry = { onAction(ProjectDashboardAction.RetryOutboxEntry(it)) },
              onDiscard = { onAction(ProjectDashboardAction.DiscardOutboxEntry(it)) },
            )
          }
        }
        uiState.goalDisplay?.let { goal ->
          item(key = "capital_goal") {
            CapitalGoalProgressCard(goal = goal, currency = uiState.currency)
          }
        }
      }

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxSize(),
        contentPadding = PaddingValues(end = 16.dp, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        items(uiState.capitalCalls, key = { "call_${it.call.id}" }) { callDisplay ->
          Box(modifier = Modifier.tourTarget(TourTarget.SUMMARY_ROUND)) {
          CollectionRoundCard(
            display = callDisplay,
            currency = uiState.currency,
            onPayDue = {
              onAction(
                ProjectDashboardAction.OpenAddEntry(
                  initialType = if (callDisplay.isPreviousRound) "expense" else "deposit",
                  initialAmount = payDueAmountOrNull(callDisplay),
                  initialRoundId = callDisplay.call.id,
                  initialTargetKey = uiState.currentUserId,
                  lockTarget = true,
                  payDueMode = true,
                ),
              )
            },
            onOpenDetails = { onAction(ProjectDashboardAction.OpenRoundDetails(callDisplay.call.id)) },
          )
}
        }
        if (summary != null && summary.members.isNotEmpty()) {
          item(key = "ahead_behind") {
            Box(modifier = Modifier.tourTarget(TourTarget.SUMMARY_WHO)) {
CapitalAheadBehindCard(
              members = summary.members.filter { it.status == MembershipStatus.ACTIVE },
              currentUserId = uiState.currentUserId,
              currency = uiState.currency,
              onRecordSettlement = { onAction(ProjectDashboardAction.OpenAddEntry("settlement")) },
            )
}
          }
        }
        uiState.mySummary?.let { me ->
          item(key = "my_net_position") {
            YourNetPositionCard(
              me = me,
              currency = uiState.currency,
            )
          }
        }
      }
    }
  } else {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (summary != null) {
        item(key = "vault_hero") {
          Box(modifier = Modifier.tourTarget(TourTarget.SUMMARY_CASH)) {
VaultHeroCard(
            summary = summary,
            roleName = uiState.roleName.ifBlank { stringResource(R.string.common_role_partner) },
          )
}
        }
      }

      if (uiState.canManageCapitalCalls || uiState.canDistributeProfit) {
        item(key = "organizer_quick_actions") {
          OrganizerQuickActionsRow(
            canManageCapitalCalls = uiState.canManageCapitalCalls,
            canDistributeProfit = uiState.canDistributeProfit,
            onCreateRound = { onAction(ProjectDashboardAction.OpenCreateRoundSheet) },
            onDistributeProfit = { onAction(ProjectDashboardAction.OpenAddEntry("profit")) },
          )
        }
      }

      if (uiState.pendingHeldSubmissions.isNotEmpty()) {
        item(key = "held_banner") {
          HeldSubmissionsBannerCard(
            count = uiState.pendingHeldSubmissions.size,
            onReviewClick = { onAction(ProjectDashboardAction.OpenHeldSubmissionsSheet) },
          )
        }
      }

      if (uiState.pendingOutboxEntries.isNotEmpty()) {
        item(key = "pending_sync_summary_card") {
          PendingOutboxSection(
            entries = uiState.pendingOutboxEntries,
            currency = uiState.currency,
            onRetry = { onAction(ProjectDashboardAction.RetryOutboxEntry(it)) },
            onDiscard = { onAction(ProjectDashboardAction.DiscardOutboxEntry(it)) },
          )
        }
      }

      uiState.goalDisplay?.let { goal ->
        item(key = "capital_goal") {
          CapitalGoalProgressCard(goal = goal, currency = uiState.currency)
        }
      }

      items(uiState.capitalCalls, key = { "call_${it.call.id}" }) { callDisplay ->
        Box(modifier = Modifier.tourTarget(TourTarget.SUMMARY_ROUND)) {
          CollectionRoundCard(
            display = callDisplay,
            currency = uiState.currency,
            onPayDue = {
              onAction(
                ProjectDashboardAction.OpenAddEntry(
                  initialType = if (callDisplay.isPreviousRound) "expense" else "deposit",
                  initialAmount = payDueAmountOrNull(callDisplay),
                  initialRoundId = callDisplay.call.id,
                  initialTargetKey = uiState.currentUserId,
                  lockTarget = true,
                  payDueMode = true,
                ),
              )
            },
            onOpenDetails = { onAction(ProjectDashboardAction.OpenRoundDetails(callDisplay.call.id)) },
          )
}
      }

      if (summary != null && summary.members.isNotEmpty()) {
        item(key = "ahead_behind") {
          Box(modifier = Modifier.tourTarget(TourTarget.SUMMARY_WHO)) {
CapitalAheadBehindCard(
            members = summary.members.filter { it.status == MembershipStatus.ACTIVE },
            currentUserId = uiState.currentUserId,
            currency = uiState.currency,
            onRecordSettlement = { onAction(ProjectDashboardAction.OpenAddEntry("settlement")) },
          )
}
        }
      }

      uiState.mySummary?.let { me ->
        item(key = "my_net_position") {
          YourNetPositionCard(
            me = me,
            currency = uiState.currency,
          )
        }
      }
    }
  }
}

@Composable
private fun VaultHeroCard(
  summary: ProjectSummary,
  roleName: String,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    shadowElevation = 6.dp,
    color = Color.Transparent,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(colors.project.heroGradient)
        .padding(20.dp),
    ) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = 34.dp, y = (-34).dp)
          .size(120.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.10f)),
      )
      Box(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .offset(x = (-24).dp, y = 40.dp)
          .size(104.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.06f)),
      )

      Column(modifier = Modifier.fillMaxWidth()) {
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 6.dp,
          leading = {
            Text(
              text = stringResource(R.string.summary_vault_label),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.85f),
            )
          },
          trailing = {
            Surface(
              shape = RoundedCornerShape(50),
              color = if (summary.isVaultDeficit) colors.negative else Color.White.copy(alpha = 0.18f),
            ) {
              Text(
                text = if (summary.isVaultDeficit) {
                  stringResource(R.string.summary_vault_deficit_badge)
                } else {
                  roleName
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          },
        )

        Spacer(modifier = Modifier.height(6.dp))

        MoneyText(
          amount = summary.vaultBalance,
          currencyCode = summary.currency,
          tone = MoneyTone.ON_HERO,
          style = CoShareTextStyles.displayAmount,
        )

        Spacer(modifier = Modifier.height(14.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.20f)),
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Total spent and Total earned always show (including ৳0); Net profit appears once there are sales.
        val hasSales = summary.totalRevenue.signum() != 0
        val vaultMetrics = buildList {
          add(Triple(stringResource(R.string.summary_expenses), summary.totalExpenses, false))
          add(Triple(stringResource(R.string.summary_revenue), summary.totalRevenue, false))
          if (hasSales) {
            add(Triple(stringResource(R.string.summary_net_profit), summary.netProfit, true))
          }
        }
        CoShareAdaptiveMetricGrid(
          itemCount = vaultMetrics.size,
          maxColumns = vaultMetrics.size,
          minColumnWidth = 96.dp,
          horizontalSpacing = 10.dp,
          verticalSpacing = 8.dp,
        ) { index, columns ->
          val (label, amount, includeSign) = vaultMetrics[index]
          if (columns == 1) {
            CoShareAdaptiveSpaceBetween(
              leading = {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.78f),
                )
              },
              trailing = {
                MoneyText(
                  amount = amount,
                  currencyCode = summary.currency,
                  includeSign = includeSign,
                  tone = MoneyTone.ON_HERO,
                  style = MaterialTheme.typography.labelLarge,
                )
              },
            )
          } else {
            Column(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              MoneyText(
                amount = amount,
                currencyCode = summary.currency,
                includeSign = includeSign,
                tone = MoneyTone.ON_HERO,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OrganizerQuickActionsRow(
  canManageCapitalCalls: Boolean,
  canDistributeProfit: Boolean,
  onCreateRound: () -> Unit,
  onDistributeProfit: () -> Unit,
) {
  val colors = CoShareTheme.colors
  when {
    canManageCapitalCalls && canDistributeProfit -> {
      CoShareAdaptiveButtonPair(
        stackThreshold = 300.dp,
        primaryFirstWhenStacked = false,
        secondaryButton = { btnModifier ->
          CoShareCard(
            onClick = onCreateRound,
            modifier = btnModifier,
            shape = RoundedCornerShape(16.dp),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 46.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.summary_action_collection_round),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        primaryButton = { btnModifier ->
          CoShareCard(
            onClick = onDistributeProfit,
            modifier = btnModifier,
            shape = RoundedCornerShape(16.dp),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 46.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.summary_action_distribute_profit),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.project.primaryText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
      )
    }
    canManageCapitalCalls -> {
      CoShareCard(
        onClick = onCreateRound,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stringResource(R.string.summary_action_collection_round),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
          )
        }
      }
    }
    canDistributeProfit -> {
      CoShareCard(
        onClick = onDistributeProfit,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stringResource(R.string.summary_action_distribute_profit),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.project.primaryText,
            textAlign = TextAlign.Center,
            maxLines = 2,
          )
        }
      }
    }
  }
}

@Composable
private fun HeldSubmissionsBannerCard(
  count: Int,
  onReviewClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = colors.warningSoft,
    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_v2_alert),
        contentDescription = null,
        tint = colors.warning,
        modifier = Modifier.padding(top = 2.dp).size(20.dp),
      )
      CoShareAdaptiveSpaceBetween(
        modifier = Modifier.weight(1f),
        verticalSpacing = 4.dp,
        leading = {
          Column {
            Text(
              text = stringResource(R.string.summary_held_banner_title, count),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = colors.textPrimary,
            )
            Text(
              text = stringResource(R.string.summary_held_banner_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
            )
          }
        },
        trailing = {
          TextButton(
            onClick = onReviewClick,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = stringResource(R.string.summary_held_banner_cta),
              style = MaterialTheme.typography.labelLarge,
              color = colors.warning,
            )
          }
        },
      )
    }
  }
}

@Composable
private fun CapitalGoalProgressCard(
  goal: SummaryGoalDisplay,
  currency: String,
) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 4.dp,
        leading = {
          Text(
            text = stringResource(R.string.summary_capital_goal_progress).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
          )
        },
        trailing = {
          Text(
            text = stringResource(R.string.summary_percent_format, goal.percentLabel),
            style = MaterialTheme.typography.labelMedium.tabular(),
            fontWeight = FontWeight.Bold,
            color = colors.project.primaryText,
          )
        },
      )

      AccentProgressBar(fraction = goal.progressFraction)

      if (!goal.endDateLabel.isNullOrBlank()) {
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 4.dp,
          leading = {
            Text(
              text = stringResource(
                R.string.summary_raised_format,
                MoneyFormatter.format(goal.raisedAmount, currency),
                MoneyFormatter.format(goal.targetAmount, currency),
              ),
              style = MaterialTheme.typography.bodyMedium.tabular(),
              color = colors.textMuted,
            )
          },
          trailing = {
            Text(
              text = stringResource(R.string.summary_ends_on, goal.endDateLabel),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
            )
          },
        )
      } else {
        Text(
          text = stringResource(
            R.string.summary_raised_format,
            MoneyFormatter.format(goal.raisedAmount, currency),
            MoneyFormatter.format(goal.targetAmount, currency),
          ),
          style = MaterialTheme.typography.bodyMedium.tabular(),
          color = colors.textMuted,
        )
      }
    }
  }
}

/** What the current user still owes in this round, as plain text for prefilling Add Entry. */
private fun payDueAmountOrNull(display: CapitalCallDisplay): String? =
  display.myRemainingDue
    .takeIf { it > BigDecimal.ZERO }
    ?.stripTrailingZeros()
    ?.toPlainString()

@Composable
private fun CollectionRoundCard(
  display: CapitalCallDisplay,
  currency: String,
  onPayDue: () -> Unit,
  onOpenDetails: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val isClosed = display.call.status == CapitalCallStatus.CLOSED
  CoShareCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenDetails) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 8.dp,
        leading = {
          Column {
            Text(
              text = "${stringResource(R.string.summary_round_label).uppercase()} #${display.roundIndex}",
              style = MaterialTheme.typography.labelSmall,
              color = colors.project.primaryText,
            )
            Text(
              text = display.call.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = colors.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        trailing = {
          when {
            isClosed -> {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.surfaceBorder),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = stringResource(R.string.summary_round_locked_badge),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textMuted,
                  )
                }
              }
            }
            display.myRemainingDue <= BigDecimal.ZERO -> {
              Text(
                text = stringResource(R.string.summary_you_paid),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.project.primaryText,
              )
            }
            else -> {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.project.buttonGradient)
                  .clickable(role = Role.Button, onClick = onPayDue)
                  .padding(horizontal = 14.dp, vertical = 8.dp),
              ) {
                Text(
                  text = stringResource(R.string.summary_pay_due),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = Color.White,
                )
              }
            }
          }
        },
      )

      AccentProgressBar(fraction = display.progressFraction)

      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 4.dp,
        leading = {
          Text(
            text = stringResource(
              R.string.summary_round_each_paid_format,
              MoneyFormatter.format(display.call.amountPerMember, currency),
              display.call.members.count { it.remaining <= BigDecimal.ZERO },
              display.call.members.size,
            ),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = colors.textMuted,
          )
        },
        trailing = {
          if (!isClosed && display.myRemainingDue > BigDecimal.ZERO) {
            Text(
              text = stringResource(
                R.string.summary_your_due_format,
                MoneyFormatter.format(display.myRemainingDue, currency),
              ),
              style = MaterialTheme.typography.bodyMedium.tabular(),
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary,
            )
          }
        },
      )

      Text(
        text = stringResource(
          R.string.summary_round_total_format,
          MoneyFormatter.format(display.totalDue, currency),
          MoneyFormatter.format(display.totalCollected, currency),
        ),
        style = MaterialTheme.typography.bodyMedium.tabular(),
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )

      if (display.spentAgainstRound > BigDecimal.ZERO) {
        Text(
          text = stringResource(
            R.string.summary_round_spent_format,
            MoneyFormatter.format(display.spentAgainstRound, currency),
          ),
          style = MaterialTheme.typography.bodyMedium.tabular(),
          color = colors.textMuted,
        )
      }

      Text(
        text = stringResource(R.string.summary_round_tap_details),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSubtle,
      )
    }
  }
}

@Composable
private fun RoundDetailsScreen(
  display: CapitalCallDisplay,
  currency: String,
  currentUserId: String,
  avatarUrlsByUserId: Map<String, String?> = emptyMap(),
  entries: List<LedgerEntry>,
  isLoadingEntries: Boolean,
  canManage: Boolean,
  canCloseRound: Boolean = canManage,
  canDeleteRound: Boolean = canManage,
  canRecordForOthers: Boolean = false,
  isClosing: Boolean,
  onEntryClick: (String) -> Unit,
  onPayDueForMember: (com.raindropstudio.coshare.domain.model.CapitalCallMemberDue) -> Unit,
  onSettleWithPartner: () -> Unit,
  onViewEntries: () -> Unit,
  onCloseRound: () -> Unit,
  onEditRound: () -> Unit,
  onDeleteRound: () -> Unit,
  onBackClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val call = display.call
  val isClosed = call.status == CapitalCallStatus.CLOSED
  val me = call.members.firstOrNull { it.userId == currentUserId }
  val paidCount = call.members.count { it.toPayNow <= BigDecimal.ZERO }
  val dueOnLabel = call.dueOn?.let { stringResource(R.string.round_details_due_on, it.format(ENTRY_DATE_FORMATTER)) }
  val hasExtraToSettle = !isClosed && me != null && me.extra > BigDecimal.ZERO
  val unpaidCount = call.members.count { it.remaining > BigDecimal.ZERO }
  val showCloseAction = canCloseRound && !isClosed
  val showEditAction = canManage && !isClosed
  val showDeleteAction = canDeleteRound && !isClosed
  val hasOverflowActions = showCloseAction || hasExtraToSettle || showEditAction || showDeleteAction
  var moreMenuExpanded by remember { mutableStateOf(false) }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = colors.canvas,
    contentColor = colors.textPrimary,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Standard full-screen top bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.header)
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        CoShareCircleIconButton(
          onClick = onBackClick,
          contentDescription = stringResource(R.string.common_back),
          iconRes = R.drawable.ic_v2_back,
        )
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
          Text(
            text = call.title,
            style = MaterialTheme.typography.titleMedium.copy(
              fontSize = 15.5.sp,
              fontWeight = FontWeight.ExtraBold,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = stringResource(R.string.dashboard_collection_round_label, display.roundIndex),
              style = MaterialTheme.typography.labelSmall,
              color = if (isClosed) colors.textMuted else colors.project.primaryText,
              maxLines = 1,
            )
            Text(
              text = "·",
              style = MaterialTheme.typography.labelSmall,
              color = colors.textSubtle,
            )
            Surface(
              shape = CircleShape,
              color = if (isClosed) colors.surfaceSoft else colors.project.primarySoft,
              border = BorderStroke(
                1.dp,
                if (isClosed) colors.surfaceBorder else colors.project.primaryBorder,
              ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                if (isClosed) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(10.dp),
                  )
                }
                Text(
                  text = stringResource(
                    if (isClosed) R.string.summary_round_locked_badge else R.string.collections_open_badge,
                  ),
                  style = CoShareTextStyles.microBadge,
                  color = if (isClosed) colors.textMuted else colors.project.primaryText,
                )
              }
            }
          }
        }
        if (hasOverflowActions) {
          Box {
            Surface(
              onClick = { moreMenuExpanded = true },
              modifier = Modifier.size(34.dp),
              shape = CircleShape,
              color = colors.card,
              contentColor = colors.textPrimary,
              border = BorderStroke(1.dp, colors.cardBorder),
              shadowElevation = if (colors.isDark) 4.dp else 1.5.dp,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.MoreHoriz,
                  contentDescription = stringResource(R.string.round_details_more_actions),
                  tint = colors.textPrimary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            DropdownMenu(
              expanded = moreMenuExpanded,
              onDismissRequest = { moreMenuExpanded = false },
              containerColor = colors.card,
            ) {
              if (showCloseAction) {
                DropdownMenuItem(
                  text = {
                    Text(
                      text = stringResource(R.string.round_details_see_all_receipts),
                      style = MaterialTheme.typography.bodyMedium,
                      color = colors.textPrimary,
                    )
                  },
                  onClick = {
                    moreMenuExpanded = false
                    onViewEntries()
                  },
                )
              }
              if (hasExtraToSettle) {
                DropdownMenuItem(
                  text = {
                    Text(
                      text = stringResource(R.string.round_details_got_back),
                      style = MaterialTheme.typography.bodyMedium,
                      color = colors.textPrimary,
                    )
                  },
                  onClick = {
                    moreMenuExpanded = false
                    onSettleWithPartner()
                  },
                )
              }
              if (showEditAction) {
                DropdownMenuItem(
                  text = {
                    Text(
                      text = stringResource(R.string.summary_round_edit),
                      style = MaterialTheme.typography.bodyMedium,
                      color = colors.textPrimary,
                    )
                  },
                  onClick = {
                    moreMenuExpanded = false
                    onEditRound()
                  },
                )
              }
              if (showDeleteAction) {
                CoShareDivider()
                DropdownMenuItem(
                  text = {
                    Text(
                      text = stringResource(R.string.summary_round_delete),
                      style = MaterialTheme.typography.bodyMedium,
                      color = colors.negative,
                    )
                  },
                  onClick = {
                    moreMenuExpanded = false
                    onDeleteRound()
                  },
                )
              }
            }
          }
        }
      }
      CoShareDivider()

      // Scrollable body (single unified Partner contributions card + Receipts)
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (isClosed) {
          Text(
            text = stringResource(R.string.round_details_locked_banner),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
          )
        }

        // Section 1: Partner contributions (single unified chart + 1-row breakdown card)
        var selectedPartnerKey by remember(call.id) { mutableStateOf<String?>(null) }
        var chartVisible by remember(call.id) { mutableStateOf(false) }
        LaunchedEffect(call.id) { chartVisible = true }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.round_details_contributions_title),
              style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = colors.textMuted,
            )
            if (!isClosed && canRecordForOthers) {
              Text(
                text = stringResource(R.string.round_details_can_record_others),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.project.primaryText,
              )
            }
          }

          if (call.members.isNotEmpty()) {
            PartnerContributionChartCard(
              members = call.members,
              currentUserId = currentUserId,
              avatarUrlsByUserId = avatarUrlsByUserId,
              currency = currency,
              selectedPartnerKey = selectedPartnerKey,
              animateIn = chartVisible,
              paidCount = paidCount,
              dueOnLabel = dueOnLabel,
              spentAgainstRound = display.spentAgainstRound,
              isClosed = isClosed,
              canRecordForOthers = canRecordForOthers,
              onSelectPartner = { key ->
                selectedPartnerKey = if (selectedPartnerKey == key) null else key
              },
              onPayDueForMember = onPayDueForMember,
            )
          }
        }

        // Section 2: Receipts against this collection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.round_details_receipts_title) + if (entries.isNotEmpty()) " (${entries.size})" else "",
              style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = colors.textMuted,
            )
            if (entries.isNotEmpty()) {
              Text(
                text = stringResource(R.string.dashboard_overview_see_all),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.project.primaryText,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(role = Role.Button, onClick = onViewEntries)
                  .padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }

          when {
            isLoadingEntries && entries.isEmpty() -> {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) {
                  ShimmerBox(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(60.dp),
                    shape = RoundedCornerShape(14.dp),
                  )
                }
              }
            }
            entries.isEmpty() -> {
              EmptyStateView(
                title = stringResource(R.string.round_details_receipts_empty_title),
                message = stringResource(R.string.round_details_receipts_empty),
                variant = EmptyStateVariant.COMPACT,
                illustration = CoShareIllustrationKind.RECEIPTS_FIRST,
                currencyCode = currency,
                useProjectAccent = true,
              )
            }
            else -> {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { entry ->
                  RoundReceiptRow(
                    entry = entry,
                    currency = currency,
                    onClick = { onEntryClick(entry.id) },
                  )
                }
              }
            }
          }
        }
      }

      // Bottom action bar (Close Round / See all in Receipts)
      CoShareDivider()
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.canvas)
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (showCloseAction && unpaidCount > 0) {
          Text(
            text = stringResource(R.string.round_details_unpaid_close_hint, unpaidCount),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 2.dp),
          )
        }
        if (showCloseAction) {
          CoSharePrimaryButton(
            text = stringResource(R.string.summary_close_round),
            onClick = onCloseRound,
            enabled = !isClosing,
            isLoading = isClosing,
            useProjectAccent = true,
            modifier = Modifier.fillMaxWidth(),
          )
        } else {
          CoSharePrimaryButton(
            text = stringResource(R.string.round_details_see_all_receipts),
            onClick = onViewEntries,
            useProjectAccent = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun PartnerContributionChartCard(
  members: List<CapitalCallMemberDue>,
  currentUserId: String,
  avatarUrlsByUserId: Map<String, String?>,
  currency: String,
  selectedPartnerKey: String?,
  animateIn: Boolean,
  paidCount: Int,
  dueOnLabel: String?,
  spentAgainstRound: BigDecimal,
  isClosed: Boolean,
  canRecordForOthers: Boolean,
  onSelectPartner: (String) -> Unit,
  onPayDueForMember: (CapitalCallMemberDue) -> Unit,
) {
  val colors = CoShareTheme.colors
  val fontScale = LocalDensity.current.fontScale
  var expandedPaid by remember { mutableStateOf(false) }
  var expandedDue by remember { mutableStateOf(false) }

  val totalDue = remember(members) {
    members.fold(BigDecimal.ZERO) { acc, m -> acc + m.due.coerceAtLeast(BigDecimal.ZERO) }
  }
  val totalPaid = remember(members) {
    members.fold(BigDecimal.ZERO) { acc, m -> acc + m.paid.coerceAtLeast(BigDecimal.ZERO) }
  }
  val denominator = remember(totalDue, totalPaid) {
    maxOf(totalDue, totalPaid, BigDecimal.ONE)
  }
  val rawCollectedFraction = remember(totalPaid, totalDue) {
    if (totalDue > BigDecimal.ZERO) {
      totalPaid.divide(totalDue, 4, java.math.RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else if (totalPaid > BigDecimal.ZERO) {
      1f
    } else {
      0f
    }
  }
  val revealProgress by animateFloatAsState(
    targetValue = if (animateIn) 1f else 0f,
    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
    label = "partnerDonutReveal",
  )
  val selectedMember = remember(members, selectedPartnerKey) {
    members.firstOrNull { it.userId.ifBlank { it.fullName } == selectedPartnerKey }
  }
  val arcColors = members.map { member -> avatarColorForName(member.fullName) }
  val segmentTargets = remember(members, denominator) {
    members.map { member ->
      member.paid.coerceAtLeast(BigDecimal.ZERO)
        .divide(denominator, 4, java.math.RoundingMode.HALF_UP)
        .toFloat()
        .coerceIn(0f, 1f) * 360f
    }
  }
  val trackColor = colors.surfaceSoft
  val hasGap = members.count { it.paid > BigDecimal.ZERO } > 1 || rawCollectedFraction < 0.995f
  val gapDeg = if (hasGap) 3f else 0f

  val arcStrokeWidths = members.mapIndexed { idx, member ->
    val key = member.userId.ifBlank { member.fullName }
    val targetStroke = if (selectedPartnerKey == key) 13.dp else 10.dp
    val animatedStroke by animateDpAsState(
      targetValue = targetStroke,
      animationSpec = tween(durationMillis = 220),
      label = "partnerArcStroke_$idx",
    )
    animatedStroke
  }
  val arcAlphas = members.mapIndexed { idx, member ->
    val key = member.userId.ifBlank { member.fullName }
    val targetAlpha = if (selectedPartnerKey == null || selectedPartnerKey == key) 1f else 0.28f
    val animatedAlpha by animateFloatAsState(
      targetValue = targetAlpha,
      animationSpec = tween(durationMillis = 220),
      label = "partnerArcAlpha_$idx",
    )
    animatedAlpha
  }

  val paidMembers = remember(members) {
    members
      .filter { it.paid > BigDecimal.ZERO }
      .sortedByDescending { it.paid }
  }
  val unpaidMembers = remember(members, currentUserId) {
    members
      .filter { it.toPayNow > BigDecimal.ZERO }
      .sortedByDescending { it.userId == currentUserId }
  }
  val remaining = (totalDue - totalPaid).coerceAtLeast(BigDecimal.ZERO)

  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val isNarrow = maxWidth < 330.dp || fontScale >= 1.3f
      val isWide = maxWidth >= 560.dp
      val donutSize = if (isWide) 100.dp else 90.dp
      val maxTopPaidRows = if (isWide) 4 else 3
      val hasPaidOverflow = paidMembers.size > maxTopPaidRows
      val topPaidVisible = if (hasPaidOverflow) paidMembers.take(maxTopPaidRows - 1) else paidMembers
      val hiddenPaid = if (hasPaidOverflow) paidMembers.drop(maxTopPaidRows - 1) else emptyList()
      val paidGridColumns = if (isWide) 3 else 2
      val dueGridColumns = if (isWide) 2 else 1
      val maxDueCollapsed = if (isWide) 4 else 3
      val dueVisible = if (expandedDue || unpaidMembers.size <= maxDueCollapsed) {
        unpaidMembers
      } else {
        unpaidMembers.take(maxDueCollapsed)
      }
      val hiddenDueCount = (unpaidMembers.size - dueVisible.size).coerceAtLeast(0)

      val donutContent: @Composable () -> Unit = {
        Box(
          modifier = Modifier.size(donutSize),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val maxStrokePx = 13.dp.toPx()
            val baseStrokePx = 10.dp.toPx()
            val inset = maxStrokePx / 2f + 2.dp.toPx()
            val arcSize = Size(
              width = (size.width - inset * 2f).coerceAtLeast(1f),
              height = (size.height - inset * 2f).coerceAtLeast(1f),
            )
            val topLeft = Offset(inset, inset)

            drawArc(
              color = trackColor,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = baseStrokePx, cap = StrokeCap.Round),
            )

            var startAngle = -90f
            segmentTargets.forEachIndexed { index, rawSweep ->
              val animatedSweep = rawSweep * revealProgress
              if (animatedSweep > 0.5f) {
                val adjustedSweep = (animatedSweep - gapDeg).coerceAtLeast(0.5f)
                drawArc(
                  color = arcColors[index].copy(alpha = arcAlphas[index]),
                  startAngle = startAngle + gapDeg / 2f,
                  sweepAngle = adjustedSweep,
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(
                    width = arcStrokeWidths[index].toPx(),
                    cap = if (adjustedSweep > 8f) StrokeCap.Round else StrokeCap.Butt,
                  ),
                )
                startAngle += animatedSweep
              }
            }
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 10.dp),
          ) {
            if (selectedMember != null) {
              val target = selectedMember.due.coerceAtLeast(BigDecimal.ONE)
              val mPct = (selectedMember.paid.divide(target, 4, java.math.RoundingMode.HALF_UP).toFloat() * 100f)
                .roundToInt()
                .coerceIn(0, 999)
              Text(
                text = shortPartnerName(selectedMember),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "$mPct%",
                style = CoShareTextStyles.monoAmount.copy(
                  fontSize = 16.sp,
                  fontWeight = FontWeight.ExtraBold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
              )
            } else {
              val displayedPct = (rawCollectedFraction * revealProgress * 100f).roundToInt()
              Text(
                text = "$displayedPct%",
                style = CoShareTextStyles.monoAmount.copy(
                  fontSize = 17.sp,
                  fontWeight = FontWeight.ExtraBold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
              )
              Text(
                text = stringResource(R.string.round_details_collected_center),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = colors.textMuted,
                maxLines = 1,
              )
            }
          }
        }
      }

      val summaryContent: @Composable (Modifier) -> Unit = { summaryModifier ->
        Column(
          modifier = summaryModifier,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (selectedMember != null) {
            val isMe = selectedMember.userId == currentUserId
            val displayName = shortPartnerName(selectedMember)
            val extraNotes = buildList {
              if (selectedMember.waived > BigDecimal.ZERO) {
                add(stringResource(R.string.round_details_waived, MoneyFormatter.format(selectedMember.waived, currency)))
              }
              if (selectedMember.carriedIn > BigDecimal.ZERO) {
                add(stringResource(R.string.round_details_carried, MoneyFormatter.format(selectedMember.carriedIn, currency)))
              }
              if (selectedMember.extra > BigDecimal.ZERO) {
                add(stringResource(R.string.round_details_extra, MoneyFormatter.format(selectedMember.extra, currency)))
              }
            }
            Text(
              text = if (isMe) "$displayName ${stringResource(R.string.details_you_tag)}" else displayName,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = MoneyFormatter.format(selectedMember.paid, currency),
              style = CoShareTextStyles.monoAmount.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
              ),
              color = colors.positive,
              maxLines = 1,
            )
            Text(
              text = stringResource(R.string.round_details_of_total, MoneyFormatter.format(selectedMember.due, currency)),
              style = MaterialTheme.typography.labelSmall.tabular(),
              color = colors.textMuted,
              maxLines = 1,
            )
            Text(
              text = if (selectedMember.toPayNow > BigDecimal.ZERO) {
                stringResource(R.string.round_details_to_pay, MoneyFormatter.format(selectedMember.toPayNow, currency))
              } else {
                stringResource(R.string.round_details_paid)
              },
              style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
              color = if (selectedMember.toPayNow > BigDecimal.ZERO) colors.warning else colors.positive,
              maxLines = 1,
            )
            if (extraNotes.isNotEmpty()) {
              Text(
                text = extraNotes.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (selectedMember.extra > BigDecimal.ZERO) colors.positive else colors.textSubtle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          } else {
            Text(
              text = stringResource(R.string.round_details_collected_label),
              style = CoShareTextStyles.microBadge,
              color = colors.textSubtle,
              maxLines = 1,
            )
            Text(
              text = MoneyFormatter.format(totalPaid, currency),
              style = CoShareTextStyles.monoAmount.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
              ),
              color = colors.textPrimary,
              maxLines = 1,
            )
            Text(
              text = stringResource(R.string.round_details_of_total, MoneyFormatter.format(totalDue, currency)),
              style = MaterialTheme.typography.labelSmall.tabular(),
              color = colors.textMuted,
              maxLines = 1,
            )
            Text(
              text = if (remaining > BigDecimal.ZERO) {
                stringResource(R.string.dashboard_left_label, MoneyFormatter.format(remaining, currency))
              } else {
                stringResource(R.string.round_details_paid)
              },
              style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
              color = if (remaining > BigDecimal.ZERO) colors.warning else colors.positive,
              maxLines = 1,
            )
            Text(
              text = stringResource(R.string.round_details_paid_short, paidCount, members.size) +
                (dueOnLabel?.let { " · $it" } ?: ""),
              style = MaterialTheme.typography.labelSmall.tabular(),
              color = colors.textSubtle,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (spentAgainstRound > BigDecimal.ZERO) {
              Text(
                text = stringResource(
                  R.string.summary_round_spent_format,
                  MoneyFormatter.format(spentAgainstRound, currency),
                ),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      val paidListContent: @Composable () -> Unit = {
        Column(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalAlignment = Alignment.End,
        ) {
          topPaidVisible.forEach { member ->
            val key = member.userId.ifBlank { member.fullName }
            val isSelected = selectedPartnerKey == key
            val rowAlpha = if (selectedPartnerKey == null || isSelected) 1f else 0.45f
            Row(
              modifier = Modifier
                .alpha(rowAlpha)
                .clip(CircleShape)
                .background(if (isSelected) colors.surfaceSoft else Color.Transparent)
                .clickable(role = Role.Button, onClick = { onSelectPartner(key) })
                .padding(horizontal = 4.dp, vertical = 1.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              PartnerAvatar(
                name = member.fullName,
                avatarUrl = avatarUrlsByUserId[member.userId],
                size = 22.dp,
              )
              Text(
                text = MoneyFormatter.format(member.paid, currency),
                style = MaterialTheme.typography.labelSmall.tabular().copy(
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          if (hiddenPaid.isNotEmpty()) {
            Surface(
              shape = CircleShape,
              color = colors.surfaceSoft,
              border = BorderStroke(1.dp, colors.surfaceBorder),
              modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = { expandedPaid = !expandedPaid }),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(
                  modifier = Modifier
                    .width((18 + ((hiddenPaid.take(2).size - 1).coerceAtLeast(0) * 12)).dp)
                    .height(18.dp),
                ) {
                  hiddenPaid.take(2).forEachIndexed { idx, member ->
                    PartnerAvatar(
                      name = member.fullName,
                      avatarUrl = avatarUrlsByUserId[member.userId],
                      size = 18.dp,
                      modifier = Modifier
                        .offset(x = (idx * 12).dp)
                        .zIndex((2 - idx).toFloat())
                        .border(1.5.dp, colors.card, CircleShape),
                    )
                  }
                }
                Text(
                  text = if (expandedPaid) {
                    stringResource(R.string.round_details_paid_hide)
                  } else {
                    "+${hiddenPaid.size}"
                  },
                  style = MaterialTheme.typography.labelSmall.tabular().copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = colors.project.primaryText,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .animateContentSize()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isNarrow) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            donutContent()
            summaryContent(Modifier.weight(1f))
          }
          if (paidMembers.isNotEmpty()) {
            PaidPartnerGrid(
              members = paidMembers,
              columns = 2,
              avatarUrlsByUserId = avatarUrlsByUserId,
              currency = currency,
              selectedPartnerKey = selectedPartnerKey,
              onSelectPartner = onSelectPartner,
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            donutContent()
            summaryContent(Modifier.weight(1f))
            if (paidMembers.isNotEmpty()) {
              paidListContent()
            }
          }
          if (expandedPaid && hiddenPaid.isNotEmpty()) {
            PaidPartnerGrid(
              members = hiddenPaid,
              columns = paidGridColumns,
              avatarUrlsByUserId = avatarUrlsByUserId,
              currency = currency,
              selectedPartnerKey = selectedPartnerKey,
              onSelectPartner = onSelectPartner,
            )
          }
        }

        if (unpaidMembers.isNotEmpty()) {
          CoShareDivider()

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            dueVisible.chunked(dueGridColumns).forEach { rowMembers ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowMembers.forEach { member ->
                  UnpaidPartnerDueRow(
                    member = member,
                    avatarUrl = avatarUrlsByUserId[member.userId],
                    isMe = member.userId == currentUserId,
                    isSelected = selectedPartnerKey == member.userId.ifBlank { member.fullName },
                    currency = currency,
                    showAction = !isClosed && (member.userId == currentUserId || canRecordForOthers),
                    onSelect = { onSelectPartner(member.userId.ifBlank { member.fullName }) },
                    onActionClick = { onPayDueForMember(member) },
                    modifier = Modifier.weight(1f),
                  )
                }
                if (rowMembers.size < dueGridColumns) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }

            if (unpaidMembers.size > maxDueCollapsed) {
              Text(
                text = if (expandedDue) {
                  stringResource(R.string.round_details_show_less)
                } else {
                  stringResource(R.string.round_details_show_more_due, hiddenDueCount)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colors.project.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(role = Role.Button, onClick = { expandedDue = !expandedDue })
                  .padding(vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PaidPartnerGrid(
  members: List<CapitalCallMemberDue>,
  columns: Int,
  avatarUrlsByUserId: Map<String, String?>,
  currency: String,
  selectedPartnerKey: String?,
  onSelectPartner: (String) -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    members.chunked(columns).forEach { rowMembers ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        rowMembers.forEach { member ->
          val key = member.userId.ifBlank { member.fullName }
          val isSelected = selectedPartnerKey == key
          Surface(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable(role = Role.Button, onClick = { onSelectPartner(key) }),
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected) colors.project.primarySoft else colors.surfaceSoft,
            border = if (isSelected) BorderStroke(1.dp, colors.project.primaryBorder) else null,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              PartnerAvatar(
                name = member.fullName,
                avatarUrl = avatarUrlsByUserId[member.userId],
                size = 20.dp,
              )
              Text(
                text = shortPartnerName(member),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = MoneyFormatter.format(member.paid, currency),
                style = MaterialTheme.typography.labelSmall.tabular().copy(
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colors.positive,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
        repeat(columns - rowMembers.size) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun UnpaidPartnerDueRow(
  member: CapitalCallMemberDue,
  avatarUrl: String?,
  isMe: Boolean,
  isSelected: Boolean,
  currency: String,
  showAction: Boolean,
  onSelect: () -> Unit,
  onActionClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(if (isSelected) colors.surfaceSoft else Color.Transparent)
      .clickable(role = Role.Button, onClick = onSelect)
      .padding(horizontal = 4.dp, vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    PartnerAvatar(
      name = member.fullName,
      avatarUrl = avatarUrl,
      size = 28.dp,
    )
    Text(
      text = shortPartnerName(member),
      style = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 13.sp,
        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
      ),
      color = colors.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = stringResource(R.string.round_details_due_amount, MoneyFormatter.format(member.toPayNow, currency)),
      style = MaterialTheme.typography.labelSmall.tabular().copy(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = colors.warning,
      maxLines = 1,
      softWrap = false,
    )
    if (showAction) {
      Surface(
        shape = CircleShape,
        color = if (isMe) colors.project.primary else colors.warningSoft,
        border = if (isMe) null else BorderStroke(1.dp, colors.warningBorder),
        modifier = Modifier
          .defaultMinSize(minWidth = 84.dp)
          .clip(CircleShape)
          .clickable(role = Role.Button, onClick = onActionClick),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
          Text(
            text = stringResource(
              if (isMe) R.string.summary_pay_due else R.string.round_details_record_due,
            ),
            style = CoShareTextStyles.microBadge.copy(
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = if (isMe) MaterialTheme.colorScheme.onPrimary else colors.warning,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

private fun shortPartnerName(member: CapitalCallMemberDue): String =
  if (member.isPlaceholder) member.fullName else member.fullName.substringBefore(" ")

@Composable
private fun RoundReceiptRow(
  entry: LedgerEntry,
  currency: String,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val isOutflow = entry.entryType == LedgerEntryType.EXPENSE ||
    entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT ||
    entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION
  val isInflow = entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT ||
    entry.entryType == LedgerEntryType.INCOME
  val amountColor = when {
    isOutflow -> colors.negative
    isInflow -> colors.positive
    else -> colors.info
  }
  val prefix = when {
    isOutflow -> "-"
    isInflow -> "+"
    else -> ""
  }
  val sourceText = when (entry.custody) {
    CustodyType.PERSONAL -> stringResource(R.string.add_entry_source_personal_title)
    CustodyType.HELD_CASH -> stringResource(R.string.add_entry_source_custody_title)
    CustodyType.VAULT, null -> stringResource(R.string.add_entry_source_vault_title)
  }
  val actor = (entry.attributedMemberName ?: entry.createdByName).substringBefore(" ")
  val iconRes = when (entry.entryType) {
    LedgerEntryType.CAPITAL_DEPOSIT -> R.drawable.ic_v2_down
    LedgerEntryType.EXPENSE -> R.drawable.ic_v2_up
    LedgerEntryType.INCOME -> R.drawable.ic_v2_spark
    else -> R.drawable.ic_v2_receipt
  }

  CoShareCard(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(
            when {
              isOutflow -> colors.negativeSoft
              isInflow -> colors.positiveSoft
              else -> colors.infoSoft
            },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = null,
          tint = amountColor,
          modifier = Modifier.size(16.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.description,
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${entry.occurredOn.format(ENTRY_DATE_FORMATTER)} · $actor · $sourceText",
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = "$prefix${MoneyFormatter.format(entry.amount.abs(), currency)}",
        style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = FontWeight.ExtraBold),
        color = amountColor,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloseRoundSettlementSheet(
  sheet: CloseRoundSheetState,
  currency: String,
  isClosing: Boolean,
  onAction: (ProjectDashboardAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val sheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  ModalBottomSheet(
    onDismissRequest = { if (!isClosing) onAction(ProjectDashboardAction.DismissCloseRoundSheet) },
    sheetState = sheetState,
    containerColor = colors.canvas,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = { CoShareSheetDragHandle() },
  ) {
    CoShareInheritFontScale {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.close_round_sheet_title, sheet.roundIndex).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.project.primaryText,
          )
          Text(
            text = sheet.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
          )
          Text(
            text = stringResource(R.string.close_round_sheet_subtitle, sheet.title),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
          )
        }

        if (sheet.memberDrafts.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.positive.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, colors.positive.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = stringResource(R.string.close_round_all_paid_message),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textPrimary,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else {
          Text(
            text = stringResource(R.string.close_round_unpaid_header, sheet.memberDrafts.size).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
          )
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sheet.memberDrafts.forEach { draft ->
              val remainingFormatted = MoneyFormatter.format(draft.remaining, currency)
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.surfaceBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CoShareAdaptiveSpaceBetween(
                    verticalSpacing = 4.dp,
                    leading = {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = draft.fullName,
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = FontWeight.SemiBold,
                          color = colors.textPrimary,
                        )
                        if (draft.isPlaceholder) {
                          Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.project.primarySoft,
                          ) {
                            Text(
                              text = stringResource(R.string.close_round_unjoined_badge),
                              style = MaterialTheme.typography.labelSmall,
                              color = colors.project.primaryText,
                              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                          }
                        }
                      }
                    },
                    trailing = {
                      Text(
                        text = stringResource(R.string.close_round_remaining_format, remainingFormatted),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                      )
                    },
                  )

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    CloseRoundOptionChip(
                      label = stringResource(R.string.close_round_action_paid_on_behalf),
                      selected = draft.paidOnBehalf,
                      enabled = !isClosing,
                      onClick = {
                        onAction(
                          ProjectDashboardAction.SetCloseRoundMemberPaidOnBehalf(
                            memberKey = draft.memberKey,
                            paidOnBehalf = true,
                          ),
                        )
                      },
                      modifier = Modifier.weight(1f),
                    )
                    CloseRoundOptionChip(
                      label = stringResource(R.string.close_round_action_not_paid),
                      selected = !draft.paidOnBehalf,
                      enabled = !isClosing,
                      onClick = {
                        onAction(
                          ProjectDashboardAction.SetCloseRoundMemberPaidOnBehalf(
                            memberKey = draft.memberKey,
                            paidOnBehalf = false,
                          ),
                        )
                      },
                      modifier = Modifier.weight(1f),
                    )
                  }

                  if (draft.paidOnBehalf) {
                    Text(
                      text = stringResource(R.string.close_round_paid_on_behalf_hint, remainingFormatted),
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.positive,
                    )
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(
                        modifier = Modifier
                          .weight(1f)
                          .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                      ) {
                        Text(
                          text = stringResource(R.string.close_round_carry_forward_label, remainingFormatted),
                          style = MaterialTheme.typography.bodyMedium,
                          color = colors.textPrimary,
                        )
                        if (!draft.carryForward) {
                          Text(
                            text = stringResource(R.string.close_round_carry_forward_off_hint, remainingFormatted),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning,
                          )
                        }
                      }
                      Switch(
                        checked = draft.carryForward,
                        enabled = !isClosing,
                        onCheckedChange = { checked ->
                          onAction(
                            ProjectDashboardAction.SetCloseRoundMemberCarryForward(
                              memberKey = draft.memberKey,
                              carryForward = checked,
                            ),
                          )
                        },
                      )
                    }
                  }
                }
              }
            }
          }
        }

        if (sheet.unspentVaultAmount > BigDecimal.ZERO) {
          val unspentFormatted = MoneyFormatter.format(sheet.unspentVaultAmount, currency)
          Text(
            text = stringResource(R.string.close_round_pool_header).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
          )
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceSoft,
            border = BorderStroke(1.dp, colors.surfaceBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(
                modifier = Modifier
                  .weight(1f)
                  .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.close_round_spend_pool_title, unspentFormatted),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.textPrimary,
                )
                Text(
                  text = stringResource(R.string.close_round_spend_pool_desc),
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.textMuted,
                )
              }
              Switch(
                checked = sheet.spendRemainingPool,
                enabled = !isClosing,
                onCheckedChange = { checked ->
                  onAction(ProjectDashboardAction.SetCloseRoundSpendRemainingPool(checked))
                },
              )
            }
          }
        }

        CoSharePrimaryButton(
          text = stringResource(R.string.close_round_confirm_cta),
          onClick = { onAction(ProjectDashboardAction.SubmitCloseRound) },
          useProjectAccent = true,
          isLoading = isClosing,
          modifier = Modifier.fillMaxWidth(),
        )
        CoShareOutlinedButton(
          onClick = { onAction(ProjectDashboardAction.DismissCloseRoundSheet) },
          enabled = !isClosing,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.common_cancel),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun CloseRoundOptionChip(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick),
    shape = RoundedCornerShape(10.dp),
    color = if (selected) colors.project.primarySoft else colors.card,
    border = BorderStroke(1.dp, if (selected) colors.project.primary else colors.surfaceBorder),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      color = if (selected) colors.project.primaryText else colors.textMuted,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 9.dp),
    )
  }
}

@Composable
private fun CapitalAheadBehindCard(
  members: List<MemberSummary>,
  currentUserId: String,
  currency: String,
  onRecordSettlement: () -> Unit,
) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 6.dp,
        leading = {
          Text(
            text = stringResource(R.string.summary_ahead_behind_title).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
          )
        },
        trailing = {
          Text(
            text = stringResource(R.string.summary_record_settlement),
            style = MaterialTheme.typography.labelMedium,
            color = colors.project.primaryText,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable(role = Role.Button, onClick = onRecordSettlement)
              .padding(horizontal = 4.dp, vertical = 2.dp),
          )
        },
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        members.forEach { member ->
          val isMe = member.userId == currentUserId
          CoShareAdaptiveSpaceBetween(
            verticalSpacing = 4.dp,
            leading = {
              Text(
                text = if (isMe) "${member.fullName} ${stringResource(R.string.details_you_tag)}" else member.fullName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            },
            trailing = {
              Text(
                text = MoneyFormatter.format(amount = member.capital, currency = currency),
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
              )
            },
          )
        }
      }
    }
  }
}

@Composable
private fun YourNetPositionCard(
  me: MemberSummary,
  currency: String,
) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.summary_your_put_in).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textMuted,
      )
      MoneyText(
        amount = me.capital,
        currencyCode = currency,
        style = MaterialTheme.typography.headlineMedium,
      )
      Text(
        text = stringResource(R.string.summary_your_put_in_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
      if (me.cashHeld.signum() > 0) {
        CoShareDivider()
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 2.dp,
          leading = {
            Text(
              text = stringResource(R.string.summary_cash_you_hold),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
            )
          },
          trailing = {
            MoneyText(
              amount = me.cashHeld,
              currencyCode = currency,
              style = MaterialTheme.typography.labelLarge,
            )
          },
        )
      }
    }
  }
}

@Composable
private fun AccentProgressBar(fraction: Float) {
  val colors = CoShareTheme.colors
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(8.dp)
      .clip(RoundedCornerShape(50))
      .background(colors.surfaceSoft),
  ) {
    if (fraction > 0f) {
      Box(
        modifier = Modifier
          .fillMaxWidth(fraction.coerceIn(0f, 1f))
          .height(8.dp)
          .clip(RoundedCornerShape(50))
          .background(colors.project.buttonGradient),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LedgerFeedTab(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
  Column(modifier = Modifier.fillMaxSize()) {
    PullToRefreshBox(
      isRefreshing = uiState.isRefreshing,
      onRefresh = { onAction(ProjectDashboardAction.Refresh) },
      modifier = Modifier.weight(1f),
    ) {
      if (uiState.isFeedLoading && uiState.feedEntries.isEmpty() && uiState.pendingOutboxEntries.isEmpty()) {
        FeedSkeleton()
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item(key = "feed_filters") {
        BoxWithConstraints(
          modifier = Modifier.fillMaxWidth().tourTarget(TourTarget.FEED_FILTERS),
        ) {
          if (maxWidth >= 312.dp * fontScale) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CoShareFilterPillTrigger(
                label = timeFilterLabel(uiState.feedFilter.timePeriod),
                isActive = uiState.feedFilter.timePeriod != FeedTimePeriod.THIS_MONTH,
                onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.TIME)) },
                modifier = Modifier.weight(1f),
              )
              CoShareFilterPillTrigger(
                label = partnerFilterLabel(uiState),
                isActive = uiState.feedFilter.memberUserId != null,
                onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.PERSON)) },
                modifier = Modifier.weight(1f),
              )
              CoShareFilterPillTrigger(
                label = entryTypeFilterLabel(uiState.feedFilter.entryType),
                isActive = uiState.feedFilter.entryType != null,
                onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.TYPE)) },
                modifier = Modifier.weight(1f),
              )
            }
          } else {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CoShareFilterPillTrigger(
                label = timeFilterLabel(uiState.feedFilter.timePeriod),
                isActive = uiState.feedFilter.timePeriod != FeedTimePeriod.THIS_MONTH,
                onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.TIME)) },
              )
              CoShareFilterPillTrigger(
                label = partnerFilterLabel(uiState),
                isActive = uiState.feedFilter.memberUserId != null,
                onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.PERSON)) },
              )
              CoShareFilterPillTrigger(
                label = entryTypeFilterLabel(uiState.feedFilter.entryType),
                isActive = uiState.feedFilter.entryType != null,
                onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.TYPE)) },
              )
            }
          }
        }
          }

          uiState.feedFilter.capitalCallId?.let { activeRoundId ->
            val roundNumber = uiState.roundNumbersById[activeRoundId] ?: 1
            item(key = "active_round_filter_chip") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
              ) {
                Surface(
                  onClick = { onAction(ProjectDashboardAction.FilterFeedByRound(null)) },
                  shape = RoundedCornerShape(50),
                  color = colors.project.primarySoft,
                  border = BorderStroke(1.dp, colors.project.primaryBorder),
                ) {
                  Text(
                    text = stringResource(R.string.feed_filter_round_chip, roundNumber),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.project.primaryText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }

          if (uiState.isFeedOfflineFallback) {
            item(key = "offline_notice") {
              Text(
                text = stringResource(R.string.home_offline_cache_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
            }
          }

          if (uiState.pendingOutboxEntries.isNotEmpty()) {
            item(key = "pending_sync_card") {
              PendingOutboxSection(
                entries = uiState.pendingOutboxEntries,
                currency = uiState.currency,
                onRetry = { onAction(ProjectDashboardAction.RetryOutboxEntry(it)) },
                onDiscard = { onAction(ProjectDashboardAction.DiscardOutboxEntry(it)) },
              )
            }
          }

          item(key = "subtotal_and_view_mode") {
            Box(modifier = Modifier.tourTarget(TourTarget.FEED_TOTALS)) {
FeedSubtotalRow(
              totalIn = uiState.feedTotalIn,
              totalOut = uiState.feedTotalOut,
              currency = uiState.currency,
              viewMode = uiState.feedViewMode,
              onSelectViewMode = { onAction(ProjectDashboardAction.SelectFeedViewMode(it)) },
            )
}
          }

          if (uiState.feedEntries.isEmpty()) {
            item(key = "feed_empty") {
              val isFiltered = uiState.hasActiveFeedFilter
              EmptyStateView(
                title = stringResource(
                  if (isFiltered) R.string.feed_empty_title else R.string.feed_empty_first_title,
                ),
                message = stringResource(
                  if (isFiltered) R.string.feed_empty_desc else R.string.feed_empty_first_desc,
                ),
                actionLabel = if (!isFiltered && uiState.canRecordMoney) {
                  stringResource(R.string.feed_empty_first_cta)
                } else {
                  null
                },
                onAction = if (!isFiltered && uiState.canRecordMoney) {
                  { onAction(ProjectDashboardAction.OpenAddEntry()) }
                } else {
                  null
                },
                secondaryActionLabel = if (isFiltered) {
                  stringResource(R.string.feed_empty_reset_filters)
                } else {
                  null
                },
                onSecondaryAction = if (isFiltered) {
                  { onAction(ProjectDashboardAction.ResetFeedFilters) }
                } else {
                  null
                },
                illustration = if (isFiltered) {
                  CoShareIllustrationKind.RECEIPTS_FILTER
                } else {
                  CoShareIllustrationKind.RECEIPTS_FIRST
                },
                currencyCode = uiState.currency,
                useProjectAccent = true,
              )
            }
          } else if (uiState.feedViewMode == FeedViewMode.MEMO) {
            item(key = "memo_register_card") {
              MemoRegisterCard(
                entries = uiState.feedEntries,
                currency = uiState.currency,
                roundNumbersById = uiState.roundNumbersById,
                onEntryClick = { onAction(ProjectDashboardAction.OpenEntryDetail(it)) },
              )
            }
          } else {
            items(uiState.feedEntries, key = { it.id }) { entry ->
              FeedEntryDetailCard(
                entry = entry,
                currency = uiState.currency,
                roundNumber = entry.capitalCallId?.let { uiState.roundNumbersById[it] },
                onClick = { onAction(ProjectDashboardAction.OpenEntryDetail(entry.id)) },
              )
            }
          }

          item(key = "show_cancelled_toggle") {
            TextButton(
              onClick = {
                onAction(ProjectDashboardAction.ShowCancelledEntries(!uiState.feedFilter.includeVoided))
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = stringResource(
                  if (uiState.feedFilter.includeVoided) R.string.feed_hide_cancelled else R.string.feed_show_cancelled,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
              )
            }
          }

          if (uiState.feedHasMore) {
            item(key = "load_more_feed") {
              CoShareOutlinedButton(
                onClick = { onAction(ProjectDashboardAction.LoadMoreFeed) },
                enabled = !uiState.isLoadingMoreFeed,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = stringResource(R.string.feed_load_more),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PendingOutboxSection(
  entries: List<LedgerEntry>,
  currency: String,
  onRetry: (String) -> Unit,
  onDiscard: (String) -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = colors.warningSoft,
    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.3f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.feed_pending_sync_banner, entries.size),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary,
      )
      entries.forEach { entry ->
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 6.dp,
          alignTrailingToEndWhenWrapped = true,
          leading = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = entry.description,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              SyncStatusBadge(status = entry.syncStatus)
              if (!entry.outboxErrorMessage.isNullOrBlank()) {
                Text(
                  text = entry.outboxErrorMessage,
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.negative,
                )
              }
            }
          },
          trailing = {
            Column(horizontalAlignment = Alignment.End) {
              MoneyText(
                amount = entry.amount,
                currencyCode = currency,
                style = MaterialTheme.typography.labelMedium,
              )
              entry.idempotencyKey?.let { key ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    text = stringResource(R.string.feed_pending_sync_retry),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.project.primaryText,
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .clickable(role = Role.Button) { onRetry(key) }
                      .padding(horizontal = 4.dp, vertical = 2.dp),
                  )
                  if (entry.syncStatus == SyncStatus.FAILED) {
                    Text(
                      text = stringResource(R.string.feed_pending_sync_discard),
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.negative,
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button) { onDiscard(key) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }
          },
        )
      }
    }
  }
}

@Composable
private fun FeedSubtotalRow(
  totalIn: BigDecimal,
  totalOut: BigDecimal,
  currency: String,
  viewMode: FeedViewMode,
  onSelectViewMode: (FeedViewMode) -> Unit,
) {
  val colors = CoShareTheme.colors
  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Each total gets half the card (label above the amount) so long amounts are never cut off.
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        FeedTotalColumn(
          label = stringResource(R.string.feed_total_in_label),
          amount = MoneyFormatter.format(totalIn, currency),
          valueColor = colors.project.primaryText,
          modifier = Modifier.weight(1f),
        )
        FeedTotalColumn(
          label = stringResource(R.string.feed_total_out_label),
          amount = MoneyFormatter.format(totalOut, currency),
          valueColor = colors.negative,
          modifier = Modifier.weight(1f),
        )
      }
      CoShareSegmentedControl(
        items = listOf(
          SegmentItem(FeedViewMode.MEMO, stringResource(R.string.feed_view_memo)),
          SegmentItem(FeedViewMode.CARDS, stringResource(R.string.feed_view_cards)),
        ),
        selectedKey = viewMode,
        onSelect = onSelectViewMode,
        useProjectAccent = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun FeedTotalColumn(
  label: String,
  amount: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = colors.textSubtle,
    )
    Text(
      text = amount,
      style = MaterialTheme.typography.titleMedium.tabular(),
      fontWeight = FontWeight.Bold,
      color = valueColor,
      softWrap = false,
    )
  }
}

@Composable
private fun MemoRegisterCard(
  entries: List<LedgerEntry>,
  currency: String,
  roundNumbersById: Map<String, Int>,
  onEntryClick: (String) -> Unit,
) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    CoShareAdaptiveSpaceBetween(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
      leading = {
        Text(
          text = stringResource(R.string.feed_memo_header_left).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = colors.textSubtle,
        )
      },
      trailing = {
        Text(
          text = stringResource(R.string.feed_memo_header_right).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = colors.textSubtle,
        )
      },
    )
    CoShareDivider()

    entries.forEachIndexed { index, entry ->
      val struck = entry.isVoided || entry.entryType == LedgerEntryType.REVERSAL
      val presentation = entryDisplayMeta(entry)
      val roundNumber = entry.capitalCallId?.let { roundNumbersById[it] }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(role = Role.Button) { onEntryClick(entry.id) }
          .alpha(if (struck) 0.55f else 1f)
          .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DirectionIconBadge(entry = entry)
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = entry.description,
              style = MaterialTheme.typography.labelMedium.copy(
                textDecoration = if (struck) TextDecoration.LineThrough else TextDecoration.None,
              ),
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (!entry.photoKey.isNullOrBlank()) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(colors.project.primary),
              )
            }
            if (entry.reviewFlag == "vault_overdrawn") {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(colors.warning),
              )
            }
          }
          val memoSub = buildString {
            append(entry.occurredOn.format(ENTRY_DATE_FORMATTER))
            append(" · ")
            append(entry.createdByName)
            if (roundNumber != null) {
              append(" · ")
              append(stringResource(R.string.feed_round_tag, roundNumber))
            }
          }
          Text(
            text = memoSub,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        // The source tag ("Project Cash", "Pocket"...) sits under the amount so the line on the
        // left stays on one row instead of wrapping.
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          MoneyText(
            amount = presentation.signedAmount,
            currencyCode = currency,
            includeSign = presentation.includeSign,
            tone = presentation.tone,
            style = MaterialTheme.typography.labelMedium,
          )
          Text(
            text = presentation.tagLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSubtle,
            maxLines = 1,
          )
        }
      }
      if (index < entries.lastIndex) {
        CoShareDivider()
      }
    }
  }
}

@Composable
private fun FeedEntryDetailCard(
  entry: LedgerEntry,
  currency: String,
  roundNumber: Int?,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val struck = entry.isVoided || entry.entryType == LedgerEntryType.REVERSAL
  val presentation = entryDisplayMeta(entry)
  val subtitle = buildString {
    append(entry.occurredOn.format(ENTRY_DATE_FORMATTER))
    append(" · ")
    append(entry.createdByName)
    if (roundNumber != null) {
      append(" · ")
      append(stringResource(R.string.feed_round_tag, roundNumber))
    }
    if (!entry.photoKey.isNullOrBlank()) append(stringResource(R.string.feed_card_receipt_tag))
  }
  CoShareCard(
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (struck) 0.65f else 1f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DirectionIconBadge(entry = entry)
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = entry.description,
          style = MaterialTheme.typography.titleSmall.copy(
            textDecoration = if (struck) TextDecoration.LineThrough else TextDecoration.None,
          ),
          color = colors.textPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        MoneyText(
          amount = presentation.signedAmount,
          currencyCode = currency,
          includeSign = presentation.includeSign,
          tone = presentation.tone,
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = presentation.tagLabel,
          style = MaterialTheme.typography.labelSmall,
          color = colors.textSubtle,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun DirectionIconBadge(entry: LedgerEntry) {
  val colors = CoShareTheme.colors
  val isVoid = entry.isVoided || entry.entryType == LedgerEntryType.REVERSAL
  val (iconRes, bg, fg) = when {
    isVoid -> Triple(R.drawable.ic_v2_x, colors.surfaceSoft, colors.textSubtle)
    entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT || entry.entryType == LedgerEntryType.INCOME ->
      Triple(R.drawable.ic_v2_down, colors.project.primarySoft, colors.project.primaryText)
    entry.entryType == LedgerEntryType.EXPENSE ||
      entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT ||
      entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION ->
      Triple(R.drawable.ic_v2_up, colors.negativeSoft, colors.negative)
    else -> Triple(R.drawable.ic_v2_swap, colors.surfaceSoft, colors.textMuted)
  }

  Box(
    modifier = Modifier
      .size(30.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(bg),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = null,
      tint = fg,
      modifier = Modifier.size(15.dp),
    )
  }
}

private data class EntryDisplayMeta(
  val tagLabel: String,
  val signedAmount: BigDecimal,
  val includeSign: Boolean,
  val tone: MoneyTone,
)

@Composable
private fun entryDisplayMeta(entry: LedgerEntry): EntryDisplayMeta {
  val voided = entry.isVoided || entry.entryType == LedgerEntryType.REVERSAL
  val tag = when {
    voided -> stringResource(R.string.feed_tag_voided)
    entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT -> stringResource(R.string.feed_custody_vault)
    entry.entryType == LedgerEntryType.HANDOVER -> stringResource(R.string.feed_tag_handover)
    entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT ||
      entry.entryType == LedgerEntryType.ADVANCE_TO_CAPITAL -> stringResource(R.string.feed_tag_payback)
    entry.entryType == LedgerEntryType.CAPITAL_SETTLEMENT -> stringResource(R.string.feed_tag_settlement)
    entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION -> stringResource(R.string.feed_tag_profit)
    entry.entryType == LedgerEntryType.SEAT_CLAIM -> stringResource(R.string.feed_tag_seat_claim)
    entry.custody == CustodyType.VAULT -> stringResource(R.string.feed_custody_vault)
    entry.custody == CustodyType.PERSONAL -> stringResource(R.string.feed_custody_pocket)
    entry.custody == CustodyType.HELD_CASH -> stringResource(R.string.feed_custody_held)
    else -> stringResource(R.string.feed_custody_vault)
  }

  return when {
    voided -> EntryDisplayMeta(tag, entry.amount, false, MoneyTone.VOIDED)
    entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT ->
      EntryDisplayMeta(tag, entry.amount, true, MoneyTone.PROJECT_ACCENT)
    entry.entryType == LedgerEntryType.INCOME ->
      EntryDisplayMeta(tag, entry.amount, true, MoneyTone.POSITIVE)
    entry.entryType == LedgerEntryType.EXPENSE ||
      entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT ||
      entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION ->
      EntryDisplayMeta(tag, entry.amount.negate(), true, MoneyTone.NEGATIVE)
    else -> EntryDisplayMeta(tag, entry.amount, false, MoneyTone.DEFAULT)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedFilterPickers(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
) {
  when (uiState.activeFeedMenu) {
    FeedFilterMenu.ROUND -> {
      val options = buildList<PickerOption<String?>> {
        add(PickerOption(null, stringResource(R.string.feed_filter_all_rounds)))
        uiState.capitalCalls
          .sortedByDescending { it.roundIndex }
          .forEach { display ->
            add(
              PickerOption(
                key = display.call.id,
                title = stringResource(R.string.feed_filter_round_label, display.roundIndex),
                subtitle = display.call.title,
              ),
            )
          }
      }
      CoShareBottomSheetPicker(
        title = stringResource(R.string.feed_picker_round),
        options = options,
        selectedKey = uiState.feedFilter.capitalCallId,
        onSelect = { onAction(ProjectDashboardAction.FilterFeedByRound(it)) },
        onDismiss = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(null)) },
      )
    }
    FeedFilterMenu.TIME -> {
      CoShareBottomSheetPicker(
        title = stringResource(R.string.feed_picker_time),
        options = listOf(
          PickerOption(FeedTimePeriod.TODAY, stringResource(R.string.feed_filter_today)),
          PickerOption(FeedTimePeriod.THIS_WEEK, stringResource(R.string.feed_filter_week)),
          PickerOption(FeedTimePeriod.THIS_MONTH, stringResource(R.string.feed_filter_month)),
          PickerOption(FeedTimePeriod.ALL_TIME, stringResource(R.string.feed_filter_all_time)),
          PickerOption(FeedTimePeriod.CUSTOM, stringResource(R.string.feed_filter_custom)),
        ),
        selectedKey = uiState.feedFilter.timePeriod,
        onSelect = { onAction(ProjectDashboardAction.SelectFeedTimePeriod(it)) },
        onDismiss = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(null)) },
      )
    }
    FeedFilterMenu.PERSON -> {
      val options = buildList<PickerOption<String?>> {
        add(PickerOption(null, stringResource(R.string.feed_filter_everyone)))
        if (uiState.currentUserId.isNotBlank()) {
          add(PickerOption(uiState.currentUserId, stringResource(R.string.feed_filter_my_entries)))
        }
        uiState.partnerFilterOptions
          .filter { it.userId != uiState.currentUserId }
          .forEach { add(PickerOption(it.userId, it.fullName)) }
      }
      CoShareBottomSheetPicker(
        title = stringResource(R.string.feed_picker_partner),
        options = options,
        selectedKey = uiState.feedFilter.memberUserId,
        onSelect = { onAction(ProjectDashboardAction.SelectFeedPartner(it)) },
        onDismiss = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(null)) },
      )
    }
    FeedFilterMenu.TYPE -> {
      CoShareBottomSheetPicker(
        title = stringResource(R.string.feed_picker_type),
        options = listOf<PickerOption<LedgerEntryType?>>(
          PickerOption(null, stringResource(R.string.feed_filter_all_types)),
          PickerOption(LedgerEntryType.CAPITAL_DEPOSIT, stringResource(R.string.feed_filter_deposits)),
          PickerOption(LedgerEntryType.EXPENSE, stringResource(R.string.feed_filter_expenses)),
          PickerOption(LedgerEntryType.INCOME, stringResource(R.string.feed_filter_sales)),
          PickerOption(LedgerEntryType.HANDOVER, stringResource(R.string.feed_filter_handovers)),
        ),
        selectedKey = uiState.feedFilter.entryType,
        onSelect = { onAction(ProjectDashboardAction.SelectFeedEntryType(it)) },
        onDismiss = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(null)) },
      )
    }
    null -> Unit
  }

  if (uiState.showCustomDatePicker) {
    val rangeState = rememberDateRangePickerState()
    DatePickerDialog(
      onDismissRequest = { onAction(ProjectDashboardAction.DismissCustomDatePicker) },
      confirmButton = {
        TextButton(
          onClick = {
            val start = rangeState.selectedStartDateMillis?.let {
              Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
            }
            val end = rangeState.selectedEndDateMillis?.let {
              Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
            } ?: start
            onAction(ProjectDashboardAction.ApplyCustomDateRange(start, end))
          },
        ) {
          Text(stringResource(R.string.common_done))
        }
      },
      dismissButton = {
        TextButton(onClick = { onAction(ProjectDashboardAction.DismissCustomDatePicker) }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    ) {
      DateRangePicker(state = rangeState, modifier = Modifier.height(420.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateCollectionRoundSheet(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  var showDueDatePicker by remember { mutableStateOf(false) }
  var showStartDatePicker by remember { mutableStateOf(false) }

  CoShareFormSheet(
    onDismiss = { onAction(ProjectDashboardAction.DismissCreateRoundSheet) },
    footer = {
      CoSharePrimaryButton(
        text = stringResource(
          if (uiState.editingRoundId != null) R.string.summary_round_save_changes else R.string.summary_round_submit,
        ),
        onClick = { onAction(ProjectDashboardAction.SubmitCreateRound) },
        isLoading = uiState.isCreatingRound,
        useProjectAccent = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
  ) {
    Text(
      text = stringResource(
        if (uiState.editingRoundId != null) R.string.summary_round_edit_title else R.string.summary_round_sheet_title,
      ),
      style = MaterialTheme.typography.titleMedium,
      color = colors.textPrimary,
    )

    CoShareTextField(
      label = stringResource(R.string.summary_round_title_label),
      value = uiState.roundTitleInput,
      onValueChange = { onAction(ProjectDashboardAction.UpdateRoundTitle(it)) },
      placeholder = stringResource(R.string.summary_round_title_placeholder),
      errorText = uiState.roundTitleError?.asString(),
      isRequired = true,
    )

    CoShareTextField(
      label = stringResource(R.string.summary_round_amount_label, uiState.currency),
      value = uiState.roundAmountInput,
      onValueChange = { onAction(ProjectDashboardAction.UpdateRoundAmount(it)) },
      placeholder = "5000",
      errorText = uiState.roundAmountError?.asString(),
      isRequired = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )

    CoShareOutlinedButton(
      onClick = { showDueDatePicker = true },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = uiState.roundDueOn?.format(ENTRY_DATE_FORMATTER)
          ?: stringResource(R.string.summary_round_due_date_label),
        style = MaterialTheme.typography.labelLarge,
      )
    }

    if (uiState.editingRoundId == null) Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.summary_round_earlier_label),
          style = MaterialTheme.typography.titleSmall,
          color = colors.textPrimary,
        )
        Text(
          text = stringResource(R.string.summary_round_earlier_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }
      Switch(
        checked = uiState.roundAlreadyHappened,
        onCheckedChange = { onAction(ProjectDashboardAction.SetRoundAlreadyHappened(it)) },
      )
    }
    if (uiState.roundAlreadyHappened) {
      CoShareOutlinedButton(
        onClick = { showStartDatePicker = true },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(
            R.string.summary_round_started_on,
            (uiState.roundStartedOn ?: LocalDate.now()).format(ENTRY_DATE_FORMATTER),
          ),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }

  if (showStartDatePicker) {
    val startPickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showStartDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val picked = startPickerState.selectedDateMillis?.let {
              Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
            }
            onAction(ProjectDashboardAction.UpdateRoundStartedOn(picked))
            showStartDatePicker = false
          },
        ) {
          Text(stringResource(R.string.common_done))
        }
      },
      dismissButton = {
        TextButton(onClick = { showStartDatePicker = false }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    ) {
      DatePicker(state = startPickerState)
    }
  }

  if (showDueDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDueDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val picked = pickerState.selectedDateMillis?.let {
              Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
            }
            onAction(ProjectDashboardAction.UpdateRoundDueOn(picked))
            showDueDatePicker = false
          },
        ) {
          Text(stringResource(R.string.common_done))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDueDatePicker = false }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeldSubmissionsSheet(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val sheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  ModalBottomSheet(
    onDismissRequest = { onAction(ProjectDashboardAction.DismissHeldSubmissionsSheet) },
    sheetState = sheetState,
    containerColor = colors.canvas,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = { CoShareSheetDragHandle() },
  ) {
    CoShareInheritFontScale {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
      Text(
        text = stringResource(R.string.summary_held_sheet_title),
        style = MaterialTheme.typography.titleMedium,
        color = colors.textPrimary,
      )
      uiState.pendingHeldSubmissions.forEach { sub ->
        CoShareCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CoShareAdaptiveSpaceBetween(
              verticalSpacing = 6.dp,
              alignTrailingToEndWhenWrapped = true,
              leading = {
                Column {
                  Text(
                    text = sub.description,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                  )
                  Text(
                    text = "${sub.submittedByName} · ${holdReasonLabel(sub)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                  )
                }
              },
              trailing = {
                MoneyText(
                  amount = sub.amount,
                  currencyCode = uiState.currency,
                  style = MaterialTheme.typography.titleSmall,
                )
              },
            )

            if (uiState.canApproveHeld) {
              val busy = uiState.decidingSubmissionId == sub.id
              CoShareAdaptiveButtonPair(
                secondaryButton = { btnModifier ->
                  CoShareOutlinedButton(
                    onClick = { onAction(ProjectDashboardAction.DecideHeldSubmission(sub.id, false)) },
                    enabled = !busy,
                    modifier = btnModifier,
                  ) {
                    Text(
                      text = stringResource(R.string.summary_held_decline),
                      style = MaterialTheme.typography.labelLarge,
                      textAlign = TextAlign.Center,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                },
                primaryButton = { btnModifier ->
                  CoSharePrimaryButton(
                    text = stringResource(R.string.summary_held_approve),
                    onClick = { onAction(ProjectDashboardAction.DecideHeldSubmission(sub.id, true)) },
                    enabled = !busy,
                    isLoading = busy,
                    useProjectAccent = true,
                    modifier = btnModifier,
                  )
                },
              )
            } else {
              SyncStatusBadge(status = SyncStatus.HELD_FOR_APPROVAL)
            }
          }
        }
      }
      }
    }
  }
}

@Composable
private fun holdReasonLabel(sub: HeldSubmission): String = when (sub.holdReason) {
  "project_archived" -> stringResource(R.string.summary_held_reason_archived)
  else -> stringResource(R.string.summary_held_reason_inactive)
}

@Composable
private fun timeFilterLabel(period: FeedTimePeriod): String = when (period) {
  FeedTimePeriod.TODAY -> stringResource(R.string.feed_filter_today)
  FeedTimePeriod.THIS_WEEK -> stringResource(R.string.feed_filter_week)
  FeedTimePeriod.THIS_MONTH -> stringResource(R.string.feed_filter_month)
  FeedTimePeriod.ALL_TIME -> stringResource(R.string.feed_filter_all_time)
  FeedTimePeriod.CUSTOM -> stringResource(R.string.feed_filter_custom)
}

@Composable
private fun partnerFilterLabel(uiState: ProjectDashboardUiState): String {
  val selectedId = uiState.feedFilter.memberUserId ?: return stringResource(R.string.feed_filter_everyone)
  if (selectedId == uiState.currentUserId) return stringResource(R.string.feed_filter_my_entries)
  return uiState.partnerFilterOptions.firstOrNull { it.userId == selectedId }?.fullName
    ?: stringResource(R.string.feed_filter_everyone)
}

@Composable
private fun entryTypeFilterLabel(type: LedgerEntryType?): String = when (type) {
  null -> stringResource(R.string.feed_filter_all_types)
  LedgerEntryType.CAPITAL_DEPOSIT -> stringResource(R.string.feed_filter_deposits)
  LedgerEntryType.EXPENSE -> stringResource(R.string.feed_filter_expenses)
  LedgerEntryType.INCOME -> stringResource(R.string.feed_filter_sales)
  LedgerEntryType.HANDOVER -> stringResource(R.string.feed_filter_handovers)
  else -> stringResource(R.string.feed_filter_all_types)
}

@Composable
private fun SummaryHubSkeleton() {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(156.dp),
      shape = RoundedCornerShape(24.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      ShimmerBox(modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(16.dp))
      ShimmerBox(modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(16.dp))
    }
    ShimmerBox(modifier = Modifier.fillMaxWidth().height(92.dp), shape = RoundedCornerShape(16.dp))
    ShimmerBox(modifier = Modifier.fillMaxWidth().height(124.dp), shape = RoundedCornerShape(16.dp))
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

@Composable
private fun FeedSkeleton() {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    ShimmerBox(modifier = Modifier.fillMaxWidth().height(42.dp), shape = RoundedCornerShape(14.dp))
    repeat(5) {
      ShimmerBox(modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(14.dp))
    }
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

private val ENTRY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)

@PreviewLightDark
@Composable
private fun ProjectDashboardSummaryPreview() {
  val sampleState = samplePreviewDashboardState(DashboardTab.SUMMARY)
  CoShareTheme(accentHex = sampleState.colorHex) {
    ProjectDashboardScreen(
      uiState = sampleState,
      onAction = {},
      onBackClick = {},
      snackbarHostState = remember { SnackbarHostState() },
    )
  }
}

@PreviewLightDark
@Composable
private fun ProjectDashboardFeedPreview() {
  val sampleState = samplePreviewDashboardState(DashboardTab.FEED)
  CoShareTheme(accentHex = sampleState.colorHex) {
    ProjectDashboardScreen(
      uiState = sampleState,
      onAction = {},
      onBackClick = {},
      snackbarHostState = remember { SnackbarHostState() },
    )
  }
}

private fun samplePreviewDashboardState(tab: DashboardTab): ProjectDashboardUiState {
  val members = listOf(
    MemberSummary(
      memberId = "m-1",
      userId = "u-1",
      fullName = "Tanvir Rahman",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Organizer",
      capital = BigDecimal("21500.00"),
      profitShare = BigDecimal("3700.00"),
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal("1200.00"),
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("26400.00"),
      capitalGap = BigDecimal("1500.00"),
    ),
    MemberSummary(
      memberId = "m-2",
      userId = "u-2",
      fullName = "Rahim Uddin",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Partner",
      capital = BigDecimal("20000.00"),
      profitShare = BigDecimal("3400.00"),
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal.ZERO,
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("23400.00"),
      capitalGap = BigDecimal.ZERO,
    ),
    MemberSummary(
      memberId = "m-3",
      userId = "u-3",
      fullName = "Karim Mia",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Partner",
      capital = BigDecimal("18500.00"),
      profitShare = BigDecimal("3100.00"),
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal.ZERO,
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("21600.00"),
      capitalGap = BigDecimal("-1500.00"),
    ),
  )
  val call = CapitalCall(
    id = "cc-1",
    projectId = "p-1",
    title = "Feed & Fertilizer Call",
    amountPerMember = BigDecimal("5000.00"),
    dueOn = LocalDate.of(2026, 12, 15),
    status = CapitalCallStatus.OPEN,
    createdBy = "u-1",
    createdAt = Instant.EPOCH,
    members = listOf(
      CapitalCallMemberDue("u-1", "Tanvir Rahman", null, BigDecimal("21500"), BigDecimal("6500"), BigDecimal("3000"), BigDecimal("3500")),
      CapitalCallMemberDue("u-2", "Rahim Uddin", null, BigDecimal("20000"), BigDecimal("13500"), BigDecimal("10000"), BigDecimal("3500")),
    ),
  )
  val entries = listOf(
    LedgerEntry(
      id = "e-1",
      projectId = "p-1",
      entryType = LedgerEntryType.CAPITAL_DEPOSIT,
      custody = CustodyType.VAULT,
      description = "Capital Deposit · Round #2",
      occurredOn = LocalDate.of(2026, 12, 5),
      photoKey = "receipts/1.jpg",
      capitalCallId = "cc-1",
      createdBy = "u-1",
      createdByName = "Tanvir",
      attributedMemberId = "u-1",
      attributedMemberName = "Tanvir",
      clientRecordedAt = Instant.EPOCH,
      createdAt = Instant.EPOCH,
      reversesEntryId = null,
      reversedByEntryId = null,
      reversalReason = null,
      reviewFlag = null,
      isVoided = false,
      amount = BigDecimal("4000.00"),
    ),
    LedgerEntry(
      id = "e-2",
      projectId = "p-1",
      entryType = LedgerEntryType.EXPENSE,
      custody = CustodyType.PERSONAL,
      description = "Urea Fertilizer (4 bags)",
      occurredOn = LocalDate.of(2026, 12, 4),
      photoKey = "receipts/2.jpg",
      capitalCallId = null,
      createdBy = "u-2",
      createdByName = "Rahim",
      attributedMemberId = "u-2",
      attributedMemberName = "Rahim",
      clientRecordedAt = Instant.EPOCH,
      createdAt = Instant.EPOCH,
      reversesEntryId = null,
      reversedByEntryId = null,
      reversalReason = null,
      reviewFlag = null,
      isVoided = false,
      amount = BigDecimal("1200.00"),
    ),
    LedgerEntry(
      id = "e-3",
      projectId = "p-1",
      entryType = LedgerEntryType.INCOME,
      custody = CustodyType.HELD_CASH,
      description = "Harvest Batch A Sale",
      occurredOn = LocalDate.of(2026, 12, 4),
      photoKey = null,
      capitalCallId = null,
      createdBy = "u-3",
      createdByName = "Karim",
      attributedMemberId = "u-3",
      attributedMemberName = "Karim",
      clientRecordedAt = Instant.EPOCH,
      createdAt = Instant.EPOCH,
      reversesEntryId = null,
      reversedByEntryId = null,
      reversalReason = null,
      reviewFlag = null,
      isVoided = false,
      amount = BigDecimal("12000.00"),
    ),
  )
  return ProjectDashboardUiState(
    projectId = "p-1",
    projectName = "Bogra Agro Batch 01",
    currency = "BDT",
    colorHex = "#0891B2",
    memberCount = 4,
    roleName = "Organizer",
    isOrganizer = true,
    canManageCapitalCalls = true,
    canDistributeProfit = true,
    canApproveHeld = true,
    currentUserId = "u-1",
    currentUserName = "Tanvir Hossain",
    activeTab = tab,
    isSummaryLoading = false,
    summary = ProjectSummary(
      projectId = "p-1",
      currency = "BDT",
      vaultBalance = BigDecimal("48500.00"),
      isVaultDeficit = false,
      totalCapital = BigDecimal("78500.00"),
      targetCapital = BigDecimal("100000.00"),
      totalRevenue = BigDecimal("32000.00"),
      totalExpenses = BigDecimal("18500.00"),
      netProfit = BigDecimal("13500.00"),
      averageActiveCapital = BigDecimal("20000.00"),
      members = members,
    ),
    mySummary = members.first(),
    myProfitSharePercentLabel = "27.5",
    goalDisplay = SummaryGoalDisplay(
      targetAmount = BigDecimal("100000.00"),
      raisedAmount = BigDecimal("78500.00"),
      progressFraction = 0.785f,
      percentLabel = "78.5",
      endDateLabel = "30 Apr 2027",
    ),
    capitalCalls = listOf(
      CapitalCallDisplay(
        call = call,
        roundIndex = 2,
        totalCollected = BigDecimal("13000.00"),
        totalDue = BigDecimal("20000.00"),
        progressFraction = 0.65f,
        myRemainingDue = BigDecimal("3500.00"),
      ),
    ),
    isFeedLoading = false,
    feedEntries = entries,
    feedTotalIn = BigDecimal("16000.00"),
    feedTotalOut = BigDecimal("1200.00"),
  )
}
