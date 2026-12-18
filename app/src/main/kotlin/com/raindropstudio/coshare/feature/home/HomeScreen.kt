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
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareFormSheet
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.MoneyText
import com.raindropstudio.coshare.core.ui.component.MoneyTone
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.ProjectCoverArtwork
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
          firstName = uiState.userFirstName.ifBlank { uiState.userFullName },
          avatarName = uiState.userFullName.ifBlank { "CoShare" },
          avatarUrl = uiState.userAvatarUrl,
          unreadChatCount = uiState.unreadChatCount,
          onInboxClick = { onAction(HomeAction.OpenChatInbox) },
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (uiState.isShowingOfflineCache) {
              item(span = { GridItemSpan(gridColumns) }) {
                OfflineNoticeStrip()
              }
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
            } else {
              item(span = { GridItemSpan(gridColumns) }) {
                PortfolioNetCard(
                  portfolioNetPosition = uiState.portfolioNetPosition,
                  portfolioPositionsByCurrency = uiState.portfolioPositionsByCurrency,
                  currencyCode = uiState.primaryCurrency,
                  activeProjectsCount = uiState.activeProjectsCount,
                  totalProjectsCount = uiState.projects.size,
                )
              }

              if (uiState.projects.isEmpty()) {
                item(span = { GridItemSpan(gridColumns) }) {
                  EmptyStateView(
                    title = stringResource(R.string.home_empty_title),
                    message = stringResource(R.string.home_empty_message),
                    actionLabel = stringResource(R.string.home_new_project),
                    onAction = { onAction(HomeAction.CreateProject) },
                  )
                }
              } else {
                itemsIndexed(
                  items = uiState.projects,
                  key = { _, project -> project.id },
                ) { index, project ->
                  Box(modifier = if (index == 0) Modifier.tourTarget(TourTarget.HOME_PROJECT) else Modifier) {
                  ProjectListCard(
                    project = project,
                    coverPhotoUrl = uiState.coverUrls[project.id],
                    emphasizeCoverArt = !project.coverPhotoKey.isNullOrBlank() || index == 0,
                    onClick = { onAction(HomeAction.OpenProject(project.id)) },
                  )
                  }
                }
              }
            }
          }
        }
      }
    }

    HomeSpeedDial(
      onJoinCodeClick = { onAction(HomeAction.OpenJoinCodeSheet) },
      onCreateProjectClick = { onAction(HomeAction.CreateProject) },
      modifier = Modifier.align(Alignment.BottomEnd),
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
  firstName: String,
  avatarName: String,
  avatarUrl: String?,
  unreadChatCount: Int,
  onInboxClick: () -> Unit,
  onAvatarClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val greetingRes = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> R.string.home_greeting_morning
    in 12..16 -> R.string.home_greeting_afternoon
    else -> R.string.home_greeting_evening
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      if (firstName.isNotBlank()) {
        Text(
          text = stringResource(greetingRes, firstName),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = stringResource(R.string.home_title),
        style = MaterialTheme.typography.headlineMedium,
        color = colors.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      HomeInboxButton(
        unreadChatCount = unreadChatCount,
        onClick = onInboxClick,
      )

      Box(
        modifier = Modifier
          .clip(CircleShape)
          .clickable(role = Role.Button, onClick = onAvatarClick),
      ) {
        PartnerAvatar(
          name = avatarName,
          avatarUrl = avatarUrl,
          size = 40.dp,
          backgroundBrush = colors.brandGradient,
        )
      }
    }
  }
}

