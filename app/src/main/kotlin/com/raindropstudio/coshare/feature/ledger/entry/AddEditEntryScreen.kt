package com.raindropstudio.coshare.feature.ledger.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareBottomSheetPicker
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.PickerOption
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.CapitalCall
import com.raindropstudio.coshare.domain.model.CapitalCallMemberDue
import com.raindropstudio.coshare.domain.model.CapitalCallStatus
import com.raindropstudio.coshare.domain.model.CapitalSettlementPreview
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.RecordMoneyAction
import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AddEditEntryScreen(
  uiState: AddEditEntryUiState,
  onAction: (AddEditEntryAction) -> Unit,
  onCancelClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors
    Scaffold(
      modifier = modifier.fillMaxSize().imePadding(),
      containerColor = colors.canvas,
      topBar = {
        CoShareTopAppBar(
          title = if (uiState.isEditMode) {
            stringResource(R.string.add_entry_edit_title)
          } else {
            stringResource(R.string.add_entry_title)
          },
          onBackClick = onCancelClick,
          backLabel = stringResource(R.string.common_cancel),
        )
      },
      bottomBar = {
        AddEditEntryBottomBar(
          ctaLabel = ctaLabel(uiState),
          isSubmitting = uiState.isSubmitting,
          enabled = !uiState.isLoadingInitial,
        ) {
          onAction(AddEditEntryAction.Submit)
        }
      },
    ) { innerPadding ->
      CoShareAdaptiveContainer(
        maxContentWidth = 680.dp,
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (uiState.isLoadingInitial) {
          AddEditEntrySkeleton()
        } else {
          AddEditEntryForm(
            uiState = uiState,
            onAction = onAction,
          )
        }
      }
    }

    AddEditEntrySheets(
      uiState = uiState,
      onAction = onAction,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditEntryForm(
  uiState: AddEditEntryUiState,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val currencySymbol = MoneyFormatter.currencySymbol(uiState.currency)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Editable Big Friendly Amount Box
    CoShareCard(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.add_entry_how_much, uiState.currency),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text(
            text = currencySymbol,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textMuted,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .width(IntrinsicSize.Min)
              .widthIn(max = 260.dp),
            contentAlignment = Alignment.Center,
          ) {
            if (uiState.amountInput.isEmpty()) {
              Text(
                text = "0.00",
                style = MaterialTheme.typography.displaySmall.tabular(),
                color = colors.textSubtle,
                textAlign = TextAlign.Center,
              )
            }
            BasicTextField(
              value = uiState.amountInput,
              onValueChange = { onAction(AddEditEntryAction.UpdateAmount(it)) },
              singleLine = true,
              textStyle = MaterialTheme.typography.displaySmall.tabular().copy(
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
              ),
              cursorBrush = SolidColor(colors.project.primary),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier
                .width(IntrinsicSize.Max)
                .padding(horizontal = 4.dp),
            )
          }
        }

        uiState.amountError?.let { amountError ->
          Text(
            text = amountError.asString(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.negative,
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          QuickAmountChip("+500") { onAction(AddEditEntryAction.AddQuickAmount(BigDecimal(500))) }
          QuickAmountChip("+1,000") { onAction(AddEditEntryAction.AddQuickAmount(BigDecimal(1000))) }
          QuickAmountChip("+5,000") { onAction(AddEditEntryAction.AddQuickAmount(BigDecimal(5000))) }
        }
      }
    }

    // Step 1: What happened?
    SelectorDropdownField(
      label = stringResource(R.string.add_entry_what_happened),
      badgeText = uiState.selectedAction.badge,
      useGradientBadge = true,
      title = actionTitle(uiState.selectedAction),
      titleColor = colors.project.primaryText,
      subtitle = actionSubtitle(uiState.selectedAction),
      onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.ACTION)) },
    )

    // Step 2: Action-specific secondary controls
    when (uiState.selectedAction) {
      RecordMoneyAction.PAID_FOR_PROJECT -> {
        val (title, sub) = custodyDisplay(uiState.selectedCustody, isIncome = false)
        SelectorDropdownField(
          label = stringResource(R.string.add_entry_how_paid),
          badgeText = null,
          useGradientBadge = false,
          title = title,
          titleColor = colors.textPrimary,
          subtitle = sub,
          onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.SOURCE)) },
        )
        if (uiState.payDueMode) {
          val isPocket = uiState.selectedCustody == CustodyType.PERSONAL
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (isPocket) colors.project.primarySoft else colors.warningSoft,
            border = BorderStroke(
              1.dp,
              if (isPocket) colors.project.primaryBorder else colors.warning.copy(alpha = 0.35f),
            ),
          ) {
            Text(
              text = stringResource(
                if (isPocket) {
                  R.string.add_entry_pay_due_previous_hint
                } else {
                  R.string.add_entry_pay_due_pocket_notice
                },
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textPrimary,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }
        RoundLinkSection(uiState = uiState, onAction = onAction)
      }
      RecordMoneyAction.SOLD_EARNED -> {
        val (title, sub) = custodyDisplay(uiState.selectedCustody, isIncome = true)
        SelectorDropdownField(
          label = stringResource(R.string.add_entry_where_money),
          badgeText = null,
          useGradientBadge = false,
          title = title,
          titleColor = colors.textPrimary,
          subtitle = sub,
          onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.SOURCE)) },
        )
      }
      RecordMoneyAction.GOT_PAID_BACK -> {
        val isToCapital = uiState.selectedRepayMode == LedgerEntryType.ADVANCE_TO_CAPITAL
        SelectorDropdownField(
          label = stringResource(R.string.add_entry_how_repaid),
          badgeText = null,
          useGradientBadge = false,
          title = stringResource(
            if (isToCapital) R.string.add_entry_repay_capital_title else R.string.add_entry_repay_cash_title,
          ),
          titleColor = colors.textPrimary,
          subtitle = stringResource(
            if (isToCapital) R.string.add_entry_repay_capital_sub else R.string.add_entry_repay_cash_sub,
          ),
          onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.REPAY_MODE)) },
        )
      }
      RecordMoneyAction.PUT_MONEY_IN -> {
        RoundLinkSection(uiState = uiState, onAction = onAction)
      }
      RecordMoneyAction.PARTNER_PAID_ME,
      RecordMoneyAction.SHARE_PROFIT,
      -> {
        val isSettlement = uiState.selectedAction == RecordMoneyAction.PARTNER_PAID_ME
        val selectedPartner = uiState.partnerOptions.firstOrNull { it.userId == uiState.selectedTargetPartnerId }
        SelectorDropdownField(
          label = stringResource(
            if (isSettlement) R.string.add_entry_who_paid_you else R.string.add_entry_who_receives_profit,
          ),
          badgeText = null,
          useGradientBadge = false,
          title = selectedPartner?.fullName ?: stringResource(R.string.add_entry_select_partner),
          titleColor = if (selectedPartner != null) colors.textPrimary else colors.textSubtle,
          subtitle = selectedPartner?.roleName,
          errorText = uiState.partnerError?.asString(),
          onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.PARTNER)) },
        )

        if (isSettlement && (uiState.settlementPreview != null)) {
          SettlementPreviewCard(
            preview = uiState.settlementPreview,
            currency = uiState.currency,
          )
        }
      }
      RecordMoneyAction.GAVE_CASH_TO_POOL -> Unit
    }

    // Step 3: Date row + Note textarea + Receipt Photo Attachment Card
    CoShareCard(
      onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.DATE_PICKER)) },
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalSpacing = 4.dp,
        leading = {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_calendar),
              contentDescription = null,
              tint = colors.project.primaryText,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.add_entry_date_label),
              style = MaterialTheme.typography.labelMedium,
              color = colors.textMuted,
            )
          }
        },
        trailing = {
          Text(
            text = uiState.occurredOn.format(FORM_DATE_FORMATTER),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
          )
        },
      )
    }

    CoShareTextField(
      label = stringResource(R.string.add_entry_note_label),
      value = uiState.descriptionInput,
      onValueChange = { onAction(AddEditEntryAction.UpdateDescription(it)) },
      placeholder = stringResource(R.string.add_entry_note_placeholder),
      errorText = uiState.descriptionError?.asString(),
      singleLine = false,
      minLines = 3,
      maxLines = 5,
    )

    ReceiptAttachmentCard(
      uiState = uiState,
      onAddClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.RECEIPT_SOURCE)) },
      onRemoveClick = { onAction(AddEditEntryAction.RemovePhoto) },
    )
  }
}

