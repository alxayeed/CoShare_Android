package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

private const val FORM_SHEET_HEIGHT_FRACTION = 0.9f

/**
 * Bottom sheet for forms with text fields.
 *
 * The sheet keeps a fixed height, so switching between fields (and between keyboards of different
 * heights) never resizes the sheet and never re-triggers its open animation. Only the scrolling
 * area inside shrinks to stay above the keyboard; [footer] stays pinned below it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoShareFormSheet(
  onDismiss: () -> Unit,
  footer: @Composable () -> Unit,
  heightFraction: Float? = FORM_SHEET_HEIGHT_FRACTION,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = CoShareTheme.colors
  val sheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.canvas,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    CoShareInheritFontScale {
      val containerModifier = Modifier
        .fillMaxWidth()
        .let { if (heightFraction != null) it.fillMaxHeight(heightFraction) else it }
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 16.dp)
      Column(modifier = containerModifier) {
        Column(
          modifier = Modifier
            .weight(1f, fill = heightFraction != null)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          content = content,
        )
        Spacer(modifier = Modifier.height(16.dp))
        footer()
      }
    }
  }
}
