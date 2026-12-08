package com.raindropstudio.coshare.feature.ledger.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveButtonPair
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDangerButton
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.MoneyText
import com.raindropstudio.coshare.core.ui.component.MoneyTone
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.JournalEntryLine
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EntryDetailScreen(
  uiState: EntryDetailUiState,
  onAction: (EntryDetailAction) -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors
    val detail = uiState.detail

    Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = colors.canvas,
      topBar = {
        CoShareTopAppBar(
          title = stringResource(R.string.entry_detail_title),
          onBackClick = onBackClick,
          backLabel = stringResource(R.string.common_back),
          trailingContent = {
            if (uiState.canEditOrReverse) {
              Text(
                text = stringResource(R.string.common_edit),
                style = MaterialTheme.typography.labelMedium,
                color = colors.project.primaryText,
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable(role = Role.Button) { onAction(EntryDetailAction.OpenEdit) }
                  .padding(horizontal = 8.dp, vertical = 4.dp),
              )
            } else if ((detail != null) &&
              (detail.entry.isVoided || (detail.entry.entryType == LedgerEntryType.REVERSAL))
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = colors.surfaceSoft,
              ) {
                Text(
                  text = stringResource(R.string.feed_voided_tag),
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.textSubtle,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          },
        )
      },
      bottomBar = {
        if (detail != null) {
          EntryDetailBottomBar(
            showVoidButton = uiState.canEditOrReverse && !uiState.showReverseForm,
            onDiscussInChat = { onAction(EntryDetailAction.DiscussInChat) },
            onVoidClick = { onAction(EntryDetailAction.ToggleReverseForm(show = true)) },
          )
        }
      },
    ) { innerPadding ->
      CoShareAdaptiveContainer(
        maxContentWidth = 680.dp,
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        PullToRefreshBox(
          isRefreshing = uiState.isRefreshing,
          onRefresh = { onAction(EntryDetailAction.Refresh) },
          modifier = Modifier.fillMaxSize(),
        ) {
          when {
            uiState.isLoading && detail == null -> EntryDetailSkeleton()
            detail == null -> {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                EmptyStateView(
                  title = stringResource(R.string.entry_detail_not_found_title),
                  message = stringResource(R.string.entry_detail_not_found_desc),
                  actionLabel = stringResource(R.string.common_retry),
                  onAction = { onAction(EntryDetailAction.Refresh) },
                )
              }
            }
            else -> {
              EntryDetailContent(
                uiState = uiState,
                detail = detail,
                onAction = onAction,
              )
            }
          }
        }
      }
    }

    val photoModel: Any? = detail?.entry?.localPhotoPath?.let(::File) ?: uiState.signedPhotoUrl
    if (uiState.showZoomPhotoDialog && photoModel != null) {
      FullscreenPhotoDialog(
        model = photoModel,
        onDismiss = { onAction(EntryDetailAction.DismissPhotoZoom) },
      )
    }
  }
}

