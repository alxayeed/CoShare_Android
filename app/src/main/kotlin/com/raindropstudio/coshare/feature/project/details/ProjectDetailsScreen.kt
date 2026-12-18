package com.raindropstudio.coshare.feature.project.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveButtonPair
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveMetricGrid
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.MoneyText
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.ProjectCoverArtwork
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.component.formatInviteTtl
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.feature.tour.TourTarget
import com.raindropstudio.coshare.feature.tour.tourTarget
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.PendingEmailInvite
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectMember
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectRole
import com.raindropstudio.coshare.domain.model.ProjectStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsScreen(
  uiState: ProjectDetailsUiState,
  onAction: (ProjectDetailsAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.details?.colorHex) {
    val colors = CoShareTheme.colors
    val details = uiState.details

    Column(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas)
        .imePadding(),
    ) {
      CoShareTopAppBar(
        title = stringResource(R.string.details_title),
        onBackClick = { onAction(ProjectDetailsAction.Back) },
        backLabel = stringResource(R.string.common_back),
        trailingContent = {
          if (uiState.canEditProject) {
            Text(
              text = stringResource(R.string.common_edit),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = colors.project.primaryText,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                  role = Role.Button,
                  onClick = { onAction(ProjectDetailsAction.OpenEdit) },
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        },
      )

      CoShareAdaptiveContainer(
        maxContentWidth = 720.dp,
        modifier = Modifier.weight(1f),
      ) {
        PullToRefreshBox(
          isRefreshing = uiState.isRefreshing,
          onRefresh = { onAction(ProjectDetailsAction.Refresh) },
          modifier = Modifier.fillMaxSize(),
        ) {
          when {
            uiState.isLoading && details == null -> {
              ProjectDetailsSkeleton(
                modifier = Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .padding(16.dp),
              )
            }

            uiState.errorMessage != null && details == null -> {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(16.dp),
              ) {
                EmptyStateView(
                  title = stringResource(R.string.details_title),
                  message = uiState.errorMessage.asString(),
                  actionLabel = stringResource(R.string.common_retry),
                  onAction = { onAction(ProjectDetailsAction.Refresh) },
                  useProjectAccent = true,
                )
              }
            }

            details != null -> {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .navigationBarsPadding()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                ProjectOverviewCard(
                  details = details,
                  coverPhotoUrl = uiState.coverPhotoUrl,
                )

                if (uiState.canInviteMembers) {
                  Box(modifier = Modifier.tourTarget(TourTarget.DETAILS_INVITE)) {
InvitePartnersCard(
                    inviteCode = details.inviteCode,
                    inviteCodeExpiresAt = details.inviteCodeExpiresAt,
                    copiedCode = uiState.copiedCode,
                    showInviteEmailBox = uiState.showInviteEmailBox,
                    inviteEmail = uiState.inviteEmail,
                    inviteEmailError = uiState.inviteEmailError?.asString(),
                    inviteSentTo = uiState.inviteSentTo,
                    invitePendingRegistration = uiState.invitePendingRegistration,
                    isSubmitting = uiState.isSubmittingAction,
                    onAction = onAction,
                  )
}
                }

                if (uiState.canApproveRequests && uiState.pendingRequests.isNotEmpty()) {
                  PendingJoinRequestsCard(
                    requests = uiState.pendingRequests,
                    isSubmitting = uiState.isSubmittingAction,
                    onRespond = { memberId, accept ->
                      onAction(ProjectDetailsAction.RespondToJoinRequest(memberId, accept))
                    },
                  )
                }

                PartnersRosterCard(
                  details = details,
                  activeMembers = uiState.activeMembers,
                  invitedMembers = uiState.invitedMembers,
                  pendingEmailInvites = uiState.pendingEmailInvites,
                  canInviteMembers = uiState.canInviteMembers,
                  canCancelEmailInvites = uiState.canCancelEmailInvites,
                  removableMemberIds = uiState.removableMemberIds,
                  transferEligibleUserIds = uiState.transferEligibleUserIds,
                  roleChangeEligibleMemberIds = uiState.roleChangeEligibleMemberIds,
                  onAction = onAction,
                )

                GovernanceCard(
                  canViewAuditLog = uiState.canViewAuditLog,
                  canManageRoles = uiState.canManageRoles,
                  canArchiveProject = uiState.canArchiveProject,
                  canLeaveProject = uiState.canLeaveProject,
                  onAction = onAction,
                )
              }
            }
          }
        }
      }
    }

    val confirmDialog = uiState.pendingConfirmDialog
    if (confirmDialog != null && details != null) {
      when (confirmDialog) {
        is ProjectDetailsDialog.ClaimUnclaimedSeat -> {
          ClaimUnclaimedSeatDialog(
            dialog = confirmDialog,
            currency = details.currency,
            onSelectSeat = { seatId -> onAction(ProjectDetailsAction.SelectClaimSeat(seatId)) },
            onDismiss = { onAction(ProjectDetailsAction.DismissDialog) },
            onConfirm = { onAction(ProjectDetailsAction.ConfirmDialog) },
          )
        }
        is ProjectDetailsDialog.ChangeMemberRole -> {
          ChangeMemberRoleDialog(
            dialog = confirmDialog,
            roles = details.roles.filter { !it.name.equals("Organizer", ignoreCase = true) },
            onSelectRole = { roleId -> onAction(ProjectDetailsAction.SelectMemberRole(roleId)) },
            onDismiss = { onAction(ProjectDetailsAction.DismissDialog) },
            onConfirm = { onAction(ProjectDetailsAction.ConfirmDialog) },
          )
        }
        else -> {
          ProjectDetailsConfirmDialog(
            dialog = confirmDialog,
            projectName = details.name,
            onDismiss = { onAction(ProjectDetailsAction.DismissDialog) },
            onConfirm = { onAction(ProjectDetailsAction.ConfirmDialog) },
          )
        }
      }
    }
  }
}

