package com.raindropstudio.coshare.feature.ledger.entry

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareBottomSheetPicker
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareCircleIconButton
import com.raindropstudio.coshare.core.ui.component.CoShareModalRouteSheet
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareSegmentedControl
import com.raindropstudio.coshare.core.ui.component.CoShareSheetDragHandle
import com.raindropstudio.coshare.core.ui.component.CoShareSoftButton
import com.raindropstudio.coshare.core.ui.component.CoShareFieldLabel
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.PickerOption
import com.raindropstudio.coshare.core.ui.component.SegmentItem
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
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private enum class QuickRecordField(val step: Int) {
  AMOUNT(1),
  ACTION(1),
  CUSTODY(2),
  TARGET_MEMBER(2),
  NOTE(2),
  DATE(2),
  ROUND(2),
  PHOTO(2),
}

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
  var isExpanded by rememberSaveable { mutableStateOf(uiState.payDueMode) }
  var currentStep by rememberSaveable { mutableIntStateOf(1) }
  var moreActionsOpen by rememberSaveable { mutableStateOf(false) }
  var lastActiveFieldName by rememberSaveable { mutableStateOf(QuickRecordField.AMOUNT.name) }
  var pendingRestoreFocus by remember { mutableStateOf(false) }

  val lastActiveField = QuickRecordField.entries.firstOrNull { it.name == lastActiveFieldName }
    ?: QuickRecordField.AMOUNT

  val amountFocusRequester = remember { FocusRequester() }
  val noteFocusRequester = remember { FocusRequester() }
  val custodyBringIntoView = remember { BringIntoViewRequester() }
  val targetBringIntoView = remember { BringIntoViewRequester() }
  val noteBringIntoView = remember { BringIntoViewRequester() }
  val dateRoundBringIntoView = remember { BringIntoViewRequester() }
  val photoBringIntoView = remember { BringIntoViewRequester() }
  val stepOneScroll = rememberScrollState()
  val stepTwoScroll = rememberScrollState()
  val longScroll = rememberScrollState()

  val markActive: (QuickRecordField) -> Unit = { field ->
    lastActiveFieldName = field.name
  }

  val expandToLong: () -> Unit = {
    if (!isExpanded) {
      pendingRestoreFocus = true
      isExpanded = true
    }
  }

  val collapseToShort: () -> Unit = {
    if (isExpanded) {
      val field = QuickRecordField.entries.firstOrNull { it.name == lastActiveFieldName }
        ?: QuickRecordField.AMOUNT
      currentStep = field.step
      pendingRestoreFocus = true
      isExpanded = false
    }
  }

  val isRareAction = uiState.selectedAction !in PRIMARY_RECORD_ACTIONS
  LaunchedEffect(isRareAction) {
    if (isRareAction) moreActionsOpen = true
  }
  LaunchedEffect(uiState.amountError) {
    if (uiState.amountError != null) {
      lastActiveFieldName = QuickRecordField.AMOUNT.name
      if (!isExpanded) currentStep = 1
      pendingRestoreFocus = true
    }
  }
  LaunchedEffect(uiState.descriptionError, uiState.partnerError) {
    if (uiState.descriptionError != null || uiState.partnerError != null) {
      lastActiveFieldName = if (uiState.descriptionError != null) {
        QuickRecordField.NOTE.name
      } else {
        QuickRecordField.TARGET_MEMBER.name
      }
      if (!isExpanded) currentStep = 2
      pendingRestoreFocus = true
    }
  }

  LaunchedEffect(isExpanded, currentStep, pendingRestoreFocus) {
    if (!pendingRestoreFocus) return@LaunchedEffect
    delay(90.milliseconds)
    when (lastActiveField) {
      QuickRecordField.AMOUNT -> {
        runCatching { amountFocusRequester.requestFocus() }
      }
      QuickRecordField.NOTE -> {
        runCatching { noteBringIntoView.bringIntoView() }
        runCatching { noteFocusRequester.requestFocus() }
      }
      QuickRecordField.CUSTODY -> {
        runCatching { custodyBringIntoView.bringIntoView() }
      }
      QuickRecordField.TARGET_MEMBER -> {
        runCatching { targetBringIntoView.bringIntoView() }
      }
      QuickRecordField.DATE,
      QuickRecordField.ROUND,
      -> {
        runCatching { dateRoundBringIntoView.bringIntoView() }
      }
      QuickRecordField.PHOTO -> {
        runCatching { photoBringIntoView.bringIntoView() }
      }
      QuickRecordField.ACTION -> Unit
    }
    pendingRestoreFocus = false
  }

  BackHandler(enabled = !uiState.payDueMode && (isExpanded || currentStep == 2)) {
    if (isExpanded) {
      collapseToShort()
    } else {
      currentStep = 1
    }
  }

  val density = LocalDensity.current
  val imeInsets = WindowInsets.ime
  val isKeyboardVisible by remember(density) {
    derivedStateOf { imeInsets.getBottom(density) > 0 }
  }
  val dragToggleThresholdPx = with(density) { 42.dp.toPx() }
  val overscrollExpandThresholdPx = with(density) { 56.dp.toPx() }
  val overscrollCollapseThresholdPx = with(density) { 64.dp.toPx() }

  val currentIsExpanded by rememberUpdatedState(isExpanded)
  val currentExpandToLong by rememberUpdatedState(expandToLong)
  val currentCollapseToShort by rememberUpdatedState(collapseToShort)

  val handleDragModifier = Modifier
    .clickable {
      if (currentIsExpanded) currentCollapseToShort() else currentExpandToLong()
    }
    .pointerInput(Unit) {
      var accumulatedDrag = 0f
      detectVerticalDragGestures(
        onDragStart = { accumulatedDrag = 0f },
        onDragEnd = { accumulatedDrag = 0f },
        onDragCancel = { accumulatedDrag = 0f },
        onVerticalDrag = { change, dragAmount ->
          change.consume()
          accumulatedDrag += dragAmount
          if (!currentIsExpanded && accumulatedDrag < -dragToggleThresholdPx) {
            accumulatedDrag = 0f
            currentExpandToLong()
          } else if (currentIsExpanded && accumulatedDrag > dragToggleThresholdPx) {
            accumulatedDrag = 0f
            currentCollapseToShort()
          }
        },
      )
    }

  val sheetNestedScroll = remember {
    var unconsumedUp = 0f
    var unconsumedDown = 0f
    object : NestedScrollConnection {
      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (!currentIsExpanded) {
          if (available.y < 0f) {
            unconsumedUp += -available.y
            if (unconsumedUp > overscrollExpandThresholdPx) {
              unconsumedUp = 0f
              currentExpandToLong()
            }
          } else if (available.y > 0f) {
            unconsumedUp = 0f
          }
        } else {
          if (available.y > 0f) {
            unconsumedDown += available.y
            if (unconsumedDown > overscrollCollapseThresholdPx) {
              unconsumedDown = 0f
              currentCollapseToShort()
            }
          } else if (available.y < 0f) {
            unconsumedDown = 0f
          }
        }
        return Offset.Zero
      }

      override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        unconsumedUp = 0f
        unconsumedDown = 0f
        return Velocity.Zero
      }
    }
  }

  val trackedOnAction: (AddEditEntryAction) -> Unit = { action ->
    when (action) {
      is AddEditEntryAction.UpdateAmount,
      is AddEditEntryAction.AddQuickAmount,
      -> markActive(QuickRecordField.AMOUNT)
      is AddEditEntryAction.SelectRecordAction -> markActive(QuickRecordField.ACTION)
      is AddEditEntryAction.SelectCustody,
      is AddEditEntryAction.SelectRepayMode,
      -> markActive(QuickRecordField.CUSTODY)
      is AddEditEntryAction.SelectEntryTarget,
      is AddEditEntryAction.SelectTargetPartner,
      -> markActive(QuickRecordField.TARGET_MEMBER)
      is AddEditEntryAction.UpdateDescription -> markActive(QuickRecordField.NOTE)
      is AddEditEntryAction.SelectDate -> markActive(QuickRecordField.DATE)
      is AddEditEntryAction.SelectRound,
      is AddEditEntryAction.ToggleLinkCapitalCall,
      -> markActive(QuickRecordField.ROUND)
      AddEditEntryAction.RequestPickCamera,
      AddEditEntryAction.RequestPickGallery,
      is AddEditEntryAction.PhotoAttached,
      AddEditEntryAction.RemovePhoto,
      -> markActive(QuickRecordField.PHOTO)
      is AddEditEntryAction.OpenSheet -> when (action.sheet) {
        AddEditEntrySheet.ENTRY_TARGET,
        AddEditEntrySheet.PARTNER,
        -> markActive(QuickRecordField.TARGET_MEMBER)
        AddEditEntrySheet.DATE_PICKER -> markActive(QuickRecordField.DATE)
        AddEditEntrySheet.ROUND -> markActive(QuickRecordField.ROUND)
        AddEditEntrySheet.RECEIPT_SOURCE -> markActive(QuickRecordField.PHOTO)
        AddEditEntrySheet.REPAY_MODE -> markActive(QuickRecordField.CUSTODY)
        else -> Unit
      }
      AddEditEntryAction.Submit -> Unit
    }
    onAction(action)
  }

  val parsedAmount = MoneyFormatter.parseOrNull(uiState.amountInput)
  val hasPositiveAmount = parsedAmount != null && parsedAmount > BigDecimal.ZERO
  val saveLabel = saveButtonLabel(uiState, parsedAmount)

  val expandHint = stringResource(R.string.add_entry_sheet_expand_hint)
  val collapseHint = stringResource(R.string.add_entry_sheet_collapse_hint)

  CoShareTheme(accentHex = uiState.colorHex) {
    CoShareModalRouteSheet(
      onDismiss = onCancelClick,
      modifier = modifier,
      maxHeightFraction = if (isExpanded) 0.96f else 0.92f,
      handleModifier = handleDragModifier,
      snackbarHostState = snackbarHostState,
    ) {
      QuickRecordTopBar(
        title = when {
          uiState.isEditMode -> stringResource(R.string.add_entry_edit_title)
          uiState.payDueMode && uiState.selectedEntryTarget?.isSelf == false ->
            stringResource(R.string.round_details_record_due)
          uiState.payDueMode -> stringResource(R.string.summary_pay_due)
          else -> "Quick Record"
        },
        subtitle = if (isExpanded) {
          "Full form · $collapseHint"
        } else if (currentStep == 1) {
          "Step 1 of 2 · $expandHint"
        } else {
          "Step 2 of 2 · $expandHint"
        },
        onCloseClick = onCancelClick,
        modifier = handleDragModifier,
      )

      if (uiState.isLoadingInitial) {
        AddEditEntrySkeleton()
      } else {
        AnimatedContent(
          targetState = if (isExpanded) 0 else currentStep,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "quick_record_mode",
          modifier = Modifier.nestedScroll(sheetNestedScroll),
        ) { mode ->
          when (mode) {
            0 -> QuickRecordLongForm(
              uiState = uiState,
              hasPositiveAmount = hasPositiveAmount,
              isKeyboardVisible = isKeyboardVisible,
              saveLabel = saveLabel,
              moreActionsOpen = moreActionsOpen,
              scrollState = longScroll,
              amountFocusRequester = amountFocusRequester,
              noteFocusRequester = noteFocusRequester,
              custodyBringIntoView = custodyBringIntoView,
              targetBringIntoView = targetBringIntoView,
              noteBringIntoView = noteBringIntoView,
              dateRoundBringIntoView = dateRoundBringIntoView,
              photoBringIntoView = photoBringIntoView,
              onMarkActive = markActive,
              onToggleMoreActions = {
                markActive(QuickRecordField.ACTION)
                moreActionsOpen = !moreActionsOpen
              },
              onSubmit = { trackedOnAction(AddEditEntryAction.Submit) },
              onAction = trackedOnAction,
            )

            1 -> QuickRecordStepOne(
              uiState = uiState,
              moreActionsOpen = moreActionsOpen,
              hasPositiveAmount = hasPositiveAmount,
              isKeyboardVisible = isKeyboardVisible,
              scrollState = stepOneScroll,
              amountFocusRequester = amountFocusRequester,
              onMarkActive = markActive,
              onToggleMoreActions = {
                markActive(QuickRecordField.ACTION)
                moreActionsOpen = !moreActionsOpen
              },
              onNext = {
                markActive(QuickRecordField.CUSTODY)
                currentStep = 2
              },
              onAction = trackedOnAction,
            )

            else -> QuickRecordStepTwo(
              uiState = uiState,
              parsedAmount = parsedAmount ?: BigDecimal.ZERO,
              hasPositiveAmount = hasPositiveAmount,
              isKeyboardVisible = isKeyboardVisible,
              saveLabel = saveLabel,
              scrollState = stepTwoScroll,
              noteFocusRequester = noteFocusRequester,
              custodyBringIntoView = custodyBringIntoView,
              targetBringIntoView = targetBringIntoView,
              noteBringIntoView = noteBringIntoView,
              dateRoundBringIntoView = dateRoundBringIntoView,
              photoBringIntoView = photoBringIntoView,
              onMarkActive = markActive,
              onBack = {
                markActive(QuickRecordField.AMOUNT)
                currentStep = 1
              },
              onSubmit = { trackedOnAction(AddEditEntryAction.Submit) },
              onAction = trackedOnAction,
            )
          }
        }
      }
    }

    AddEditEntrySheets(
      uiState = uiState,
      onAction = trackedOnAction,
    )
  }
}

