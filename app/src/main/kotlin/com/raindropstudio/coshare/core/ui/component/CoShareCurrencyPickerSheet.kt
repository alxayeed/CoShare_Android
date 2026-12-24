package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.CurrencyCatalog
import com.raindropstudio.coshare.domain.model.CurrencyOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoShareCurrencyPickerSheet(
  title: String,
  selectedCode: String,
  onSelect: (String) -> Unit,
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
      CoShareCurrencyPickerSheetContent(
        title = title,
        selectedCode = selectedCode,
        onSelect = { code ->
          onSelect(code)
          onDismiss()
        },
        onDismiss = onDismiss,
        useProjectAccent = useProjectAccent,
      )
    }
  }
}

@Composable
fun CoShareCurrencyPickerSheetContent(
  title: String,
  selectedCode: String,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  useProjectAccent: Boolean = true,
) {
  val colors = CoShareTheme.colors
  var searchQuery by remember { mutableStateOf("") }
  val normalizedSelected = remember(selectedCode) { selectedCode.trim().uppercase() }
  val filtered = remember(searchQuery) { CurrencyCatalog.search(searchQuery) }
  val popular = remember { CurrencyCatalog.popular }

  val accentSoft = if (useProjectAccent) colors.project.primarySoft else colors.brandSoft
  val accentText = if (useProjectAccent) colors.project.primaryText else colors.brandPrimary
  val accentBorder = if (useProjectAccent) colors.project.primaryBorder else colors.brandPrimary.copy(alpha = 0.45f)
  val accentPrimary = if (useProjectAccent) colors.project.primary else colors.brandPrimary
  val accentGradient = if (useProjectAccent) colors.project.buttonGradient else colors.brandGradient

  Column(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .imePadding()
      .padding(horizontal = 20.dp)
      .padding(top = 4.dp, bottom = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = colors.textMuted,
        )
        Text(
          text = stringResource(R.string.currency_picker_subtitle, CurrencyCatalog.all.size),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textSubtle,
        )
      }
      Text(
        text = stringResource(R.string.common_done),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.textMuted,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(role = Role.Button, onClick = onDismiss)
          .padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = colors.inputBg,
      border = BorderStroke(1.dp, colors.inputBorder),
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
          tint = colors.textMuted,
          modifier = Modifier.size(16.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
          if (searchQuery.isEmpty()) {
            Text(
              text = stringResource(R.string.currency_picker_search_placeholder),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textSubtle,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(accentPrimary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (searchQuery.isNotEmpty()) {
          Icon(
            painter = painterResource(R.drawable.ic_v2_x),
            contentDescription = stringResource(R.string.currency_picker_clear_search),
            tint = colors.textMuted,
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .clickable(role = Role.Button) { searchQuery = "" }
              .padding(3.dp),
          )
        }
      }
    }

    if (searchQuery.isBlank()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        popular.forEach { option ->
          val isSelected = option.code == normalizedSelected
          Surface(
            onClick = { onSelect(option.code) },
            shape = RoundedCornerShape(50),
            color = if (isSelected) accentSoft else colors.surfaceSoft,
            border = BorderStroke(
              width = 1.dp,
              color = if (isSelected) accentBorder else colors.surfaceBorder,
            ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = option.code,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) accentText else colors.textPrimary,
              )
              Text(
                text = option.symbol,
                style = MaterialTheme.typography.labelMedium,
                color = (if (isSelected) accentText else colors.textMuted).copy(alpha = 0.8f),
              )
            }
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 180.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(R.string.currency_picker_empty, searchQuery.trim()),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 340.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(
          items = filtered,
          key = { it.code },
        ) { option ->
          CurrencyOptionRow(
            option = option,
            selected = option.code == normalizedSelected,
            accentSoft = accentSoft,
            accentText = accentText,
            accentBorder = accentBorder,
            accentPrimary = accentPrimary,
            accentGradient = accentGradient,
            onClick = { onSelect(option.code) },
          )
        }
      }
    }
  }
}

@Composable
private fun CurrencyOptionRow(
  option: CurrencyOption,
  selected: Boolean,
  accentSoft: Color,
  accentText: Color,
  accentBorder: Color,
  accentPrimary: Color,
  accentGradient: androidx.compose.ui.graphics.Brush,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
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
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(12.dp))
          .then(
            if (selected) {
              Modifier.background(brush = accentGradient)
            } else {
              Modifier
                .background(colors.card)
                .border(1.dp, colors.surfaceBorder, RoundedCornerShape(12.dp))
            },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = option.symbol,
          style = MaterialTheme.typography.labelLarge.tabular(),
          fontWeight = FontWeight.Bold,
          color = if (selected) Color.White else colors.textPrimary,
          maxLines = 1,
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = option.code,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) accentText else colors.textPrimary,
          )
          Text(
            text = option.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = option.country,
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (selected) {
        Box(
          modifier = Modifier
            .size(22.dp)
            .background(color = accentPrimary, shape = CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_v2_check),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun CoShareCurrencyPickerSheetPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.card) {
      CoShareCurrencyPickerSheetContent(
        title = "Project Currency",
        selectedCode = "BDT",
        onSelect = {},
        onDismiss = {},
        useProjectAccent = true,
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun CoShareCurrencyPickerBrandPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.card) {
      CoShareCurrencyPickerSheetContent(
        title = "Default Currency",
        selectedCode = "USD",
        onSelect = {},
        onDismiss = {},
        useProjectAccent = false,
      )
    }
  }
}
