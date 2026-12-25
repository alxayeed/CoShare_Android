package com.raindropstudio.coshare.feature.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Icon
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveButtonPair
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.adaptive.LocalWindowSizeClass
import com.raindropstudio.coshare.core.ui.component.CoShareBottomDock
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareDockItem
import com.raindropstudio.coshare.core.ui.component.CoShareFormSheet
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.EmptyStateVariant
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.MoneyText
import com.raindropstudio.coshare.core.ui.component.MoneyTone
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.ProfileAvatarButton
import com.raindropstudio.coshare.core.ui.component.ProjectCoverArtwork
import com.raindropstudio.coshare.core.ui.component.ProjectSwitcherItem
import com.raindropstudio.coshare.core.ui.component.ProjectSwitcherSheet
import com.raindropstudio.coshare.core.ui.component.ProjectSwitcherTrigger
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.formatInviteTtl
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.feature.tour.TourTarget
import com.raindropstudio.coshare.feature.tour.tourTarget
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.InvitePartner
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.PendingInvite
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectStatus
import java.math.BigDecimal
import java.time.Instant
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  uiState: HomeUiState,
  onAction: (HomeAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val widthClass = LocalWindowSizeClass.current.widthSizeClass
  val gridColumns = if (widthClass == WindowWidthSizeClass.Compact) 1 else 2

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(colors.canvas),
  ) {
    CoShareAdaptiveContainer(
      maxContentWidth = 880.dp,
      modifier = Modifier.fillMaxSize(),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        HomeTopHeader(
          activeProjectsCount = uiState.activeProjectsCount,
          avatarName = uiState.userFullName.ifBlank { "CoShare" },
          avatarUrl = uiState.userAvatarUrl,
          onOpenSwitcher = {
            onAction(HomeAction.SetProjectSwitcherVisible(visible = true, target = HomeSwitcherTarget.OVERVIEW))
          },
          onAvatarClick = { onAction(HomeAction.OpenProfileOrSettings) },
        )

        PullToRefreshBox(
          isRefreshing = uiState.isRefreshing,
          onRefresh = { onAction(HomeAction.Refresh) },
          modifier = Modifier
            .weight(1f)
            .clipToBounds(),
        ) {
          LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
          ) {
            if (uiState.isShowingOfflineCache) {
              item(span = { GridItemSpan(gridColumns) }) {
                OfflineNoticeStrip()
              }
            }

            item(span = { GridItemSpan(gridColumns) }) {
              HomeGreetingLine(
                firstName = uiState.userFirstName.ifBlank { uiState.userFullName },
              )
            }

            if (uiState.isLoading && uiState.projects.isEmpty()) {
              item(span = { GridItemSpan(gridColumns) }) {
                HomeLoadingSkeleton()
              }
            } else if (uiState.errorMessage != null && uiState.projects.isEmpty()) {
              item(span = { GridItemSpan(gridColumns) }) {
                EmptyStateView(
                  title = stringResource(R.string.home_title),
                  message = uiState.errorMessage.asString(),
                  actionLabel = stringResource(R.string.common_retry),
                  onAction = { onAction(HomeAction.Refresh) },
                )
              }
            } else if (uiState.projects.isEmpty()) {
              item(span = { GridItemSpan(gridColumns) }) {
                EmptyStateView(
                  title = stringResource(R.string.home_empty_title),
                  message = stringResource(R.string.home_empty_message),
                  actionLabel = stringResource(R.string.home_new_project),
                  onAction = { onAction(HomeAction.CreateProject) },
                  secondaryActionLabel = stringResource(R.string.home_join_via_code),
                  onSecondaryAction = { onAction(HomeAction.OpenJoinCodeSheet) },
                  variant = EmptyStateVariant.HERO,
                  illustration = CoShareIllustrationKind.HOME,
                  currencyCode = uiState.primaryCurrency,
                )
              }

              if (uiState.pendingInvites.isNotEmpty()) {
                items(
                  count = uiState.pendingInvites.size,
                  key = { idx -> "invite_${uiState.pendingInvites[idx].projectId}" },
                  span = { GridItemSpan(gridColumns) },
                ) { idx ->
                  val invite = uiState.pendingInvites[idx]
                  InviteAttentionBanner(
                    invite = invite,
                    totalCount = uiState.pendingInvites.size,
                    onReview = {
                      onAction(HomeAction.ReviewInvite(invite.projectId))
                    },
                  )
                }
              }
            } else {
              item(span = { GridItemSpan(gridColumns) }) {
                val activeProjects = uiState.projects.filter { it.status == ProjectStatus.ACTIVE }
                val totalProjectCash = activeProjects
                  .filter { it.currency.equals(uiState.primaryCurrency, ignoreCase = true) }
                  .fold(BigDecimal.ZERO) { acc, proj -> acc + proj.vaultBalance }
                PortfolioNetCard(
                  totalProjectCash = totalProjectCash,
                  portfolioNetPosition = uiState.portfolioNetPosition,
                  portfolioPositionsByCurrency = uiState.portfolioPositionsByCurrency,
                  currencyCode = uiState.primaryCurrency,
                  activeProjectsCount = uiState.activeProjectsCount,
                  totalProjectsCount = uiState.projects.size,
                  isOfflineCache = uiState.isShowingOfflineCache,
                )
              }

              if (uiState.pendingInvites.isNotEmpty()) {
                items(
                  count = uiState.pendingInvites.size,
                  key = { idx -> "invite_${uiState.pendingInvites[idx].projectId}" },
                  span = { GridItemSpan(gridColumns) },
                ) { idx ->
                  val invite = uiState.pendingInvites[idx]
                  InviteAttentionBanner(
                    invite = invite,
                    totalCount = uiState.pendingInvites.size,
                    onReview = {
                      onAction(HomeAction.ReviewInvite(invite.projectId))
                    },
                  )
                }
              }

              item(span = { GridItemSpan(gridColumns) }) {
                HomeSectionHeader(
                  onJoinClick = { onAction(HomeAction.OpenJoinCodeSheet) },
                  onNewClick = { onAction(HomeAction.CreateProject) },
                )
              }

              itemsIndexed(
                items = uiState.projects,
                key = { _, project -> project.id },
              ) { index, project ->
                Box(modifier = if (index == 0) Modifier.tourTarget(TourTarget.HOME_PROJECT) else Modifier) {
                  ProjectListCard(
                    project = project,
                    coverPhotoUrl = uiState.coverUrls[project.id],
                    onClick = { onAction(HomeAction.OpenProject(project.id)) },
                  )
                }
              }
            }
          }
        }
      }
    }

    CoShareBottomDock(
      selectedItem = CoShareDockItem.OVERVIEW,
      onSelectItem = { item ->
        when (item) {
          CoShareDockItem.OVERVIEW -> Unit
          CoShareDockItem.RECEIPTS -> onAction(
            HomeAction.SetProjectSwitcherVisible(visible = true, target = HomeSwitcherTarget.RECEIPTS),
          )
          CoShareDockItem.PEOPLE -> onAction(
            HomeAction.SetProjectSwitcherVisible(visible = true, target = HomeSwitcherTarget.PEOPLE),
          )
          CoShareDockItem.CHAT -> onAction(HomeAction.OpenChatInbox)
        }
      },
      onQuickRecordClick = {
        onAction(
          HomeAction.SetProjectSwitcherVisible(visible = true, target = HomeSwitcherTarget.QUICK_RECORD),
        )
      },
      chatBadgeCount = uiState.unreadChatCount,
      showQuickRecord = true,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .tourTarget(TourTarget.RECORD_MONEY),
    )
  }

  if (uiState.showProjectSwitcherSheet) {
    val switcherItems = remember(uiState.projects, uiState.coverUrls) {
      uiState.projects.map { proj ->
        ProjectSwitcherItem(
          id = proj.id,
          name = proj.name,
          accentHex = proj.colorHex,
          coverPhotoUrl = uiState.coverUrls[proj.id],
          partnerCount = proj.memberCount,
          roleLabel = proj.roleName,
          balanceFormatted = MoneyFormatter.format(proj.vaultBalance, proj.currency),
          isSelected = false,
        )
      }
    }
    val subtitleHint = when (uiState.switcherTarget) {
      HomeSwitcherTarget.OVERVIEW -> null
      HomeSwitcherTarget.RECEIPTS -> stringResource(R.string.all_projects_pick_receipts)
      HomeSwitcherTarget.PEOPLE -> stringResource(R.string.all_projects_pick_people)
      HomeSwitcherTarget.QUICK_RECORD -> stringResource(R.string.all_projects_pick_record)
    }
    ProjectSwitcherSheet(
      projects = switcherItems,
      onSelectProject = { onAction(HomeAction.SelectProjectFromSwitcher(it)) },
      onOpenProjectDetails = {},
      onCreateProject = { onAction(HomeAction.CreateProject) },
      onDismiss = { onAction(HomeAction.SetProjectSwitcherVisible(visible = false)) },
      showAllProjectsOption = true,
      isAllProjectsSelected = uiState.switcherTarget == HomeSwitcherTarget.OVERVIEW,
      onSelectAllProjects = { onAction(HomeAction.SetProjectSwitcherVisible(visible = false)) },
      subtitleOverride = subtitleHint,
      showDetailsButton = false,
    )
  }

  if (uiState.showJoinCodeSheet) {
    JoinViaCodeSheet(
      codeInput = uiState.joinCodeInput,
      errorMessage = uiState.joinCodeError,
      isSubmitting = uiState.isLookingUpInvite,
      onCodeChange = { onAction(HomeAction.UpdateJoinCode(it)) },
      onSubmit = { onAction(HomeAction.SubmitJoinCodeLookup) },
      onDismiss = { onAction(HomeAction.DismissJoinCodeSheet) },
    )
  }
}