@Composable
private fun QuickAmountChip(
  label: String,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = colors.surfaceSoft,
    border = BorderStroke(1.dp, colors.surfaceBorder),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.tabular(),
      color = colors.textMuted,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
    )
  }
}

@Composable
private fun SelectorDropdownField(
  label: String,
  badgeText: String?,
  useGradientBadge: Boolean,
  title: String,
  titleColor: Color,
  subtitle: String?,
  errorText: String? = null,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = colors.textMuted,
    )
    CoShareCard(
      onClick = onClick,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (badgeText != null) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  brush = if (useGradientBadge) colors.project.buttonGradient else SolidColor(colors.surfaceSoft),
                ),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.titleSmall,
                color = if (useGradientBadge) Color.White else colors.textPrimary,
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = titleColor,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        Icon(
          painter = painterResource(R.drawable.ic_chevron_down),
          contentDescription = null,
          tint = colors.textMuted,
          modifier = Modifier.size(16.dp),
        )
      }
    }
    if (!errorText.isNullOrBlank()) {
      Text(
        text = errorText,
        style = MaterialTheme.typography.labelMedium,
        color = colors.negative,
      )
    }
  }
}

@Composable
private fun RoundLinkSection(
  uiState: AddEditEntryUiState,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val openCall = uiState.openCapitalCall ?: return
  val isSpendingSharedFunds = uiState.selectedAction == RecordMoneyAction.PAID_FOR_PROJECT &&
    uiState.selectedCustody != CustodyType.PERSONAL
  val canSwitchRound = uiState.availableOpenRounds.size > 1
  CapitalCallLinkCard(
    call = openCall,
    roundIndex = uiState.openRoundIndex,
    myRemainingDue = uiState.openRoundMyRemainingDue,
    currency = uiState.currency,
    linked = uiState.linkOpenCapitalCall,
    isSpendingSharedFunds = isSpendingSharedFunds,
    canSwitchRound = canSwitchRound,
    onCardClick = {
      if (canSwitchRound) {
        onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.ROUND))
      } else {
        onAction(AddEditEntryAction.ToggleLinkCapitalCall(!uiState.linkOpenCapitalCall))
      }
    },
    onToggle = { onAction(AddEditEntryAction.ToggleLinkCapitalCall(it)) },
  )
}

