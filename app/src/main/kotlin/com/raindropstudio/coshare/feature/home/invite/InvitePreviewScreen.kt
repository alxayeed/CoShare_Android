package com.raindropstudio.coshare.feature.home.invite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.ProjectCoverArtwork
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.component.formatInviteTtl
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.InvitePartner
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun InvitePreviewScreen(
  uiState: InvitePreviewUiState,
  onAction: (InvitePreviewAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.preview?.colorHex) {
    val colors = CoShareTheme.colors
    val preview = uiState.preview

    Column(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas),
    ) {
      CoShareTopAppBar(
        title = stringResource(R.string.invite_title),
        onBackClick = { onAction(InvitePreviewAction.Back) },
        backLabel = stringResource(R.string.common_back),
        trailingContent = {
          if (preview != null) {
            val badgeText = when (preview.myMembershipStatus) {
              MembershipStatus.ACTIVE -> stringResource(R.string.invite_status_active)
              MembershipStatus.PENDING_APPROVAL -> stringResource(R.string.invite_status_requested)
              else -> stringResource(R.string.invite_status_pending)
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = colors.brandSoft,
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.brandPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        },
      )

      CoShareAdaptiveContainer(
        maxContentWidth = 680.dp,
        modifier = Modifier.weight(1f),
      ) {
        if (uiState.isLoading) {
          InvitePreviewSkeleton(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
          )
        } else if (uiState.errorMessage != null || preview == null) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
          ) {
            EmptyStateView(
              title = stringResource(R.string.invite_title),
              message = uiState.errorMessage?.asString()
                ?: stringResource(R.string.error_not_found),
              actionLabel = stringResource(R.string.common_retry),
              onAction = { onAction(InvitePreviewAction.Retry) },
            )
          }
        } else {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            InviteHeroCard(
              preview = preview,
              coverPhotoUrl = uiState.coverPhotoUrl,
            )

            InvitePartnersCard(partners = preview.partners)

            InviteCapabilitiesCard()
          }
        }
      }

      if (preview != null && !uiState.isLoading) {
        InviteBottomActionBar(
          preview = preview,
          isSubmitting = uiState.isSubmitting,
          onAction = onAction,
        )
      }
    }
  }
}

@Composable
private fun InviteHeroCard(
  preview: InvitePreview,
  coverPhotoUrl: String?,
) {
  val colors = CoShareTheme.colors
  val organizerName = preview.partners
    .firstOrNull { it.roleName.equals("Organizer", ignoreCase = true) }
    ?.fullName
  val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 116.dp),
    ) {
      ProjectCoverArtwork(
        photoModel = coverPhotoUrl,
        contentDescription = preview.projectName,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
            ),
          ),
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 116.dp)
          .padding(16.dp),
        verticalArrangement = Arrangement.Bottom,
      ) {
        Text(
          text = if (organizerName != null) {
            stringResource(R.string.invite_invited_by, organizerName)
          } else {
            stringResource(R.string.invite_preview_subtitle)
          },
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = preview.projectName,
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (!preview.description.isNullOrBlank()) {
        Text(
          text = preview.description,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }

      val ttlText = if (preview.myMembershipStatus == MembershipStatus.ACTIVE) {
        null
      } else {
        formatInviteTtl(preview.expiresAt ?: preview.inviteCodeExpiresAt)
      }
      if (ttlText != null) {
        Surface(
          shape = RoundedCornerShape(50),
          color = colors.warningSoft,
        ) {
          Text(
            text = ttlText,
            style = MaterialTheme.typography.labelMedium,
            color = colors.warning,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      CoShareDivider()

      val overviewRow1 = listOf(
        stringResource(R.string.invite_meta_partners) to stringResource(R.string.invite_meta_partners_value, preview.partners.size),
        stringResource(R.string.invite_meta_your_role) to stringResource(R.string.common_role_partner),
        stringResource(R.string.invite_meta_currency) to "${preview.currency} (${MoneyFormatter.currencySymbol(preview.currency)})",
      )
      CoShareAdaptiveMetricGrid(
        itemCount = overviewRow1.size,
        maxColumns = 3,
        minColumnWidth = 96.dp,
        horizontalSpacing = 10.dp,
        verticalSpacing = 8.dp,
      ) { index, columns ->
        val (label, value) = overviewRow1[index]
        MetadataCell(label = label, value = value, inline = columns == 1)
      }

      CoShareDivider()

      val overviewRow2 = listOf(
        stringResource(R.string.invite_meta_target_capital) to (
          preview.targetCapital?.let { MoneyFormatter.format(it, preview.currency) }
            ?: stringResource(R.string.common_none_dash)
          ),
        stringResource(R.string.invite_meta_target_end) to (
          preview.targetEndDate?.format(dateFormatter)
            ?: stringResource(R.string.common_none_dash)
          ),
        stringResource(R.string.invite_meta_profit_split) to stringResource(R.string.invite_meta_profit_split_value),
      )
      CoShareAdaptiveMetricGrid(
        itemCount = overviewRow2.size,
        maxColumns = 3,
        minColumnWidth = 104.dp,
        horizontalSpacing = 10.dp,
        verticalSpacing = 8.dp,
      ) { index, columns ->
        val (label, value) = overviewRow2[index]
        MetadataCell(label = label, value = value, inline = columns == 1)
      }
    }
  }
}

@Composable
private fun MetadataCell(
  label: String,
  value: String,
  inline: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  if (inline) {
    CoShareAdaptiveSpaceBetween(
      modifier = modifier,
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
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
        )
      },
    )
  } else {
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
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun InvitePartnersCard(partners: List<InvitePartner>) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.invite_current_partners_title, partners.size).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textMuted,
      )

      partners.forEach { partner ->
        val isOrganizer = partner.roleName.equals("Organizer", ignoreCase = true)
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 4.dp,
          alignTrailingToEndWhenWrapped = true,
          leading = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PartnerAvatar(
                name = partner.fullName,
                avatarUrl = partner.avatarUrl,
                size = 30.dp,
                backgroundColor = if (isOrganizer) colors.project.primary else null,
              )
              Text(
                text = partner.fullName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          trailing = {
            Text(
              text = partner.roleName,
              style = MaterialTheme.typography.labelMedium,
              color = if (isOrganizer) colors.project.primaryText else colors.textMuted,
            )
          },
        )
      }
    }
  }
}

