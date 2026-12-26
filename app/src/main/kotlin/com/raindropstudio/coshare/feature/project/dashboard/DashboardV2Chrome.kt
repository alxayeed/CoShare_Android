package com.raindropstudio.coshare.feature.project.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareCircleIconButton
import com.raindropstudio.coshare.core.ui.component.CoShareDangerButton
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareSegmentedControl
import com.raindropstudio.coshare.core.ui.component.CoShareSoftButton
import com.raindropstudio.coshare.core.ui.component.EmptyStateVariant
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.ProfileAvatarButton
import com.raindropstudio.coshare.core.ui.component.ProjectSwitcherTrigger
import com.raindropstudio.coshare.core.ui.component.SegmentItem
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.component.avatarColorForName
import com.raindropstudio.coshare.core.ui.component.distinctAvatarColors
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.HeldSubmission
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val RoundDueFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

/**
 * V2 top bar: Back arrow on left, Project Switcher trigger, and consistent Profile avatar button on right.
 */
@Composable
internal fun DashboardV2TopBar(
  uiState: ProjectDashboardUiState,
  onBackClick: () -> Unit,
  onOpenSwitcher: () -> Unit,
  onProfileClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val roleText = uiState.roleName.ifBlank { stringResource(R.string.common_role_partner) }
  val subtitle = pluralStringResource(
    R.plurals.common_partners_count,
    uiState.memberCount,
    uiState.memberCount,
  ) + " · " + roleText

  Row(
    modifier = modifier
      .fillMaxWidth()
      .background(colors.canvas)
      .statusBarsPadding()
      .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    CoShareCircleIconButton(
      onClick = onBackClick,
      contentDescription = stringResource(R.string.common_back),
      iconRes = R.drawable.ic_v2_back,
    )

    ProjectSwitcherTrigger(
      projectName = uiState.projectName.ifBlank { stringResource(R.string.app_name) },
      subtitle = subtitle,
      onClick = onOpenSwitcher,
      modifier = Modifier.weight(1f),
    )

    ProfileAvatarButton(
      name = uiState.currentUserName.ifBlank { stringResource(R.string.app_name) },
      avatarUrl = uiState.currentUserAvatarUrl,
      onClick = onProfileClick,
    )
  }
}