@Composable
private fun QuickRecordTopBar(
  title: String,
  subtitle: String,
  onCloseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = modifier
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

@Composable
private fun QuickRecordLongForm(
  uiState: AddEditEntryUiState,
  hasPositiveAmount: Boolean,
  isKeyboardVisible: Boolean,
  saveLabel: String,
  moreActionsOpen: Boolean,
  scrollState: androidx.compose.foundation.ScrollState,
  amountFocusRequester: FocusRequester,
  noteFocusRequester: FocusRequester,
  custodyBringIntoView: BringIntoViewRequester,
  targetBringIntoView: BringIntoViewRequester,
  noteBringIntoView: BringIntoViewRequester,
  dateRoundBringIntoView: BringIntoViewRequester,
  photoBringIntoView: BringIntoViewRequester,
  onMarkActive: (QuickRecordField) -> Unit,
  onToggleMoreActions: () -> Unit,
  onSubmit: () -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)
        .verticalScroll(scrollState)
        .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickRecordAmountSection(
        uiState = uiState,
        amountFocusRequester = amountFocusRequester,
        onMarkActive = onMarkActive,
        onAction = onAction,
        compact = true,
      )
      QuickRecordActionSection(
        uiState = uiState,
        moreActionsOpen = moreActionsOpen,
        onToggleMoreActions = onToggleMoreActions,
        onAction = onAction,
        compact = true,
      )
      QuickRecordDetailsSection(
        uiState = uiState,
        noteFocusRequester = noteFocusRequester,
        custodyBringIntoView = custodyBringIntoView,
        targetBringIntoView = targetBringIntoView,
        noteBringIntoView = noteBringIntoView,
        dateRoundBringIntoView = dateRoundBringIntoView,
        photoBringIntoView = photoBringIntoView,
        onMarkActive = onMarkActive,
        onAction = onAction,
        compact = true,
      )
    }

    AnimatedVisibility(
      visible = !isKeyboardVisible,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.canvas)
          .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CoSharePrimaryButton(
          text = saveLabel,
          onClick = onSubmit,
          isLoading = uiState.isSubmitting,
          enabled = hasPositiveAmount,
          useProjectAccent = true,
          modifier = Modifier.fillMaxWidth(),
        )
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
  }
}

