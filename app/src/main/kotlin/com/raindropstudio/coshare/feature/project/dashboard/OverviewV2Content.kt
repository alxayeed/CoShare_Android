package com.raindropstudio.coshare.feature.project.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.MoneyText
import com.raindropstudio.coshare.core.ui.component.MoneyTone
import com.raindropstudio.coshare.core.ui.component.ProjectCoverArtwork
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.HeroOverlayBorder
import com.raindropstudio.coshare.core.ui.theme.HeroOverlayBorderStrong
import com.raindropstudio.coshare.core.ui.theme.HeroOverlayChip
import com.raindropstudio.coshare.core.ui.theme.HeroOverlayChipStrong
import com.raindropstudio.coshare.core.ui.theme.HeroOverlayTrack
import com.raindropstudio.coshare.core.ui.theme.HeroPulseOut
import com.raindropstudio.coshare.core.ui.theme.SemanticWarningHighlight
import com.raindropstudio.coshare.core.ui.theme.tabular
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectSummary
import com.raindropstudio.coshare.feature.tour.TourTarget
import com.raindropstudio.coshare.feature.tour.tourTarget
import java.math.BigDecimal

@Composable
internal fun OverviewV2Content(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  if (uiState.isSummaryLoading && uiState.summary == null) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
      ShimmerBox(modifier = Modifier.fillMaxWidth().height(190.dp), shape = RoundedCornerShape(26.dp))
      ShimmerBox(modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(18.dp))
      ShimmerBox(modifier = Modifier.fillMaxWidth().height(110.dp), shape = RoundedCornerShape(20.dp))
      ShimmerFillRows(modifier = Modifier.weight(1f))
    }
    return
  }

  val summary = uiState.summary
  val activeRound = uiState.capitalCalls.firstOrNull { it.call.status == CapitalCallStatus.OPEN }
    ?: uiState.capitalCalls.firstOrNull()
  val holders = summary?.members
    ?.filter { it.status == MembershipStatus.ACTIVE && it.cashHeld > BigDecimal.ZERO }
    .orEmpty()
  val latestEntries = uiState.feedEntries.filter { !it.isVoided }.take(3)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(13.dp),
  ) {
    item(key = "overview_project_cover") {
      OverviewProjectCoverCard(
        projectName = uiState.projectName,
        description = uiState.projectDescription,
        currency = uiState.currency,
        coverPhotoUrl = uiState.coverPhotoUrl,
        isArchived = uiState.isArchived,
        goalDisplay = uiState.goalDisplay,
        canEditProject = uiState.canEditProject,
        onEditClick = { onAction(ProjectDashboardAction.OpenEditProject) },
        onDetailsClick = { onAction(ProjectDashboardAction.OpenProjectDetails) },
      )
    }

    if (summary != null) {
      item(key = "overview_hero") {
        Box(modifier = Modifier.tourTarget(TourTarget.SUMMARY_CASH)) {
          OverviewHeroCard(
            summary = summary,
            roleName = uiState.roleName.ifBlank { stringResource(R.string.common_role_partner) },
            holders = holders,
            currentUserId = uiState.currentUserId,
            onCardClick = {
              onAction(ProjectDashboardAction.SelectPeopleTab(PeopleTab.COLLECTIONS))
              onAction(ProjectDashboardAction.SelectTab(DashboardTab.PEOPLE))
            },
            onHandOverClick = { amount ->
              onAction(
                ProjectDashboardAction.OpenAddEntry(
                  initialType = "handover",
                  initialAmount = amount.stripTrailingZeros().toPlainString(),
                ),
              )
            },
          )
        }
      }
    } else if (activeRound == null && latestEntries.isEmpty()) {
      item(key = "overview_empty_offline") {
        EmptyStateView(
          title = stringResource(R.string.dashboard_overview_offline_title),
          message = stringResource(R.string.home_offline_cache_notice),
          icon = {
            Icon(
              painter = painterResource(R.drawable.ic_v2_home),
              contentDescription = null,
              tint = colors.project.primaryText,
              modifier = Modifier.size(28.dp),
            )
          },
          modifier = Modifier.padding(top = 24.dp),
        )
      }
    }

    // Attention nudge: Review waiting submissions OR Pay current user's round due
    if (uiState.canApproveHeld && uiState.pendingHeldSubmissions.isNotEmpty()) {
      item(key = "overview_nudge_review") {
        OverviewNudgeCard(
          title = stringResource(
            R.string.dashboard_overview_review_title,
            uiState.pendingHeldSubmissions.size,
          ),
          subtitle = stringResource(R.string.dashboard_overview_review_sub),
          ctaLabel = stringResource(R.string.summary_held_banner_cta),
          isAccent = false,
          iconRes = R.drawable.ic_v2_alert,
          onClick = {
            onAction(ProjectDashboardAction.SelectPeopleTab(PeopleTab.PARTNERS))
            onAction(ProjectDashboardAction.SelectTab(DashboardTab.PEOPLE))
          },
        )
      }
    } else if (activeRound != null && activeRound.myRemainingDue > BigDecimal.ZERO) {
      item(key = "overview_nudge_due") {
        OverviewNudgeCard(
          title = stringResource(
            R.string.dashboard_overview_due_title,
            MoneyFormatter.format(activeRound.myRemainingDue, uiState.currency),
          ),
          subtitle = stringResource(
            R.string.dashboard_overview_due_sub,
            activeRound.call.title,
            activeRound.roundIndex,
          ),
          ctaLabel = stringResource(R.string.summary_pay_due),
          isAccent = true,
          iconRes = R.drawable.ic_v2_calendar,
          onClick = {
            onAction(
              ProjectDashboardAction.OpenAddEntry(
                initialType = if (activeRound.isPreviousRound) "expense" else "deposit",
                initialAmount = activeRound.myRemainingDue.stripTrailingZeros().toPlainString(),
                initialRoundId = activeRound.call.id,
                payDueMode = true,
              ),
            )
          },
        )
      }
    }

    // Latest 3 receipts
    if (latestEntries.isNotEmpty()) {
      item(key = "overview_latest_header") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.dashboard_overview_latest),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
          Text(
            text = stringResource(R.string.dashboard_overview_see_all),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.project.primaryText,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable(role = Role.Button) {
                onAction(ProjectDashboardAction.SelectTab(DashboardTab.FEED))
              }
              .padding(horizontal = 4.dp, vertical = 2.dp),
          )
        }
      }

      items(latestEntries, key = { "latest_${it.id}" }) { entry ->
        CompactReceiptCard(
          entry = entry,
          currency = uiState.currency,
          roundNumber = entry.capitalCallId?.let { uiState.roundNumbersById[it] },
          onClick = { onAction(ProjectDashboardAction.OpenEntryDetail(entry.id)) },
        )
      }
    }
  }
}