@Composable
private fun ProjectOverviewCard(
  details: ProjectDetails,
  coverPhotoUrl: String?,
) {
  val colors = CoShareTheme.colors
  val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }
  val statusLabel = if (details.status == ProjectStatus.ARCHIVED) {
    stringResource(R.string.details_status_archived)
  } else {
    stringResource(R.string.details_status_active)
  }
  val currencyLabel = stringResource(
    R.string.details_currency_badge,
    details.currency,
    MoneyFormatter.currencySymbol(details.currency),
  )

  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 112.dp),
    ) {
      ProjectCoverArtwork(
        photoModel = coverPhotoUrl,
        contentDescription = details.name,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Black.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.7f)),
            ),
          ),
      )
      Box(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .padding(14.dp),
      ) {
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 6.dp,
          verticalAlignment = Alignment.Bottom,
          leading = {
            Column {
              Text(
                text = details.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "${stringResource(R.string.details_shared_venture_type)} · $currencyLabel",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          },
          trailing = {
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.White.copy(alpha = 0.2f),
            ) {
              Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          },
        )
      }
    }

    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (!details.description.isNullOrBlank()) {
        Text(
          text = details.description,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
        CoShareDivider()
      }

      val overviewMetrics = listOf(
        stringResource(R.string.invite_meta_target_capital) to (
          details.targetCapital?.let { MoneyFormatter.format(it, details.currency) }
            ?: stringResource(R.string.common_none_dash)
          ),
        stringResource(R.string.invite_meta_target_end) to (
          details.targetEndDate?.format(dateFormatter) ?: stringResource(R.string.common_none_dash)
          ),
        stringResource(R.string.invite_meta_profit_split) to
          stringResource(R.string.invite_meta_profit_split_value),
      )
      CoShareAdaptiveMetricGrid(
        itemCount = overviewMetrics.size,
        maxColumns = 3,
        minColumnWidth = 104.dp,
        horizontalSpacing = 12.dp,
        verticalSpacing = 10.dp,
      ) { index, columns ->
        val (label, value) = overviewMetrics[index]
        if (columns == 1) {
          CoShareAdaptiveSpaceBetween(
            verticalSpacing = 2.dp,
            leading = {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSubtle,
              )
            },
            trailing = {
              Text(
                text = value,
                style = CoShareTextStyles.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontFeatureSettings = "tnum",
                ),
                color = colors.textPrimary,
              )
            },
          )
        } else {
          MetadataMetric(
            label = label,
            value = value,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun MetadataMetric(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = colors.textSubtle,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = CoShareTextStyles.labelMedium.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
      ),
      color = colors.textPrimary,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun InvitePartnersCard(
  inviteCode: String,
  inviteCodeExpiresAt: Instant?,
  copiedCode: Boolean,
  showInviteEmailBox: Boolean,
  inviteEmail: String,
  inviteEmailError: String?,
  inviteSentTo: String?,
  invitePendingRegistration: Boolean,
  isSubmitting: Boolean,
  onAction: (ProjectDetailsAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val codeTtlText = formatInviteTtl(inviteCodeExpiresAt)
  val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 6.dp,
          leading = {
            Text(
              text = stringResource(R.string.details_invite_partners_header).uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = colors.textMuted,
            )
          },
          trailing = {
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = inviteCode,
                style = CoShareTextStyles.monoCode,
                color = colors.textPrimary,
              )
              Text(
                text = stringResource(R.string.details_new_code),
                style = MaterialTheme.typography.labelMedium,
                color = colors.project.primaryText,
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .clickable(
                    enabled = !isSubmitting,
                    role = Role.Button,
                    onClick = { onAction(ProjectDetailsAction.RefreshInviteCode) },
                  )
                  .padding(horizontal = 4.dp, vertical = 2.dp),
              )
            }
          },
        )
        if (codeTtlText != null) {
          Text(
            text = stringResource(R.string.details_invite_code_ttl, codeTtlText),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSubtle,
          )
        }
      }

      CoShareAdaptiveButtonPair(
        spacing = 8.dp,
        stackThreshold = 300.dp,
        primaryFirstWhenStacked = false,
        secondaryButton = { btnModifier ->
          CoShareOutlinedButton(
            onClick = { onAction(ProjectDetailsAction.CopyInviteCode) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = btnModifier,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
              Icon(
                painter = painterResource(if (copiedCode) R.drawable.ic_check else R.drawable.ic_copy),
                contentDescription = null,
                tint = if (copiedCode) colors.project.primaryText else colors.textPrimary,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = stringResource(
                  if (copiedCode) R.string.details_code_copied else R.string.details_copy_code,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = if (copiedCode) colors.project.primaryText else colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        primaryButton = { btnModifier ->
          CoSharePrimaryButton(
            text = stringResource(R.string.details_invite_email_btn),
            onClick = { onAction(ProjectDetailsAction.ToggleInviteEmailBox) },
            useProjectAccent = true,
            leadingIcon = {
              Icon(
                painter = painterResource(R.drawable.ic_mail),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
            },
            modifier = btnModifier,
          )
        },
      )

      if (showInviteEmailBox) {
        CoShareDivider()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.details_invite_email_label),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth < 290.dp * fontScale) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CoShareTextField(
                  label = "",
                  value = inviteEmail,
                  onValueChange = { onAction(ProjectDetailsAction.InviteEmailChanged(it)) },
                  placeholder = stringResource(R.string.details_invite_email_placeholder),
                  errorText = inviteEmailError,
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Send,
                  ),
                  keyboardActions = KeyboardActions(
                    onSend = { onAction(ProjectDetailsAction.SubmitEmailInvite) },
                  ),
                  modifier = Modifier.fillMaxWidth(),
                )
                CoSharePrimaryButton(
                  text = stringResource(R.string.details_invite_send),
                  onClick = { onAction(ProjectDetailsAction.SubmitEmailInvite) },
                  isLoading = isSubmitting,
                  useProjectAccent = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
              ) {
                CoShareTextField(
                  label = "",
                  value = inviteEmail,
                  onValueChange = { onAction(ProjectDetailsAction.InviteEmailChanged(it)) },
                  placeholder = stringResource(R.string.details_invite_email_placeholder),
                  errorText = inviteEmailError,
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Send,
                  ),
                  keyboardActions = KeyboardActions(
                    onSend = { onAction(ProjectDetailsAction.SubmitEmailInvite) },
                  ),
                  modifier = Modifier.weight(1f),
                )
                CoSharePrimaryButton(
                  text = stringResource(R.string.details_invite_send),
                  onClick = { onAction(ProjectDetailsAction.SubmitEmailInvite) },
                  isLoading = isSubmitting,
                  useProjectAccent = true,
                  modifier = Modifier.padding(top = 4.dp),
                )
              }
            }
          }
        }
      }

      if (!inviteSentTo.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = colors.project.primarySoft,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.project.primaryText,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(
                  if (invitePendingRegistration) {
                    R.string.details_invite_prereg_queued
                  } else {
                    R.string.details_invite_queued
                  },
                  inviteSentTo,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.project.primaryText,
              )
            }
            Text(
              text = stringResource(R.string.common_close),
              style = MaterialTheme.typography.labelMedium,
              color = colors.project.primaryText,
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(
                  role = Role.Button,
                  onClick = { onAction(ProjectDetailsAction.DismissInviteBanner) },
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PendingJoinRequestsCard(
  requests: List<ProjectMember>,
  isSubmitting: Boolean,
  onRespond: (memberId: String, accept: Boolean) -> Unit,
) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 4.dp,
        leading = {
          Text(
            text = stringResource(R.string.details_pending_requests_header).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
          )
        },
        trailing = {
          Surface(
            shape = RoundedCornerShape(50),
            color = colors.negativeSoft,
          ) {
            Text(
              text = requests.size.toString(),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = colors.negative,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        },
      )

      requests.forEachIndexed { index, requester ->
        if (index > 0) CoShareDivider()
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            PartnerAvatar(
              name = requester.fullName,
              avatarUrl = requester.avatarUrl,
              size = 32.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = requester.fullName,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = requester.email ?: stringResource(R.string.details_requested_via_link),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          CoShareAdaptiveButtonPair(
            spacing = 8.dp,
            stackThreshold = 280.dp,
            secondaryButton = { btnModifier ->
              CoShareOutlinedButton(
                onClick = { onRespond(requester.memberId, false) },
                enabled = !isSubmitting,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = btnModifier,
              ) {
                Text(
                  text = stringResource(R.string.details_decline),
                  style = MaterialTheme.typography.labelMedium,
                  textAlign = TextAlign.Center,
                  maxLines = 2,
                )
              }
            },
            primaryButton = { btnModifier ->
              CoSharePrimaryButton(
                text = stringResource(R.string.details_approve),
                onClick = { onRespond(requester.memberId, true) },
                enabled = !isSubmitting,
                useProjectAccent = true,
                modifier = btnModifier,
              )
            },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnersRosterCard(
  details: ProjectDetails,
  activeMembers: List<ProjectMember>,
  invitedMembers: List<ProjectMember>,
  pendingEmailInvites: List<PendingEmailInvite>,
  canInviteMembers: Boolean,
  canCancelEmailInvites: Boolean,
  removableMemberIds: Set<String>,
  transferEligibleUserIds: Set<String>,
  roleChangeEligibleMemberIds: Set<String> = emptySet(),
  onAction: (ProjectDetailsAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val joinedFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    CoShareAdaptiveSpaceBetween(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalSpacing = 4.dp,
      leading = {
        Text(
          text = stringResource(R.string.details_partners_header, activeMembers.size).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = colors.textMuted,
        )
      },
      trailing = {
        if (canInviteMembers) {
          Text(
            text = stringResource(R.string.details_invite_inline),
            style = MaterialTheme.typography.labelMedium,
            color = colors.project.primaryText,
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .clickable(
                role = Role.Button,
                onClick = { onAction(ProjectDetailsAction.ToggleInviteEmailBox) },
              )
              .padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      },
    )
    CoShareDivider()

    activeMembers.forEachIndexed { index, member ->
      if (index > 0) CoShareDivider()
      val isOrganizer = member.roleName.equals("Organizer", ignoreCase = true)
      val isSelf = member.userId == details.myUserId
      val canRemove = member.memberId in removableMemberIds
      val canTransfer = member.userId in transferEligibleUserIds
      val canChangeRole = member.memberId in roleChangeEligibleMemberIds
      var menuExpanded by remember(member.memberId) { mutableStateOf(false) }

      CoShareAdaptiveSpaceBetween(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalSpacing = 10.dp,
        verticalSpacing = 8.dp,
        alignTrailingToEndWhenWrapped = true,
        leading = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PartnerAvatar(
              name = member.fullName,
              avatarUrl = member.avatarUrl,
              size = 34.dp,
              backgroundColor = if (isOrganizer) colors.project.primary else null,
            )
            Column {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = member.fullName,
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.textPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                if (isSelf) {
                  Text(
                    text = stringResource(R.string.details_you_tag),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSubtle,
                  )
                }
                if (isOrganizer) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.project.primarySoft,
                  ) {
                    Text(
                      text = member.roleName,
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.project.primaryText,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              val joinedText = member.joinedAt?.let { instant ->
                val localDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
                stringResource(R.string.details_joined_on, localDate.format(joinedFormatter))
              } ?: member.roleName
              Text(
                text = joinedText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
              )
            }
          }
        },
        trailing = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (member.capital != null) {
              Column(horizontalAlignment = Alignment.End) {
                MoneyText(
                  amount = member.capital,
                  currencyCode = details.currency,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                if (member.sharePercent != null) {
                  Text(
                    text = stringResource(
                      R.string.details_share_pct,
                      member.sharePercent.stripTrailingZeros().toPlainString(),
                    ),
                    style = CoShareTextStyles.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSubtle,
                  )
                }
              }
            } else if (!isOrganizer) {
              Text(
                text = member.roleName,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
              )
            }

            if (canRemove || canTransfer || canChangeRole) {
              Box {
                Surface(
                  shape = CircleShape,
                  color = colors.surfaceSoft,
                  border = BorderStroke(1.dp, colors.surfaceBorder),
                  modifier = Modifier
                    .clip(CircleShape)
                    .clickable(
                      role = Role.Button,
                      onClickLabel = stringResource(R.string.details_partner_actions_desc),
                      onClick = { menuExpanded = true },
                    ),
                ) {
                  Text(
                    text = "⋯",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                DropdownMenu(
                  expanded = menuExpanded,
                  onDismissRequest = { menuExpanded = false },
                ) {
                  if (canChangeRole) {
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = stringResource(R.string.details_change_role),
                          style = MaterialTheme.typography.bodyMedium,
                        )
                      },
                      onClick = {
                        menuExpanded = false
                        onAction(ProjectDetailsAction.RequestChangeMemberRole(member))
                      },
                    )
                  }
                  if (canTransfer) {
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = stringResource(R.string.details_make_organizer),
                          style = MaterialTheme.typography.bodyMedium,
                        )
                      },
                      onClick = {
                        menuExpanded = false
                        onAction(ProjectDetailsAction.RequestTransferOwnership(member))
                      },
                    )
                  }
                  if (canRemove) {
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = stringResource(R.string.details_remove_partner),
                          style = MaterialTheme.typography.bodyMedium,
                          color = colors.negative,
                        )
                      },
                      onClick = {
                        menuExpanded = false
                        onAction(ProjectDetailsAction.RequestRemoveMember(member))
                      },
                    )
                  }
                }
              }
            }
          }
        },
      )
    }

    if (invitedMembers.isNotEmpty()) {
      invitedMembers.forEach { invited ->
        CoShareDivider()
        val canCancel = invited.memberId in removableMemberIds
        val ttlText = formatInviteTtl(invited.inviteExpiresAt)
        val subtitleText = listOfNotNull(
          invited.email?.takeIf { it.isNotBlank() },
          ttlText,
        ).joinToString(" · ")
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PartnerAvatar(
            name = invited.fullName,
            avatarUrl = invited.avatarUrl,
            size = 30.dp,
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Column {
              Text(
                text = invited.fullName,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (subtitleText.isNotEmpty()) {
                Text(
                  text = subtitleText,
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.textMuted,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            CoShareAdaptiveSpaceBetween(
              verticalSpacing = 4.dp,
              leading = {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = colors.warningSoft,
                ) {
                  Text(
                    text = stringResource(R.string.details_invited_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.warning,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              },
              trailing = {
                if (canCancel) {
                  Text(
                    text = stringResource(R.string.details_cancel_invite),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.negative,
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .clickable(
                        role = Role.Button,
                        onClick = { onAction(ProjectDetailsAction.RequestRemoveMember(invited)) },
                      )
                      .padding(horizontal = 4.dp, vertical = 2.dp),
                  )
                }
              },
            )
          }
        }
      }
    }

    if (pendingEmailInvites.isNotEmpty()) {
      pendingEmailInvites.forEach { emailInvite ->
        CoShareDivider()
        val ttlText = formatInviteTtl(emailInvite.expiresAt)
        val subtitleText = listOfNotNull(
          emailInvite.roleName,
          ttlText,
        ).joinToString(" · ")
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PartnerAvatar(
            name = emailInvite.email,
            avatarUrl = null,
            size = 30.dp,
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Column {
              Text(
                text = emailInvite.email,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            CoShareAdaptiveSpaceBetween(
              verticalSpacing = 4.dp,
              leading = {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = colors.brandSoft,
                ) {
                  Text(
                    text = stringResource(R.string.details_awaiting_signup_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.brandPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              },
              trailing = {
                if (canCancelEmailInvites) {
                  Text(
                    text = stringResource(R.string.details_cancel_invite),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.negative,
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .clickable(
                        role = Role.Button,
                        onClick = { onAction(ProjectDetailsAction.RequestCancelEmailInvite(emailInvite)) },
                      )
                      .padding(horizontal = 4.dp, vertical = 2.dp),
                  )
                }
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GovernanceCard(
  canViewAuditLog: Boolean,
  canManageRoles: Boolean = false,
  canArchiveProject: Boolean,
  canLeaveProject: Boolean,
  onAction: (ProjectDetailsAction) -> Unit,
) {
  val colors = CoShareTheme.colors

  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    CoShareAdaptiveSpaceBetween(
      modifier = Modifier
        .clickable(
          role = Role.Button,
          onClick = { onAction(ProjectDetailsAction.OpenRolesPermissions) },
        )
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalSpacing = 2.dp,
      leading = {
        Text(
          text = stringResource(R.string.details_roles_permissions),
          style = MaterialTheme.typography.labelLarge,
          color = colors.textPrimary,
        )
      },
      trailing = {
        Text(
          text = stringResource(
            if (canManageRoles) R.string.details_roles_manage else R.string.details_audit_view,
          ),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
        )
      },
    )

    if (canViewAuditLog) {
      CoShareDivider()
      CoShareAdaptiveSpaceBetween(
        modifier = Modifier
          .clickable(
            role = Role.Button,
            onClick = { onAction(ProjectDetailsAction.OpenAuditLog) },
          )
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalSpacing = 2.dp,
        leading = {
          Text(
            text = stringResource(R.string.details_audit_log),
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
          )
        },
        trailing = {
          Text(
            text = stringResource(R.string.details_audit_view),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
        },
      )
    }

    if (canArchiveProject || canLeaveProject) {
      CoShareDivider()
      val labelRes = if (canArchiveProject) {
        R.string.details_archive_project
      } else {
        R.string.details_leave_project
      }
      val clickAction = if (canArchiveProject) {
        ProjectDetailsAction.RequestArchiveProject
      } else {
        ProjectDetailsAction.RequestLeaveProject
      }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(
            role = Role.Button,
            onClick = { onAction(clickAction) },
          )
          .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Text(
          text = stringResource(labelRes),
          style = MaterialTheme.typography.labelLarge,
          color = colors.negative,
        )
      }
    }
  }
}

@Composable
private fun ProjectDetailsConfirmDialog(
  dialog: ProjectDetailsDialog,
  projectName: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val title: String
  val body: String
  val confirmLabel: String
  val destructive: Boolean

  when (dialog) {
    is ProjectDetailsDialog.RemoveMember -> {
      title = stringResource(R.string.details_dialog_remove_title)
      body = stringResource(R.string.details_dialog_remove_body, dialog.member.fullName)
      confirmLabel = stringResource(R.string.details_dialog_confirm_remove)
      destructive = true
    }
    is ProjectDetailsDialog.CancelEmailInvite -> {
      title = stringResource(R.string.details_dialog_cancel_email_invite_title)
      body = stringResource(R.string.details_dialog_cancel_email_invite_body, dialog.invite.email)
      confirmLabel = stringResource(R.string.details_dialog_confirm_cancel_invite)
      destructive = true
    }
    is ProjectDetailsDialog.TransferOwnership -> {
      title = stringResource(R.string.details_dialog_transfer_title)
      body = stringResource(R.string.details_dialog_transfer_body, dialog.member.fullName)
      confirmLabel = stringResource(R.string.details_dialog_confirm_transfer)
      destructive = false
    }
    ProjectDetailsDialog.ArchiveProject -> {
      title = stringResource(R.string.details_dialog_archive_title)
      body = stringResource(R.string.details_dialog_archive_body)
      confirmLabel = stringResource(R.string.details_dialog_confirm_archive)
      destructive = true
    }
    ProjectDetailsDialog.LeaveProject -> {
      title = stringResource(R.string.details_dialog_leave_title)
      body = stringResource(R.string.details_dialog_leave_body, projectName)
      confirmLabel = stringResource(R.string.details_dialog_confirm_leave)
      destructive = true
    }
    is ProjectDetailsDialog.ClaimUnclaimedSeat,
    is ProjectDetailsDialog.ChangeMemberRole,
    -> return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    titleContentColor = colors.textPrimary,
    textContentColor = colors.textMuted,
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text(
          text = confirmLabel,
          style = MaterialTheme.typography.labelLarge,
          color = if (destructive) colors.negative else colors.project.primaryText,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.common_cancel),
          style = MaterialTheme.typography.labelLarge,
          color = colors.textMuted,
        )
      }
    },
  )
}

@Composable
private fun ChangeMemberRoleDialog(
  dialog: ProjectDetailsDialog.ChangeMemberRole,
  roles: List<com.raindropstudio.coshare.domain.model.ProjectRole>,
  onSelectRole: (String) -> Unit,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val colors = CoShareTheme.colors
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    titleContentColor = colors.textPrimary,
    textContentColor = colors.textMuted,
    title = {
      Text(
        text = stringResource(R.string.details_change_role_title, dialog.member.fullName),
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        roles.forEach { role ->
          val selected = dialog.selectedRoleId == role.id
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(role = Role.RadioButton) { onSelectRole(role.id) },
            shape = RoundedCornerShape(12.dp),
            color = if (selected) colors.project.primarySoft else colors.surfaceSoft,
            border = BorderStroke(1.dp, if (selected) colors.project.primary else colors.surfaceBorder),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RadioButton(
                selected = selected,
                onClick = { onSelectRole(role.id) },
              )
              Text(
                text = role.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text(
          text = stringResource(R.string.common_save),
          style = MaterialTheme.typography.labelLarge,
          color = colors.project.primaryText,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.common_cancel),
          style = MaterialTheme.typography.labelLarge,
          color = colors.textMuted,
        )
      }
    },
  )
}

@Composable
private fun ClaimUnclaimedSeatDialog(
  dialog: ProjectDetailsDialog.ClaimUnclaimedSeat,
  currency: String,
  onSelectSeat: (String?) -> Unit,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val targetLabel = when (val target = dialog.target) {
    is SeatClaimTarget.EmailInvite -> target.email
    is SeatClaimTarget.JoinRequest -> target.member.fullName
  }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    titleContentColor = colors.textPrimary,
    textContentColor = colors.textMuted,
    title = {
      Text(
        text = stringResource(R.string.details_seat_claim_title),
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.details_seat_claim_body, targetLabel),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
        dialog.seats.forEach { seat ->
          val selected = dialog.selectedSeatId == seat.id
          val detailParts = buildList {
            if (seat.capital.signum() > 0) {
              add(
                stringResource(
                  R.string.details_seat_claim_capital_logged,
                  MoneyFormatter.format(seat.capital, currency),
                ),
              )
            }
            if (seat.waivedAmount.signum() > 0) {
              add(
                stringResource(
                  R.string.details_seat_claim_waived_logged,
                  MoneyFormatter.format(seat.waivedAmount, currency),
                ),
              )
            }
          }
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(role = Role.RadioButton) { onSelectSeat(seat.id) },
            shape = RoundedCornerShape(12.dp),
            color = if (selected) colors.project.primarySoft else colors.surfaceSoft,
            border = BorderStroke(1.dp, if (selected) colors.project.primary else colors.surfaceBorder),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RadioButton(
                selected = selected,
                onClick = { onSelectSeat(seat.id) },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = seat.label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.textPrimary,
                )
                if (detailParts.isNotEmpty()) {
                  Text(
                    text = detailParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.project.primaryText,
                  )
                }
              }
            }
          }
        }
        val newSelected = dialog.selectedSeatId == null
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton) { onSelectSeat(null) },
          shape = RoundedCornerShape(12.dp),
          color = if (newSelected) colors.project.primarySoft else colors.surfaceSoft,
          border = BorderStroke(1.dp, if (newSelected) colors.project.primary else colors.surfaceBorder),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RadioButton(
              selected = newSelected,
              onClick = { onSelectSeat(null) },
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.details_seat_claim_no_match),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
              )
              Text(
                text = stringResource(R.string.details_seat_claim_no_match_desc),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text(
          text = stringResource(R.string.details_seat_claim_confirm),
          style = MaterialTheme.typography.labelLarge,
          color = colors.project.primaryText,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.common_cancel),
          style = MaterialTheme.typography.labelLarge,
          color = colors.textMuted,
        )
      }
    },
  )
}

@Composable
private fun ProjectDetailsSkeleton(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      ShimmerBox(
        modifier = Modifier
          .fillMaxWidth()
          .height(104.dp),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
      )
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.7f).height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          repeat(3) {
            ShimmerBox(modifier = Modifier.weight(1f).height(34.dp))
          }
        }
      }
    }
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ShimmerBox(modifier = Modifier.weight(1f).height(42.dp))
          ShimmerBox(modifier = Modifier.weight(1f).height(42.dp))
        }
      }
    }
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        repeat(3) {
          ShimmerBox(modifier = Modifier.fillMaxWidth().height(36.dp))
        }
      }
    }
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