@Composable
private fun EntryDetailContent(
  uiState: EntryDetailUiState,
  detail: LedgerEntryDetail,
  onAction: (EntryDetailAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val entry = detail.entry
  val struck = entry.isVoided || entry.entryType == LedgerEntryType.REVERSAL
  val heroMeta = entryDetailHeroMeta(entry)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Amount & Title Hero
    CoShareCard(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = heroMeta.tagLabel.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = colors.textMuted,
        )
        MoneyText(
          amount = heroMeta.signedAmount,
          currencyCode = uiState.currency,
          includeSign = heroMeta.includeSign,
          tone = heroMeta.tone,
          style = MaterialTheme.typography.displaySmall,
        )
        Text(
          text = entry.description,
          style = MaterialTheme.typography.titleMedium.copy(
            textDecoration = if (struck) TextDecoration.LineThrough else TextDecoration.None,
          ),
          color = colors.textPrimary,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(top = 4.dp),
        )
        Text(
          text = "${entry.createdByName} · ${entry.occurredOn.format(DETAIL_DATE_FORMATTER)}",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }
    }

    if (entry.reviewFlag == "vault_overdrawn") {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.warningSoft,
        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = null,
            tint = colors.warning,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.entry_detail_review_overdrawn),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
          )
        }
      }
    }

    if (entry.reversesEntryId != null || entry.reversedByEntryId != null || entry.isVoided) {
      val bannerText = if (entry.reversesEntryId != null && !entry.reversalReason.isNullOrBlank()) {
        stringResource(R.string.entry_detail_reverses_banner, entry.reversalReason)
      } else {
        stringResource(R.string.entry_detail_reversed_banner)
      }
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSoft,
        border = BorderStroke(1.dp, colors.surfaceBorder),
      ) {
        Text(
          text = bannerText,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        )
      }
    }

    // Note Card
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = stringResource(R.string.entry_detail_note_label).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = colors.textMuted,
        )
        Text(
          text = entry.description,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textPrimary,
        )
      }
    }

    // Receipt Photo Card (when attached)
    val photoModel: Any? = entry.localPhotoPath?.let(::File) ?: uiState.signedPhotoUrl
    if (!entry.photoKey.isNullOrBlank() || !entry.localPhotoPath.isNullOrBlank()) {
      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CoShareAdaptiveSpaceBetween(
            verticalSpacing = 4.dp,
            leading = {
              Text(
                text = stringResource(R.string.entry_detail_receipt_label).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
              )
            },
            trailing = {
              if (photoModel != null) {
                Text(
                  text = stringResource(R.string.entry_detail_tap_to_zoom),
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.project.primaryText,
                )
              }
            },
          )

          if (uiState.isLoadingPhoto && photoModel == null) {
            ShimmerBox(
              modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
              shape = RoundedCornerShape(12.dp),
            )
          } else if (photoModel != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceSoft)
                .clickable(role = Role.Image) { onAction(EntryDetailAction.OpenPhotoZoom) },
            ) {
              AsyncImage(
                model = photoModel,
                contentDescription = stringResource(R.string.entry_detail_receipt_label),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }
      }
    }

    // Double-Entry Lines Card
    if (detail.lines.isNotEmpty()) {
      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.entry_detail_lines_title).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
          )
          detail.lines.forEachIndexed { idx, line ->
            DoubleEntryLineRow(line = line, currency = uiState.currency)
            if (idx < detail.lines.lastIndex) {
              CoShareDivider()
            }
          }
        }
      }
    }

    // Inline Reversal Form or Immutable Notice
    if (uiState.showReverseForm) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.negativeBorder),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = stringResource(R.string.entry_detail_void_title),
              style = MaterialTheme.typography.titleSmall,
              color = colors.negative,
            )
            Text(
              text = stringResource(R.string.entry_detail_void_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
            )
          }

          CoShareTextField(
            label = stringResource(R.string.entry_detail_void_reason_label),
            value = uiState.reverseReason,
            onValueChange = { onAction(EntryDetailAction.UpdateReverseReason(it)) },
            placeholder = stringResource(R.string.entry_detail_void_reason_placeholder),
            errorText = uiState.reverseReasonError?.asString(),
          )

          CoShareAdaptiveButtonPair(
            primaryFirstWhenStacked = false,
            secondaryButton = { btnModifier ->
              CoShareOutlinedButton(
                onClick = { onAction(EntryDetailAction.ToggleReverseForm(false)) },
                enabled = !uiState.isReversing,
                modifier = btnModifier,
              ) {
                Text(
                  text = stringResource(R.string.common_cancel),
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 2,
                )
              }
            },
            primaryButton = { btnModifier ->
              CoShareDangerButton(
                text = stringResource(R.string.entry_detail_void_confirm),
                onClick = { onAction(EntryDetailAction.ConfirmReverse) },
                enabled = !uiState.isReversing,
                modifier = btnModifier,
              )
            },
          )
        }
      }
    } else if (uiState.canEditOrReverse) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSoft,
        border = BorderStroke(1.dp, colors.surfaceBorder),
      ) {
        Text(
          text = stringResource(R.string.entry_detail_immutable_notice),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoubleEntryLineRow(
  line: JournalEntryLine,
  currency: String,
) {
  val colors = CoShareTheme.colors
  val isDebit = line.debit > BigDecimal.ZERO
  val displayAmount = if (isDebit) line.debit else line.credit
  CoShareAdaptiveSpaceBetween(
    verticalSpacing = 4.dp,
    alignTrailingToEndWhenWrapped = true,
    leading = {
      Column {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
          itemVerticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = line.accountCode,
            style = CoShareTextStyles.monoCode,
            color = colors.project.primaryText,
          )
          Text(
            text = line.accountName,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (!line.memberName.isNullOrBlank()) {
          Text(
            text = line.memberName,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
          )
        }
      }
    },
    trailing = {
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isDebit) {
            stringResource(R.string.entry_detail_debit_label, "")
          } else {
            stringResource(R.string.entry_detail_credit_label, "")
          }.trim(),
          style = MaterialTheme.typography.labelSmall,
          color = if (isDebit) colors.positive else colors.negative,
        )
        MoneyText(
          amount = displayAmount,
          currencyCode = currency,
          style = MaterialTheme.typography.labelMedium,
        )
      }
    },
  )
}

