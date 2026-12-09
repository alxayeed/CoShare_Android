package com.raindropstudio.coshare.feature.project.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.AuditLogItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(
  uiState: AuditLogUiState,
  onAction: (AuditLogAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors

    Column(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas),
    ) {
      CoShareTopAppBar(
        title = stringResource(R.string.audit_title),
        onBackClick = { onAction(AuditLogAction.Back) },
        backLabel = stringResource(R.string.common_back),
      )

      CoShareAdaptiveContainer(
        maxContentWidth = 720.dp,
        modifier = Modifier.weight(1f),
      ) {
        PullToRefreshBox(
          isRefreshing = uiState.isRefreshing,
          onRefresh = { onAction(AuditLogAction.Refresh) },
          modifier = Modifier.fillMaxSize(),
        ) {
          when {
            uiState.isLoading && uiState.items.isEmpty() -> {
              AuditLogSkeleton(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(16.dp),
              )
            }

            uiState.errorMessage != null && uiState.items.isEmpty() -> {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(16.dp),
              ) {
                EmptyStateView(
                  title = stringResource(R.string.audit_title),
                  message = uiState.errorMessage.asString(),
                  actionLabel = stringResource(R.string.common_retry),
                  onAction = { onAction(AuditLogAction.Refresh) },
                  useProjectAccent = true,
                )
              }
            }

            uiState.items.isEmpty() -> {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(16.dp),
              ) {
                EmptyStateView(
                  title = stringResource(R.string.audit_empty_title),
                  message = stringResource(R.string.audit_empty_message),
                  useProjectAccent = true,
                )
              }
            }

            else -> {
              LazyColumn(
                modifier = Modifier
                  .fillMaxSize()
                  .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(
                  items = uiState.items,
                  key = { it.id },
                ) { item ->
                  AuditEventCard(item = item)
                }

                if (uiState.canLoadMore) {
                  item(key = "load_more") {
                    CoShareOutlinedButton(
                      onClick = { onAction(AuditLogAction.LoadMore) },
                      enabled = !uiState.isLoadingMore,
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    ) {
                      Text(
                        text = stringResource(R.string.audit_load_more),
                        style = MaterialTheme.typography.labelMedium,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AuditEventCard(item: AuditLogItem) {
  val colors = CoShareTheme.colors
  val timestampFormatter = remember {
    DateTimeFormatter.ofPattern("dd MMM, hh:mm a").withZone(ZoneId.systemDefault())
  }
  val actionLabel = remember(item.action) {
    item.action
      .replace('.', ' ')
      .replace('_', ' ')
      .split(' ')
      .filter { it.isNotBlank() }
      .joinToString(" ") { word ->
        word.replaceFirstChar { ch ->
          if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
      }
  }

  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 8.dp,
        leading = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PartnerAvatar(
              name = item.actorName,
              size = 30.dp,
            )
            Column {
              Text(
                text = item.actorName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = timestampFormatter.format(item.createdAt),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSubtle,
              )
            }
          }
        },
        trailing = {
          Surface(
            shape = RoundedCornerShape(50),
            color = colors.project.primarySoft,
          ) {
            Text(
              text = actionLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = colors.project.primaryText,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        },
      )

      if (!item.beforeStateSummary.isNullOrBlank()) {
        Text(
          text = stringResource(R.string.audit_before_prefix, item.beforeStateSummary),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }
      if (!item.afterStateSummary.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = colors.surfaceSoft,
        ) {
          Text(
            text = stringResource(R.string.audit_after_prefix, item.afterStateSummary),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun AuditLogSkeleton(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    repeat(5) {
      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(28.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.28f).height(24.dp))
          }
          Spacer(modifier = Modifier.height(2.dp))
          ShimmerBox(modifier = Modifier.fillMaxWidth().height(26.dp))
        }
      }
    }
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

@PreviewLightDark
@Composable
private fun AuditLogScreenPreview() {
  CoShareTheme {
    AuditLogScreen(
      uiState = AuditLogUiState(
        isLoading = false,
        colorHex = "#0891B2",
        items = listOf(
          AuditLogItem(
            id = "al-1",
            actorId = "u-1",
            actorName = "Tanvir Rahman",
            action = "member.invited",
            entityType = "project_member",
            entityId = "m-2",
            beforeStateSummary = null,
            afterStateSummary = "email: rahim@coshare.test · role: Partner",
            createdAt = Instant.parse("2026-12-05T14:20:00Z"),
          ),
          AuditLogItem(
            id = "al-2",
            actorId = "u-1",
            actorName = "Tanvir Rahman",
            action = "project.updated",
            entityType = "project",
            entityId = "p-1",
            beforeStateSummary = "target capital: 80000",
            afterStateSummary = "target capital: 100000",
            createdAt = Instant.parse("2026-12-05T11:05:00Z"),
          ),
          AuditLogItem(
            id = "al-3",
            actorId = "u-1",
            actorName = "Tanvir Rahman",
            action = "project.created",
            entityType = "project",
            entityId = "p-1",
            beforeStateSummary = null,
            afterStateSummary = "name: Bogra Agro Batch 01 · currency: BDT",
            createdAt = Instant.parse("2026-11-12T08:00:00Z"),
          ),
        ),
      ),
      onAction = {},
    )
  }
}