@PreviewLightDark
@Composable
private fun ProjectDetailsScreenPreview() {
  val members = listOf(
    ProjectMember(
      memberId = "m-1",
      userId = "u-1",
      fullName = "Tanvir Rahman",
      email = "tanvir@coshare.test",
      avatarUrl = null,
      roleId = "r-1",
      roleName = "Organizer",
      status = MembershipStatus.ACTIVE,
      joinedAt = Instant.parse("2026-11-12T08:00:00Z"),
      capital = BigDecimal("21500"),
      sharePercent = BigDecimal("27.5"),
    ),
    ProjectMember(
      memberId = "m-2",
      userId = "u-2",
      fullName = "Rahim Uddin",
      email = "rahim@coshare.test",
      avatarUrl = null,
      roleId = "r-2",
      roleName = "Partner",
      status = MembershipStatus.ACTIVE,
      joinedAt = Instant.parse("2026-11-12T09:00:00Z"),
      capital = BigDecimal("20000"),
      sharePercent = BigDecimal("25.5"),
    ),
    ProjectMember(
      memberId = "m-3",
      userId = "u-3",
      fullName = "Karim Mia",
      email = "karim@coshare.test",
      avatarUrl = null,
      roleId = "r-2",
      roleName = "Partner",
      status = MembershipStatus.ACTIVE,
      joinedAt = Instant.parse("2026-11-13T09:00:00Z"),
      capital = BigDecimal("18500"),
      sharePercent = BigDecimal("23.5"),
    ),
    ProjectMember(
      memberId = "m-4",
      userId = "u-4",
      fullName = "Nabil Hasan",
      email = null,
      avatarUrl = null,
      roleId = "r-2",
      roleName = "Partner",
      status = MembershipStatus.PENDING_APPROVAL,
      joinedAt = null,
    ),
  )

  CoShareTheme {
    ProjectDetailsScreen(
      uiState = ProjectDetailsUiState(
        isLoading = false,
        details = ProjectDetails(
          id = "p-1",
          name = "Bogra Agro Batch 01",
          description = "Seasonal fish & paddy venture with 4 partners. Capital pooled equally with collection rounds for feed and fuel.",
          projectType = "shared_business",
          currency = "BDT",
          colorHex = "#0891B2",
          coverPhotoKey = null,
          targetCapital = BigDecimal("100000"),
          targetEndDate = LocalDate.of(2027, 4, 30),
          inviteCode = "BGR-2026-X9",
          inviteCodeExpiresAt = Instant.now().plusSeconds(6 * 86400),
          status = ProjectStatus.ACTIVE,
          createdBy = "u-1",
          myUserId = "u-1",
          myPermissions = setOf(
            ProjectPermissionKey.PROJECT_UPDATE,
            ProjectPermissionKey.PROJECT_ARCHIVE,
            ProjectPermissionKey.MEMBER_INVITE,
            ProjectPermissionKey.MEMBER_APPROVE,
            ProjectPermissionKey.MEMBER_REMOVE,
            ProjectPermissionKey.AUDIT_VIEW,
          ),
          members = members,
          pendingEmailInvites = listOf(
            PendingEmailInvite(
              id = "ei-1",
              email = "sadia@coshare.test",
              roleName = "Partner",
              expiresAt = Instant.now().plusSeconds(7 * 86400),
              createdAt = Instant.now(),
            ),
          ),
          roles = listOf(
            ProjectRole("r-1", "Organizer", true, emptySet()),
            ProjectRole("r-2", "Partner", true, emptySet()),
          ),
          allPermissions = emptyList(),
        ),
        activeMembers = members.filter { it.status == MembershipStatus.ACTIVE },
        pendingRequests = members.filter { it.status == MembershipStatus.PENDING_APPROVAL },
        pendingEmailInvites = listOf(
          PendingEmailInvite(
            id = "ei-1",
            email = "sadia@coshare.test",
            roleName = "Partner",
            expiresAt = Instant.now().plusSeconds(7 * 86400),
            createdAt = Instant.now(),
          ),
        ),
        canEditProject = true,
        canInviteMembers = true,
        canCancelEmailInvites = true,
        canApproveRequests = true,
        canViewAuditLog = true,
        canArchiveProject = true,
        removableMemberIds = setOf("m-2", "m-3"),
        transferEligibleUserIds = setOf("u-2", "u-3"),
      ),
      onAction = {},
    )
  }
}