@Composable
private fun QuickRecordStepOne(
  uiState: AddEditEntryUiState,
  moreActionsOpen: Boolean,
  hasPositiveAmount: Boolean,
  isKeyboardVisible: Boolean,
  scrollState: androidx.compose.foundation.ScrollState,
  amountFocusRequester: FocusRequester,
  onMarkActive: (QuickRecordField) -> Unit,
  onToggleMoreActions: () -> Unit,
  onNext: () -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)
        .verticalScroll(scrollState)
        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      QuickRecordAmountSection(
        uiState = uiState,
        amountFocusRequester = amountFocusRequester,
        onMarkActive = onMarkActive,
        onAction = onAction,
      )
      QuickRecordActionSection(
        uiState = uiState,
        moreActionsOpen = moreActionsOpen,
        onToggleMoreActions = onToggleMoreActions,
        onAction = onAction,
      )
    }

    AnimatedVisibility(
      visible = !isKeyboardVisible,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.canvas)
          .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
      ) {
        CoSharePrimaryButton(
          text = "Next",
          onClick = onNext,
          enabled = hasPositiveAmount,
          useProjectAccent = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickRecordAmountSection(
  uiState: AddEditEntryUiState,
  amountFocusRequester: FocusRequester,
  onMarkActive: (QuickRecordField) -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
  compact: Boolean = false,
) {
  val colors = CoShareTheme.colors
  val currencySymbol = MoneyFormatter.currencySymbol(uiState.currency)
  val dueAmount = uiState.openRoundMyRemainingDue
  val amountFontSize = if (compact) 30.sp else 34.sp
  val currencyFontSize = if (compact) 23.sp else 26.sp

  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(if (compact) 18.dp else 20.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
      CoShareFieldLabel(
        label = "AMOUNT (${uiState.currency.uppercase()})",
        isRequired = true,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = if (compact) 10.5.sp else 11.sp,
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
            fontSize = currencyFontSize,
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
              fontSize = amountFontSize,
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
              fontSize = amountFontSize,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-1).sp,
              color = colors.textPrimary,
            ),
            cursorBrush = SolidColor(colors.project.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
              .matchParentSize()
              .focusRequester(amountFocusRequester)
              .onFocusChanged { if (it.isFocused) onMarkActive(QuickRecordField.AMOUNT) },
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
}

@Composable
private fun QuickRecordActionSection(
  uiState: AddEditEntryUiState,
  moreActionsOpen: Boolean,
  onToggleMoreActions: () -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
  compact: Boolean = false,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
  ) {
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
          shape = RoundedCornerShape(if (compact) 16.dp else 18.dp),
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
              .padding(vertical = if (compact) 8.dp else 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(if (compact) 30.dp else 34.dp)
                .clip(RoundedCornerShape(if (compact) 10.dp else 12.dp))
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
                modifier = Modifier.size(if (compact) 15.dp else 17.dp),
              )
            }
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (compact) 12.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = if (selected) colors.project.primaryText else colors.textPrimary,
              maxLines = 1,
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier
        .align(Alignment.CenterHorizontally)
        .clip(CircleShape)
        .clickable(role = Role.Button, onClick = onToggleMoreActions)
        .padding(horizontal = 12.dp, vertical = if (compact) 2.dp else 4.dp),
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
  }
}

@Composable
private fun QuickRecordStepTwo(
  uiState: AddEditEntryUiState,
  parsedAmount: BigDecimal,
  hasPositiveAmount: Boolean,
  isKeyboardVisible: Boolean,
  saveLabel: String,
  scrollState: androidx.compose.foundation.ScrollState,
  noteFocusRequester: FocusRequester,
  custodyBringIntoView: BringIntoViewRequester,
  targetBringIntoView: BringIntoViewRequester,
  noteBringIntoView: BringIntoViewRequester,
  dateRoundBringIntoView: BringIntoViewRequester,
  photoBringIntoView: BringIntoViewRequester,
  onMarkActive: (QuickRecordField) -> Unit,
  onBack: () -> Unit,
  onSubmit: () -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)
        .verticalScroll(scrollState)
        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      QuickRecordDetailsSection(
        uiState = uiState,
        noteFocusRequester = noteFocusRequester,
        custodyBringIntoView = custodyBringIntoView,
        targetBringIntoView = targetBringIntoView,
        noteBringIntoView = noteBringIntoView,
        dateRoundBringIntoView = dateRoundBringIntoView,
        photoBringIntoView = photoBringIntoView,
        onMarkActive = onMarkActive,
        onAction = onAction,
      )

      QuickRecordPreviewBanner(
        uiState = uiState,
        parsedAmount = parsedAmount,
      )
    }

    AnimatedVisibility(
      visible = !isKeyboardVisible,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.canvas)
          .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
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
  }
}