@Composable
private fun HomeInboxButton(
  unreadChatCount: Int,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Box {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
      shadowElevation = 2.dp,
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          painter = painterResource(R.drawable.ic_chat),
          contentDescription = stringResource(R.string.home_open_inbox_cd),
          tint = colors.textPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    if (unreadChatCount > 0) {
      Text(
        text = if (unreadChatCount > 99) "99+" else unreadChatCount.toString(),
        style = MaterialTheme.typography.labelSmall.tabular(),
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = 4.dp, y = (-4).dp)
          .clip(CircleShape)
          .background(colors.negative)
          .border(1.5.dp, colors.canvas, CircleShape)
          .padding(horizontal = 5.dp, vertical = 1.dp),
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
  val pulseTransition = rememberInfiniteTransition(label = "invite_pulse")
  val dotAlpha by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0.3f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "invite_dot_alpha",
  )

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
    shape = RoundedCornerShape(16.dp),
    color = colors.brandBannerBg,
    border = BorderStroke(2.dp, colors.brandBannerBorder),
    shadowElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 4.dp,
        leading = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .alpha(dotAlpha)
                .clip(CircleShape)
                .background(colors.brandPrimary),
            )
            Text(
              text = stringResource(R.string.home_invite_action_needed).uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = colors.brandPrimary,
            )
          }
        },
        trailing = {
          val ttlText = formatInviteTtl(invite.expiresAt)
          val badgeText = when {
            totalCount > 1 && ttlText != null -> "$totalCount · $ttlText"
            totalCount > 1 -> "$totalCount"
            ttlText != null -> ttlText
            else -> stringResource(R.string.home_invite_pending_badge)
          }
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
        },
      )

      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 8.dp,
        alignTrailingToEndWhenWrapped = true,
        leading = {
          Column {
            Text(
              text = invite.projectName,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = colors.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(
                R.string.home_invite_from,
                organizerName,
                invite.memberCount,
                invite.currency,
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        trailing = {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
          ) {
            Box(
              modifier = Modifier
                .background(brush = colors.brandGradient, shape = RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text(
                text = stringResource(R.string.home_invite_review),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
            }
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortfolioNetCard(
  portfolioNetPosition: BigDecimal,
  portfolioPositionsByCurrency: List<Pair<String, BigDecimal>> = emptyList(),
  currencyCode: String,
  activeProjectsCount: Int,
  totalProjectsCount: Int,
) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    CoShareAdaptiveSpaceBetween(
      modifier = Modifier.padding(16.dp),
      verticalSpacing = 8.dp,
      leading = {
        Column {
          Text(
            text = stringResource(R.string.home_total_net_position),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
          Spacer(modifier = Modifier.height(2.dp))
          if (portfolioPositionsByCurrency.size > 1) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
              itemVerticalAlignment = Alignment.CenterVertically,
            ) {
              portfolioPositionsByCurrency.forEachIndexed { index, (code, amount) ->
                if (index > 0) {
                  Text(
                    text = "·",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textMuted,
                  )
                }
                MoneyText(
                  amount = amount,
                  currencyCode = code,
                  style = if (index == 0) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                )
              }
            }
          } else {
            MoneyText(
              amount = portfolioNetPosition,
              currencyCode = currencyCode,
              style = MaterialTheme.typography.headlineMedium,
            )
          }
        }
      },
      trailing = {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          itemVerticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = colors.brandSoft,
          ) {
            Text(
              text = stringResource(R.string.home_active_count, activeProjectsCount),
              style = MaterialTheme.typography.labelMedium,
              color = colors.brandPrimary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          if (totalProjectsCount > activeProjectsCount) {
            Text(
              text = stringResource(R.string.home_archived_badge),
              style = MaterialTheme.typography.labelMedium,
              color = colors.textSubtle,
            )
          }
        }
      },
    )
  }
}

@Composable
private fun ProjectListCard(
  project: ProjectOverview,
  coverPhotoUrl: String?,
  emphasizeCoverArt: Boolean,
  onClick: () -> Unit,
) {
  CoShareTheme(accentHex = project.colorHex) {
    val colors = CoShareTheme.colors
    CoShareCard(
      modifier = Modifier.fillMaxWidth(),
      onClick = onClick,
    ) {
      if (emphasizeCoverArt) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp),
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
                  colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                ),
              ),
          )
          CoShareAdaptiveSpaceBetween(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 72.dp)
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Bottom,
            verticalSpacing = 6.dp,
            leading = {
              Text(
                text = project.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            },
            trailing = {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.22f),
              ) {
                Text(
                  text = if (project.status == ProjectStatus.ARCHIVED) {
                    stringResource(R.string.home_archived_badge)
                  } else {
                    project.roleName
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            },
          )
        }
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(brush = colors.project.buttonGradient),
        )
        CoShareAdaptiveSpaceBetween(
          modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
          verticalSpacing = 6.dp,
          leading = {
            Column {
              Text(
                text = project.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = pluralStringResource(R.plurals.common_partners_count, project.memberCount, project.memberCount),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
              )
            }
          },
          trailing = {
            Surface(
              shape = RoundedCornerShape(50),
              color = colors.project.primarySoft,
            ) {
              Text(
                text = if (project.status == ProjectStatus.ARCHIVED) {
                  stringResource(R.string.home_archived_badge)
                } else {
                  project.roleName
                },
                style = MaterialTheme.typography.labelMedium,
                color = colors.project.primaryText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          },
        )
        CoShareDivider(modifier = Modifier.padding(horizontal = 16.dp))
      }

      CoShareAdaptiveSpaceBetween(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalSpacing = 8.dp,
        leading = {
          Column {
            Text(
              text = stringResource(R.string.home_total_spent),
              style = MaterialTheme.typography.labelMedium,
              color = colors.textSubtle,
            )
            Spacer(modifier = Modifier.height(2.dp))
            MoneyText(
              amount = project.totalExpenses,
              currencyCode = project.currency,
              style = MaterialTheme.typography.titleSmall,
            )
          }
        },
        trailing = {
          Column {
            Text(
              text = stringResource(R.string.home_your_net_share),
              style = MaterialTheme.typography.labelMedium,
              color = colors.textSubtle,
            )
            Spacer(modifier = Modifier.height(2.dp))
            MoneyText(
              amount = project.myNetPosition,
              currencyCode = project.currency,
              tone = MoneyTone.PROJECT_ACCENT,
              style = MaterialTheme.typography.titleSmall,
            )
          }
        },
      )
    }
  }
}

