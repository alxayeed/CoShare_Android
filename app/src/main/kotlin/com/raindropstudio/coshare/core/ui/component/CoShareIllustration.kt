package com.raindropstudio.coshare.core.ui.component

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.BrandAccentLight
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.CurrencyCatalog
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Animated vector illustrations extracted 1:1 from `docs/mockups/coshare_v2_empty_states_mockup.html`,
 * plus matching Tier 2 scenes for the Chat Media Hub.
 *
 * Rendered natively via Compose [Canvas] using exact SVG coordinates and bezier paths so every graphic:
 * - Adapts seamlessly to Light mode, Soft Obsidian Dark mode, and all 10 per-project accent hexes.
 * - Preserves its exact `viewBox` aspect ratio across Compact/Medium/Expanded widths.
 * - Shows the active currency symbol on coins.
 * - Runs smooth GPU-friendly micro-animations with reduced-motion fallback.
 */
enum class CoShareIllustrationKind(
  val viewBoxWidth: Float,
  val viewBoxHeight: Float,
) {
  HOME(220f, 165f),
  RECEIPTS_FIRST(220f, 160f),
  RECEIPTS_FILTER(220f, 160f),
  COLLECTIONS(220f, 160f),
  PARTNERS(220f, 160f),
  INBOX_NONE(220f, 160f),
  INBOX_CAUGHT_UP(220f, 160f),
  CHAT(220f, 160f),
  ACTIVITY(220f, 160f),
  WELCOME(240f, 160f),
  MEDIA_PHOTOS(220f, 160f),
  MEDIA_DOCS(220f, 160f),
  MEDIA_LINKS(220f, 160f),
  MEDIA_BOOKMARKS(220f, 160f);

  val aspectRatio: Float get() = viewBoxWidth / viewBoxHeight
}

@Immutable
internal data class CoShareIllustrationPalette(
  val primary: Color,
  val primaryDark: Color,
  val primaryLight: Color,
  val ink: Color,
  val muted: Color,
  val card: Color,
  val skin1: Color = Color(0xFFF7C9A9),
  val skin2: Color = Color(0xFFD99B72),
  val hair1: Color = Color(0xFF1E293B),
  val hair2: Color = Color(0xFF432818),
  val coinFill: Color = Color(0xFFFBBF24),
  val coinStroke: Color = Color(0xFFD97706),
  val coinText: Color = Color(0xFF78350F),
  val pencilLight: Color = Color(0xFFFDE68A),
  val emerald: Color = Color(0xFF10B981),
  val blush: Color = Color(0xFFFB7185),
  val amber: Color = Color(0xFFF59E0B),
  val steam: Color = Color(0xFF94A3B8),
  val white: Color = Color.White,
)

@Composable
internal fun rememberIllustrationPalette(useProjectAccent: Boolean): CoShareIllustrationPalette {
  val colors = CoShareTheme.colors
  val isDark = colors.isDark
  val primary = if (useProjectAccent) colors.project.primary else colors.brandPrimary
  val primaryDark = if (useProjectAccent) colors.project.gradientStart else Color(0xFF065F73)
  val primaryLight = if (useProjectAccent) {
    if (colors.project.hex.equals("#0891B2", ignoreCase = true)) {
      BrandAccentLight
    } else {
      colors.project.gradientEnd
    }
  } else {
    BrandAccentLight
  }
  val ink = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
  val muted = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
  val card = if (isDark) Color(0xFF1E2538) else Color(0xFFFFFFFF)
  return remember(primary, primaryDark, primaryLight, ink, muted, card) {
    CoShareIllustrationPalette(
      primary = primary,
      primaryDark = primaryDark,
      primaryLight = primaryLight,
      ink = ink,
      muted = muted,
      card = card,
    )
  }
}

