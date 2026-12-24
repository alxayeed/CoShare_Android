package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.SolidColor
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
  @param:DrawableRes val iconRes: Int? = null,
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
    containerColor = CoShareTheme.colors.canvas,
    contentColor = CoShareTheme.colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 10.dp, bottom = 6.dp)
          .size(width = 38.dp, height = 4.dp)
          .background(
            color = CoShareTheme.colors.textSubtle.copy(alpha = 0.35f),
            shape = RoundedCornerShape(50),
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
      .padding(horizontal = 20.dp)
      .padding(top = 8.dp, bottom = 20.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = colors.textPrimary,
      modifier = Modifier.padding(bottom = 14.dp),
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 440.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      options.forEach { option ->
        val selected = option.key == selectedKey
        Surface(
          onClick = { onSelect(option.key) },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
          shape = RoundedCornerShape(14.dp),
          color = if (selected) accentSoft else colors.card,
          border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentBorder else colors.surfaceBorder,
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (option.iconRes != null || !option.badgeText.isNullOrBlank()) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .background(
                    brush = if (selected) {
                      if (useProjectAccent) colors.project.buttonGradient else colors.brandGradient
                    } else {
                      SolidColor(if (option.iconRes != null) accentSoft else colors.card)
                    },
                    shape = if (option.iconRes != null) RoundedCornerShape(12.dp) else CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (option.iconRes != null) {
                  Icon(
                    painter = painterResource(option.iconRes),
                    contentDescription = null,
                    tint = if (selected) Color.White else accentText,
                    modifier = Modifier.size(18.dp),
                  )
                } else {
                  Text(
                    text = option.badgeText.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) Color.White else colors.textPrimary,
                  )
                }
              }
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = option.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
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
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .background(color = accentPrimary, shape = CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_check),
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(14.dp),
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
        painter = painterResource(R.drawable.ic_v2_chev_down),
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