@Composable
private fun HomeSpeedDial(
  onJoinCodeClick: () -> Unit,
  onCreateProjectClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  var expanded by rememberSaveable { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize()) {
    if (expanded) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.45f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) { expanded = false },
      )
    }
    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(end = 20.dp, bottom = 20.dp),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (expanded) {
        SpeedDialAction(
          label = stringResource(R.string.home_fab_join),
          onClick = {
            expanded = false
            onJoinCodeClick()
          },
        )
        SpeedDialAction(
          label = stringResource(R.string.home_fab_start),
          highlighted = true,
          onClick = {
            expanded = false
            onCreateProjectClick()
          },
        )
      }
      FloatingActionButton(
        modifier = Modifier.tourTarget(TourTarget.HOME_FAB),
        onClick = { expanded = !expanded },
        containerColor = colors.brandPrimary,
        contentColor = Color.White,
        shape = CircleShape,
      ) {
        if (expanded) {
          Icon(
            painter = painterResource(R.drawable.ic_close_small),
            contentDescription = stringResource(R.string.home_fab_close_cd),
            modifier = Modifier.size(22.dp),
          )
        } else {
          Text(
            text = "+",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.semantics {
              contentDescription = "Add"
            },
          )
        }
      }
    }
  }
}

@Composable
private fun SpeedDialAction(
  label: String,
  onClick: () -> Unit,
  highlighted: Boolean = false,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (highlighted) colors.brandPrimary else colors.card,
    contentColor = if (highlighted) Color.White else colors.textPrimary,
    border = if (highlighted) null else BorderStroke(1.dp, colors.cardBorder),
    shadowElevation = 4.dp,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
    )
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