@Composable
private fun InviteCapabilitiesCard() {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.invite_capabilities_title).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textMuted,
      )
      Text(
        text = stringResource(R.string.invite_capability_1),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
      Text(
        text = stringResource(R.string.invite_capability_2),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
      Text(
        text = stringResource(R.string.invite_capability_3),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
    }
  }
}

@Composable
private fun InviteBottomActionBar(
  preview: InvitePreview,
  isSubmitting: Boolean,
  onAction: (InvitePreviewAction) -> Unit,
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
      maxContentWidth = 680.dp,
      fillHeight = false,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        when (preview.myMembershipStatus) {
          MembershipStatus.ACTIVE -> {
            CoSharePrimaryButton(
              text = stringResource(R.string.invite_open_project),
              onClick = { onAction(InvitePreviewAction.OpenProject) },
              useProjectAccent = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          MembershipStatus.PENDING_APPROVAL -> {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = colors.warningSoft,
            ) {
              Text(
                text = stringResource(R.string.invite_already_requested),
                style = MaterialTheme.typography.labelMedium,
                color = colors.warning,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              )
            }
          }
          MembershipStatus.INVITED -> {
            CoShareAdaptiveButtonPair(
              secondaryButton = { btnModifier ->
                CoShareOutlinedButton(
                  onClick = { onAction(InvitePreviewAction.DeclineInvite) },
                  enabled = !isSubmitting,
                  modifier = btnModifier,
                ) {
                  Text(
                    text = stringResource(R.string.invite_decline),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              },
              primaryButton = { btnModifier ->
                CoSharePrimaryButton(
                  text = stringResource(R.string.invite_accept_join),
                  onClick = { onAction(InvitePreviewAction.AcceptOrRequestJoin) },
                  isLoading = isSubmitting,
                  useProjectAccent = true,
                  modifier = btnModifier,
                )
              },
            )
          }
          else -> {
            CoShareAdaptiveButtonPair(
              secondaryButton = { btnModifier ->
                CoShareOutlinedButton(
                  onClick = { onAction(InvitePreviewAction.Back) },
                  enabled = !isSubmitting,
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
                  text = stringResource(R.string.invite_request_join),
                  onClick = { onAction(InvitePreviewAction.AcceptOrRequestJoin) },
                  isLoading = isSubmitting,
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
}

@Composable
private fun InvitePreviewSkeleton(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      ShimmerBox(
        modifier = Modifier
          .fillMaxWidth()
          .height(112.dp),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
      )
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.75f).height(14.dp))
      }
    }
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        repeat(3) {
          ShimmerBox(modifier = Modifier.fillMaxWidth().height(28.dp))
        }
      }
    }
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

@PreviewLightDark
@Composable
private fun InvitePreviewScreenPreview() {
  CoShareTheme {
    InvitePreviewScreen(
      uiState = InvitePreviewUiState(
        isLoading = false,
        preview = InvitePreview(
          projectId = "p-inv",
          projectName = "Gazipur Dairy Pool",
          description = "Co-investing in 12 dairy cows with monthly feed pooling and quarterly milk revenue splits.",
          currency = "BDT",
          colorHex = "#0D9488",
          coverPhotoKey = null,
          targetCapital = BigDecimal("100000"),
          targetEndDate = LocalDate.of(2027, 4, 30),
          myMembershipStatus = MembershipStatus.INVITED,
            partners = listOf(
            InvitePartner("u-1", "Rahim Uddin", null, "Organizer"),
            InvitePartner("u-2", "Sajidul Haque", null, "Partner"),
            InvitePartner("u-3", "Mahmudul Kabir", null, "Partner"),
          ),
          memberId = "m-1",
          expiresAt = Instant.now().plusSeconds(6 * 86400),
        ),
      ),
      onAction = {},
    )
  }
}