@Composable
private fun CapitalCallLinkCard(
  call: CapitalCall,
  roundIndex: Int,
  myRemainingDue: BigDecimal?,
  currency: String,
  linked: Boolean,
  isSpendingSharedFunds: Boolean,
  canSwitchRound: Boolean,
  onCardClick: () -> Unit,
  onToggle: (Boolean) -> Unit,
) {
  val colors = CoShareTheme.colors
  CoShareCard(
    onClick = onCardClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
  ) {
    CoShareAdaptiveSpaceBetween(
      modifier = Modifier.padding(14.dp),
      verticalSpacing = 8.dp,
      alignTrailingToEndWhenWrapped = true,
      leading = {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(
              if (isSpendingSharedFunds) R.string.add_entry_round_spend_title else R.string.add_entry_round_count_title,
              "Round #$roundIndex",
            ),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
          )
          val subText = when {
            isSpendingSharedFunds -> stringResource(R.string.add_entry_round_spend_sub, call.title)
            myRemainingDue != null && myRemainingDue > BigDecimal.ZERO ->
              "${call.title} (${stringResource(R.string.add_entry_round_due_sub, MoneyFormatter.format(myRemainingDue, currency))})"
            else -> call.title
          }
          Text(
            text = subText,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (canSwitchRound) {
            Text(
              text = stringResource(R.string.add_entry_round_tap_to_change),
              style = MaterialTheme.typography.labelSmall,
              color = colors.project.primaryText,
            )
          }
        }
      },
      trailing = {
        Surface(
          onClick = { onToggle(!linked) },
          shape = RoundedCornerShape(50),
          color = if (linked) colors.project.primarySoft else colors.surfaceSoft,
          border = BorderStroke(
            width = 1.dp,
            color = if (linked) colors.project.primaryBorder else colors.surfaceBorder,
          ),
        ) {
          Text(
            text = stringResource(if (linked) R.string.add_entry_yes_check else R.string.add_entry_no_skip),
            style = MaterialTheme.typography.labelMedium,
            color = if (linked) colors.project.primaryText else colors.textMuted,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
          )
        }
      },
    )
  }
}

