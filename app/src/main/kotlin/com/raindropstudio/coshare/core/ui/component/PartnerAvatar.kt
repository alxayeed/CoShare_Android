package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.PresetProjectColors

@Composable
fun PartnerAvatar(
  name: String,
  modifier: Modifier = Modifier,
  avatarUrl: String? = null,
  size: Dp = 36.dp,
  backgroundBrush: Brush? = null,
  backgroundColor: Color? = null,
  singleInitial: Boolean = true,
) {
  val fallbackBrush = backgroundBrush
    ?: backgroundColor?.let { SolidColor(it) }
    ?: SolidColor(avatarColorForName(name))
  val fontSize = when {
    size >= 56.dp -> 20.sp
    size >= 42.dp -> 16.sp
    size >= 30.dp -> 12.sp
    size >= 24.dp -> 10.5.sp
    else -> 9.5.sp
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(fallbackBrush),
    contentAlignment = Alignment.Center,
  ) {
    if (!avatarUrl.isNullOrBlank()) {
      AsyncImage(
        model = avatarUrl,
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Text(
        text = if (singleInitial) singleInitialForName(name) else initialsForName(name),
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = fontSize,
          lineHeight = fontSize,
          fontWeight = FontWeight.ExtraBold,
        ),
        color = Color.White,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

fun singleInitialForName(name: String): String {
  return name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}

fun initialsForName(name: String): String {
  val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
  return when {
    parts.isEmpty() -> "?"
    parts.size == 1 -> parts[0].take(2).uppercase()
    else -> "${parts[0].first()}${parts[1].first()}".uppercase()
  }
}

private val VibrantAvatarColors: List<Color> = PresetProjectColors
  .filter { it.id != "slate" }
  .map { it.color }

fun avatarColorForName(name: String): Color {
  val palette = VibrantAvatarColors
  val index = (name.hashCode() and 0x7FFFFFFF) % palette.size
  return palette[index]
}

/**
 * Picks vibrant avatar colors for a sequence of members while ensuring adjacent members
 * never share the same color (and avoiding duplicates while unused hues remain).
 */
fun distinctAvatarColors(names: List<String>): List<Color> {
  if (names.isEmpty()) return emptyList()
  val palette = VibrantAvatarColors
  val result = ArrayList<Color>(names.size)
  for (name in names) {
    val startIdx = (name.hashCode() and 0x7FFFFFFF) % palette.size
    val prev = result.lastOrNull()
    val chosen = (0 until palette.size)
      .asSequence()
      .map { offset -> palette[(startIdx + offset) % palette.size] }
      .firstOrNull { candidate -> candidate != prev && candidate !in result }
      ?: (0 until palette.size)
        .asSequence()
        .map { offset -> palette[(startIdx + offset) % palette.size] }
        .first { it != prev }
    result += chosen
  }
  return result
}

@PreviewLightDark
@Composable
private fun PartnerAvatarPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      Row(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PartnerAvatar(
          name = "Tanvir Rahman",
          size = 44.dp,
          backgroundBrush = CoShareTheme.colors.brandGradient,
        )
        PartnerAvatar(name = "Rahim Uddin", size = 36.dp)
        PartnerAvatar(name = "Karim Mia", size = 32.dp)
      }
    }
  }
}
