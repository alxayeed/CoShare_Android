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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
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
        trailingContent = {
          if (preview != null && preview.myMembershipStatus != MembershipStatus.INVITED) {
            val badgeText = when (preview.myMembershipStatus) {
              MembershipStatus.ACTIVE -> stringResource(R.string.invite_status_active)
              MembershipStatus.PENDING_APPROVAL -> stringResource(R.string.invite_status_requested)
              else -> stringResource(R.string.invite_status_pending)
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = colors.project.primarySoft,
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.project.primaryText,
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
  val organizerName = preview.partners
    .firstOrNull { it.roleName.equals("Organizer", ignoreCase = true) }
    ?.fullName
  val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp)),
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
            colors = listOf(Color.Black.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.62f)),
          ),
        ),
    )
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (organizerName != null) {
            stringResource(R.string.invite_invited_by, organizerName)
          } else {
            stringResource(R.string.invite_preview_subtitle)
          },
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color.White.copy(alpha = 0.88f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.size(8.dp))
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color.White.copy(alpha = 0.2f),
        ) {
          Text(
            text = stringResource(R.string.common_role_partner),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = preview.projectName,
        fontSize = 24.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
        color = Color.White,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      if (!preview.description.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = preview.description,
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.86f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      val ttlText = if (preview.myMembershipStatus == MembershipStatus.ACTIVE) {
        null
      } else {
        formatInviteTtl(preview.expiresAt ?: preview.inviteCodeExpiresAt)
      }
      if (ttlText != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color.Black.copy(alpha = 0.35f),
        ) {
          Text(
            text = ttlText,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(Color.White.copy(alpha = 0.22f)),
      )
      Spacer(modifier = Modifier.height(12.dp))

      val overviewRow = listOf(
        stringResource(R.string.invite_meta_currency) to preview.currency,
        stringResource(R.string.invite_meta_partners) to preview.partners.size.toString(),
        stringResource(R.string.invite_meta_target_end) to (
          preview.targetEndDate?.format(dateFormatter)
            ?: stringResource(R.string.common_none_dash)
          ),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        overviewRow.forEach { (label, value) ->
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = label,
              fontSize = 10.5.sp,
              color = Color.White.copy(alpha = 0.72f),
              maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = value,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InvitePartnersCard(partners: List<InvitePartner>) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(15.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.invite_current_partners_title, partners.size),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        partners.forEach { partner ->
          val isOrganizer = partner.roleName.equals("Organizer", ignoreCase = true)
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.surfaceSoft,
            border = BorderStroke(1.dp, colors.surfaceBorder),
          ) {
            Row(
              modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              PartnerAvatar(
                name = partner.fullName,
                avatarUrl = partner.avatarUrl,
                size = 22.dp,
                backgroundColor = if (isOrganizer) colors.project.primary else null,
              )
              Text(
                text = partner.fullName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InviteCapabilitiesCard() {
  val colors = CoShareTheme.colors
  val capabilities = listOf(
    stringResource(R.string.invite_capability_1),
    stringResource(R.string.invite_capability_2),
    stringResource(R.string.invite_capability_3),
  )
  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(15.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.invite_capabilities_title),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary,
      )
      capabilities.forEach { item ->
        Row(
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_v2_check),
            contentDescription = null,
            tint = colors.positive,
            modifier = Modifier
              .padding(top = 2.dp)
              .size(14.dp),
          )
          Text(
            text = item,
            fontSize = 12.5.sp,
            color = colors.textMuted,
          )
        }
      }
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
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color.Transparent, colors.canvas.copy(alpha = 0.92f), colors.canvas),
        ),
      )
      .navigationBarsPadding(),
  ) {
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
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                onClick = { onAction(InvitePreviewAction.DeclineInvite) },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                color = colors.negativeSoft,
                border = BorderStroke(1.dp, colors.negative.copy(alpha = 0.25f)),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                  Text(
                    text = stringResource(R.string.invite_decline),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.negative,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              CoSharePrimaryButton(
                text = stringResource(R.string.invite_accept_join),
                onClick = { onAction(InvitePreviewAction.AcceptOrRequestJoin) },
                isLoading = isSubmitting,
                useProjectAccent = true,
                modifier = Modifier.weight(2f),
              )
            }
          }
          else -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                onClick = { onAction(InvitePreviewAction.Back) },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.surfaceBorder),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                  Text(
                    text = stringResource(R.string.common_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                  )
                }
              }
              CoSharePrimaryButton(
                text = stringResource(R.string.invite_request_join),
                onClick = { onAction(InvitePreviewAction.AcceptOrRequestJoin) },
                isLoading = isSubmitting,
                useProjectAccent = true,
                modifier = Modifier.weight(2f),
              )
            }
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