@Composable
private fun SettlementPreviewCard(
  preview: CapitalSettlementPreview,
  currency: String,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = colors.project.primarySoft,
    border = BorderStroke(1.dp, colors.project.primaryBorder),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.add_entry_settlement_preview_title).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.project.primaryText,
      )
      SettlementGapRow(
        label = "${preview.receiverName} (${stringResource(R.string.add_entry_settlement_receiver_role)})",
        before = preview.receiverGapBefore,
        after = preview.receiverGapAfter,
        currency = currency,
      )
      SettlementGapRow(
        label = "${preview.payerName} (${stringResource(R.string.add_entry_settlement_payer_role)})",
        before = preview.payerGapBefore,
        after = preview.payerGapAfter,
        currency = currency,
      )
    }
  }
}

@Composable
private fun SettlementGapRow(
  label: String,
  before: BigDecimal,
  after: BigDecimal,
  currency: String,
) {
  val colors = CoShareTheme.colors
  CoShareAdaptiveSpaceBetween(
    verticalSpacing = 4.dp,
    alignTrailingToEndWhenWrapped = true,
    leading = {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    },
    trailing = {
      Text(
        text = stringResource(
          R.string.add_entry_settlement_gap_arrow,
          MoneyFormatter.format(before, currency, includeSign = true),
          MoneyFormatter.format(after, currency, includeSign = true),
        ),
        style = MaterialTheme.typography.labelMedium.tabular(),
        fontWeight = FontWeight.Bold,
        color = colors.project.primaryText,
      )
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptAttachmentCard(
  uiState: AddEditEntryUiState,
  onAddClick: () -> Unit,
  onRemoveClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  CoShareCard(
    onClick = if (uiState.hasAnyPhoto) null else onAddClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
  ) {
    if (uiState.hasAnyPhoto) {
      val imageModel: Any? = uiState.localPhotoPath?.let(::File) ?: uiState.existingSignedPhotoUrl
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceSoft),
          contentAlignment = Alignment.Center,
        ) {
          if (imageModel != null) {
            AsyncImage(
              model = imageModel,
              contentDescription = stringResource(R.string.entry_detail_receipt_label),
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              painter = painterResource(R.drawable.ic_paperclip),
              contentDescription = null,
              tint = colors.project.primaryText,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = uiState.localPhotoName ?: stringResource(R.string.add_entry_receipt_existing),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (uiState.localPhotoKb > 0) {
            Text(
              text = stringResource(R.string.add_entry_receipt_ready, uiState.localPhotoKb),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
            )
          }
          FlowRow(
            modifier = Modifier.padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              onClick = onRemoveClick,
              shape = RoundedCornerShape(8.dp),
              color = colors.negativeSoft,
            ) {
              Text(
                text = stringResource(R.string.add_entry_receipt_remove),
                style = MaterialTheme.typography.labelMedium,
                color = colors.negative,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Text(
              text = stringResource(R.string.add_entry_receipt_attached),
              style = MaterialTheme.typography.labelMedium,
              color = colors.project.primaryText,
            )
          }
        }
      }
    } else {
      CoShareAdaptiveSpaceBetween(
        modifier = Modifier.padding(14.dp),
        verticalSpacing = 8.dp,
        alignTrailingToEndWhenWrapped = true,
        leading = {
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.project.primarySoft),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_camera),
                contentDescription = null,
                tint = colors.project.primaryText,
                modifier = Modifier.size(20.dp),
              )
            }
            Column {
              Text(
                text = stringResource(R.string.add_entry_receipt_attach_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = stringResource(R.string.add_entry_receipt_attach_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        trailing = {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.project.primarySoft,
          ) {
            Text(
              text = stringResource(R.string.add_entry_receipt_add),
              style = MaterialTheme.typography.labelMedium,
              color = colors.project.primaryText,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        },
      )
    }
  }
}

@Composable
private fun AddEditEntryBottomBar(
  ctaLabel: String,
  isSubmitting: Boolean,
  enabled: Boolean,
  onSubmit: () -> Unit,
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
        CoSharePrimaryButton(
          text = ctaLabel,
          onClick = onSubmit,
          isLoading = isSubmitting,
          enabled = enabled,
          useProjectAccent = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditEntrySheets(
  uiState: AddEditEntryUiState,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors

  when (uiState.activeSheet) {
    AddEditEntrySheet.ACTION -> {
      val availableActions = RecordMoneyAction.entries.filter {
        !it.requiresDistributePermission || uiState.canDistributeProfit
      }
      val options = availableActions.map { act ->
        PickerOption(
          key = act,
          title = actionTitle(act),
          subtitle = actionSubtitle(act),
          badgeText = act.badge,
        )
      }
      CoShareBottomSheetPicker(
        title = stringResource(R.string.add_entry_what_happened),
        options = options,
        selectedKey = uiState.selectedAction,
        onSelect = { onAction(AddEditEntryAction.SelectRecordAction(it)) },
        onDismiss = { onAction(AddEditEntryAction.OpenSheet(null)) },
      )
    }
    AddEditEntrySheet.SOURCE -> {
      val isIncome = uiState.selectedAction == RecordMoneyAction.SOLD_EARNED
      val options = if (isIncome) {
        listOf(
          PickerOption(
            CustodyType.VAULT,
            stringResource(R.string.add_entry_income_vault_title),
            stringResource(R.string.add_entry_income_vault_sub),
          ),
          PickerOption(
            CustodyType.HELD_CASH,
            stringResource(R.string.add_entry_income_custody_title),
            stringResource(R.string.add_entry_income_custody_sub),
          ),
        )
      } else {
        listOf(
          PickerOption(
            CustodyType.VAULT,
            stringResource(R.string.add_entry_source_vault_title),
            stringResource(R.string.add_entry_source_vault_sub),
          ),
          PickerOption(
            CustodyType.PERSONAL,
            stringResource(R.string.add_entry_source_personal_title),
            stringResource(R.string.add_entry_source_personal_sub),
          ),
          PickerOption(
            CustodyType.HELD_CASH,
            stringResource(R.string.add_entry_source_custody_title),
            stringResource(R.string.add_entry_source_custody_sub),
          ),
        )
      }
      CoShareBottomSheetPicker(
        title = stringResource(
          if (isIncome) R.string.add_entry_where_money else R.string.add_entry_how_paid,
        ),
        options = options,
        selectedKey = uiState.selectedCustody,
        onSelect = { onAction(AddEditEntryAction.SelectCustody(it)) },
        onDismiss = { onAction(AddEditEntryAction.OpenSheet(null)) },
      )
    }
    AddEditEntrySheet.REPAY_MODE -> {
      CoShareBottomSheetPicker(
        title = stringResource(R.string.add_entry_how_repaid),
        options = listOf(
          PickerOption(
            LedgerEntryType.ADVANCE_REPAYMENT,
            stringResource(R.string.add_entry_repay_cash_title),
            stringResource(R.string.add_entry_repay_cash_sub),
          ),
        ) + if (uiState.selectedRepayMode == LedgerEntryType.ADVANCE_TO_CAPITAL) {
          // Only so an older entry of this kind can still be opened; new ones are not offered.
          listOf(
            PickerOption(
              LedgerEntryType.ADVANCE_TO_CAPITAL,
              stringResource(R.string.add_entry_repay_capital_title),
              stringResource(R.string.add_entry_repay_capital_sub),
            ),
          )
        } else {
          emptyList()
        },
        selectedKey = uiState.selectedRepayMode,
        onSelect = { onAction(AddEditEntryAction.SelectRepayMode(it)) },
        onDismiss = { onAction(AddEditEntryAction.OpenSheet(null)) },
      )
    }
    AddEditEntrySheet.ROUND -> {
      val options = uiState.availableOpenRounds.map { opt ->
        val due = opt.myRemainingDue
        val sub = if (due != null && due > BigDecimal.ZERO) {
          "${opt.call.title} · ${stringResource(R.string.add_entry_round_due_sub, MoneyFormatter.format(due, uiState.currency))}"
        } else {
          opt.call.title
        }
        PickerOption(
          key = opt.call.id,
          title = "Round #${opt.roundIndex}",
          subtitle = sub,
        )
      }
      CoShareBottomSheetPicker(
        title = stringResource(R.string.add_entry_round_pick_title),
        options = options,
        selectedKey = uiState.openCapitalCall?.id.orEmpty(),
        onSelect = { id -> onAction(AddEditEntryAction.SelectRound(id)) },
        onDismiss = { onAction(AddEditEntryAction.OpenSheet(null)) },
      )
    }
    AddEditEntrySheet.PARTNER -> {
      val isSettlement = uiState.selectedAction == RecordMoneyAction.PARTNER_PAID_ME
      val filteredPartners = if (isSettlement) {
        uiState.partnerOptions.filter { it.userId != uiState.currentUserId }
      } else {
        uiState.partnerOptions
      }
      val options = filteredPartners.map { member ->
        PickerOption<String?>(
          key = member.userId,
          title = member.fullName,
          subtitle = "${member.roleName} · ${MoneyFormatter.format(member.capital, uiState.currency)}",
        )
      }
      CoShareBottomSheetPicker(
        title = stringResource(
          if (isSettlement) R.string.add_entry_who_paid_you else R.string.add_entry_who_receives_profit,
        ),
        options = options,
        selectedKey = uiState.selectedTargetPartnerId,
        onSelect = { id -> id?.let { onAction(AddEditEntryAction.SelectTargetPartner(it)) } },
        onDismiss = { onAction(AddEditEntryAction.OpenSheet(null)) },
      )
    }
    AddEditEntrySheet.RECEIPT_SOURCE -> {
      ModalBottomSheet(
        onDismissRequest = { onAction(AddEditEntryAction.OpenSheet(null)) },
        containerColor = colors.card,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      ) {
        CoShareInheritFontScale {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp)
              .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.add_entry_receipt_attach_title),
              style = MaterialTheme.typography.titleMedium,
              color = colors.textPrimary,
            )
            Surface(
              onClick = { onAction(AddEditEntryAction.RequestPickCamera) },
              shape = RoundedCornerShape(16.dp),
              color = colors.surfaceSoft,
              border = BorderStroke(1.dp, colors.surfaceBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_camera),
                  contentDescription = null,
                  tint = colors.project.primaryText,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = stringResource(R.string.add_entry_receipt_camera),
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.textPrimary,
                )
              }
            }
            Surface(
              onClick = { onAction(AddEditEntryAction.RequestPickGallery) },
              shape = RoundedCornerShape(16.dp),
              color = colors.surfaceSoft,
              border = BorderStroke(1.dp, colors.surfaceBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_paperclip),
                  contentDescription = null,
                  tint = colors.project.primaryText,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = stringResource(R.string.add_entry_receipt_gallery),
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.textPrimary,
                )
              }
            }
          }
        }
      }
    }
    AddEditEntrySheet.DATE_PICKER -> {
      val initialMillis = uiState.occurredOn.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
      DatePickerDialog(
        onDismissRequest = { onAction(AddEditEntryAction.OpenSheet(null)) },
        confirmButton = {
          TextButton(
            onClick = {
              val selected = pickerState.selectedDateMillis?.let {
                Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
              } ?: uiState.occurredOn
              onAction(AddEditEntryAction.SelectDate(selected))
            },
          ) {
            Text(stringResource(R.string.common_done))
          }
        },
        dismissButton = {
          TextButton(onClick = { onAction(AddEditEntryAction.OpenSheet(null)) }) {
            Text(stringResource(R.string.common_cancel))
          }
        },
      ) {
        DatePicker(state = pickerState)
      }
    }
    null -> Unit
  }
}

