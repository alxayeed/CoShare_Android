package com.raindropstudio.coshare.core.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun rememberShimmerBrush(): Brush {
  val colors = CoShareTheme.colors
  val base = colors.surfaceSoft
  val highlight = if (colors.isDark) colors.cardBorder.copy(alpha = 0.25f) else colors.card
  val transition = rememberInfiniteTransition(label = "shimmer")
  val offset by transition.animateFloat(
    initialValue = -250f,
    targetValue = 950f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "shimmer_offset",
  )
  return Brush.linearGradient(
    colors = listOf(base, highlight, base),
    start = Offset(offset, 0f),
    end = Offset(offset + 260f, 180f),
  )
}

@Composable
fun ShimmerBox(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(12.dp),
) {
  Box(
    modifier = modifier
      .clip(shape)
      .background(rememberShimmerBrush()),
  )
}

@PreviewLightDark
@Composable
private fun ShimmerBoxPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      Column(modifier = Modifier.padding(16.dp)) {
        ShimmerBox(
          modifier = Modifier
            .fillMaxWidth()
            .height(20.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        ShimmerBox(
          modifier = Modifier
            .fillMaxWidth(0.65f)
            .height(14.dp),
        )
      }
    }
  }
}