@Composable
private fun QuickRecordDetailsSection(
  uiState: AddEditEntryUiState,
  noteFocusRequester: FocusRequester,
  custodyBringIntoView: BringIntoViewRequester,
  targetBringIntoView: BringIntoViewRequester,
  noteBringIntoView: BringIntoViewRequester,
  dateRoundBringIntoView: BringIntoViewRequester,
  photoBringIntoView: BringIntoViewRequester,
  onMarkActive: (QuickRecordField) -> Unit,
  onAction: (AddEditEntryAction) -> Unit,
  compact: Boolean = false,
) {
  val colors = CoShareTheme.colors
  val labelGap = if (compact) 4.dp else 6.dp
  val fieldVertPad = if (compact) 9.dp else 12.dp

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
  ) {
    // Inline single-row payment switch using reusable CoShareSegmentedControl
    when (uiState.selectedAction) {
      RecordMoneyAction.PAID_FOR_PROJECT -> {
        val myHeldCash = uiState.partnerOptions
          .firstOrNull { it.userId == uiState.currentUserId }
          ?.cashHeld
          ?: BigDecimal.ZERO
        val cashShort = stringResource(R.string.add_entry_source_cash_short)
        val sources = buildList {
          add(SegmentItem(CustodyType.PERSONAL, "Own pocket"))
          add(SegmentItem(CustodyType.VAULT, "Project Cash"))
          if (myHeldCash > BigDecimal.ZERO || uiState.selectedCustody == CustodyType.HELD_CASH) {
            add(SegmentItem(CustodyType.HELD_CASH, cashShort))
          }
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(custodyBringIntoView),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.add_entry_paid_via_label),
            style = MaterialTheme.typography.labelMedium.copy(
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = colors.textMuted,
            maxLines = 1,
            modifier = Modifier.widthIn(min = 48.dp),
          )
          CoShareSegmentedControl(
            items = sources,
            selectedKey = uiState.selectedCustody,
            onSelect = { onAction(AddEditEntryAction.SelectCustody(it)) },
            useProjectAccent = true,
            modifier = Modifier.weight(1f),
          )
        }
        if (uiState.showEntryTargetPicker) {
          Box(modifier = Modifier.bringIntoViewRequester(targetBringIntoView)) {
            EntryTargetDropdownField(
              uiState = uiState,
              onAction = onAction,
              compact = compact,
            )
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
        val saveToItems = listOf(
          SegmentItem(CustodyType.VAULT, "Project Cash"),
          SegmentItem(CustodyType.HELD_CASH, "With me"),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(custodyBringIntoView),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.add_entry_save_to_label),
            style = MaterialTheme.typography.labelMedium.copy(
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = colors.textMuted,
            maxLines = 1,
            modifier = Modifier.widthIn(min = 48.dp),
          )
          CoShareSegmentedControl(
            items = saveToItems,
            selectedKey = if (uiState.selectedCustody == CustodyType.HELD_CASH) {
              CustodyType.HELD_CASH
            } else {
              CustodyType.VAULT
            },
            onSelect = { onAction(AddEditEntryAction.SelectCustody(it)) },
            useProjectAccent = true,
            modifier = Modifier.weight(1f),
          )
        }
      }

      RecordMoneyAction.GOT_PAID_BACK -> {
        val isToCapital = uiState.selectedRepayMode == LedgerEntryType.ADVANCE_TO_CAPITAL
        Box(modifier = Modifier.bringIntoViewRequester(custodyBringIntoView)) {
          SelectorDropdownField(
            label = stringResource(R.string.add_entry_how_repaid),
            title = stringResource(
              if (isToCapital) R.string.add_entry_repay_capital_title else R.string.add_entry_repay_cash_title,
            ),
            titleColor = colors.textPrimary,
            subtitle = stringResource(
              if (isToCapital) R.string.add_entry_repay_capital_sub else R.string.add_entry_repay_cash_sub,
            ),
            compact = compact,
            onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.REPAY_MODE)) },
          )
        }
      }

      RecordMoneyAction.PARTNER_PAID_ME,
      RecordMoneyAction.SHARE_PROFIT,
      -> {
        val isSettlement = uiState.selectedAction == RecordMoneyAction.PARTNER_PAID_ME
        val selectedPartner = uiState.partnerOptions.firstOrNull { it.userId == uiState.selectedTargetPartnerId }
        Box(modifier = Modifier.bringIntoViewRequester(targetBringIntoView)) {
          SelectorDropdownField(
            label = stringResource(
              if (isSettlement) R.string.add_entry_who_paid_you else R.string.add_entry_who_receives_profit,
            ),
            title = selectedPartner?.fullName ?: stringResource(R.string.add_entry_select_partner),
            titleColor = if (selectedPartner != null) colors.textPrimary else colors.textSubtle,
            subtitle = selectedPartner?.roleName,
            errorText = uiState.partnerError?.asString(),
            isRequired = true,
            compact = compact,
            onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.PARTNER)) },
          )
        }
        if (isSettlement && uiState.settlementPreview != null) {
          SettlementPreviewCard(
            preview = uiState.settlementPreview,
            currency = uiState.currency,
          )
        }
      }

      RecordMoneyAction.PUT_MONEY_IN -> {
        if (uiState.showEntryTargetPicker) {
          Box(modifier = Modifier.bringIntoViewRequester(targetBringIntoView)) {
            EntryTargetDropdownField(
              uiState = uiState,
              onAction = onAction,
              compact = compact,
            )
          }
        }
      }

      RecordMoneyAction.GAVE_CASH_TO_POOL -> Unit
    }

    // Compact single-line short note
    CoShareTextField(
      label = "Short note",
      value = uiState.descriptionInput,
      onValueChange = { onAction(AddEditEntryAction.UpdateDescription(it)) },
      placeholder = "e.g. Bought 4 bags of urea",
      errorText = uiState.descriptionError?.asString(),
      isRequired = true,
      singleLine = true,
      modifier = Modifier.bringIntoViewRequester(noteBringIntoView),
      fieldModifier = Modifier
        .focusRequester(noteFocusRequester)
        .onFocusChanged { if (it.isFocused) onMarkActive(QuickRecordField.NOTE) },
    )

    // Structured 2-column Date & Round row
    val openCall = uiState.openCapitalCall
    val supportsRound = openCall != null &&
      uiState.selectedAction in setOf(RecordMoneyAction.PUT_MONEY_IN, RecordMoneyAction.PAID_FOR_PROJECT)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .bringIntoViewRequester(dateRoundBringIntoView),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(labelGap),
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
              .padding(horizontal = 12.dp, vertical = fieldVertPad),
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
        val roundLocked = uiState.payDueMode
        val roundRowContent: @Composable () -> Unit = {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = fieldVertPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (linked) "Round #${uiState.openRoundIndex}" else "No round",
              style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = when {
                roundLocked -> colors.textPrimary
                linked -> colors.project.primaryText
                else -> colors.textMuted
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(4.dp))
            if (roundLocked) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = colors.textSubtle,
                modifier = Modifier.size(14.dp),
              )
            } else {
              Icon(
                painter = painterResource(R.drawable.ic_v2_chev_down),
                contentDescription = null,
                tint = if (linked) colors.project.primaryText else colors.textSubtle,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(labelGap),
        ) {
          Text(
            text = "Round",
            style = MaterialTheme.typography.labelMedium.copy(
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = colors.textMuted,
          )
          if (roundLocked) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = colors.surfaceSoft,
              border = BorderStroke(1.dp, colors.surfaceBorder),
            ) {
              roundRowContent()
            }
          } else {
            Surface(
              onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.ROUND)) },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = if (linked) colors.project.primarySoft else colors.card,
              border = BorderStroke(
                1.dp,
                if (linked) colors.project.primaryBorder else colors.surfaceBorder,
              ),
            ) {
              roundRowContent()
            }
          }
        }
      }
    }

    // Dedicated Receipt photo block (empty prompt OR attached inline photo preview)
    Column(
      modifier = Modifier.bringIntoViewRequester(photoBringIntoView),
      verticalArrangement = Arrangement.spacedBy(labelGap),
    ) {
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
          shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.surfaceBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(if (compact) 34.dp else 40.dp)
                .clip(RoundedCornerShape(if (compact) 10.dp else 12.dp))
                .background(colors.project.primarySoft),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_v2_camera),
                contentDescription = null,
                tint = colors.project.primaryText,
                modifier = Modifier.size(if (compact) 16.dp else 18.dp),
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
  }
}