@Composable
private fun actionTitle(action: RecordMoneyAction): String = when (action) {
  RecordMoneyAction.PUT_MONEY_IN -> stringResource(R.string.add_entry_action_deposit_title)
  RecordMoneyAction.PAID_FOR_PROJECT -> stringResource(R.string.add_entry_action_expense_title)
  RecordMoneyAction.SOLD_EARNED -> stringResource(R.string.add_entry_action_income_title)
  RecordMoneyAction.GAVE_CASH_TO_POOL -> stringResource(R.string.add_entry_action_handover_title)
  RecordMoneyAction.GOT_PAID_BACK -> stringResource(R.string.add_entry_action_repay_title)
  RecordMoneyAction.PARTNER_PAID_ME -> stringResource(R.string.add_entry_action_settlement_title)
  RecordMoneyAction.SHARE_PROFIT -> stringResource(R.string.add_entry_action_profit_title)
}

@Composable
private fun actionSubtitle(action: RecordMoneyAction): String = when (action) {
  RecordMoneyAction.PUT_MONEY_IN -> stringResource(R.string.add_entry_action_deposit_sub)
  RecordMoneyAction.PAID_FOR_PROJECT -> stringResource(R.string.add_entry_action_expense_sub)
  RecordMoneyAction.SOLD_EARNED -> stringResource(R.string.add_entry_action_income_sub)
  RecordMoneyAction.GAVE_CASH_TO_POOL -> stringResource(R.string.add_entry_action_handover_sub)
  RecordMoneyAction.GOT_PAID_BACK -> stringResource(R.string.add_entry_action_repay_sub)
  RecordMoneyAction.PARTNER_PAID_ME -> stringResource(R.string.add_entry_action_settlement_sub)
  RecordMoneyAction.SHARE_PROFIT -> stringResource(R.string.add_entry_action_profit_sub)
}