@Composable
internal fun PeopleV2Tab(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
    ) {
      CoShareSegmentedControl(
        items = listOf(
          SegmentItem(PeopleTab.COLLECTIONS, stringResource(R.string.dashboard_people_tab_collections)),
          SegmentItem(PeopleTab.PARTNERS, stringResource(R.string.dashboard_people_tab_partners)),
        ),
        selectedKey = uiState.peopleTab,
        onSelect = { onAction(ProjectDashboardAction.SelectPeopleTab(it)) },
        useProjectAccent = false,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    when (uiState.peopleTab) {
      PeopleTab.COLLECTIONS -> CollectionsV2Content(
        uiState = uiState,
        onAction = onAction,
        modifier = Modifier.weight(1f),
      )
      PeopleTab.PARTNERS -> PartnersV2Content(
        uiState = uiState,
        onAction = onAction,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun CollectionsV2Content(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val orderedRounds = uiState.capitalCalls.sortedWith(
    compareBy<CapitalCallDisplay> { it.call.status != CapitalCallStatus.OPEN }
      .thenByDescending { it.roundIndex },
  )
  val chronologicalRounds = uiState.capitalCalls.sortedBy { it.roundIndex }
  val roundCollectedTotal = chronologicalRounds.fold(BigDecimal.ZERO) { acc, round ->
    acc + round.totalCollected
  }
  val totalCollections = uiState.summary?.totalCapital ?: roundCollectedTotal
  val outsideRoundsTotal = (totalCollections - roundCollectedTotal).coerceAtLeast(BigDecimal.ZERO)
  val myOpenRoundWithDue = orderedRounds.firstOrNull {
    it.call.status == CapitalCallStatus.OPEN && it.myRemainingDue > BigDecimal.ZERO
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (myOpenRoundWithDue != null) {
      item(key = "collections_my_due_nudge") {
        OverviewNudgeCard(
          title = stringResource(
            R.string.dashboard_overview_due_title,
            MoneyFormatter.format(myOpenRoundWithDue.myRemainingDue, uiState.currency),
          ),
          subtitle = stringResource(
            R.string.dashboard_overview_due_sub,
            myOpenRoundWithDue.call.title,
            myOpenRoundWithDue.roundIndex,
          ),
          ctaLabel = stringResource(R.string.summary_pay_due),
          isAccent = true,
          iconRes = R.drawable.ic_v2_calendar,
          onClick = {
            onAction(
              ProjectDashboardAction.OpenAddEntry(
                initialType = if (myOpenRoundWithDue.isPreviousRound) "expense" else "deposit",
                initialAmount = myOpenRoundWithDue.myRemainingDue.stripTrailingZeros().toPlainString(),
                initialRoundId = myOpenRoundWithDue.call.id,
                initialTargetKey = uiState.currentUserId,
                lockTarget = true,
                payDueMode = true,
              ),
            )
          },
        )
      }
    }

    if (uiState.summary != null || chronologicalRounds.isNotEmpty()) {
      item(key = "collections_overview_summary") {
        CollectionsSummaryCard(
          totalCollections = totalCollections,
          chronologicalRounds = chronologicalRounds,
          outsideRoundsTotal = outsideRoundsTotal,
          currency = uiState.currency,
        )
      }
    }

    item(key = "collections_header") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.collections_section_title),
          style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = colors.textMuted,
        )
        if (uiState.canManageCapitalCalls) {
          Text(
            text = stringResource(R.string.dashboard_new_round),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.project.primaryText,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable(role = Role.Button) { onAction(ProjectDashboardAction.OpenCreateRoundSheet) }
              .padding(horizontal = 6.dp, vertical = 4.dp),
          )
        }
      }
    }

    if ((uiState.isCapitalCallsLoading || uiState.isSummaryLoading) && orderedRounds.isEmpty()) {
      item(key = "rounds_loading") {
        ShimmerFillRows(modifier = Modifier.height(260.dp))
      }
    } else if (orderedRounds.isEmpty()) {
      item(key = "no_rounds") {
        EmptyStateView(
          title = stringResource(R.string.collections_empty_title),
          message = stringResource(
            if (uiState.canManageCapitalCalls) {
              R.string.collections_empty_organizer_desc
            } else {
              R.string.collections_empty_partner_desc
            },
          ),
          actionLabel = if (uiState.canManageCapitalCalls) {
            stringResource(R.string.collections_empty_cta)
          } else {
            null
          },
          onAction = if (uiState.canManageCapitalCalls) {
            { onAction(ProjectDashboardAction.OpenCreateRoundSheet) }
          } else {
            null
          },
          variant = EmptyStateVariant.HERO,
          illustration = CoShareIllustrationKind.COLLECTIONS,
          currencyCode = uiState.currency,
          useProjectAccent = true,
        )
      }
    } else {
      items(
        items = orderedRounds,
        key = { "collection_${it.call.id}" },
      ) { round ->
        CollectionSummaryCard(
          display = round,
          currency = uiState.currency,
          onOpenDetails = { onAction(ProjectDashboardAction.OpenRoundDetails(round.call.id)) },
        )
      }
    }
  }
}

@Composable
private fun CollectionsSummaryCard(
  totalCollections: BigDecimal,
  chronologicalRounds: List<CapitalCallDisplay>,
  outsideRoundsTotal: BigDecimal,
  currency: String,
) {
  val colors = CoShareTheme.colors
  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.collections_total_label),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
          maxLines = 1,
        )
        Text(
          text = MoneyFormatter.format(totalCollections, currency),
          style = MaterialTheme.typography.titleMedium.tabular().copy(
            fontWeight = FontWeight.ExtraBold,
          ),
          color = colors.textPrimary,
          maxLines = 1,
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        chronologicalRounds.forEach { round ->
          CollectionBreakdownChip(
            label = stringResource(R.string.collections_round_short_label, round.roundIndex),
            amountText = MoneyFormatter.format(round.totalCollected, currency),
            highlighted = round.call.status == CapitalCallStatus.OPEN,
          )
        }
        CollectionBreakdownChip(
          label = stringResource(R.string.collections_outside_rounds_label),
          amountText = MoneyFormatter.format(outsideRoundsTotal, currency),
          highlighted = false,
        )
      }
    }
  }
}

