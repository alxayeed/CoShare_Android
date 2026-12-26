package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import java.math.BigDecimal

enum class MoneyTone {
  DEFAULT,
  POSITIVE,
  NEGATIVE,
  WARNING,
  PROJECT_ACCENT,
  VOIDED,
  ON_HERO,
}

@Composable
fun MoneyText(
  amount: BigDecimal,
  currencyCode: String,
  modifier: Modifier = Modifier,
  includeSign: Boolean = false,
  tone: MoneyTone = MoneyTone.DEFAULT,
  style: TextStyle = MaterialTheme.typography.titleSmall,
  maxLines: Int = 1,
) {
  val colors = CoShareTheme.colors
  val resolvedColor = when (tone) {
    MoneyTone.DEFAULT -> colors.textPrimary
    MoneyTone.POSITIVE -> colors.positive
    MoneyTone.NEGATIVE -> colors.negative
    MoneyTone.WARNING -> colors.warning
    MoneyTone.PROJECT_ACCENT -> colors.project.primaryText
    MoneyTone.VOIDED -> colors.voided
    MoneyTone.ON_HERO -> Color.White
  }

  Text(
    text = MoneyFormatter.format(amount = amount, currency = currencyCode, includeSign = includeSign),
    modifier = modifier,
    color = resolvedColor,
    style = style.tabular().copy(
      // Avoid negative tracking on mixed-script currency glyphs (e.g. ৳), which triggers
      // premature ellipsis in Compose Text when wrapped to content width.
      letterSpacing = if (style.letterSpacing.value < 0f) 0.em else style.letterSpacing,
      textDecoration = if (tone == MoneyTone.VOIDED) TextDecoration.LineThrough else TextDecoration.None,
    ),
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
  )
}

@PreviewLightDark
@Composable
private fun MoneyTextPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.canvas) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MoneyText(
          amount = BigDecimal("48500"),
          currencyCode = "BDT",
          style = CoShareTextStyles.displayAmount,
        )
        MoneyText(
          amount = BigDecimal("12000"),
          currencyCode = "BDT",
          includeSign = true,
          tone = MoneyTone.POSITIVE,
        )
        MoneyText(
          amount = BigDecimal("-1200"),
          currencyCode = "BDT",
          includeSign = true,
          tone = MoneyTone.NEGATIVE,
        )
        MoneyText(
          amount = BigDecimal("-800"),
          currencyCode = "BDT",
          includeSign = true,
          tone = MoneyTone.VOIDED,
        )
      }
    }
  }
}