@Immutable
internal data class IllustrationMotion(
  val floatY: Float = 0f,
  val floatSlowY: Float = 0f,
  val floatSlowRot: Float = 0f,
  val bobY: Float = 0f,
  val bobDelayedY: Float = 0f,
  val waveRot: Float = 0f,
  val blinkScaleY: Float = 1f,
  val slipY: Float = 0f,
  val scanX: Float = 0f,
  val scanY: Float = 0f,
  val scanRot: Float = 0f,
  val pulseScale: Float = 1f,
  val pulseAlpha: Float = 0.95f,
  val penX: Float = 0f,
  val penY: Float = 0f,
  val penRot: Float = -4f,
  val steamY: Float = 0f,
  val steamAlpha: Float = 0.65f,
  val steamDelayedY: Float = -3f,
  val steamDelayedAlpha: Float = 0.45f,
  val coinDropY: Float = 0f,
  val coinDropAlpha: Float = 1f,
  val sparkleScale: Float = 1f,
  val sparkleAlpha: Float = 0.85f,
  val sparkleDelayedScale: Float = 0.9f,
  val sparkleDelayedAlpha: Float = 0.6f,
)

private val CssEaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

@Composable
internal fun rememberIllustrationMotion(): IllustrationMotion {
  val isInspection = LocalInspectionMode.current
  val animatorsEnabled = remember(isInspection) {
    when {
      isInspection -> false
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> ValueAnimator.areAnimatorsEnabled()
      else -> true
    }
  }
  if (!animatorsEnabled) {
    return remember { IllustrationMotion() }
  }

  val transition = rememberInfiniteTransition(label = "coshare_illustration")

  val floatY by transition.animateFloat(
    initialValue = 0f,
    targetValue = -6f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 3100
        0f at 0 using CssEaseInOut
        (-6f) at 1550 using CssEaseInOut
        0f at 3100
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "floatY",
  )

  val floatSlowProgress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 3600
        0f at 0 using CssEaseInOut
        1f at 1800 using CssEaseInOut
        0f at 3600
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "floatSlow",
  )
  val floatSlowY = -5f * floatSlowProgress
  val floatSlowRot = 3f * floatSlowProgress

  val bobY by transition.animateFloat(
    initialValue = 0f,
    targetValue = -3f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2800
        0f at 0 using CssEaseInOut
        (-3f) at 1400 using CssEaseInOut
        0f at 2800
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "bobY",
  )

  val bobDelayedY by transition.animateFloat(
    initialValue = -1.5f,
    targetValue = -1.5f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2800
        -1.5f at 0 using CssEaseInOut
        0f at 500 using CssEaseInOut
        -3f at 1900 using CssEaseInOut
        -1.5f at 2800
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "bobDelayedY",
  )

  val waveRot by transition.animateFloat(
    initialValue = 0f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2400
        0f at 0 using CssEaseInOut
        -16f at 600 using CssEaseInOut
        10f at 1320 using CssEaseInOut
        -6f at 1920 using CssEaseInOut
        0f at 2400
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "waveRot",
  )

  val blinkScaleY by transition.animateFloat(
    initialValue = 1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 4200
        1f at 0
        1f at 1848 using LinearEasing
        0.12f at 1932 using LinearEasing
        1f at 2016
        1f at 4200
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "blinkScaleY",
  )

  val slipY by transition.animateFloat(
    initialValue = 0f,
    targetValue = 7f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2800
        0f at 0 using CssEaseInOut
        7f at 1400 using CssEaseInOut
        0f at 2800
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "slipY",
  )

  val scanPhase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 4200
        0f at 0 using CssEaseInOut
        0.33f at 1386 using CssEaseInOut
        0.66f at 2772 using CssEaseInOut
        1f at 4200
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "scanPhase",
  )
  val (scanX, scanY, scanRot) = remember(scanPhase) {
    when {
      scanPhase < 0.33f -> {
        val t = scanPhase / 0.33f
        Triple(10f * t, -4f * t, 6f * t)
      }
      scanPhase < 0.66f -> {
        val t = (scanPhase - 0.33f) / 0.33f
        Triple(10f + (-18f) * t, -4f + 6f * t, 6f + (-11f) * t)
      }
      else -> {
        val t = (scanPhase - 0.66f) / 0.34f
        Triple(-8f + 8f * t, 2f + (-2f) * t, -5f + 5f * t)
      }
    }
  }

  val pulseProgress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2400
        0f at 0 using CssEaseInOut
        1f at 1200 using CssEaseInOut
        0f at 2400
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulse",
  )
  val pulseScale = 1f + 0.12f * pulseProgress
  val pulseAlpha = 0.9f + 0.1f * pulseProgress

  val penPhase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2800
        0f at 0 using CssEaseInOut
        0.25f at 700 using CssEaseInOut
        0.5f at 1400 using CssEaseInOut
        0.75f at 2100 using CssEaseInOut
        1f at 2800
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "penPhase",
  )
  val (penX, penY, penRot) = remember(penPhase) {
    when {
      penPhase < 0.25f -> {
        val t = penPhase / 0.25f
        Triple(5f * t, -2f * t, -4f + 6f * t)
      }
      penPhase < 0.5f -> {
        val t = (penPhase - 0.25f) / 0.25f
        Triple(5f + 4f * t, -2f + 3f * t, 2f - 4f * t)
      }
      penPhase < 0.75f -> {
        val t = (penPhase - 0.5f) / 0.25f
        Triple(9f - 5f * t, 1f + 2f * t, -2f + 6f * t)
      }
      else -> {
        val t = (penPhase - 0.75f) / 0.25f
        Triple(4f - 4f * t, 3f - 3f * t, 4f - 8f * t)
      }
    }
  }

  val steamPhase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2400
        0f at 0 using CssEaseInOut
        1f at 2400
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "steam",
  )
  val steamDelayedPhase = (steamPhase + 0.333f) % 1f
  val steamY = 4f - 14f * steamPhase
  val steamAlpha = if (steamPhase < 0.4f) (steamPhase / 0.4f) * 0.7f else ((1f - steamPhase) / 0.6f) * 0.7f
  val steamDelayedY = 4f - 14f * steamDelayedPhase
  val steamDelayedAlpha =
    if (steamDelayedPhase < 0.4f) (steamDelayedPhase / 0.4f) * 0.7f else ((1f - steamDelayedPhase) / 0.6f) * 0.7f

  val coinPhase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2600
        0f at 0 using CssEaseInOut
        1f at 2600
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "coinDrop",
  )
  val (coinDropY, coinDropAlpha) = when {
    coinPhase < 0.35f -> {
      val t = coinPhase / 0.35f
      (-14f + 14f * t) to t
    }
    coinPhase < 0.75f -> {
      val t = (coinPhase - 0.35f) / 0.4f
      (10f * t) to 1f
    }
    else -> {
      val t = (coinPhase - 0.75f) / 0.25f
      (10f + 4f * t) to (1f - t)
    }
  }

  val sparklePhase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 2200
        0f at 0 using CssEaseInOut
        1f at 1100 using CssEaseInOut
        0f at 2200
      },
      repeatMode = RepeatMode.Restart,
    ),
    label = "sparkle",
  )
  val sparkleDelayedPhase = 1f - sparklePhase

  return IllustrationMotion(
    floatY = floatY,
    floatSlowY = floatSlowY,
    floatSlowRot = floatSlowRot,
    bobY = bobY,
    bobDelayedY = bobDelayedY,
    waveRot = waveRot,
    blinkScaleY = blinkScaleY,
    slipY = slipY,
    scanX = scanX,
    scanY = scanY,
    scanRot = scanRot,
    pulseScale = pulseScale,
    pulseAlpha = pulseAlpha,
    penX = penX,
    penY = penY,
    penRot = penRot,
    steamY = steamY,
    steamAlpha = steamAlpha.coerceIn(0f, 1f),
    steamDelayedY = steamDelayedY,
    steamDelayedAlpha = steamDelayedAlpha.coerceIn(0f, 1f),
    coinDropY = coinDropY,
    coinDropAlpha = coinDropAlpha.coerceIn(0f, 1f),
    sparkleScale = 0.8f + 0.4f * sparklePhase,
    sparkleAlpha = 0.45f + 0.55f * sparklePhase,
    sparkleDelayedScale = 0.8f + 0.4f * sparkleDelayedPhase,
    sparkleDelayedAlpha = 0.45f + 0.55f * sparkleDelayedPhase,
  )
}