@Composable
private fun QuickRecordPreviewBanner(
  uiState: AddEditEntryUiState,
  parsedAmount: BigDecimal,
) {
  val colors = CoShareTheme.colors
  val formatted = MoneyFormatter.format(parsedAmount, uiState.currency)
  val roundLabel = if (uiState.linkOpenCapitalCall && uiState.openCapitalCall != null) {
    "Round #${uiState.openRoundIndex}"
  } else {
    "General"
  }
  val activeTarget = if (uiState.canRecordForOthers) uiState.selectedEntryTarget else null
  val forOtherLabel = activeTarget?.takeIf { !it.isSelf }?.label
  val myHeldCash = uiState.partnerOptions
    .firstOrNull { it.userId == uiState.currentUserId }
    ?.cashHeld
    ?: BigDecimal.ZERO
  val previewText = when (uiState.selectedAction) {
    RecordMoneyAction.PUT_MONEY_IN -> when {
      forOtherLabel != null && activeTarget.isPlaceholder ->
        "Adds $formatted to Project Cash for $forOtherLabel (unjoined seat) · counts toward $roundLabel."
      forOtherLabel != null ->
        "Adds $formatted to Project Cash for $forOtherLabel · counts toward $roundLabel."
      else -> "Adds $formatted to Project Cash · counts toward $roundLabel."
    }
    RecordMoneyAction.PAID_FOR_PROJECT -> when (uiState.selectedCustody) {
      CustodyType.PERSONAL -> when {
        forOtherLabel != null && activeTarget.isPlaceholder ->
          "Spent $formatted from $forOtherLabel's pocket (unjoined seat) · counts as their contribution."
        forOtherLabel != null ->
          "Spent $formatted from $forOtherLabel's pocket · counts as their contribution."
        else -> "Spent $formatted from own pocket · counts as your contribution."
      }
      CustodyType.HELD_CASH -> when {
        forOtherLabel != null -> "Spent $formatted from cash held by $forOtherLabel."
        myHeldCash > BigDecimal.ZERO ->
          "Spent $formatted from cash with me (${MoneyFormatter.format(myHeldCash, uiState.currency)} available)."
        else -> "Spent $formatted from cash with me."
      }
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
  isRequired: Boolean = false,
  compact: Boolean = false,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
    CoShareFieldLabel(
      label = label,
      isRequired = isRequired,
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
          .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
              color = colors.textMuted,
              maxLines = if (compact) 1 else 2,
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
private fun EntryTargetDropdownField(
  uiState: AddEditEntryUiState,
  onAction: (AddEditEntryAction) -> Unit,
  compact: Boolean = false,
) {
  val colors = CoShareTheme.colors
  val selected = uiState.selectedEntryTarget
  val isDeposit = uiState.selectedAction == RecordMoneyAction.PUT_MONEY_IN
  val selfSubtitle = stringResource(
    if (isDeposit) R.string.add_entry_for_member_self_deposit else R.string.add_entry_for_member_self_expense,
  )
  val title = when {
    selected == null -> "Myself"
    selected.isSelf -> "${selected.label} (You)"
    else -> selected.label
  }
  val subtitle = when {
    selected == null || selected.isSelf -> selfSubtitle
    selected.isPlaceholder -> stringResource(R.string.add_entry_for_member_unjoined_hint)
    else -> selected.subtitle
  }
  val locked = uiState.lockEntryTarget
  val targetRowContent: @Composable () -> Unit = {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
              fontSize = if (compact) 13.sp else 14.sp,
            ),
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (selected?.isPlaceholder == true) {
            Surface(
              shape = CircleShape,
              color = colors.surfaceSoft,
              border = BorderStroke(1.dp, colors.surfaceBorder),
            ) {
              Text(
                text = stringResource(R.string.add_entry_for_member_unjoined_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textMuted,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
        if (!compact && !subtitle.isNullOrBlank() && selected?.isPlaceholder != true) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      if (locked) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = colors.textSubtle,
          modifier = Modifier.size(15.dp),
        )
      } else {
        Icon(
          painter = painterResource(R.drawable.ic_v2_chev_down),
          contentDescription = null,
          tint = colors.textMuted,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = stringResource(R.string.add_entry_for_member_label),
      style = MaterialTheme.typography.labelMedium.copy(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = colors.textMuted,
      maxLines = 1,
      modifier = Modifier.widthIn(min = 48.dp),
    )
    if (locked) {
      Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceSoft,
        border = BorderStroke(1.dp, colors.surfaceBorder),
      ) {
        targetRowContent()
      }
    } else {
      CoShareCard(
        onClick = { onAction(AddEditEntryAction.OpenSheet(AddEditEntrySheet.ENTRY_TARGET)) },
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(14.dp),
      ) {
        targetRowContent()
      }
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

    AddEditEntrySheet.ENTRY_TARGET -> {
      val availableTargets = uiState.entryTargetOptionsForCurrentAction()
      val isDeposit = uiState.selectedAction == RecordMoneyAction.PUT_MONEY_IN
      val selfSubtitle = stringResource(
        if (isDeposit) R.string.add_entry_for_member_self_deposit else R.string.add_entry_for_member_self_expense,
      )
      val unjoinedHint = stringResource(R.string.add_entry_for_member_unjoined_hint)
      val options = availableTargets.map { target ->
        val displayTitle = if (target.isSelf) "${target.label} (You)" else target.label
        val displaySub = when {
          target.isSelf -> selfSubtitle
          target.isPlaceholder -> unjoinedHint
          else -> listOfNotNull(
            target.subtitle,
            MoneyFormatter.format(target.capital, uiState.currency),
          ).joinToString(" · ")
        }
        PickerOption(
          key = target.key,
          title = displayTitle,
          subtitle = displaySub,
        )
      }
      val selectedKey = uiState.selectedEntryTarget?.key ?: uiState.currentUserId
      CoShareBottomSheetPicker(
        title = stringResource(R.string.add_entry_for_member_picker_title),
        options = options,
        selectedKey = selectedKey,
        onSelect = { key -> onAction(AddEditEntryAction.SelectEntryTarget(key)) },
        onDismiss = { onAction(AddEditEntryAction.OpenSheet(null)) },
      )
    }

    AddEditEntrySheet.RECEIPT_SOURCE -> {
      val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
      )
      ModalBottomSheet(
        onDismissRequest = { onAction(AddEditEntryAction.OpenSheet(null)) },
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { CoShareSheetDragHandle() },
      ) {
        CoShareInheritFontScale {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 20.dp)
              .padding(bottom = 16.dp),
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
