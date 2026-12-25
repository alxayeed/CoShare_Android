package com.raindropstudio.coshare.feature.project.createedit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareCurrencyPickerSheet
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.ProjectCoverArtwork
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.PresetProjectColors
import com.raindropstudio.coshare.core.ui.theme.normalizeHexOrNull
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.CurrencyCatalog
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditProjectScreen(
  uiState: CreateEditProjectUiState,
  onAction: (CreateEditProjectAction) -> Unit,
  onPickCoverPhoto: () -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors
    val titleRes = if (uiState.isEditMode) {
      R.string.create_project_title_edit
    } else {
      R.string.create_project_title_new
    }
    val hasUnsavedChanges = !uiState.isEditMode && (
      uiState.name.isNotBlank() ||
        uiState.description.isNotBlank() ||
        uiState.targetCapitalInput.isNotBlank()
      )
    var showDiscardDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = hasUnsavedChanges && !uiState.isSaving) {
      showDiscardDialog = true
    }

    if (showDiscardDialog) {
      androidx.compose.material3.AlertDialog(
        onDismissRequest = { showDiscardDialog = false },
        containerColor = colors.card,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textMuted,
        title = {
          Text(
            text = stringResource(R.string.common_discard_changes_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          Text(
            text = stringResource(R.string.common_discard_changes_body),
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        confirmButton = {
          TextButton(onClick = {
            showDiscardDialog = false
            onAction(CreateEditProjectAction.Back)
          }) {
            Text(
              text = stringResource(R.string.common_discard),
              style = MaterialTheme.typography.labelLarge,
              color = colors.negative,
            )
          }
        },
        dismissButton = {
          TextButton(onClick = { showDiscardDialog = false }) {
            Text(
              text = stringResource(R.string.common_keep_editing),
              style = MaterialTheme.typography.labelLarge,
              color = colors.textMuted,
            )
          }
        },
      )
    }

    Column(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas)
        .imePadding(),
    ) {
      CoShareTopAppBar(
        title = stringResource(titleRes),
        onBackClick = { onAction(CreateEditProjectAction.Back) },
      )

      CoShareAdaptiveContainer(
        maxContentWidth = 680.dp,
        modifier = Modifier.weight(1f),
      ) {
        if (uiState.isLoading) {
          CreateEditSkeleton(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
          )
        } else if (uiState.loadError != null) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
          ) {
            EmptyStateView(
              title = stringResource(titleRes),
              message = uiState.loadError.asString(),
              actionLabel = stringResource(R.string.common_retry),
              onAction = { onAction(CreateEditProjectAction.RetryLoad) },
              useProjectAccent = true,
            )
          }
        } else {
          CreateEditFormBody(
            uiState = uiState,
            onAction = onAction,
            onPickCoverPhoto = onPickCoverPhoto,
          )
        }
      }

      if (!uiState.isLoading && uiState.loadError == null) {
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
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              CoSharePrimaryButton(
                text = stringResource(
                  if (uiState.isEditMode) {
                    R.string.create_project_submit_save
                  } else {
                    R.string.create_project_submit_create
                  },
                ),
                onClick = { onAction(CreateEditProjectAction.Submit) },
                isLoading = uiState.isSaving,
                useProjectAccent = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }

    if (uiState.showCurrencyPicker) {
      CoShareCurrencyPickerSheet(
        title = stringResource(R.string.create_project_currency_picker_title),
        selectedCode = uiState.currency,
        onSelect = { onAction(CreateEditProjectAction.SelectCurrency(it)) },
        onDismiss = { onAction(CreateEditProjectAction.DismissCurrencyPicker) },
        useProjectAccent = true,
      )
    }

    if (uiState.showDatePicker) {
      val initialMillis = uiState.targetEndDate
        ?.atStartOfDay(ZoneOffset.UTC)
        ?.toInstant()
        ?.toEpochMilli()
      val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
      DatePickerDialog(
        onDismissRequest = { onAction(CreateEditProjectAction.DismissDatePicker) },
        confirmButton = {
          TextButton(
            onClick = {
              val millis = datePickerState.selectedDateMillis
              if (millis != null) {
                val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                onAction(CreateEditProjectAction.SelectTargetEndDate(date))
              } else {
                onAction(CreateEditProjectAction.DismissDatePicker)
              }
            },
          ) {
            Text(stringResource(R.string.common_done))
          }
        },
        dismissButton = {
          Row {
            if (uiState.targetEndDate != null) {
              TextButton(onClick = { onAction(CreateEditProjectAction.ClearTargetEndDate) }) {
                Text(stringResource(R.string.common_clear))
              }
            }
            TextButton(onClick = { onAction(CreateEditProjectAction.DismissDatePicker) }) {
              Text(stringResource(R.string.common_cancel))
            }
          }
        },
      ) {
        DatePicker(state = datePickerState)
      }
    }

    if (uiState.showCustomColorDialog) {
      CustomColorHexDialog(
        hexInput = uiState.customColorInput,
        errorText = uiState.customColorError?.asString(),
        onHexChange = { onAction(CreateEditProjectAction.UpdateCustomColorHex(it)) },
        onConfirm = { onAction(CreateEditProjectAction.ConfirmCustomColor) },
        onDismiss = { onAction(CreateEditProjectAction.DismissCustomColorDialog) },
      )
    }
  }
}

@Composable
private fun CreateEditFormBody(
  uiState: CreateEditProjectUiState,
  onAction: (CreateEditProjectAction) -> Unit,
  onPickCoverPhoto: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val coverModel: Any? = uiState.pendingCoverUriString ?: uiState.existingCoverPhotoUrl
  val hasCustomPhoto = coverModel != null
  val currencySymbol = MoneyFormatter.currencySymbol(uiState.currency)
  val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(112.dp),
      ) {
        ProjectCoverArtwork(
          photoModel = coverModel,
          contentDescription = uiState.name,
          modifier = Modifier.matchParentSize(),
        )
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.58f)),
              ),
            ),
        )
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.create_project_cover_kicker),
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
              color = Color.White.copy(alpha = 0.82f),
            )
            Text(
              text = uiState.name.ifBlank { stringResource(R.string.create_project_default_name) },
              fontSize = 14.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.size(10.dp))
          Surface(
            onClick = onPickCoverPhoto,
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.42f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_v2_camera),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = stringResource(
                  if (hasCustomPhoto) {
                    R.string.create_project_change_cover
                  } else {
                    R.string.create_project_add_cover
                  },
                ),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }
        }
      }
    }

    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
      ) {
        CoShareTextField(
          label = stringResource(R.string.create_project_name_label),
          value = uiState.name,
          onValueChange = { onAction(CreateEditProjectAction.UpdateName(it)) },
          placeholder = stringResource(R.string.create_project_name_placeholder),
          errorText = uiState.nameError?.asString(),
          isRequired = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )

        CoShareTextField(
          label = stringResource(R.string.create_project_desc_label),
          value = uiState.description,
          onValueChange = { onAction(CreateEditProjectAction.UpdateDescription(it)) },
          placeholder = stringResource(R.string.create_project_desc_placeholder),
          singleLine = false,
          minLines = 2,
          maxLines = 3,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
      }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
      val currencyOption = CurrencyCatalog.findByCode(uiState.currency)
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 2.dp,
        leading = {
          Text(
            text = stringResource(R.string.create_project_currency_label),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
        },
        trailing = {
          Text(
            text = stringResource(
              if (uiState.isEditMode) {
                R.string.create_project_currency_locked_hint
              } else {
                R.string.create_project_currency_defaults_hint
              },
            ),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSubtle,
          )
        },
      )
      Spacer(modifier = Modifier.height(6.dp))
      Surface(
        onClick = { onAction(CreateEditProjectAction.OpenCurrencyPicker) },
        enabled = !uiState.isEditMode,
        modifier = Modifier
          .fillMaxWidth()
          .alpha(if (uiState.isEditMode) 0.72f else 1f),
        shape = RoundedCornerShape(16.dp),
        color = colors.inputBg,
        border = BorderStroke(1.dp, colors.inputBorder),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(colors.project.primarySoft),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = currencyOption?.symbol ?: currencySymbol,
              style = MaterialTheme.typography.labelLarge.tabular(),
              fontWeight = FontWeight.Bold,
              color = colors.project.primaryText,
              maxLines = 1,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (currencyOption != null) {
                "${currencyOption.code} · ${currencyOption.name}"
              } else {
                "${uiState.currency} ($currencySymbol)"
              },
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (currencyOption != null) {
              Text(
                text = currencyOption.country,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          if (uiState.isEditMode) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = colors.surfaceSoft,
              border = BorderStroke(1.dp, colors.surfaceBorder),
            ) {
              Text(
                text = stringResource(R.string.create_project_currency_locked_pill),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          } else {
            Icon(
              painter = painterResource(R.drawable.ic_v2_chev_down),
              contentDescription = null,
              tint = colors.textMuted,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }

    CoShareCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CoShareAdaptiveSpaceBetween(
          verticalSpacing = 4.dp,
          leading = {
            Text(
              text = stringResource(R.string.create_project_financial_plan_title).uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = colors.textMuted,
            )
          },
          trailing = {
            Text(
              text = stringResource(R.string.create_project_pro_rata_badge),
              style = MaterialTheme.typography.labelMedium,
              color = colors.textSubtle,
            )
          },
        )

        CoShareTextField(
          label = stringResource(R.string.create_project_partner_count_label),
          value = uiState.partnerCountInput,
          onValueChange = { onAction(CreateEditProjectAction.UpdatePartnerCount(it)) },
          placeholder = stringResource(R.string.create_project_partner_count_placeholder),
          errorText = uiState.partnerCountError?.asString(),
          isRequired = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )

        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val stackInputs = maxWidth < (300.dp * fontScale)
          if (stackInputs) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CoShareTextField(
                label = stringResource(R.string.create_project_target_capital_label),
                value = uiState.targetCapitalInput,
                onValueChange = { onAction(CreateEditProjectAction.UpdateTargetCapital(it)) },
                placeholder = stringResource(R.string.create_project_target_capital_placeholder),
                errorText = uiState.targetCapitalError?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                leadingContent = {
                  Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                  )
                },
                modifier = Modifier.fillMaxWidth(),
              )

              TargetEndDatePickerField(
                targetEndDate = uiState.targetEndDate,
                dateFormatter = dateFormatter,
                onClick = { onAction(CreateEditProjectAction.OpenDatePicker) },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CoShareTextField(
                label = stringResource(R.string.create_project_target_capital_label),
                value = uiState.targetCapitalInput,
                onValueChange = { onAction(CreateEditProjectAction.UpdateTargetCapital(it)) },
                placeholder = stringResource(R.string.create_project_target_capital_placeholder),
                errorText = uiState.targetCapitalError?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                leadingContent = {
                  Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                  )
                },
                modifier = Modifier.weight(1f),
              )

              TargetEndDatePickerField(
                targetEndDate = uiState.targetEndDate,
                dateFormatter = dateFormatter,
                onClick = { onAction(CreateEditProjectAction.OpenDatePicker) },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }

    ProjectColorPickerCard(
      selectedHex = uiState.colorHex,
      onSelectPreset = { onAction(CreateEditProjectAction.SelectPresetColor(it)) },
      onOpenCustom = { onAction(CreateEditProjectAction.OpenCustomColorDialog) },
    )
  }
}

@Composable
private fun TargetEndDatePickerField(
  targetEndDate: java.time.LocalDate?,
  dateFormatter: DateTimeFormatter,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Column(modifier = modifier) {
    Text(
      text = stringResource(R.string.create_project_target_date_label),
      style = MaterialTheme.typography.labelMedium,
      color = colors.textMuted,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Surface(
      onClick = onClick,
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 56.dp),
      shape = RoundedCornerShape(16.dp),
      color = colors.inputBg,
      border = BorderStroke(1.dp, colors.inputBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = targetEndDate?.format(dateFormatter)
            ?: stringResource(R.string.create_project_target_date_placeholder),
          style = MaterialTheme.typography.bodyMedium,
          color = if (targetEndDate != null) {
            colors.textPrimary
          } else {
            colors.textSubtle
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Icon(
          painter = painterResource(R.drawable.ic_v2_calendar),
          contentDescription = null,
          tint = colors.textMuted,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun ProjectColorPickerCard(
  selectedHex: String,
  onSelectPreset: (String) -> Unit,
  onOpenCustom: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val isCustom = PresetProjectColors.none { it.hex.equals(selectedHex, ignoreCase = true) }

  CoShareCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 4.dp,
        leading = {
          Text(
            text = stringResource(R.string.create_project_color_label),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
        },
        trailing = {
          Text(
            text = colors.project.name,
            style = CoShareTextStyles.monoCode,
            color = colors.project.primaryText,
          )
        },
      )

      val row1 = PresetProjectColors.take(6)
      val row2 = PresetProjectColors.drop(6)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        row1.forEach { preset ->
          ColorSwatchCircle(
            color = preset.color,
            label = preset.label,
            selected = preset.hex.equals(selectedHex, ignoreCase = true),
            onClick = { onSelectPreset(preset.hex) },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        row2.forEach { preset ->
          ColorSwatchCircle(
            color = preset.color,
            label = preset.label,
            selected = preset.hex.equals(selectedHex, ignoreCase = true),
            onClick = { onSelectPreset(preset.hex) },
          )
        }

        val customColorLabel = stringResource(R.string.create_project_custom_color)
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .then(
              if (isCustom) {
                Modifier
                  .background(colors.project.primary)
                  .border(2.dp, colors.textPrimary, CircleShape)
              } else {
                Modifier
                  .background(colors.surfaceSoft)
                  .border(1.5.dp, colors.textSubtle, CircleShape)
              },
            )
            .semantics { contentDescription = customColorLabel }
            .clickable(role = Role.Button, onClick = onOpenCustom),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "+",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (isCustom) Color.White else colors.textMuted,
          )
        }

        Spacer(modifier = Modifier.size(34.dp))
      }
    }
  }
}

@Composable
private fun ColorSwatchCircle(
  color: Color,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Box(
    modifier = Modifier
      .size(34.dp)
      .clip(CircleShape)
      .background(color)
      .then(
        if (selected) {
          Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
        } else {
          Modifier
        },
      )
      .semantics { contentDescription = label }
      .clickable(role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    if (selected) {
      Icon(
        painter = painterResource(R.drawable.ic_v2_check),
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun CustomColorHexDialog(
  hexInput: String,
  errorText: String?,
  onHexChange: (String) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val previewHex = normalizeHexOrNull(hexInput) ?: "#7C3AED"
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CoShareTheme.colors.card,
    title = {
      Text(
        text = stringResource(R.string.create_project_custom_color_title),
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CoShareTheme(accentHex = previewHex) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(CoShareTheme.colors.project.heroGradient),
          )
        }
        CoShareTextField(
          label = stringResource(R.string.create_project_custom_color_hex),
          value = hexInput,
          onValueChange = onHexChange,
          placeholder = "#0891B2",
          errorText = errorText,
          isRequired = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text(stringResource(R.string.common_done))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.common_cancel))
      }
    },
  )
}

@Composable
private fun CreateEditSkeleton(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth()
        .height(116.dp),
      shape = RoundedCornerShape(16.dp),
    )
    repeat(3) {
      ShimmerBox(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp),
        shape = RoundedCornerShape(16.dp),
      )
    }
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

@PreviewLightDark
@Composable
private fun CreateEditProjectScreenPreview() {
  CoShareTheme {
    CreateEditProjectScreen(
      uiState = CreateEditProjectUiState(
        name = "Bogra Agro Batch 01",
        description = "Seasonal fish & paddy venture with 4 partners",
        currency = "BDT",
        colorHex = "#0891B2",
        targetCapitalInput = "100000",
      ),
      onAction = {},
      onPickCoverPhoto = {},
    )
  }
}
