package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

data class PickerOption<T>(
  val key: T,
  val title: String,
  val subtitle: String? = null,
  val badgeText: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> CoShareBottomSheetPicker(
  title: String,
  options: List<PickerOption<T>>,
  selectedKey: T,
  onSelect: (T) -> Unit,
  onDismiss: () -> Unit,
  useProjectAccent: Boolean = true,
) {
  val sheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = CoShareTheme.colors.card,
    contentColor = CoShareTheme.colors.textPrimary,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 4.dp)
          .size(width = 40.dp, height = 4.dp)
          .background(
            color = CoShareTheme.colors.surfaceBorder,
            shape = RoundedCornerShape(2.dp),
          ),
      )
    },
  ) {
    CoShareInheritFontScale {
      CoSharePickerSheetContent(
        title = title,
        options = options,
        selectedKey = selectedKey,
        onSelect = { key ->
          onSelect(key)
          onDismiss()
        },
        onDismiss = onDismiss,
        useProjectAccent = useProjectAccent,
      )
    }
  }
}

@Composable
fun <T> CoSharePickerSheetContent(
  title: String,
  options: List<PickerOption<T>>,
  selectedKey: T,
  onSelect: (T) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  useProjectAccent: Boolean = true,
) {
  val colors = CoShareTheme.colors
  val accentSoft = if (useProjectAccent) colors.project.primarySoft else colors.brandSoft
  val accentText = if (useProjectAccent) colors.project.primaryText else colors.brandPrimary
  val accentBorder = if (useProjectAccent) colors.project.primaryBorder else colors.brandPrimary.copy(alpha = 0.45f)
  val accentPrimary = if (useProjectAccent) colors.project.primary else colors.brandPrimary

  Column(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .imePadding()
      .padding(horizontal = 16.dp)
      .padding(bottom = 24.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textMuted,
      )
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.common_done),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
        )
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 360.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEach { option ->
        val selected = option.key == selectedKey
        Surface(
          onClick = { onSelect(option.key) },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = if (selected) accentSoft else colors.surfaceSoft,
          border = BorderStroke(1.dp, if (selected) accentBorder else colors.surfaceBorder),
          shadowElevation = if (selected) 1.dp else 0.dp,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (!option.badgeText.isNullOrBlank()) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .background(
                    brush = if (selected) {
                      if (useProjectAccent) colors.project.buttonGradient else colors.brandGradient
                    } else {
                      androidx.compose.ui.graphics.SolidColor(colors.card)
                    },
                    shape = RoundedCornerShape(12.dp),
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = option.badgeText,
                  style = MaterialTheme.typography.titleSmall,
                  color = if (selected) Color.White else colors.textPrimary,
                )
              }
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = option.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) accentText else colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (!option.subtitle.isNullOrBlank()) {
                Text(
                  text = option.subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.textMuted,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            if (selected) {
              Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = accentPrimary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun CoShareFilterPillTrigger(
  label: String,
  isActive: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = if (isActive) colors.project.primarySoft else colors.card,
    border = BorderStroke(
      width = 1.dp,
      color = if (isActive) colors.project.primaryBorder else colors.cardBorder,
    ),
    shadowElevation = if (isActive) 1.dp else 0.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (isActive) colors.project.primaryText else colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      Icon(
        painter = painterResource(R.drawable.ic_chevron_down),
        contentDescription = null,
        tint = if (isActive) colors.project.primaryText else colors.textMuted,
        modifier = Modifier.size(12.dp),
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun CoSharePickerSheetPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.card) {
      CoSharePickerSheetContent(
        title = "What happened?",
        options = listOf(
          PickerOption("deposit", "Put Money In", "Add to project pool", "↓"),
          PickerOption("expense", "Paid for Project", "Bought items or paid bills", "↑"),
          PickerOption("income", "Sold / Earned", "Money came from sales", "★"),
        ),
        selectedKey = "expense",
        onSelect = {},
        onDismiss = {},
      )
    }
  }
}
