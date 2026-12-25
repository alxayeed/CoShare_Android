package com.raindropstudio.coshare.feature.project.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.AuditLogItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ActivityCategory(val label: String) {
  ALL("All"),
  MONEY("Money"),
  PEOPLE("People"),
  ROUNDS("Rounds"),
}

private fun AuditLogItem.category(): ActivityCategory {
  val key = "$action $entityType".lowercase(Locale.US)
  return when {
    key.contains("round") || key.contains("capital_call") || key.contains("call") -> ActivityCategory.ROUNDS
    key.contains("member") || key.contains("invite") || key.contains("role") || key.contains("partner") -> ActivityCategory.PEOPLE
    key.contains("entry") || key.contains("ledger") || key.contains("payment") || key.contains("capital") || key.contains("profit") || key.contains("cash") -> ActivityCategory.MONEY
    else -> ActivityCategory.ALL
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(
  uiState: AuditLogUiState,
  onAction: (AuditLogAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors
    var selectedCategory by rememberSaveable { mutableStateOf(ActivityCategory.ALL) }
    val filteredItems = remember(uiState.items, selectedCategory) {
      if (selectedCategory == ActivityCategory.ALL) {
        uiState.items
      } else {
        uiState.items.filter { it.category() == selectedCategory }
      }
    }

    Column(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas),
    ) {
      CoShareTopAppBar(
        title = stringResource(R.string.audit_title),
        onBackClick = { onAction(AuditLogAction.Back) },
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
                  .verticalScroll(rememberScrollState())
                  .padding(16.dp),
                contentAlignment = Alignment.Center,
              ) {
                EmptyStateView(
                  title = stringResource(R.string.audit_empty_title),
                  message = stringResource(R.string.audit_empty_message),
                  illustration = CoShareIllustrationKind.ACTIVITY,
                  useProjectAccent = true,
                )
              }
            }

            else -> {
              LazyColumn(
                modifier = Modifier
                  .fillMaxSize()
                  .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                item(key = "category_chips") {
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    items(ActivityCategory.entries) { category ->
                      val selected = category == selectedCategory
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) colors.project.primarySoft else colors.surfaceSoft,
                        border = BorderStroke(
                          1.dp,
                          if (selected) colors.project.primaryBorder else colors.surfaceBorder,
                        ),
                        modifier = Modifier
                          .clip(RoundedCornerShape(999.dp))
                          .clickable(role = Role.Tab) { selectedCategory = category },
                      ) {
                        Text(
                          text = category.label,
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                          color = if (selected) colors.project.primaryText else colors.textMuted,
                          modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        )
                      }
                    }
                  }
                }

                if (filteredItems.isEmpty()) {
                  item(key = "empty_filtered") {
                    CoShareCard(modifier = Modifier.fillMaxWidth()) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(vertical = 28.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = "No ${selectedCategory.label.lowercase(Locale.US)} events yet.",
                          style = MaterialTheme.typography.bodyMedium,
                          color = colors.textMuted,
                        )
                      }
                    }
                  }
                } else {
                  item(key = "timeline_card") {
                    CoShareCard(modifier = Modifier.fillMaxWidth()) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
                      ) {
                        filteredItems.forEachIndexed { index, item ->
                          AuditTimelineRow(
                            item = item,
                            isLast = index == filteredItems.lastIndex,
                          )
                        }
                      }
                    }
                  }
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
private fun AuditTimelineRow(
  item: AuditLogItem,
  isLast: Boolean,
) {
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
  val summaryText = remember(item.actorName, actionLabel) {
    buildAnnotatedString {
      withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.textPrimary)) {
        append(item.actorName)
      }
      append(" · ")
      withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
        append(actionLabel)
      }
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min),
    horizontalArrangement = Arrangement.spacedBy(11.dp),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxHeight(),
    ) {
      Spacer(modifier = Modifier.height(5.dp))
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(colors.project.primary),
      )
      if (!isLast) {
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier = Modifier
            .width(1.5.dp)
            .weight(1f)
            .background(colors.surfaceBorder),
        )
      }
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .padding(bottom = if (isLast) 8.dp else 15.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = summaryText,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
      )
      if (!item.beforeStateSummary.isNullOrBlank()) {
        Text(
          text = stringResource(R.string.audit_before_prefix, item.beforeStateSummary),
          fontSize = 11.5.sp,
          color = colors.textMuted,
        )
      }
      if (!item.afterStateSummary.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(9.dp),
          color = colors.surfaceSoft,
        ) {
          Text(
            text = stringResource(R.string.audit_after_prefix, item.afterStateSummary),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textPrimary,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 9.dp, vertical = 6.dp),
          )
        }
      }
      Text(
        text = timestampFormatter.format(item.createdAt),
        fontSize = 10.5.sp,
        color = colors.textSubtle,
      )
    }
  }
}

@Composable
private fun AuditLogSkeleton(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      repeat(4) {
        ShimmerBox(modifier = Modifier.width(64.dp).height(28.dp), shape = RoundedCornerShape(999.dp))
      }
    }
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        repeat(5) {
          ShimmerBox(modifier = Modifier.fillMaxWidth().height(34.dp))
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