@Composable
private fun HomeTopHeader(
  activeProjectsCount: Int,
  avatarName: String,
  avatarUrl: String?,
  onOpenSwitcher: () -> Unit,
  onAvatarClick: () -> Unit,
) {
  val subtitle = if (activeProjectsCount > 0) {
    stringResource(R.string.all_projects_overview_sub, activeProjectsCount)
  } else {
    stringResource(R.string.all_projects_overview_empty_sub)
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    ProjectSwitcherTrigger(
      projectName = stringResource(R.string.all_projects_label),
      subtitle = subtitle,
      onClick = onOpenSwitcher,
      modifier = Modifier.weight(1f),
    )

    ProfileAvatarButton(
      name = avatarName,
      avatarUrl = avatarUrl,
      onClick = onAvatarClick,
    )
  }
}

@Composable
private fun HomeGreetingLine(
  firstName: String,
) {
  val colors = CoShareTheme.colors
  val greetingRes = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> R.string.home_greeting_morning
    in 12..16 -> R.string.home_greeting_afternoon
    else -> R.string.home_greeting_evening
  }
  Text(
    text = if (firstName.isNotBlank()) "${stringResource(greetingRes)} $firstName" else stringResource(greetingRes),
    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
    color = colors.textMuted,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier.padding(horizontal = 2.dp),
  )
}

