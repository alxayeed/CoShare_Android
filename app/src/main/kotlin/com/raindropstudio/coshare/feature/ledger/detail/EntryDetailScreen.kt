package com.raindropstudio.coshare.feature.ledger.detail

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareCircleIconButton
import com.raindropstudio.coshare.core.ui.component.CoShareDangerButton
import com.raindropstudio.coshare.core.ui.component.CoShareModalRouteSheet
import com.raindropstudio.coshare.core.ui.component.CoShareSoftButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.PosBarcode
import com.raindropstudio.coshare.core.ui.component.PosDashedRule
import com.raindropstudio.coshare.core.ui.component.PosKeyValueRow
import com.raindropstudio.coshare.core.ui.component.PosReceiptSurface
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.JetBrainsMono
import com.raindropstudio.coshare.core.ui.wording.EntryWording
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.JournalEntryLine
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryDetail
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MoneyFormatter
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
  snackbarHostState: SnackbarHostState? = null,
) {
  val context = LocalContext.current

  CoShareTheme(accentHex = uiState.colorHex) {
    val detail = uiState.detail
    val memoCode = detail?.let { "#CSH-${it.entry.id.take(6).uppercase()}" }

    CoShareModalRouteSheet(
      onDismiss = onBackClick,
      modifier = modifier,
      maxHeightFraction = 0.92f,
      snackbarHostState = snackbarHostState,
    ) {
      CashMemoTopBar(
        title = stringResource(R.string.entry_detail_title),
        memoCode = memoCode,
        onShareClick = detail?.let { d ->
          {
            val e = d.entry
            val amountText = MoneyFormatter.format(e.amount, uiState.currency)
            val shareText = buildString {
              appendLine("CoShare Cash Memo")
              if (uiState.projectName.isNotBlank()) appendLine(uiState.projectName)
              appendLine("Ref: #${e.id.take(8).uppercase()}")
              appendLine("Amount: $amountText")
              appendLine("Note: ${e.description}")
              appendLine("By: ${e.createdByName}")
              appendLine("Date: ${e.occurredOn.format(DETAIL_DATE_FORMATTER)}")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(intent, null))
          }
        },
        onCloseClick = onBackClick,
      )

      PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { onAction(EntryDetailAction.Refresh) },
        modifier = Modifier.fillMaxWidth(),
      ) {
        when {
          uiState.isLoading && detail == null -> EntryDetailSkeleton()
          detail == null -> {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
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
          else -> EntryDetailContent(
            uiState = uiState,
            detail = detail,
            onAction = onAction,
          )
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
private fun CashMemoTopBar(
  title: String,
  memoCode: String?,
  onShareClick: (() -> Unit)?,
  onCloseClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 14.5.sp,
          fontWeight = FontWeight.ExtraBold,
        ),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!memoCode.isNullOrBlank()) {
        Text(
          text = memoCode,
          style = CoShareTextStyles.monoCode.copy(
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
          ),
          color = colors.textMuted,
        )
      }
    }
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (onShareClick != null) {
        CoShareCircleIconButton(
          onClick = onShareClick,
          contentDescription = "Share cash memo",
          iconRes = R.drawable.ic_v2_share,
        )
      }
      CoShareCircleIconButton(
        onClick = onCloseClick,
        contentDescription = stringResource(R.string.common_close),
        iconRes = R.drawable.ic_v2_x,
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
  val isPocket = !struck && entry.custody == CustodyType.PERSONAL
  val isIncome = !struck && entry.entryType == LedgerEntryType.INCOME
  val memoCode = "#CSH-${entry.id.take(6).uppercase()}"

  val amountColor = when {
    struck -> colors.paperMuted
    entry.entryType == LedgerEntryType.EXPENSE ||
      entry.entryType == LedgerEntryType.ADVANCE_REPAYMENT ||
      entry.entryType == LedgerEntryType.PROFIT_DISTRIBUTION -> colors.negative
    entry.entryType == LedgerEntryType.INCOME ||
      entry.entryType == LedgerEntryType.CAPITAL_DEPOSIT -> colors.positive
    else -> colors.info
  }
  val impactBg = when {
    struck -> colors.negativeSoft
    isPocket -> colors.warningSoft
    isIncome -> colors.infoSoft
    else -> colors.project.primarySoft
  }
  val impactBorder = when {
    struck -> colors.negativeBorder
    isPocket -> colors.warningBorder
    isIncome -> colors.infoBorder
    else -> colors.project.primaryBorder
  }
  val impactText = when {
    struck -> colors.negative
    isPocket -> colors.warning
    isIncome -> colors.info
    else -> colors.project.primaryText
  }

  val photoModel: Any? = entry.localPhotoPath?.let(::File) ?: uiState.signedPhotoUrl
  val hasPhoto = !entry.photoKey.isNullOrBlank() || !entry.localPhotoPath.isNullOrBlank()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // V2 Thermal POS Cash Memo matching renderMemoSheet()
    PosReceiptSurface {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (uiState.projectName.isNotBlank()) {
          Text(
            text = uiState.projectName.uppercase(),
            style = CoShareTextStyles.monoCode.copy(
              fontFamily = JetBrainsMono,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.2.sp,
            ),
            color = colors.paperMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
        }
        Text(
          text = "${receiptTypeLabel(entry.entryType)} RECEIPT · $memoCode",
          style = CoShareTextStyles.monoCode.copy(
            fontFamily = JetBrainsMono,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
          ),
          color = colors.paperMuted,
          textAlign = TextAlign.Center,
        )
        if (struck) {
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            shape = CircleShape,
            color = colors.negativeSoft,
            border = BorderStroke(1.dp, colors.negativeBorder),
          ) {
            Text(
              text = stringResource(R.string.feed_tag_voided).uppercase(),
              style = CoShareTextStyles.microBadge.copy(fontSize = 9.5.sp),
              color = colors.negative,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
            )
          }
        }
      }

      PosDashedRule()

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = entry.description,
          style = CoShareTextStyles.monoCode.copy(
            fontFamily = JetBrainsMono,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            textDecoration = if (struck) TextDecoration.LineThrough else TextDecoration.None,
          ),
          color = if (struck) colors.paperText.copy(alpha = 0.6f) else colors.paperText,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = MoneyFormatter.format(entry.amount.abs(), uiState.currency),
          style = TextStyle(
            fontFamily = JetBrainsMono,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.02).em,
            fontFeatureSettings = "tnum",
            textDecoration = if (struck) TextDecoration.LineThrough else TextDecoration.None,
          ),
          color = if (struck) amountColor.copy(alpha = 0.6f) else amountColor,
          textAlign = TextAlign.Center,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Clip,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(9.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = impactBg,
          border = BorderStroke(1.dp, impactBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = EntryWording.meaning(entry).asString(),
            style = CoShareTextStyles.monoCode.copy(
              fontFamily = JetBrainsMono,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = impactText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }

      PosDashedRule()

      PosKeyValueRow(label = "BY", value = entry.createdByName)
      PosKeyValueRow(label = "SOURCE", value = sourceLabel(entry))
      PosKeyValueRow(label = "DATE", value = entry.occurredOn.format(DETAIL_DATE_FORMATTER))
      entry.attributedMemberName?.takeIf { it != entry.createdByName }?.let {
        PosKeyValueRow(label = "PARTNER", value = it)
      }
      if (uiState.linkedRoundIndex != null && !uiState.linkedRoundTitle.isNullOrBlank()) {
        PosKeyValueRow(
          label = "ROUND",
          value = stringResource(
            R.string.entry_detail_round_value,
            uiState.linkedRoundIndex,
            uiState.linkedRoundTitle,
          ),
          valueColor = colors.project.primaryText,
        )
      }

      if (struck && !entry.reversalReason.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          shape = RoundedCornerShape(7.dp),
          color = colors.negativeSoft,
          border = BorderStroke(1.dp, colors.negativeBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Reason: ${entry.reversalReason}",
            style = CoShareTextStyles.monoCode.copy(
              fontFamily = JetBrainsMono,
              fontSize = 10.sp,
            ),
            color = colors.negative,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
          )
        }
      }

      // Inline dashed Receipt photo | VIEW row inside thermal paper
      if (hasPhoto) {
        PosDashedRule()
        val ruleColor = colors.paperRule
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.paperText.copy(alpha = 0.05f))
            .clickable(enabled = photoModel != null, role = Role.Button) {
              onAction(EntryDetailAction.OpenPhotoZoom)
            },
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
              color = ruleColor,
              cornerRadius = CornerRadius(8.dp.toPx()),
              style = Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f),
              ),
            )
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_v2_clip),
                contentDescription = null,
                tint = colors.paperText,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "Receipt photo",
                style = CoShareTextStyles.monoCode.copy(
                  fontFamily = JetBrainsMono,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colors.paperText,
              )
            }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = colors.project.primarySoft,
            ) {
              Text(
                text = if (uiState.isLoadingPhoto && photoModel == null) "..." else "VIEW",
                style = CoShareTextStyles.microBadge.copy(
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colors.project.primaryText,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      PosDashedRule()

      PosBarcode(
        seed = entry.id,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
      )
      Text(
        text = entry.id.take(16).uppercase(),
        style = CoShareTextStyles.monoCode.copy(
          fontFamily = JetBrainsMono,
          fontSize = 9.sp,
          letterSpacing = 2.sp,
        ),
        color = colors.paperMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 3.dp),
      )
    }

    if (entry.reviewFlag == "vault_overdrawn") {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.warningSoft,
        border = BorderStroke(1.dp, colors.warningBorder),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(9.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_v2_alert),
            contentDescription = null,
            tint = colors.warning,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(R.string.entry_detail_review_overdrawn),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
          )
        }
      }
    }

    if (entry.reversesEntryId != null || entry.reversedByEntryId != null) {
      val bannerText = if (entry.reversesEntryId != null && !entry.reversalReason.isNullOrBlank()) {
        stringResource(R.string.entry_detail_reverses_banner, entry.reversalReason)
      } else {
        stringResource(R.string.entry_detail_reversed_banner)
      }
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceSoft,
        border = BorderStroke(1.dp, colors.surfaceBorder),
      ) {
        Text(
          text = bannerText,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
          modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
        )
      }
    }

    // Inline Cancel confirmation form OR clean 3-column Discuss | Edit | Cancel action row
    if (uiState.showReverseForm) {
      CoShareCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colors.negativeBorder),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Cancel this receipt?",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.negative,
          )
          Text(
            text = "Receipts are never deleted — it stays visible marked Cancelled.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
            color = colors.textMuted,
          )
          CoShareTextField(
            label = stringResource(R.string.entry_detail_void_reason_label),
            value = uiState.reverseReason,
            onValueChange = { onAction(EntryDetailAction.UpdateReverseReason(it)) },
            placeholder = stringResource(R.string.entry_detail_void_reason_placeholder),
            errorText = uiState.reverseReasonError?.asString(),
            isRequired = true,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CoShareSoftButton(
              text = "Back",
              onClick = { onAction(EntryDetailAction.ToggleReverseForm(false)) },
              enabled = !uiState.isReversing,
              modifier = Modifier.weight(1f),
            )
            CoShareDangerButton(
              text = "Confirm",
              onClick = { onAction(EntryDetailAction.ConfirmReverse) },
              enabled = !uiState.isReversing,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CoShareSoftButton(
          text = "Discuss",
          onClick = { onAction(EntryDetailAction.DiscussInChat) },
          modifier = Modifier.weight(1f),
        )
        if (uiState.canEditOrReverse) {
          Surface(
            onClick = { onAction(EntryDetailAction.OpenEdit) },
            shape = RoundedCornerShape(15.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.surfaceBorder),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.common_edit),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colors.project.primaryText,
                maxLines = 1,
              )
            }
          }
          CoShareDangerButton(
            text = stringResource(R.string.common_cancel),
            onClick = { onAction(EntryDetailAction.ToggleReverseForm(show = true)) },
            modifier = Modifier.weight(1f),
          )
        }
      }
      if (uiState.canEditOrReverse) {
        Text(
          text = "Edit replaces this receipt and keeps the old one marked Cancelled.",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
          color = colors.textSubtle,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

private fun receiptTypeLabel(type: LedgerEntryType): String = when (type) {
  LedgerEntryType.CAPITAL_DEPOSIT -> "DEPOSIT"
  LedgerEntryType.EXPENSE -> "EXPENSE"
  LedgerEntryType.INCOME -> "INCOME"
  LedgerEntryType.HANDOVER -> "HANDOVER"
  LedgerEntryType.ADVANCE_REPAYMENT,
  LedgerEntryType.ADVANCE_TO_CAPITAL,
  -> "REFUND"
  LedgerEntryType.CAPITAL_SETTLEMENT -> "SETTLEMENT"
  LedgerEntryType.PROFIT_DISTRIBUTION -> "PROFIT"
  LedgerEntryType.SEAT_CLAIM -> "SEAT"
  LedgerEntryType.REVERSAL -> "REVERSAL"
}

@Composable
private fun sourceLabel(entry: LedgerEntry): String = when (entry.custody) {
  CustodyType.PERSONAL -> stringResource(R.string.add_entry_source_personal_title)
  CustodyType.HELD_CASH -> stringResource(R.string.add_entry_source_custody_title)
  CustodyType.VAULT, null -> stringResource(R.string.add_entry_source_vault_title)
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

@Composable
private fun EntryDetailSkeleton() {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(290.dp),
      shape = RoundedCornerShape(16.dp),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      repeat(3) {
        ShimmerBox(
          modifier = Modifier
            .weight(1f)
            .height(44.dp),
          shape = RoundedCornerShape(15.dp),
        )
      }
    }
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
    description = "Bought 4 bags of urea fertilizer from Bogra Bazar agro store.",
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