@Composable
private fun OverviewProjectCoverCard(
  projectName: String,
  description: String?,
  currency: String,
  coverPhotoUrl: String?,
  isArchived: Boolean,
  goalDisplay: SummaryGoalDisplay?,
  canEditProject: Boolean,
  onEditClick: () -> Unit,
  onDetailsClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val statusLabel = if (isArchived) {
    stringResource(R.string.details_status_archived)
  } else {
    stringResource(R.string.details_shared_venture_type)
  }
  val currencyLabel = stringResource(
    R.string.details_currency_badge,
    currency,
    MoneyFormatter.currencySymbol(currency),
  )

  CoShareCard(
    onClick = onDetailsClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(106.dp),
      ) {
        ProjectCoverArtwork(
          photoModel = coverPhotoUrl,
          contentDescription = projectName,
          modifier = Modifier.matchParentSize(),
        )
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.70f)),
              ),
            ),
        )

        // Direct 1-tap Edit & Project Details actions
        Row(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (canEditProject) {
            Surface(
              onClick = onEditClick,
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.44f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_edit),
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text = stringResource(R.string.common_edit),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
            }
          }
          Surface(
            onClick = onDetailsClick,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.44f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = stringResource(R.string.dashboard_people_tab_details),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
              )
              Icon(
                painter = painterResource(R.drawable.ic_v2_chev_right),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp),
              )
            }
          }
        }

        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
          Text(
            text = "$statusLabel · $currencyLabel".uppercase(),
            style = CoShareTextStyles.microBadge,
            color = Color.White.copy(alpha = 0.84f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = projectName,
            style = MaterialTheme.typography.titleMedium.copy(
              fontSize = 18.sp,
              lineHeight = 22.sp,
              fontWeight = FontWeight.ExtraBold,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (!description.isNullOrBlank() || goalDisplay != null) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (!description.isNullOrBlank()) {
            Text(
              text = description,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (goalDisplay != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Goal ${MoneyFormatter.format(goalDisplay.raisedAmount, currency)} / ${MoneyFormatter.format(goalDisplay.targetAmount, currency)}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${goalDisplay.percentLabel}%",
                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                color = colors.project.primaryText,
              )
            }
            V2ProgressTrack(
              fraction = goalDisplay.progressFraction,
              fillBrush = colors.project.buttonGradient,
              height = 5.dp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OverviewHeroCard(
  summary: ProjectSummary,
  roleName: String,
  holders: List<MemberSummary>,
  currentUserId: String,
  onCardClick: () -> Unit,
  onHandOverClick: (BigDecimal) -> Unit,
) {
  val colors = CoShareTheme.colors
  val heroShape = RoundedCornerShape(26.dp)
  val totalFlow = (summary.totalRevenue.abs() + summary.totalExpenses.abs())
  val earnedFraction = if (totalFlow > BigDecimal.ZERO) {
    summary.totalRevenue.abs().toFloat() / totalFlow.toFloat()
  } else {
    0.5f
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .shadow(
        elevation = 14.dp,
        shape = heroShape,
        ambientColor = colors.project.primary.copy(alpha = 0.28f),
        spotColor = colors.project.primary.copy(alpha = 0.34f),
      )
      .clip(heroShape)
      .background(colors.project.heroGradient)
      .clickable(role = Role.Button, onClick = onCardClick),
  ) {
    // Soft ambient radial orbs matching V2 HTML
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 42.dp, y = (-48).dp)
        .size(156.dp)
        .background(
          brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
          ),
          shape = CircleShape,
        ),
    )
    Box(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .offset(x = (-36).dp, y = 56.dp)
        .size(140.dp)
        .background(
          brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
          ),
          shape = CircleShape,
        ),
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.feed_custody_vault),
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.84f),
        )
        Surface(
          shape = CircleShape,
          color = if (summary.isVaultDeficit) colors.negative else HeroOverlayChip,
        ) {
          Text(
            text = if (summary.isVaultDeficit) {
              stringResource(R.string.summary_vault_deficit_badge)
            } else {
              roleName
            },
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      MoneyText(
        amount = summary.vaultBalance,
        currencyCode = summary.currency,
        tone = MoneyTone.ON_HERO,
        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
        modifier = Modifier.fillMaxWidth(),
      )

      Text(
        text = stringResource(R.string.dashboard_hero_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        modifier = Modifier.padding(top = 2.dp),
      )

      // Inline Cash with <Name> / Cash with me + sibling Hand over glass pill matching V2 mockup
      if (holders.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val myHeld = holders.firstOrNull { it.userId == currentUserId }
          val primaryHolder = myHeld ?: holders.first()
          val firstName = primaryHolder.fullName.trim().substringBefore(' ')
          val heldLabel = if (myHeld != null) {
            "+ ${MoneyFormatter.format(primaryHolder.cashHeld, summary.currency)} ${stringResource(R.string.dashboard_cash_with_me).lowercase()}"
          } else {
            "+ ${MoneyFormatter.format(primaryHolder.cashHeld, summary.currency)} ${stringResource(R.string.dashboard_cash_with_name, firstName).lowercase()}"
          }

          Surface(
            shape = CircleShape,
            color = HeroOverlayChip,
            border = BorderStroke(1.dp, HeroOverlayBorder),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .background(SemanticWarningHighlight, CircleShape),
              )
              Text(
                text = heldLabel,
                style = MaterialTheme.typography.labelMedium.tabular().copy(
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White.copy(alpha = 0.96f),
                maxLines = 1,
              )
              if (myHeld == null) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_chev_right),
                  contentDescription = null,
                  tint = Color.White.copy(alpha = 0.9f),
                  modifier = Modifier.size(12.dp),
                )
              }
            }
          }

          if (myHeld != null) {
            Surface(
              onClick = { onHandOverClick(myHeld.cashHeld) },
              shape = CircleShape,
              color = HeroOverlayChipStrong,
              border = BorderStroke(1.dp, HeroOverlayBorderStrong),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = stringResource(R.string.dashboard_hand_over),
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = Color.White,
                  maxLines = 1,
                )
                Icon(
                  painter = painterResource(R.drawable.ic_v2_chev_right),
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(11.dp),
                )
              }
            }
          }
        }
      }

      // Earned vs Spent Pulse Track
      Spacer(modifier = Modifier.height(15.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(5.dp)
          .clip(CircleShape)
          .background(HeroOverlayTrack),
      ) {
        if (earnedFraction > 0f) {
          Box(
            modifier = Modifier
              .weight(earnedFraction.coerceAtLeast(0.02f))
              .height(5.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.94f)),
          )
        }
        val spentFraction = (1f - earnedFraction)
        if (spentFraction > 0f) {
          Box(
            modifier = Modifier
              .weight(spentFraction.coerceAtLeast(0.02f))
              .height(5.dp)
              .background(HeroPulseOut),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = stringResource(R.string.dashboard_hero_project_result),
        style = CoShareTextStyles.microBadge,
        color = Color.White.copy(alpha = 0.68f),
      )

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HeroMetricCell(
          label = stringResource(R.string.dashboard_hero_earned),
          value = MoneyFormatter.format(summary.totalRevenue, summary.currency),
          modifier = Modifier.weight(1f),
        )
        HeroMetricCell(
          label = stringResource(R.string.dashboard_hero_spent),
          value = MoneyFormatter.format(summary.totalExpenses, summary.currency),
          modifier = Modifier.weight(1f),
        )
        HeroMetricCell(
          label = stringResource(R.string.dashboard_hero_net_profit),
          value = MoneyFormatter.format(summary.netProfit, summary.currency, includeSign = true),
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Collections & Partners",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = Color.White.copy(alpha = 0.9f),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Icon(
          painter = painterResource(R.drawable.ic_v2_chev_right),
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.9f),
          modifier = Modifier.size(12.dp),
        )
      }
    }
  }
}

@Composable
private fun HeroMetricCell(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = Color.White.copy(alpha = 0.72f),
      maxLines = 1,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.tabular(),
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun OverviewNudgeCard(
  title: String,
  subtitle: String,
  ctaLabel: String,
  isAccent: Boolean,
  iconRes: Int,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = if (isAccent) colors.project.primarySoft else colors.warningSoft,
    border = BorderStroke(
      1.dp,
      if (isAccent) colors.project.primaryBorder else colors.warningBorder,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 13.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .background(colors.card, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = null,
          tint = if (isAccent) colors.project.primaryText else colors.warning,
          modifier = Modifier.size(16.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = colors.textPrimary,
          maxLines = 1,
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
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .then(
            if (isAccent) {
              Modifier.background(colors.project.buttonGradient)
            } else {
              Modifier.background(colors.warning)
            },
          )
          .clickable(role = Role.Button, onClick = onClick)
          .padding(horizontal = 12.dp, vertical = 7.dp),
      ) {
        Text(
          text = ctaLabel,
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = Color.White,
        )
      }
    }
  }
}

