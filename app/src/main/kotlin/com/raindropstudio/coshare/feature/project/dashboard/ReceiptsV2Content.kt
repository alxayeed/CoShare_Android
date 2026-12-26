package com.raindropstudio.coshare.feature.project.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.PosDashedRule
import com.raindropstudio.coshare.core.ui.component.PosDottedDivider
import com.raindropstudio.coshare.core.ui.component.PosReceiptSurface
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.JetBrainsMono
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.FeedTimePeriod
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import java.math.BigDecimal
import java.time.format.DateTimeFormatter

private val ReceiptDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

@Composable
internal fun ReceiptsV2Content(
  uiState: ProjectDashboardUiState,
  onAction: (ProjectDashboardAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val query = uiState.feedSearchQuery.trim()
  val avatarUrlsByUserId = remember(uiState.summary?.members) {
    uiState.summary?.members
      ?.associate { it.userId to it.avatarUrl }
      .orEmpty()
  }

  val filteredEntries = if (query.isEmpty()) {
    uiState.feedEntries
  } else {
    uiState.feedEntries.filter { entry ->
      entry.description.contains(query, ignoreCase = true) ||
        entry.createdByName.contains(query, ignoreCase = true) ||
        (entry.attributedMemberName?.contains(query, ignoreCase = true) == true)
    }
  }

  val cancelledCount = filteredEntries.count { it.isVoided }
  val visibleEntries = if (uiState.feedFilter.includeVoided) {
    filteredEntries
  } else {
    filteredEntries.filterNot { it.isVoided }
  }

  val netAmount = uiState.feedTotalIn - uiState.feedTotalOut

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Search Bar + Tape/Cards view mode toggle
    item(key = "receipts_search") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = 42.dp),
          shape = RoundedCornerShape(14.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.surfaceBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_v2_search),
              contentDescription = null,
              tint = colors.textSubtle,
              modifier = Modifier.size(16.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
              if (uiState.feedSearchQuery.isEmpty()) {
                Text(
                  text = stringResource(R.string.feed_search_placeholder),
                  style = MaterialTheme.typography.bodyLarge,
                  color = colors.textSubtle,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = uiState.feedSearchQuery,
                onValueChange = { onAction(ProjectDashboardAction.UpdateFeedSearchQuery(it)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.project.primary),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            if (uiState.feedSearchQuery.isNotEmpty()) {
              Icon(
                painter = painterResource(R.drawable.ic_v2_x),
                contentDescription = stringResource(R.string.currency_picker_clear_search),
                tint = colors.textMuted,
                modifier = Modifier
                  .size(16.dp)
                  .clip(CircleShape)
                  .clickable { onAction(ProjectDashboardAction.UpdateFeedSearchQuery("")) },
              )
            }
          }
        }

        Surface(
          modifier = Modifier.fillMaxHeight(),
          shape = RoundedCornerShape(14.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.surfaceBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxHeight()
              .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            ViewModeIconButton(
              iconRes = R.drawable.ic_v2_receipt,
              contentDescription = stringResource(R.string.feed_view_tape),
              selected = uiState.feedViewMode == FeedViewMode.MEMO,
              onClick = { onAction(ProjectDashboardAction.SelectFeedViewMode(FeedViewMode.MEMO)) },
            )
            ViewModeIconButton(
              iconRes = R.drawable.ic_v2_cards,
              contentDescription = stringResource(R.string.feed_view_cards),
              selected = uiState.feedViewMode == FeedViewMode.CARDS,
              onClick = { onAction(ProjectDashboardAction.SelectFeedViewMode(FeedViewMode.CARDS)) },
            )
          }
        }
      }
    }

    // Horizontal scrollable Round-first filter chips — never flex-collapsed!
    item(key = "receipts_filter_chips") {
      val selectedRoundId = uiState.feedFilter.capitalCallId
      val roundLabel = if (selectedRoundId != null) {
        stringResource(R.string.feed_filter_round_label, uiState.roundNumbersById[selectedRoundId] ?: 1)
      } else {
        stringResource(R.string.feed_filter_all_rounds)
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ReceiptFilterChip(
          label = roundLabel,
          active = selectedRoundId != null,
          onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.ROUND)) },
        )
        ReceiptFilterChip(
          label = v2TimeFilterLabel(uiState.feedFilter.timePeriod),
          active = uiState.feedFilter.timePeriod != FeedTimePeriod.ALL_TIME,
          onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.TIME)) },
        )
        ReceiptFilterChip(
          label = v2PartnerFilterLabel(uiState),
          active = uiState.feedFilter.memberUserId != null,
          onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.PERSON)) },
        )
        ReceiptFilterChip(
          label = v2EntryTypeFilterLabel(uiState.feedFilter.entryType),
          active = uiState.feedFilter.entryType != null,
          onClick = { onAction(ProjectDashboardAction.OpenFeedFilterMenu(FeedFilterMenu.TYPE)) },
        )
      }
    }

    // Full-width IN / OUT / NET summary strip so values never clip
    item(key = "receipts_kpi_bar") {
      CoShareCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 11.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ReceiptKpiCell(
            label = stringResource(R.string.feed_kpi_in),
            value = MoneyFormatter.format(uiState.feedTotalIn, uiState.currency),
            valueColor = colors.positive,
            modifier = Modifier.weight(0.95f),
          )
          Box(
            modifier = Modifier
              .padding(horizontal = 6.dp)
              .width(1.dp)
              .height(28.dp)
              .background(colors.divider),
          )
          ReceiptKpiCell(
            label = stringResource(R.string.feed_kpi_out),
            value = MoneyFormatter.format(uiState.feedTotalOut, uiState.currency),
            valueColor = colors.negative,
            modifier = Modifier.weight(0.90f),
          )
          Box(
            modifier = Modifier
              .padding(horizontal = 6.dp)
              .width(1.dp)
              .height(28.dp)
              .background(colors.divider),
          )
          ReceiptKpiCell(
            label = stringResource(R.string.feed_kpi_net),
            value = MoneyFormatter.format(netAmount, uiState.currency, includeSign = true),
            valueColor = if (netAmount >= BigDecimal.ZERO) colors.textPrimary else colors.negative,
            modifier = Modifier.weight(1.15f),
          )
        }
      }
    }

    if (uiState.isFeedLoading && uiState.feedEntries.isEmpty()) {
      item(key = "receipts_skeleton") {
        ShimmerFillRows(modifier = Modifier.height(340.dp))
      }
    } else if (visibleEntries.isEmpty()) {
      item(key = "receipts_empty") {
        val isFiltered = uiState.hasActiveFeedFilter
        EmptyStateView(
          title = stringResource(
            if (isFiltered) R.string.feed_empty_title else R.string.feed_empty_first_title,
          ),
          message = stringResource(
            if (isFiltered) R.string.feed_empty_desc else R.string.feed_empty_first_desc,
          ),
          actionLabel = if (isFiltered) {
            null
          } else if (uiState.canRecordMoney) {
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
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        )
      }
    } else if (uiState.feedViewMode == FeedViewMode.MEMO) {
      item(key = "receipts_pos_tape") {
        val selectedRoundId = uiState.feedFilter.capitalCallId
        val scopeLabel = if (selectedRoundId != null) {
          stringResource(R.string.feed_filter_round_label, uiState.roundNumbersById[selectedRoundId] ?: 1).uppercase()
        } else {
          stringResource(R.string.feed_filter_all_rounds).uppercase()
        }
        val noun = stringResource(
          if (visibleEntries.size == 1) R.string.feed_receipt_singular else R.string.feed_receipt_plural,
        )
        PosReceiptSurface {
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = stringResource(R.string.feed_tape_receipts_header, visibleEntries.size, noun, scopeLabel),
              style = CoShareTextStyles.monoCode.copy(
                fontFamily = JetBrainsMono,
                fontSize = 9.sp,
                letterSpacing = 0.9.sp,
              ),
              color = colors.paperMuted,
            )
          }
          PosDashedRule()
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "ITEM / WHO",
              style = CoShareTextStyles.monoCode.copy(
                fontFamily = JetBrainsMono,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
              ),
              color = colors.paperMuted,
            )
            Text(
              text = "AMOUNT",
              style = CoShareTextStyles.monoCode.copy(
                fontFamily = JetBrainsMono,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
              ),
              color = colors.paperMuted,
            )
          }
          PosDottedDivider(modifier = Modifier.padding(bottom = 2.dp))

          visibleEntries.forEachIndexed { index, entry ->
            PosTapeRow(
              entry = entry,
              currency = uiState.currency,
              roundNumber = entry.capitalCallId?.let { uiState.roundNumbersById[it] },
              avatarUrlsByUserId = avatarUrlsByUserId,
              onClick = { onAction(ProjectDashboardAction.OpenEntryDetail(entry.id)) },
            )
            if (index < visibleEntries.lastIndex) {
              PosDottedDivider(modifier = Modifier.padding(vertical = 2.dp))
            }
          }

          PosDashedRule()
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = stringResource(R.string.feed_tape_footer_hint),
              style = CoShareTextStyles.monoCode.copy(
                fontFamily = JetBrainsMono,
                fontSize = 9.sp,
              ),
              color = colors.paperMuted,
            )
          }
        }
      }
    } else {
      items(visibleEntries, key = { "rc_${it.id}" }) { entry ->
        CompactReceiptCard(
          entry = entry,
          currency = uiState.currency,
          roundNumber = entry.capitalCallId?.let { uiState.roundNumbersById[it] },
          avatarUrlsByUserId = avatarUrlsByUserId,
          onClick = { onAction(ProjectDashboardAction.OpenEntryDetail(entry.id)) },
        )
      }
    }

    // Cancelled toggle ONLY when there are cancelled entries or currently showing them
    if (cancelledCount > 0 || uiState.feedFilter.includeVoided) {
      item(key = "cancelled_toggle") {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          val label = if (uiState.feedFilter.includeVoided) {
            stringResource(R.string.feed_hide_cancelled)
          } else {
            stringResource(R.string.feed_cancelled_hidden_format, cancelledCount)
          }
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .clickable(role = Role.Button) {
                onAction(ProjectDashboardAction.ShowCancelledEntries(!uiState.feedFilter.includeVoided))
              }
              .padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }
    }

    if (uiState.feedHasMore) {
      item(key = "receipts_load_more") {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            onClick = { onAction(ProjectDashboardAction.LoadMoreFeed) },
            shape = RoundedCornerShape(12.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.surfaceBorder),
          ) {
            Text(
              text = stringResource(R.string.feed_load_more),
              style = MaterialTheme.typography.labelMedium,
              color = colors.project.primaryText,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PosTapeRow(
  entry: LedgerEntry,
  currency: String,
  roundNumber: Int?,
  avatarUrlsByUserId: Map<String, String?>,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val isIn = isReceiptMoneyIn(entry.entryType)
  val isNeutral = entry.entryType == LedgerEntryType.HANDOVER || entry.entryType == LedgerEntryType.CAPITAL_SETTLEMENT
  val amountColor = when {
    entry.isVoided -> colors.paperMuted
    isNeutral -> colors.info
    isIn -> colors.positive
    else -> colors.negative
  }
  val strike = if (entry.isVoided) TextDecoration.LineThrough else TextDecoration.None
  val tag = v2CustodyTag(entry)
  val actorName = entry.attributedMemberName ?: entry.createdByName
  val actorUserId = entry.attributedMemberId ?: entry.createdBy.takeIf { entry.attributedPlaceholderSeatId == null }
  val actorAvatarUrl = actorUserId?.let { avatarUrlsByUserId[it] }
  val metaParts = buildList {
    add(entry.occurredOn.format(ReceiptDateFormatter))
    tag?.let { add(it) }
    roundNumber?.let { add("R#$it") }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (entry.isVoided) 0.55f else 1f)
      .clip(RoundedCornerShape(6.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 6.dp, horizontal = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    PartnerAvatar(
      name = actorName,
      avatarUrl = actorAvatarUrl,
      size = 26.dp,
      modifier = Modifier.clearAndSetSemantics {
        contentDescription = actorName
      },
    )
    Spacer(modifier = Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = entry.description.ifBlank { actorName.substringBefore(' ') },
        style = CoShareTextStyles.monoCode.copy(
          fontFamily = JetBrainsMono,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          textDecoration = strike,
        ),
        color = colors.paperText,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = metaParts.joinToString(" · "),
        style = CoShareTextStyles.monoCode.copy(
          fontFamily = JetBrainsMono,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.Medium,
        ),
        color = colors.paperMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = MoneyFormatter.format(
        amount = if (isIn || isNeutral) entry.amount else entry.amount.negate(),
        currency = currency,
        includeSign = !isNeutral,
      ),
      style = CoShareTextStyles.monoAmount.copy(
        fontFamily = JetBrainsMono,
        fontSize = 11.5.sp,
        textDecoration = strike,
      ),
      color = amountColor,
      maxLines = 1,
    )
  }
}

@Composable
internal fun CompactReceiptCard(
  entry: LedgerEntry,
  currency: String,
  roundNumber: Int?,
  avatarUrlsByUserId: Map<String, String?> = emptyMap(),
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val isIn = isReceiptMoneyIn(entry.entryType)
  val isNeutral = entry.entryType == LedgerEntryType.HANDOVER || entry.entryType == LedgerEntryType.CAPITAL_SETTLEMENT
  val amountColor = when {
    entry.isVoided -> colors.textSubtle
    isNeutral -> colors.info
    isIn -> colors.positive
    else -> colors.negative
  }
  val strike = if (entry.isVoided) TextDecoration.LineThrough else TextDecoration.None
  val actorName = entry.attributedMemberName ?: entry.createdByName
  val actorUserId = entry.attributedMemberId ?: entry.createdBy.takeIf { entry.attributedPlaceholderSeatId == null }
  val actorAvatarUrl = actorUserId?.let { avatarUrlsByUserId[it] }
  val tag = v2CustodyTag(entry)
  val meta = buildList {
    add(entry.occurredOn.format(ReceiptDateFormatter))
    tag?.let { add(it) }
    roundNumber?.let { add("R#$it") }
  }.joinToString(" · ")

  CoShareCard(
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (entry.isVoided) 0.58f else 1f),
    shape = RoundedCornerShape(15.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 11.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      PartnerAvatar(
        name = actorName,
        avatarUrl = actorAvatarUrl,
        size = 30.dp,
        modifier = Modifier.clearAndSetSemantics {
          contentDescription = actorName
        },
      )

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.description.ifBlank { actorName.substringBefore(' ') },
          style = MaterialTheme.typography.titleSmall.copy(textDecoration = strike),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = meta,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = MoneyFormatter.format(
          amount = if (isIn || isNeutral) entry.amount else entry.amount.negate(),
          currency = currency,
          includeSign = !isNeutral,
        ),
        style = CoShareTextStyles.monoAmount.copy(textDecoration = strike),
        color = amountColor,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ReceiptFilterChip(
  label: String,
  active: Boolean,
  onClick: () -> Unit,
  showChevron: Boolean = true,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (active) colors.project.primarySoft else colors.card,
    border = BorderStroke(
      width = 1.dp,
      color = if (active) colors.project.primaryBorder else colors.surfaceBorder,
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (active) colors.project.primaryText else colors.textPrimary,
        maxLines = 1,
      )
      if (showChevron) {
        Icon(
          painter = painterResource(R.drawable.ic_v2_chev_down),
          contentDescription = null,
          tint = if (active) colors.project.primaryText else colors.textMuted,
          modifier = Modifier.size(12.dp),
        )
      }
    }
  }
}

@Composable
private fun ReceiptKpiCell(
  label: String,
  value: String,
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
      style = CoShareTextStyles.microBadge,
      color = colors.textSubtle,
      maxLines = 1,
      softWrap = false,
    )
    Text(
      text = value,
      style = CoShareTextStyles.monoAmount.copy(fontSize = 11.5.sp),
      color = valueColor,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ViewModeIconButton(
  iconRes: Int,
  contentDescription: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier
      .fillMaxHeight()
      .width(36.dp)
      .clip(RoundedCornerShape(10.dp))
      .clickable(role = Role.Tab, onClick = onClick),
    shape = RoundedCornerShape(10.dp),
    color = if (selected) colors.project.primarySoft else Color.Transparent,
    border = if (selected) BorderStroke(1.dp, colors.project.primaryBorder) else null,
  ) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = contentDescription,
        tint = if (selected) colors.project.primaryText else colors.textMuted,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

private fun isReceiptMoneyIn(type: LedgerEntryType): Boolean = when (type) {
  LedgerEntryType.CAPITAL_DEPOSIT,
  LedgerEntryType.INCOME,
  LedgerEntryType.SEAT_CLAIM,
  -> true
  else -> false
}

@Composable
private fun v2CustodyTag(entry: LedgerEntry): String? = when {
  entry.isVoided -> stringResource(R.string.feed_tag_voided)
  entry.entryType == LedgerEntryType.HANDOVER -> stringResource(R.string.feed_tag_handover)
  entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT -> stringResource(R.string.feed_tag_payback)
  entry.entryType == LedgerEntryType.CAPITAL_SETTLEMENT -> stringResource(R.string.feed_tag_settlement)
  entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION -> stringResource(R.string.feed_tag_profit)
  entry.custody == CustodyType.PERSONAL -> stringResource(R.string.feed_custody_pocket)
  entry.custody == CustodyType.HELD_CASH -> stringResource(R.string.feed_custody_held)
  entry.custody == CustodyType.VAULT -> stringResource(R.string.feed_custody_vault)
  else -> null
}

@Composable
private fun v2TimeFilterLabel(period: FeedTimePeriod): String = when (period) {
  FeedTimePeriod.TODAY -> stringResource(R.string.feed_filter_today)
  FeedTimePeriod.THIS_WEEK -> stringResource(R.string.feed_filter_week)
  FeedTimePeriod.THIS_MONTH -> stringResource(R.string.feed_filter_month)
  FeedTimePeriod.ALL_TIME -> stringResource(R.string.feed_filter_all_time)
  FeedTimePeriod.CUSTOM -> stringResource(R.string.feed_filter_custom)
}

@Composable
private fun v2PartnerFilterLabel(uiState: ProjectDashboardUiState): String {
  val selectedId = uiState.feedFilter.memberUserId ?: return stringResource(R.string.feed_filter_everyone)
  if (selectedId == uiState.currentUserId) return stringResource(R.string.feed_filter_my_entries)
  return uiState.partnerFilterOptions.firstOrNull { it.userId == selectedId }?.fullName?.substringBefore(' ')
    ?: stringResource(R.string.feed_filter_everyone)
}

@Composable
private fun v2EntryTypeFilterLabel(type: LedgerEntryType?): String = when (type) {
  null -> stringResource(R.string.feed_filter_all_types)
  LedgerEntryType.CAPITAL_DEPOSIT -> stringResource(R.string.feed_filter_deposits)
  LedgerEntryType.EXPENSE -> stringResource(R.string.feed_filter_expenses)
  LedgerEntryType.INCOME -> stringResource(R.string.feed_filter_sales)
  LedgerEntryType.HANDOVER -> stringResource(R.string.feed_filter_handovers)
  else -> stringResource(R.string.feed_filter_all_types)
}