@Composable
private fun CollectionBreakdownChip(
  label: String,
  amountText: String,
  highlighted: Boolean,
) {
  val colors = CoShareTheme.colors
  Surface(
    shape = RoundedCornerShape(9.dp),
    color = if (highlighted) colors.project.primarySoft else colors.surfaceSoft,
    border = BorderStroke(
      1.dp,
      if (highlighted) colors.project.primaryBorder else colors.surfaceBorder,
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = if (highlighted) colors.project.primaryText else colors.textMuted,
        maxLines = 1,
      )
      Text(
        text = amountText,
        style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
        color = colors.textPrimary,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun CollectionSummaryCard(
  display: CapitalCallDisplay,
  currency: String,
  onOpenDetails: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val isClosed = display.call.status == CapitalCallStatus.CLOSED
  val pct = (display.progressFraction.coerceIn(0f, 1f) * 100f).toInt()
  val leftAmount = (display.totalDue - display.totalCollected).coerceAtLeast(BigDecimal.ZERO)
  val paidCount = display.call.members.count { it.toPayNow <= BigDecimal.ZERO }
  val totalMembers = display.call.members.size

  CoShareCard(
    onClick = onOpenDetails,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 11.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      // Top row: Round label + status pill + per-partner amount + % badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "ROUND #${display.roundIndex}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isClosed) colors.textMuted else colors.project.primaryText,
            maxLines = 1,
          )
          Surface(
            shape = CircleShape,
            color = if (isClosed) colors.surfaceSoft else colors.project.primarySoft,
            border = BorderStroke(
              1.dp,
              if (isClosed) colors.surfaceBorder else colors.project.primaryBorder,
            ),
          ) {
            Text(
              text = stringResource(
                if (isClosed) R.string.summary_round_locked_badge else R.string.collections_open_badge,
              ),
              style = CoShareTextStyles.microBadge,
              color = if (isClosed) colors.textMuted else colors.project.primaryText,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
            )
          }
          Text(
            text = "· " + stringResource(
              R.string.dashboard_each_chip,
              MoneyFormatter.format(display.call.amountPerMember, currency),
            ),
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = colors.textSubtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(50),
          color = if (pct >= 100) colors.positiveSoft else colors.surfaceSoft,
          border = BorderStroke(
            1.dp,
            if (pct >= 100) colors.positiveBorder else colors.surfaceBorder,
          ),
        ) {
          Text(
            text = "$pct%",
            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
            color = if (pct >= 100) colors.positive else colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp),
          )
        }
      }

      // Title (full width, never squeezed by collected/total amounts)
      Text(
        text = display.call.title,
        style = MaterialTheme.typography.titleSmall.copy(
          fontSize = 15.sp,
          fontWeight = FontWeight.ExtraBold,
        ),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
      )

      V2ProgressTrack(
        fraction = display.progressFraction,
        fillBrush = if (isClosed && pct < 100) null else colors.project.buttonGradient,
        fillColor = if (pct >= 100) colors.positive else colors.textSubtle,
        height = 6.dp,
      )

      // Amounts row: collected / total · left or Paid ✓
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = MoneyFormatter.format(display.totalCollected, currency) +
            " / " + MoneyFormatter.format(display.totalDue, currency),
          style = CoShareTextStyles.monoAmount.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = colors.textPrimary,
          maxLines = 1,
          softWrap = false,
        )
        Text(
          text = if (leftAmount > BigDecimal.ZERO) {
            stringResource(
              R.string.dashboard_left_label,
              MoneyFormatter.format(leftAmount, currency),
            )
          } else {
            stringResource(R.string.round_details_paid)
          },
          style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
          color = if (leftAmount > BigDecimal.ZERO) colors.warning else colors.positive,
          maxLines = 1,
          softWrap = false,
        )
      }

      // Footer: mockup-style avatar ring stack + paid/due status + Details chevron
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (display.call.members.isNotEmpty()) {
            val previewMembers = display.call.members.take(4)
            val avatarColors = distinctAvatarColors(previewMembers.map { it.fullName })
            val ringSize = 35.dp
            val step = 25.dp
            Box(
              modifier = Modifier.width(ringSize + step * (previewMembers.size - 1)),
              contentAlignment = Alignment.CenterStart,
            ) {
              previewMembers.forEachIndexed { idx, m ->
                val isDone = m.toPayNow <= BigDecimal.ZERO
                Box(
                  modifier = Modifier
                    .offset(x = step * idx)
                    .size(ringSize)
                    .alpha(if (isDone) 0.88f else 0.50f)
                    .border(width = 1.5.dp, color = colors.card, shape = CircleShape)
                    .padding(1.5.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  PartnerAvatar(
                    name = m.fullName,
                    avatarUrl = m.avatarUrl,
                    size = 32.dp,
                    backgroundColor = avatarColors[idx],
                    singleInitial = true,
                  )
                }
              }
            }
          }
          val duePart = display.call.dueOn?.let {
            " · " + stringResource(R.string.round_details_due_on, it.format(RoundDueFormatter))
          }.orEmpty()
          Text(
            text = "$paidCount of $totalMembers paid$duePart",
            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.dashboard_details_button),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.project.primaryText,
            maxLines = 1,
            softWrap = false,
          )
          Icon(
            painter = painterResource(R.drawable.ic_v2_chev_right),
            contentDescription = null,
            tint = colors.project.primaryText,
            modifier = Modifier.size(12.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PartnersV2Content(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val summary = uiState.summary
  val activeMembers = summary?.members?.filter { it.status == MembershipStatus.ACTIVE }.orEmpty()
  val totalPutIn = activeMembers.fold(BigDecimal.ZERO) { acc, m ->
    acc + m.capital.coerceAtLeast(BigDecimal.ZERO)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Inline amber Waiting for Review card at top ONLY when Organizer has pending held submissions
    if (uiState.canApproveHeld && uiState.pendingHeldSubmissions.isNotEmpty()) {
      item(key = "waiting_review_card") {
        InlineWaitingReviewCard(
          submissions = uiState.pendingHeldSubmissions,
          currency = uiState.currency,
          decidingId = uiState.decidingSubmissionId,
          onDecide = { id, approve -> onAction(ProjectDashboardAction.DecideHeldSubmission(id, approve)) },
        )
      }
    }

    if (uiState.isSummaryLoading && activeMembers.size <= 1) {
      item(key = "partners_loading") {
        ShimmerFillRows(modifier = Modifier.height(260.dp))
      }
      return@LazyColumn
    }

    // Solo-member empty state matching the V2 Partners empty mockup
    if (activeMembers.size <= 1) {
      item(key = "partners_solo_empty") {
        val canInvite = uiState.isOrganizer || uiState.canEditProject
        EmptyStateView(
          title = stringResource(R.string.partners_empty_title),
          message = stringResource(
            if (canInvite) {
              R.string.partners_empty_organizer_desc
            } else {
              R.string.partners_empty_partner_desc
            },
          ),
          actionLabel = if (canInvite) stringResource(R.string.partners_empty_cta) else null,
          onAction = if (canInvite) {
            { onAction(ProjectDashboardAction.OpenInvitePartners) }
          } else {
            null
          },
          variant = EmptyStateVariant.HERO,
          illustration = CoShareIllustrationKind.PARTNERS,
          currencyCode = uiState.currency,
          useProjectAccent = true,
        )
      }
      return@LazyColumn
    }

    // Total Put In card
    item(key = "total_put_in") {
      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.dashboard_total_put_in),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSubtle,
          )
          Text(
            text = MoneyFormatter.format(totalPutIn, uiState.currency),
            style = CoShareTextStyles.displayMedium,
            color = colors.textPrimary,
          )
          Text(
            text = stringResource(R.string.dashboard_total_put_in_sub),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
          )
        }
      }
    }

    val maxPutIn = activeMembers.maxOfOrNull { it.capital.coerceAtLeast(BigDecimal.ZERO) } ?: BigDecimal.ZERO
    items(activeMembers, key = { "partner_${it.memberId}" }) { member ->
      val cap = member.capital.coerceAtLeast(BigDecimal.ZERO)
      val shareFraction = if (totalPutIn > BigDecimal.ZERO) {
        cap.divide(totalPutIn, 4, RoundingMode.HALF_UP)
          .toFloat()
          .coerceIn(0f, 1f)
      } else {
        0f
      }
      val barFraction = if (maxPutIn > BigDecimal.ZERO) {
        cap.divide(maxPutIn, 4, RoundingMode.HALF_UP)
          .toFloat()
          .coerceIn(0f, 1f)
      } else {
        0f
      }
      PartnerStandingCard(
        member = member,
        shareFraction = shareFraction,
        barFraction = barFraction,
        isMe = member.userId == uiState.currentUserId,
        currency = uiState.currency,
        onHandOver = {
          onAction(
            ProjectDashboardAction.OpenAddEntry(
              initialType = "handover",
              initialAmount = member.cashHeld.stripTrailingZeros().toPlainString(),
            ),
          )
        },
      )
    }

    item(key = "invite_partner_cta") {
      CoShareSoftButton(
        text = stringResource(R.string.details_invite_partners_header),
        onClick = { onAction(ProjectDashboardAction.OpenInvitePartners) },
        leadingIcon = {
          Icon(
            painter = painterResource(R.drawable.ic_v2_user_plus),
            contentDescription = null,
            tint = colors.project.primaryText,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun InlineWaitingReviewCard(
  submissions: List<HeldSubmission>,
  currency: String,
  decidingId: String?,
  onDecide: (String, Boolean) -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = colors.warningSoft,
    border = BorderStroke(1.dp, colors.warningBorder),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_v2_alert),
          contentDescription = null,
          tint = colors.warning,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.dashboard_waiting_review),
          style = MaterialTheme.typography.labelSmall,
          color = colors.warning,
        )
      }

      submissions.forEach { sub ->
        val busy = decidingId == sub.id
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = sub.description.ifBlank { sub.submittedByName },
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.textPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = sub.submittedByName,
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.textMuted,
                )
              }
              Text(
                text = MoneyFormatter.format(sub.amount, currency),
                style = CoShareTextStyles.monoAmount,
                color = colors.textPrimary,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CoShareDangerButton(
                text = stringResource(R.string.summary_held_decline),
                onClick = { onDecide(sub.id, false) },
                enabled = !busy,
                modifier = Modifier.weight(1f),
              )
              CoSharePrimaryButton(
                text = stringResource(R.string.summary_held_approve),
                onClick = { onDecide(sub.id, true) },
                enabled = !busy,
                isLoading = busy,
                useProjectAccent = true,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PartnerStandingCard(
  member: MemberSummary,
  shareFraction: Float,
  barFraction: Float,
  isMe: Boolean,
  currency: String,
  onHandOver: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val pct = (shareFraction * 100f).roundToInt()
  val firstName = member.fullName.trim().substringBefore(' ').ifBlank { member.fullName }

  CoShareCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PartnerAvatar(
          name = member.fullName,
          avatarUrl = member.avatarUrl,
          size = 36.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isMe) "${member.fullName} (You)" else member.fullName,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${member.roleName} · $pct%",
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = colors.textMuted,
          )
        }
        Text(
          text = MoneyFormatter.format(member.capital, currency),
          style = CoShareTextStyles.monoAmount,
          color = colors.textPrimary,
        )
      }

      V2ProgressTrack(
        fraction = barFraction,
        fillColor = avatarColorForName(member.fullName),
        height = 5.dp,
      )

      if (member.cashHeld > BigDecimal.ZERO) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = colors.warningSoft,
          border = BorderStroke(1.dp, colors.warningBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = (if (isMe) {
                stringResource(R.string.dashboard_cash_with_me)
              } else {
                stringResource(R.string.dashboard_cash_with_name, firstName)
              }) + ": " + MoneyFormatter.format(member.cashHeld, currency),
              style = MaterialTheme.typography.labelMedium.tabular(),
              color = colors.warning,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (isMe) {
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                onClick = onHandOver,
                shape = RoundedCornerShape(8.dp),
                color = colors.warning,
              ) {
                Text(
                  text = stringResource(R.string.dashboard_hand_over),
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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
internal fun V2ProgressTrack(
  fraction: Float,
  modifier: Modifier = Modifier,
  fillColor: Color? = null,
  fillBrush: androidx.compose.ui.graphics.Brush? = null,
  height: androidx.compose.ui.unit.Dp = 7.dp,
) {
  val colors = CoShareTheme.colors
  val clamped = fraction.coerceIn(0f, 1f)
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .clip(CircleShape)
      .background(colors.surfaceSoft),
  ) {
    if (clamped > 0f) {
      val fillModifier = Modifier
        .fillMaxWidth(clamped)
        .height(height)
        .clip(CircleShape)
      Box(
        modifier = if (fillBrush != null) {
          fillModifier.background(fillBrush)
        } else {
          fillModifier.background(fillColor ?: colors.project.primary)
        },
      )
    }
  }
}