@Composable
private fun HomeSectionHeader(
  onJoinClick: () -> Unit,
  onNewClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 2.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = stringResource(R.string.home_section_projects),
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = colors.textMuted,
    )
    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.home_action_join),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = colors.textMuted,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(role = Role.Button, onClick = onJoinClick)
          .padding(horizontal = 4.dp, vertical = 2.dp),
      )
      Text(
        text = stringResource(R.string.home_action_new),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = colors.brandPrimary,
        modifier = Modifier
          .tourTarget(TourTarget.HOME_FAB)
          .clip(RoundedCornerShape(8.dp))
          .clickable(role = Role.Button, onClick = onNewClick)
          .padding(horizontal = 4.dp, vertical = 2.dp),
      )
    }
  }
}

@Composable
private fun OfflineNoticeStrip() {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = colors.warningSoft,
    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f)),
  ) {
    Text(
      text = stringResource(R.string.home_offline_cache_notice),
      style = MaterialTheme.typography.bodyMedium,
      color = colors.warning,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
  }
}

@Composable
private fun InviteAttentionBanner(
  invite: PendingInvite,
  totalCount: Int,
  onReview: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val organizerName = invite.partners
    .firstOrNull { it.roleName.equals("Organizer", ignoreCase = true) }
    ?.fullName
    ?.split(Regex("\\s+"))
    ?.firstOrNull()
    ?: invite.partners.firstOrNull()?.fullName
    ?: stringResource(R.string.common_role_organizer)

  Surface(
    onClick = onReview,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = colors.brandSoft,
    border = BorderStroke(1.dp, colors.brandPrimary.copy(alpha = 0.28f)),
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
          .size(36.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(colors.brandButtonGradient),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_v2_mail),
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.home_invite_title, invite.projectName),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = stringResource(R.string.home_invite_from, organizerName, invite.memberCount),
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.brandPrimary,
      ) {
        Text(
          text = if (totalCount > 1) "${stringResource(R.string.home_invite_review)} ($totalCount)" else stringResource(R.string.home_invite_review),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
          modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortfolioNetCard(
  totalProjectCash: BigDecimal,
  portfolioNetPosition: BigDecimal,
  portfolioPositionsByCurrency: List<Pair<String, BigDecimal>> = emptyList(),
  currencyCode: String,
  activeProjectsCount: Int,
  totalProjectsCount: Int,
  isOfflineCache: Boolean = false,
) {
  val colors = CoShareTheme.colors
  val heroShape = RoundedCornerShape(26.dp)
  val projectWord = if (activeProjectsCount == 1) {
    stringResource(R.string.home_hero_project_singular)
  } else {
    stringResource(R.string.home_hero_project_plural)
  }
  val archivedCount = (totalProjectsCount - activeProjectsCount).coerceAtLeast(0)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(heroShape)
      .background(colors.brandGradient),
  ) {
    // Top-right ambient orb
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
    // Bottom-left ambient orb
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
        .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.home_hero_across, activeProjectsCount, projectWord),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White.copy(alpha = 0.84f),
        )
        Surface(
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.18f),
        ) {
          Text(
            text = stringResource(if (isOfflineCache) R.string.home_hero_cached else R.string.home_hero_live),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      MoneyText(
        amount = totalProjectCash,
        currencyCode = currencyCode,
        tone = MoneyTone.ON_HERO,
        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
      )

      Spacer(modifier = Modifier.height(14.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(Color.White.copy(alpha = 0.20f)),
      )
      Spacer(modifier = Modifier.height(12.dp))

      Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.home_your_net_share),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
          )
          Spacer(modifier = Modifier.height(2.dp))
          if (portfolioPositionsByCurrency.size > 1) {
            val (code, amt) = portfolioPositionsByCurrency.first()
            MoneyText(
              amount = amt,
              currencyCode = code,
              tone = MoneyTone.ON_HERO,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
          } else {
            MoneyText(
              amount = portfolioNetPosition,
              currencyCode = currencyCode,
              tone = MoneyTone.ON_HERO,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.End,
        ) {
          Text(
            text = stringResource(R.string.home_hero_metric_projects),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = if (archivedCount > 0) {
              "$activeProjectsCount active · $archivedCount archived"
            } else {
              stringResource(R.string.home_active_count, activeProjectsCount)
            },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun ProjectListCard(
  project: ProjectOverview,
  coverPhotoUrl: String?,
  onClick: () -> Unit,
) {
  CoShareTheme(accentHex = project.colorHex) {
    val colors = CoShareTheme.colors
    val isArchived = project.status == ProjectStatus.ARCHIVED
    CoShareCard(
      modifier = Modifier.fillMaxWidth(),
      onClick = onClick,
      shape = RoundedCornerShape(20.dp),
    ) {
      // V2 Full-Width Cover Banner with overlaid title, subtitle, and chevron
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(78.dp),
      ) {
        ProjectCoverArtwork(
          photoModel = coverPhotoUrl,
          contentDescription = project.name,
          modifier = Modifier.matchParentSize(),
        )
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.62f)),
              ),
            ),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomStart)
            .padding(horizontal = 14.dp, vertical = 11.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = project.name,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${pluralStringResource(R.plurals.common_partners_count, project.memberCount, project.memberCount)} · ${project.roleName}",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = Color.White.copy(alpha = 0.86f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            painter = painterResource(R.drawable.ic_v2_chev_right),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
              .padding(bottom = 2.dp)
              .size(16.dp),
          )
        }
      }

      // Bottom Metrics Row: PROJECT CASH + Status Pill
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = stringResource(R.string.summary_vault_label),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textSubtle,
          )
          Spacer(modifier = Modifier.height(1.dp))
          MoneyText(
            amount = project.vaultBalance,
            currencyCode = project.currency,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
          )
        }

        Surface(
          shape = CircleShape,
          color = if (isArchived) colors.surfaceSoft else colors.project.primarySoft,
        ) {
          Text(
            text = stringResource(if (isArchived) R.string.home_archived_badge else R.string.home_status_active),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isArchived) colors.textMuted else colors.project.primaryText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JoinViaCodeSheet(
  codeInput: String,
  errorMessage: UiText?,
  isSubmitting: Boolean,
  onCodeChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  CoShareFormSheet(
    onDismiss = onDismiss,
    heightFraction = null,
    footer = {
      CoShareAdaptiveButtonPair(
        secondaryButton = { btnModifier ->
          CoShareOutlinedButton(
            onClick = onDismiss,
            modifier = btnModifier,
          ) {
            Text(
              text = stringResource(R.string.common_cancel),
              style = MaterialTheme.typography.labelLarge,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        primaryButton = { btnModifier ->
          CoSharePrimaryButton(
            text = stringResource(R.string.home_join_preview_cta),
            onClick = onSubmit,
            isLoading = isSubmitting,
            modifier = btnModifier,
          )
        },
      )
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = stringResource(R.string.home_join_sheet_title),
        style = MaterialTheme.typography.titleMedium,
        color = colors.textPrimary,
      )
      Text(
        text = stringResource(R.string.home_join_sheet_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
    }

    CoShareTextField(
      label = stringResource(R.string.home_join_code_label),
      value = codeInput,
      onValueChange = onCodeChange,
      placeholder = stringResource(R.string.home_join_code_placeholder),
      errorText = errorMessage?.asString(),
      isRequired = true,
      keyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Characters,
        imeAction = ImeAction.Done,
      ),
      keyboardActions = KeyboardActions(onDone = { onSubmit() }),
    )
  }
}

@Composable
private fun HomeLoadingSkeleton() {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          ShimmerBox(modifier = Modifier.size(width = 110.dp, height = 12.dp))
          ShimmerBox(modifier = Modifier.size(width = 140.dp, height = 24.dp))
        }
        ShimmerBox(modifier = Modifier.size(width = 76.dp, height = 24.dp), shape = CircleShape)
      }
    }

    repeat(6) {
      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        ShimmerBox(
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
          shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ShimmerBox(modifier = Modifier.size(width = 80.dp, height = 11.dp))
            ShimmerBox(modifier = Modifier.size(width = 96.dp, height = 18.dp))
          }
          Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ShimmerBox(modifier = Modifier.size(width = 80.dp, height = 11.dp))
            ShimmerBox(modifier = Modifier.size(width = 96.dp, height = 18.dp))
          }
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun HomeScreenPreview() {
  CoShareTheme {
    HomeScreen(
      uiState = HomeUiState(
        userFirstName = "Tanvir",
        userFullName = "Tanvir Rahman",
        userEmail = "tanvir@coshare.test",
        isLoading = false,
        portfolioNetPosition = BigDecimal("80900"),
        activeProjectsCount = 3,
        unreadChatCount = 5,
        unreadMentionCount = 1,
        pendingInvites = listOf(
          PendingInvite(
            memberId = "m-1",
            projectId = "p-inv",
            projectName = "Gazipur Dairy Pool",
            description = null,
            currency = "BDT",
            colorHex = "#0D9488",
            coverPhotoKey = null,
            targetCapital = null,
            targetEndDate = null,
            memberCount = 5,
            partners = listOf(
              InvitePartner("u-2", "Rahim Uddin", null, "Organizer"),
            ),
            expiresAt = Instant.now().plusSeconds(6 * 86400),
          ),
        ),
        projects = listOf(
          ProjectOverview(
            id = "p-1",
            name = "Bogra Agro Batch 01",
            description = null,
            projectType = "shared_business",
            currency = "BDT",
            colorHex = "#0891B2",
            coverPhotoKey = null,
            targetCapital = null,
            targetEndDate = null,
            status = ProjectStatus.ACTIVE,
            roleName = "Organizer",
            memberCount = 4,
            vaultBalance = BigDecimal("48500"),
            totalExpenses = BigDecimal("21500"),
            myNetPosition = BigDecimal("26400"),
          ),
          ProjectOverview(
            id = "p-2",
            name = "Dhaka Cold Storage",
            description = null,
            projectType = "shared_business",
            currency = "BDT",
            colorHex = "#4F46E5",
            coverPhotoKey = null,
            targetCapital = null,
            targetEndDate = null,
            status = ProjectStatus.ACTIVE,
            roleName = "Partner",
            memberCount = 6,
            vaultBalance = BigDecimal("112000"),
            totalExpenses = BigDecimal("68000"),
            myNetPosition = BigDecimal("31000"),
          ),
        ),
      ),
      onAction = {},
    )
  }
}

@PreviewLightDark
@Composable
private fun HomeScreenLoadingPreview() {
  CoShareTheme {
    HomeScreen(
      uiState = HomeUiState(
        userFirstName = "Tanvir",
        userFullName = "Tanvir Rahman",
        isLoading = true,
      ),
      onAction = {},
    )
  }
}

@Preview(name = "Narrow 320dp Large Font", widthDp = 320, heightDp = 640)
@Composable
private fun HomeScreenCompactLargeFontPreview() {
  CoShareTheme(fontSizeScale = FontSizeScale.LARGE) {
    HomeScreen(
      uiState = sampleHomePreviewState(),
      onAction = {},
    )
  }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Preview(name = "Tablet 2-Column", device = Devices.TABLET)
@Composable
private fun HomeScreenTabletPreview() {
  val tabletWindowSize = WindowSizeClass.calculateFromSize(DpSize(1280.dp, 800.dp))
  CompositionLocalProvider(LocalWindowSizeClass provides tabletWindowSize) {
    CoShareTheme {
      HomeScreen(
        uiState = sampleHomePreviewState(),
        onAction = {},
      )
    }
  }
}

private fun sampleHomePreviewState(): HomeUiState = HomeUiState(
  userFirstName = "Tanvir",
  userFullName = "Tanvir Rahman",
  userEmail = "tanvir@coshare.test",
  isLoading = false,
  portfolioNetPosition = BigDecimal("80900"),
  activeProjectsCount = 2,
  projects = listOf(
    ProjectOverview(
      id = "p-1",
      name = "Bogra Agro Batch 01",
      description = null,
      projectType = "shared_business",
      currency = "BDT",
      colorHex = "#0891B2",
      coverPhotoKey = null,
      targetCapital = null,
      targetEndDate = null,
      status = ProjectStatus.ACTIVE,
      roleName = "Organizer",
      memberCount = 4,
      vaultBalance = BigDecimal("48500"),
      totalExpenses = BigDecimal("21500"),
      myNetPosition = BigDecimal("26400"),
    ),
    ProjectOverview(
      id = "p-2",
      name = "Dhaka Cold Storage",
      description = null,
      projectType = "shared_business",
      currency = "BDT",
      colorHex = "#4F46E5",
      coverPhotoKey = null,
      targetCapital = null,
      targetEndDate = null,
      status = ProjectStatus.ACTIVE,
      roleName = "Partner",
      memberCount = 6,
      vaultBalance = BigDecimal("112000"),
      totalExpenses = BigDecimal("68000"),
      myNetPosition = BigDecimal("31000"),
    ),
  ),
)

