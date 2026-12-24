package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.JetBrainsMono

/**
 * Thermal POS receipt paper with sawtooth top/bottom edges matching the V2 mockup.
 */
@Composable
fun PosReceiptSurface(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(modifier = modifier.fillMaxWidth()) {
    SawtoothEdge(
      paperColor = colors.paper,
      borderColor = colors.paperBorder,
      pointingUp = true,
    )
    val borderColor = colors.paperBorder
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(colors.paper)
        .drawBehind {
          val strokeWidth = 1.dp.toPx()
          drawLine(
            color = borderColor,
            start = Offset(strokeWidth / 2f, 0f),
            end = Offset(strokeWidth / 2f, size.height),
            strokeWidth = strokeWidth,
          )
          drawLine(
            color = borderColor,
            start = Offset(size.width - strokeWidth / 2f, 0f),
            end = Offset(size.width - strokeWidth / 2f, size.height),
            strokeWidth = strokeWidth,
          )
        }
        .padding(horizontal = 14.dp, vertical = 10.dp),
      content = content,
    )
    SawtoothEdge(
      paperColor = colors.paper,
      borderColor = colors.paperBorder,
      pointingUp = false,
    )
  }
}

@Composable
private fun SawtoothEdge(
  paperColor: Color,
  borderColor: Color,
  pointingUp: Boolean,
  modifier: Modifier = Modifier,
) {
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(8.dp),
  ) {
    val toothWidth = 12.dp.toPx()
    val h = size.height
    val count = kotlin.math.ceil(size.width / toothWidth).toInt().coerceAtLeast(1)
    val fillPath = Path()
    val strokePath = Path()

    if (pointingUp) {
      fillPath.moveTo(0f, h)
      strokePath.moveTo(0f, h)
      for (i in 0 until count) {
        val x0 = i * toothWidth
        val mid = x0 + toothWidth / 2f
        val x1 = x0 + toothWidth
        fillPath.lineTo(mid, 1.dp.toPx())
        fillPath.lineTo(x1, h)
        strokePath.lineTo(mid, 1.dp.toPx())
        strokePath.lineTo(x1, h)
      }
      fillPath.close()
    } else {
      fillPath.moveTo(0f, 0f)
      strokePath.moveTo(0f, 0f)
      for (i in 0 until count) {
        val x0 = i * toothWidth
        val mid = x0 + toothWidth / 2f
        val x1 = x0 + toothWidth
        fillPath.lineTo(mid, h - 1.dp.toPx())
        fillPath.lineTo(x1, 0f)
        strokePath.lineTo(mid, h - 1.dp.toPx())
        strokePath.lineTo(x1, 0f)
      }
      fillPath.close()
    }

    drawPath(path = fillPath, color = paperColor)
    drawPath(
      path = strokePath,
      color = borderColor,
      style = Stroke(width = 1.dp.toPx()),
    )
  }
}

@Composable
fun PosDashedRule(modifier: Modifier = Modifier) {
  val ruleColor = CoShareTheme.colors.paperRule
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp)
      .height(1.dp),
  ) {
    drawLine(
      color = ruleColor,
      start = Offset(0f, 0f),
      end = Offset(size.width, 0f),
      strokeWidth = 1.dp.toPx(),
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f),
    )
  }
}

@Composable
fun PosDottedDivider(modifier: Modifier = Modifier) {
  val dotColor = CoShareTheme.colors.paperDot
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(1.dp),
  ) {
    drawLine(
      color = dotColor,
      start = Offset(0f, 0f),
      end = Offset(size.width, 0f),
      strokeWidth = 1.dp.toPx(),
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 3.dp.toPx()), 0f),
    )
  }
}

@Composable
fun PosKeyValueRow(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  valueColor: Color? = null,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = CoShareTextStyles.monoCode.copy(
        fontFamily = JetBrainsMono,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
      ),
      color = colors.paperMuted,
      maxLines = 1,
    )
    Text(
      text = value,
      style = CoShareTextStyles.monoCode.copy(
        fontFamily = JetBrainsMono,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
      ),
      color = valueColor ?: colors.paperText,
      textAlign = androidx.compose.ui.text.style.TextAlign.End,
      maxLines = 3,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
fun PosBarcode(
  seed: String,
  modifier: Modifier = Modifier,
) {
  val barColor = CoShareTheme.colors.paperText.copy(alpha = 0.78f)
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(34.dp),
  ) {
    val hash = seed.hashCode()
    val count = 46
    val slot = size.width / count.toFloat()
    var x = 0f
    for (i in 0 until count) {
      val bit = ((hash ushr (i % 31)) + i * 7) and 3
      val widthFactor = when (bit) {
        0 -> 0.25f
        1 -> 0.55f
        2 -> 0.35f
        else -> 0.72f
      }
      if (i % 5 != 2) {
        drawRect(
          color = barColor,
          topLeft = Offset(x, 0f),
          size = Size((slot * widthFactor).coerceAtLeast(1.dp.toPx()), size.height),
        )
      }
      x += slot
    }
  }
}

@PreviewLightDark
@Composable
private fun PosReceiptSurfacePreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.canvas) {
      PosReceiptSurface(modifier = Modifier.padding(16.dp)) {
        Text(
          text = "BOGRA AGRO BATCH 01",
          style = CoShareTextStyles.monoCode.copy(fontWeight = FontWeight.Bold),
          color = CoShareTheme.colors.paperText,
        )
        PosDashedRule()
        PosKeyValueRow(label = "MEMO", value = "#CSH-0042")
        PosKeyValueRow(label = "AMOUNT", value = "৳ 4,500", valueColor = CoShareTheme.colors.negative)
        PosDashedRule()
        PosBarcode(seed = "CSH-0042")
      }
    }
  }
}