/**
 * Renders a themed, animated CoShare vector illustration preserving the mockup's exact `viewBox`.
 *
 * @param kind The illustration to draw.
 * @param currencyCode Active ISO currency code used for coin symbols (e.g. `"BDT"`, `"USD"`).
 * @param useProjectAccent When true, binds accent colors to the nested project accent theme.
 * @param maxWidth Upper bound width; shrinks automatically inside narrower containers.
 * @param onPoke Optional tap callback triggering the playful spring bounce.
 */
@Composable
fun CoShareIllustration(
  kind: CoShareIllustrationKind,
  modifier: Modifier = Modifier,
  currencyCode: String = CurrencyCatalog.DEFAULT_CODE,
  useProjectAccent: Boolean = false,
  maxWidth: Dp = 204.dp,
  onPoke: (() -> Unit)? = null,
) {
  val palette = rememberIllustrationPalette(useProjectAccent = useProjectAccent)
  val motion = rememberIllustrationMotion()
  val textMeasurer = rememberTextMeasurer()
  val currencySymbol = remember(currencyCode) {
    MoneyFormatter.currencySymbol(currencyCode).ifBlank { "৳" }
  }

  var pokeTrigger by remember { mutableIntStateOf(0) }
  var isPopping by remember { mutableIntStateOf(0) }

  LaunchedEffect(pokeTrigger) {
    if (pokeTrigger > 0) {
      isPopping = 1
      delay(160.milliseconds)
      isPopping = 0
    }
  }

  val pokeScale by animateFloatAsState(
    targetValue = if (isPopping == 1) 0.93f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "pokeScale",
  )
  val pokeRotation by animateFloatAsState(
    targetValue = if (isPopping == 1) -2f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "pokeRotation",
  )

  BoxWithConstraints(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    val targetWidth = minOf(maxWidth, this.maxWidth)
    val artModifier = Modifier
      .width(targetWidth)
      .aspectRatio(kind.aspectRatio)
      .graphicsLayer {
        scaleX = pokeScale
        scaleY = pokeScale
        rotationZ = pokeRotation
        clip = false
      }
      .pointerInput(onPoke) {
        detectTapGestures {
          pokeTrigger += 1
          onPoke?.invoke()
        }
      }
      .clearAndSetSemantics {}

    Box(modifier = artModifier) {
      Canvas(modifier = Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val sx = size.width / kind.viewBoxWidth
        val sy = size.height / kind.viewBoxHeight
        val s = minOf(sx, sy)
        val offsetX = (size.width - kind.viewBoxWidth * s) / 2f
        val offsetY = (size.height - kind.viewBoxHeight * s) / 2f

        withTransform({
          translate(left = offsetX, top = offsetY)
          scale(scaleX = s, scaleY = s, pivot = androidx.compose.ui.geometry.Offset.Zero)
        }) {
          drawCoShareIllustration(
            kind = kind,
            palette = palette,
            motion = motion,
            textMeasurer = textMeasurer,
            currencySymbol = currencySymbol,
          )
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun CoShareIllustrationCatalogPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.canvas) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "CoShare Illustrations (All 14)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = CoShareTheme.colors.textPrimary,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CoShareIllustrationKind.entries.forEach { kind ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = CoShareTheme.colors.card,
              modifier = Modifier.width(168.dp),
            ) {
              Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                CoShareIllustration(
                  kind = kind,
                  currencyCode = "BDT",
                  useProjectAccent = true,
                  maxWidth = 152.dp,
                )
                Text(
                  text = kind.name,
                  style = MaterialTheme.typography.labelSmall,
                  color = CoShareTheme.colors.textMuted,
                )
              }
            }
          }
        }
      }
    }
  }
}