@Composable
private fun custodyDisplay(custody: CustodyType, isIncome: Boolean): Pair<String, String> =
  if (isIncome) {
    when (custody) {
      CustodyType.HELD_CASH -> stringResource(R.string.add_entry_income_custody_title) to
        stringResource(R.string.add_entry_income_custody_sub)
      else -> stringResource(R.string.add_entry_income_vault_title) to
        stringResource(R.string.add_entry_income_vault_sub)
    }
  } else {
    when (custody) {
      CustodyType.PERSONAL -> stringResource(R.string.add_entry_source_personal_title) to
        stringResource(R.string.add_entry_source_personal_sub)
      CustodyType.HELD_CASH -> stringResource(R.string.add_entry_source_custody_title) to
        stringResource(R.string.add_entry_source_custody_sub)
      CustodyType.VAULT -> stringResource(R.string.add_entry_source_vault_title) to
        stringResource(R.string.add_entry_source_vault_sub)
    }
  }

@Composable
private fun ctaLabel(uiState: AddEditEntryUiState): String =
  if (uiState.isEditMode) {
    stringResource(R.string.add_entry_cta_update)
  } else {
    when (uiState.selectedAction) {
      RecordMoneyAction.PUT_MONEY_IN -> stringResource(R.string.add_entry_cta_deposit)
      RecordMoneyAction.PAID_FOR_PROJECT -> stringResource(R.string.add_entry_cta_expense)
      RecordMoneyAction.SOLD_EARNED -> stringResource(R.string.add_entry_cta_income)
      RecordMoneyAction.GAVE_CASH_TO_POOL -> stringResource(R.string.add_entry_cta_handover)
      RecordMoneyAction.GOT_PAID_BACK -> stringResource(R.string.add_entry_cta_repay)
      RecordMoneyAction.PARTNER_PAID_ME -> stringResource(R.string.add_entry_cta_settlement)
      RecordMoneyAction.SHARE_PROFIT -> stringResource(R.string.add_entry_cta_profit)
    }
  }