@Composable
private fun EntryDetailBottomBar(
  showVoidButton: Boolean,
  onDiscussInChat: () -> Unit,
  onVoidClick: () -> Unit,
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
      if (showVoidButton) {
        CoShareAdaptiveButtonPair(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          primaryFirstWhenStacked = false,
          secondaryButton = { btnModifier ->
            CoShareOutlinedButton(
              onClick = onDiscussInChat,
              modifier = btnModifier,
            ) {
              Text(
                text = stringResource(R.string.entry_detail_discuss_chat),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          primaryButton = { btnModifier ->
            CoShareDangerButton(
              text = stringResource(R.string.entry_detail_void_button),
              onClick = onVoidClick,
              modifier = btnModifier,
            )
          },
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          CoShareOutlinedButton(
            onClick = onDiscussInChat,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = stringResource(R.string.entry_detail_discuss_chat),
              style = MaterialTheme.typography.labelLarge,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FullscreenPhotoDialog(
  model: Any,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.92f))
        .clickable(onClick = onDismiss)
        .padding(16.dp),
    ) {
      AsyncImage(
        model = model,
        contentDescription = stringResource(R.string.entry_detail_receipt_label),
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .align(Alignment.Center),
      )
      Surface(
        onClick = onDismiss,
        shape = CircleShape,
        color = colors.card.copy(alpha = 0.9f),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 24.dp),
      ) {
        Text(
          text = stringResource(R.string.common_close),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
    }
  }
}

private data class EntryDetailHeroMeta(
  val tagLabel: String,
  val signedAmount: BigDecimal,
  val includeSign: Boolean,
  val tone: MoneyTone,
)

@Composable
private fun entryDetailHeroMeta(entry: LedgerEntry): EntryDetailHeroMeta {
  val voided = entry.isVoided || entry.entryType == LedgerEntryType.REVERSAL
  val tag = when {
    voided -> stringResource(R.string.feed_tag_voided)
    entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT -> stringResource(R.string.add_entry_source_vault_title)
    entry.entryType == LedgerEntryType.HANDOVER -> stringResource(R.string.feed_tag_handover)
    entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT ||
      entry.entryType == LedgerEntryType.ADVANCE_TO_CAPITAL -> stringResource(R.string.feed_tag_payback)
    entry.entryType == LedgerEntryType.CAPITAL_SETTLEMENT -> stringResource(R.string.feed_tag_settlement)
    entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION -> stringResource(R.string.feed_tag_profit)
    entry.custody == CustodyType.VAULT -> stringResource(R.string.add_entry_source_vault_title)
    entry.custody == CustodyType.PERSONAL -> stringResource(R.string.add_entry_source_personal_title)
    entry.custody == CustodyType.HELD_CASH -> stringResource(R.string.add_entry_source_custody_title)
    else -> stringResource(R.string.add_entry_source_vault_title)
  }

  return when {
    voided -> EntryDetailHeroMeta(tag, entry.amount, false, MoneyTone.VOIDED)
    entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT ->
      EntryDetailHeroMeta(tag, entry.amount, true, MoneyTone.PROJECT_ACCENT)
    entry.entryType == LedgerEntryType.INCOME ->
      EntryDetailHeroMeta(tag, entry.amount, true, MoneyTone.POSITIVE)
    entry.entryType == LedgerEntryType.EXPENSE ||
      entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT ||
      entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION ->
      EntryDetailHeroMeta(tag, entry.amount.negate(), true, MoneyTone.NEGATIVE)
    else -> EntryDetailHeroMeta(tag, entry.amount, false, MoneyTone.DEFAULT)
  }
}

@Composable
private fun EntryDetailSkeleton() {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(148.dp),
      shape = RoundedCornerShape(24.dp),
    )
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(86.dp),
      shape = RoundedCornerShape(18.dp),
    )
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp),
      shape = RoundedCornerShape(18.dp),
    )
  }
}

private val DETAIL_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)

@PreviewLightDark
@Composable
private fun EntryDetailPreview() {
  val entry = LedgerEntry(
    id = "e-2",
    projectId = "p-1",
    entryType = LedgerEntryType.EXPENSE,
    custody = CustodyType.PERSONAL,
    description = "Bought 4 bags of urea fertilizer from Bogra Bazar agro store out of pocket.",
    occurredOn = LocalDate.of(2026, 12, 4),
    photoKey = null,
    capitalCallId = null,
    createdBy = "u-1",
    createdByName = "Rahim Uddin",
    attributedMemberId = "u-1",
    attributedMemberName = "Rahim Uddin",
    clientRecordedAt = Instant.EPOCH,
    createdAt = Instant.EPOCH,
    reversesEntryId = null,
    reversedByEntryId = null,
    reversalReason = null,
    reviewFlag = null,
    isVoided = false,
    amount = BigDecimal("1200.00"),
  )
  val lines = listOf(
    JournalEntryLine("l-1", "5010", "Project Expenses", null, null, BigDecimal("1200.00"), BigDecimal.ZERO),
    JournalEntryLine("l-2", "2010", "Partner Advances Payable", "m-1", "Rahim Uddin", BigDecimal.ZERO, BigDecimal("1200.00")),
  )
  EntryDetailScreen(
    uiState = EntryDetailUiState(
      projectId = "p-1",
      entryId = "e-2",
      colorHex = "#0891B2",
      currency = "BDT",
      isLoading = false,
      detail = LedgerEntryDetail(entry = entry, lines = lines),
      canEditOrReverse = true,
    ),
    onAction = {},
    onBackClick = {},
  )
}
