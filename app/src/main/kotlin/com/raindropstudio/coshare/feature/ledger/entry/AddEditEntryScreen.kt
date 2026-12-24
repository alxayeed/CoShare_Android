package com.raindropstudio.coshare.feature.ledger.entry

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareBottomSheetPicker
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareCircleIconButton
import com.raindropstudio.coshare.core.ui.component.CoShareModalRouteSheet
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareSoftButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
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

private val PRIMARY_RECORD_ACTIONS = setOf(
  RecordMoneyAction.PUT_MONEY_IN,
  RecordMoneyAction.PAID_FOR_PROJECT,
  RecordMoneyAction.SOLD_EARNED,
)

@Composable
fun AddEditEntryScreen(
  uiState: AddEditEntryUiState,
  onAction: (AddEditEntryAction) -> Unit,
  onCancelClick: () -> Unit,
  modifier: Modifier = Modifier,
  snackbarHostState: SnackbarHostState? = null,
) {
  var currentStep by rememberSaveable { mutableIntStateOf(1) }
  var moreActionsOpen by rememberSaveable { mutableStateOf(false) }

  val isRareAction = uiState.selectedAction !in PRIMARY_RECORD_ACTIONS
  LaunchedEffect(isRareAction) {
    if (isRareAction) moreActionsOpen = true
  }
  LaunchedEffect(uiState.amountError) {
    if (uiState.amountError != null) currentStep = 1
  }
  LaunchedEffect(uiState.descriptionError, uiState.partnerError) {
    if (uiState.descriptionError != null || uiState.partnerError != null) currentStep = 2
  }

  BackHandler(enabled = currentStep == 2) {
    currentStep = 1
  }

  val parsedAmount = MoneyFormatter.parseOrNull(uiState.amountInput)
  val hasPositiveAmount = parsedAmount != null && parsedAmount > BigDecimal.ZERO

  CoShareTheme(accentHex = uiState.colorHex) {
    CoShareModalRouteSheet(
      onDismiss = onCancelClick,
      modifier = modifier,
      maxHeightFraction = 0.92f,
      snackbarHostState = snackbarHostState,
    ) {
      QuickRecordTopBar(
        title = if (uiState.isEditMode) {
          stringResource(R.string.add_entry_edit_title)
        } else {
          "Quick Record"
        },
        subtitle = if (currentStep == 1) {
          "Step 1 of 2 · What happened?"
        } else {
          "Step 2 of 2 · Quick details"
        },
        onCloseClick = onCancelClick,
      )

      if (uiState.isLoadingInitial) {
        AddEditEntrySkeleton()
      } else {
        AnimatedContent(
          targetState = currentStep,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "quick_record_step",
        ) { step ->
          if (step == 1) {
            QuickRecordStepOne(
              uiState = uiState,
              moreActionsOpen = moreActionsOpen,
              hasPositiveAmount = hasPositiveAmount,
              onToggleMoreActions = { moreActionsOpen = !moreActionsOpen },
              onNext = { currentStep = 2 },
              onAction = onAction,
            )
          } else {
            QuickRecordStepTwo(
              uiState = uiState,
              parsedAmount = parsedAmount ?: BigDecimal.ZERO,
              hasPositiveAmount = hasPositiveAmount,
              saveLabel = saveButtonLabel(uiState, parsedAmount),
              onBack = { currentStep = 1 },
              onSubmit = { onAction(AddEditEntryAction.Submit) },
              onAction = onAction,
            )
          }
        }
      }
    }

    AddEditEntrySheets(
      uiState = uiState,
      onAction = onAction,
    )
  }
}

