package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.LightTextPrimary

@Composable
fun ProjectCoverArtwork(
  modifier: Modifier = Modifier,
  photoModel: Any? = null,
  contentDescription: String? = null,
) {
  val scheme = CoShareTheme.colors.project
  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val width = size.width
      val height = size.height

      drawRect(
        brush = Brush.linearGradient(
          colors = listOf(
            scheme.primary.copy(alpha = 0.95f),
            LightTextPrimary.copy(alpha = 0.90f),
          ),
          start = Offset.Zero,
          end = Offset(width, height),
        ),
      )

      drawCircle(
        color = Color.White.copy(alpha = 0.08f),
        radius = (46f / 120f) * height,
        center = Offset((310f / 360f) * width, (24f / 120f) * height),
      )

      val wave1 = Path().apply {
        moveTo(0f, (92f / 120f) * height)
        quadraticTo(
          (95f / 360f) * width,
          (54f / 120f) * height,
          (185f / 360f) * width,
          (84f / 120f) * height,
        )
        quadraticTo(
          (275f / 360f) * width,
          (114f / 120f) * height,
          width,
          (68f / 120f) * height,
        )
        lineTo(width, height)
        lineTo(0f, height)
        close()
      }
      drawPath(path = wave1, color = Color.White.copy(alpha = 0.10f))

      val wave2 = Path().apply {
        moveTo(0f, (106f / 120f) * height)
        quadraticTo(
          (115f / 360f) * width,
          (78f / 120f) * height,
          (235f / 360f) * width,
          (98f / 120f) * height,
        )
        quadraticTo(
          (305f / 360f) * width,
          (112f / 120f) * height,
          width,
          (88f / 120f) * height,
        )
        lineTo(width, height)
        lineTo(0f, height)
        close()
      }
      drawPath(path = wave2, color = Color.White.copy(alpha = 0.16f))
    }

    if (photoModel != null) {
      AsyncImage(
        model = photoModel,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun ProjectCoverArtworkPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    ProjectCoverArtwork(
      modifier = Modifier
        .fillMaxWidth()
        .height(112.dp),
    )
  }
}