@Composable
private fun AddEditEntrySkeleton() {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(132.dp),
      shape = RoundedCornerShape(24.dp),
    )
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(68.dp),
      shape = RoundedCornerShape(16.dp),
    )
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(68.dp),
      shape = RoundedCornerShape(16.dp),
    )
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(104.dp),
      shape = RoundedCornerShape(16.dp),
    )
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

private val FORM_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)

@PreviewLightDark
@Composable
private fun AddEditEntryPreview() {
  val partners = listOf(
    MemberSummary(
      memberId = "m-1",
      userId = "u-1",
      fullName = "Rahim Uddin",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Partner",
      capital = BigDecimal("18500"),
      profitShare = BigDecimal.ZERO,
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal.ZERO,
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("18500"),
      capitalGap = BigDecimal("-1500"),
    ),
    MemberSummary(
      memberId = "m-2",
      userId = "u-2",
      fullName = "Tanvir Rahman",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Organizer",
      capital = BigDecimal("21500"),
      profitShare = BigDecimal.ZERO,
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal.ZERO,
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("21500"),
      capitalGap = BigDecimal("1500"),
    ),
  )
  AddEditEntryScreen(
    uiState = AddEditEntryUiState(
      projectId = "p-1",
      colorHex = "#0891B2",
      currency = "BDT",
      amountInput = "1200",
      selectedAction = RecordMoneyAction.PAID_FOR_PROJECT,
      selectedCustody = CustodyType.PERSONAL,
      descriptionInput = "Bought 4 bags of urea fertilizer",
      openCapitalCall = CapitalCall(
        id = "cc-1",
        projectId = "p-1",
        title = "Feed & Fertilizer Call",
        amountPerMember = BigDecimal("5000"),
        dueOn = LocalDate.of(2026, 12, 15),
        status = CapitalCallStatus.OPEN,
        createdBy = "u-2",
        createdAt = Instant.EPOCH,
        members = listOf(
          CapitalCallMemberDue("u-1", "Rahim Uddin", null, BigDecimal("18500"), BigDecimal("5000"), BigDecimal("1500"), BigDecimal("3500")),
        ),
      ),
      openRoundIndex = 2,
      openRoundMyRemainingDue = BigDecimal("3500"),
      partnerOptions = partners,
    ),
    onAction = {},
    onCancelClick = {},
  )
}