@Composable
private fun QuickRecordTopBar(
  title: String,
  subtitle: String,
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
          fontSize = 15.sp,
          fontWeight = FontWeight.ExtraBold,
        ),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
        color = colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    CoShareCircleIconButton(
      onClick = onCloseClick,
      contentDescription = stringResource(R.string.common_close),
      iconRes = R.drawable.ic_v2_x,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickRecordStepOne(
  uiState: AddEditEntryUiState,
  moreActionsOpen: Boolean,
  hasPositiveAmount: Boolean,
  onToggleMoreActions: () -> Unit,
  onNext: () -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val currencySymbol = MoneyFormatter.currencySymbol(uiState.currency)
  val dueAmount = uiState.openRoundMyRemainingDue

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Big friendly centered amount card matching V2 mockup
    CoShareCard(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "AMOUNT (${uiState.currency.uppercase()})",
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
          ),
          color = colors.textSubtle,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text(
            text = currencySymbol,
            style = MaterialTheme.typography.headlineMedium.copy(
              fontSize = 26.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = colors.textMuted,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Box(
            modifier = Modifier.widthIn(min = 56.dp, max = 210.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            Text(
              text = uiState.amountInput.ifEmpty { "0" },
              style = MaterialTheme.typography.displaySmall.tabular().copy(
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
              ),
              color = if (uiState.amountInput.isEmpty()) colors.textSubtle else Color.Transparent,
              maxLines = 1,
              softWrap = false,
            )
            BasicTextField(
              value = uiState.amountInput,
              onValueChange = { onAction(AddEditEntryAction.UpdateAmount(it)) },
              singleLine = true,
              textStyle = MaterialTheme.typography.displaySmall.tabular().copy(
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                color = colors.textPrimary,
              ),
              cursorBrush = SolidColor(colors.project.primary),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.matchParentSize(),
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
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (uiState.selectedAction == RecordMoneyAction.PUT_MONEY_IN && dueAmount != null && dueAmount > BigDecimal.ZERO) {
            Surface(
              onClick = {
                onAction(
                  AddEditEntryAction.UpdateAmount(dueAmount.stripTrailingZeros().toPlainString()),
                )
              },
              shape = CircleShape,
              color = colors.project.primarySoft,
              border = BorderStroke(1.dp, colors.project.primaryBorder),
            ) {
              Text(
                text = "Due: ${MoneyFormatter.format(dueAmount, uiState.currency)}",
                style = MaterialTheme.typography.labelMedium.tabular().copy(
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colors.project.primaryText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
          QuickAmountChip("+500") { onAction(AddEditEntryAction.AddQuickAmount(BigDecimal(500))) }
          QuickAmountChip("+1k") { onAction(AddEditEntryAction.AddQuickAmount(BigDecimal(1000))) }
          QuickAmountChip("+2k") { onAction(AddEditEntryAction.AddQuickAmount(BigDecimal(2000))) }
          QuickAmountChip("+5k") { onAction(AddEditEntryAction.AddQuickAmount(BigDecimal(5000))) }
        }
      }
    }

    // 3 primary intents: Deposit · Spend · Earn
    val primaryIntents = listOf(
      Triple(RecordMoneyAction.PUT_MONEY_IN, "Deposit", R.drawable.ic_v2_down),
      Triple(RecordMoneyAction.PAID_FOR_PROJECT, "Spend", R.drawable.ic_v2_up),
      Triple(RecordMoneyAction.SOLD_EARNED, "Earn", R.drawable.ic_v2_spark),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      primaryIntents.forEach { (action, label, iconRes) ->
        val selected = uiState.selectedAction == action
        Surface(
          onClick = { onAction(AddEditEntryAction.SelectRecordAction(action)) },
          shape = RoundedCornerShape(18.dp),
          color = if (selected) colors.project.primarySoft else colors.card,
          border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.project.primary else colors.surfaceBorder,
          ),
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(
                  if (selected) {
                    Modifier.background(colors.project.buttonGradient)
                  } else {
                    Modifier.background(colors.surfaceSoft)
                  },
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (selected) Color.White else colors.textPrimary,
                modifier = Modifier.size(17.dp),
              )
            }
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = if (selected) colors.project.primaryText else colors.textPrimary,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Inline collapsible More actions 2x2 grid matching V2 mockup
    Row(
      modifier = Modifier
        .align(Alignment.CenterHorizontally)
        .clip(CircleShape)
        .clickable(role = Role.Button, onClick = onToggleMoreActions)
        .padding(horizontal = 12.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      val rareSelected = uiState.selectedAction !in PRIMARY_RECORD_ACTIONS
      Text(
        text = if (rareSelected) actionShortLabel(uiState.selectedAction) else "More actions",
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        ),
        color = if (rareSelected) colors.project.primaryText else colors.textMuted,
      )
      Icon(
        painter = painterResource(if (moreActionsOpen) R.drawable.ic_v2_up else R.drawable.ic_v2_chev_down),
        contentDescription = null,
        tint = if (rareSelected) colors.project.primaryText else colors.textMuted,
        modifier = Modifier.size(11.dp),
      )
    }

    if (moreActionsOpen) {
      val rareActions = RecordMoneyAction.entries.filter {
        it !in PRIMARY_RECORD_ACTIONS && (!it.requiresDistributePermission || uiState.canDistributeProfit)
      }
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        rareActions.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            pair.forEach { act ->
              val selected = uiState.selectedAction == act
              Surface(
                onClick = { onAction(AddEditEntryAction.SelectRecordAction(act)) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) colors.project.primarySoft else colors.card,
                border = BorderStroke(
                  1.dp,
                  if (selected) colors.project.primaryBorder else colors.surfaceBorder,
                ),
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  text = actionShortLabel(act),
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = if (selected) colors.project.primaryText else colors.textMuted,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                )
              }
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    CoSharePrimaryButton(
      text = "Next",
      onClick = onNext,
      enabled = hasPositiveAmount,
      useProjectAccent = true,
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 2.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickRecordStepTwo(
  uiState: AddEditEntryUiState,
  parsedAmount: BigDecimal,
  hasPositiveAmount: Boolean,
  saveLabel: String,
  onBack: () -> Unit,
  onSubmit: () -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val formatted = MoneyFormatter.format(parsedAmount, uiState.currency)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Source chip pills for Spend / Earn (exact match to mockup)
    when (uiState.selectedAction) {
      RecordMoneyAction.PAID_FOR_PROJECT -> {
        val myHeldCash = uiState.partnerOptions
          .firstOrNull { it.userId == uiState.currentUserId }
          ?.cashHeld
          ?: BigDecimal.ZERO
        val sources = buildList {
          add(CustodyType.PERSONAL to "Own pocket")
          add(CustodyType.VAULT to "Project Cash")
          if (myHeldCash > BigDecimal.ZERO || uiState.selectedCustody == CustodyType.HELD_CASH) {
            val heldLabel = if (myHeldCash > BigDecimal.ZERO) {
              "Cash with me (${MoneyFormatter.format(myHeldCash, uiState.currency)})"
            } else {
              "Cash with me"
            }
            add(CustodyType.HELD_CASH to heldLabel)
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          Text(
            text = stringResource(R.string.add_entry_how_paid),
            style = MaterialTheme.typography.labelMedium.copy(
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = colors.textMuted,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            sources.forEach { (custody, label) ->
              QuickToggleChip(
                label = label,
                active = uiState.selectedCustody == custody,
                onClick = { onAction(AddEditEntryAction.SelectCustody(custody)) },
              )
            }
          }
        }
        if (uiState.payDueMode) {
          val isPocket = uiState.selectedCustody == CustodyType.PERSONAL
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (isPocket) colors.project.primarySoft else colors.warningSoft,
            border = BorderStroke(
              1.dp,
              if (isPocket) colors.project.primaryBorder else colors.warningBorder,
            ),
          ) {
            Text(
              text = stringResource(
                if (isPocket) R.string.add_entry_pay_due_previous_hint else R.string.add_entry_pay_due_pocket_notice,
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textPrimary,
              modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            )
          }
        }
      }

      RecordMoneyAction.SOLD_EARNED -> {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          Text(
            text = stringResource(R.string.add_entry_where_money),
            style = MaterialTheme.typography.labelMedium.copy(
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = colors.textMuted,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            QuickToggleChip(
              label = "Project Cash",
              active = uiState.selectedCustody == CustodyType.VAULT,
              onClick = { onAction(AddEditEntryAction.SelectCustody(CustodyType.VAULT)) },
            )
            QuickToggleChip(
              label = "With me",
              active = uiState.selectedCustody == CustodyType.HELD_CASH,
              onClick = { onAction(AddEditEntryAction.SelectCustody(CustodyType.HELD_CASH)) },
            )
          }
        }
      }

      RecordMoneyAction.GOT_PAID_BACK -> {
        val isToCapital = uiState.selectedRepayMode == LedgerEntryType.ADVANCE_TO_CAPITAL
        SelectorDropdownField(
          label = stringResource(R.string.add_entry_how_repaid),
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

      RecordMoneyAction.PARTNER_PAID_ME,
      RecordMoneyAction.SHARE_PROFIT,
      -> {
        val isSettlement = uiState.selectedAction == RecordMoneyAction.PARTNER_PAID_ME
        val selectedPartner = uiState.partnerOptions.firstOrNull { it.userId == uiState.selectedTargetPartnerId }
        SelectorDropdownField(
          label = stringResource(
            if (isSettlement) R.string.add_entry_who_paid_you else R.string.add_entry_who_receives_profit,
          ),
          title = selectedPartner?.fullName ?: stringResource(R.string.add_entry_select_partner),
          titleColor = if (selectedPartner != null) colors.textPrimary else colors.textSubtle,
          subtitle = selectedPartner?.roleName,
          errorText = uiState.partnerError?.asString(),
          onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.PARTNER)) },
        )
        if (isSettlement && uiState.settlementPreview != null) {
          SettlementPreviewCard(
            preview = uiState.settlementPreview,
            currency = uiState.currency,
          )
        }
      }

      RecordMoneyAction.PUT_MONEY_IN,
      RecordMoneyAction.GAVE_CASH_TO_POOL,
      -> Unit
    }

    // Compact single-line short note matching mockup
    CoShareTextField(
      label = "Short note",
      value = uiState.descriptionInput,
      onValueChange = { onAction(AddEditEntryAction.UpdateDescription(it)) },
      placeholder = "e.g. Bought 4 bags of urea",
      errorText = uiState.descriptionError?.asString(),
      singleLine = true,
    )

    // Structured 2-column Date & Round row
    val openCall = uiState.openCapitalCall
    val supportsRound = openCall != null &&
      uiState.selectedAction in setOf(RecordMoneyAction.PUT_MONEY_IN, RecordMoneyAction.PAID_FOR_PROJECT)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = stringResource(R.string.add_entry_date_label),
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = colors.textMuted,
        )
        Surface(
          onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.DATE_PICKER)) },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.surfaceBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_v2_calendar),
              contentDescription = null,
              tint = colors.project.primaryText,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = uiState.occurredOn.format(FORM_DATE_FORMATTER),
              style = MaterialTheme.typography.labelLarge.tabular().copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
              ),
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (supportsRound) {
        val linked = uiState.linkOpenCapitalCall
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Round",
            style = MaterialTheme.typography.labelMedium.copy(
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = colors.textMuted,
          )
          Surface(
            onClick = {
              if (uiState.availableOpenRounds.size > 1) {
                onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.ROUND))
              } else {
                onAction(AddEditEntryAction.ToggleLinkCapitalCall(!linked))
              }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (linked) colors.project.primarySoft else colors.card,
            border = BorderStroke(
              1.dp,
              if (linked) colors.project.primaryBorder else colors.surfaceBorder,
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = if (linked) "Round #${uiState.openRoundIndex}" else "No round",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = if (linked) colors.project.primaryText else colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                painter = painterResource(R.drawable.ic_v2_chev_down),
                contentDescription = null,
                tint = if (linked) colors.project.primaryText else colors.textSubtle,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
      }
    }

    // Dedicated Receipt photo block (empty prompt OR attached inline photo preview)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = stringResource(R.string.entry_detail_receipt_label),
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = colors.textMuted,
      )
      if (!uiState.hasAnyPhoto) {
        Surface(
          onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.RECEIPT_SOURCE)) },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.surfaceBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.project.primarySoft),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_v2_camera),
                contentDescription = null,
                tint = colors.project.primaryText,
                modifier = Modifier.size(18.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Add receipt photo",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
              )
              Text(
                text = "Optional · Camera or gallery",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = colors.surfaceSoft,
            ) {
              Text(
                text = "Attach",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.project.primaryText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      } else {
        val imageModel: Any? = uiState.localPhotoPath?.let(::File) ?: uiState.existingSignedPhotoUrl
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.project.primaryBorder),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .background(colors.surfaceSoft)
                .clickable(role = Role.Button) {
                  onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.RECEIPT_SOURCE))
                },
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
                  painter = painterResource(R.drawable.ic_v2_clip),
                  contentDescription = null,
                  tint = colors.project.primaryText,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = uiState.localPhotoName ?: stringResource(R.string.add_entry_receipt_existing),
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (uiState.localPhotoKb > 0) {
                  Text(
                    text = stringResource(R.string.add_entry_receipt_ready, uiState.localPhotoKb),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                  )
                }
              }
              Surface(
                onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.RECEIPT_SOURCE)) },
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceSoft,
              ) {
                Text(
                  text = "Change",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = colors.textPrimary,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
              }
              Surface(
                onClick = { onAction(AddEditEntryAction.RemovePhoto) },
                shape = RoundedCornerShape(8.dp),
                color = colors.negativeSoft,
              ) {
                Text(
                  text = stringResource(R.string.add_entry_receipt_remove),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = colors.negative,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
              }
            }
          }
        }
      }
    }

    // Live plain-English preview sentence matching V2 mockup
    val roundLabel = if (uiState.linkOpenCapitalCall && uiState.openCapitalCall != null) {
      "Round #${uiState.openRoundIndex}"
    } else {
      "General"
    }
    val previewText = when (uiState.selectedAction) {
      RecordMoneyAction.PUT_MONEY_IN -> "Adds $formatted to Project Cash · counts toward $roundLabel."
      RecordMoneyAction.PAID_FOR_PROJECT -> when (uiState.selectedCustody) {
        CustodyType.PERSONAL -> "Spent $formatted from own pocket · counts as your contribution."
        CustodyType.HELD_CASH -> "Spent $formatted from cash with me."
        CustodyType.VAULT -> "Spent $formatted directly from Project Cash."
      }
      RecordMoneyAction.SOLD_EARNED -> when (uiState.selectedCustody) {
        CustodyType.HELD_CASH -> "You collected $formatted · tracked under \"Cash with me\" until handover."
        else -> "Added $formatted sales income straight into Project Cash."
      }
      RecordMoneyAction.GAVE_CASH_TO_POOL -> "Moves $formatted from cash with me into Project Cash."
      RecordMoneyAction.GOT_PAID_BACK -> "Project refunds you $formatted from Project Cash."
      RecordMoneyAction.PARTNER_PAID_ME -> "Records $formatted paid directly between partners."
      RecordMoneyAction.SHARE_PROFIT -> "Distributes $formatted profit from Project Cash."
    }
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = colors.project.primarySoft,
      border = BorderStroke(1.dp, colors.project.primaryBorder),
    ) {
      Text(
        text = previewText,
        style = MaterialTheme.typography.bodyMedium.copy(
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        ),
        color = colors.project.primaryText,
        modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CoShareSoftButton(
        text = "Back",
        onClick = onBack,
        enabled = !uiState.isSubmitting,
        modifier = Modifier.weight(1f),
      )
      CoSharePrimaryButton(
        text = saveLabel,
        onClick = onSubmit,
        isLoading = uiState.isSubmitting,
        enabled = hasPositiveAmount,
        useProjectAccent = true,
        modifier = Modifier.weight(2f),
      )
    }

    if (uiState.isEditMode) {
      Text(
        text = stringResource(R.string.entry_detail_immutable_notice),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
        color = colors.textSubtle,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun QuickToggleChip(
  label: String,
  active: Boolean,
  onClick: () -> Unit,
  iconRes: Int? = null,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (active) colors.project.primarySoft else colors.card,
    border = BorderStroke(
      1.dp,
      if (active) colors.project.primaryBorder else colors.surfaceBorder,
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (iconRes != null) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = null,
          tint = if (active) colors.project.primaryText else colors.textMuted,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold,
        ),
        color = if (active) colors.project.primaryText else colors.textPrimary,
        maxLines = 1,
      )
    }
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
    shape = CircleShape,
    color = colors.surfaceSoft,
    border = BorderStroke(1.dp, colors.surfaceBorder),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.tabular().copy(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = colors.textPrimary,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
private fun SelectorDropdownField(
  label: String,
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
      style = MaterialTheme.typography.labelMedium.copy(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = colors.textMuted,
    )
    CoShareCard(
      onClick = onClick,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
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
        Icon(
          painter = painterResource(R.drawable.ic_v2_chev_down),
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
private fun SettlementPreviewCard(
  preview: CapitalSettlementPreview,
  currency: String,
) {
  val colors = CoShareTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = colors.project.primarySoft,
    border = BorderStroke(1.dp, colors.project.primaryBorder),
  ) {
    Column(
      modifier = Modifier.padding(13.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditEntrySheets(
  uiState: AddEditEntryUiState,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors

  when (uiState.activeSheet) {
    AddEditEntrySheet.ACTION,
    AddEditEntrySheet.SOURCE,
    -> Unit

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
      val options = buildList {
        add(
          PickerOption(
            key = "__none__",
            title = "No round (General)",
            subtitle = "Do not count toward a collection round",
          ),
        )
        uiState.availableOpenRounds.forEach { opt ->
          val due = opt.myRemainingDue
          val sub = if (due != null && due > BigDecimal.ZERO) {
            "${opt.call.title} · ${stringResource(R.string.add_entry_round_due_sub, MoneyFormatter.format(due, uiState.currency))}"
          } else {
            opt.call.title
          }
          add(
            PickerOption(
              key = opt.call.id,
              title = "Round #${opt.roundIndex}",
              subtitle = sub,
            ),
          )
        }
      }
      val selectedKey = if (uiState.linkOpenCapitalCall) uiState.openCapitalCall?.id ?: "__none__" else "__none__"
      CoShareBottomSheetPicker(
        title = stringResource(R.string.add_entry_round_pick_title),
        options = options,
        selectedKey = selectedKey,
        onSelect = { id ->
          if (id == "__none__") {
            onAction(AddEditEntryAction.ToggleLinkCapitalCall(false))
          } else {
            onAction(AddEditEntryAction.SelectRound(id))
            onAction(AddEditEntryAction.ToggleLinkCapitalCall(true))
          }
        },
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
        containerColor = colors.canvas,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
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
              fontWeight = FontWeight.ExtraBold,
              color = colors.textPrimary,
            )
            Surface(
              onClick = { onAction(AddEditEntryAction.RequestPickCamera) },
              shape = RoundedCornerShape(14.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.surfaceBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_camera),
                  contentDescription = null,
                  tint = colors.project.primaryText,
                  modifier = Modifier.size(18.dp),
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
              shape = RoundedCornerShape(14.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.surfaceBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_clip),
                  contentDescription = null,
                  tint = colors.project.primaryText,
                  modifier = Modifier.size(18.dp),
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

private fun actionShortLabel(action: RecordMoneyAction): String = when (action) {
  RecordMoneyAction.PUT_MONEY_IN -> "Deposit"
  RecordMoneyAction.PAID_FOR_PROJECT -> "Spend"
  RecordMoneyAction.SOLD_EARNED -> "Earn"
  RecordMoneyAction.GAVE_CASH_TO_POOL -> "Hand over cash"
  RecordMoneyAction.GOT_PAID_BACK -> "Project refunded me"
  RecordMoneyAction.PARTNER_PAID_ME -> "Partner paid me"
  RecordMoneyAction.SHARE_PROFIT -> "Share profit"
}

private fun saveButtonLabel(
  uiState: AddEditEntryUiState,
  parsedAmount: BigDecimal?,
): String = if (uiState.isEditMode) {
  "Save Correction"
} else if (parsedAmount != null && parsedAmount > BigDecimal.ZERO) {
  "Save ${MoneyFormatter.format(parsedAmount, uiState.currency)}"
} else {
  "Save"
}

@Composable
private fun AddEditEntrySkeleton() {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp),
      shape = RoundedCornerShape(20.dp),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      repeat(3) {
        ShimmerBox(
          modifier = Modifier
            .weight(1f)
            .height(82.dp),
          shape = RoundedCornerShape(18.dp),
        )
      }
    }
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
