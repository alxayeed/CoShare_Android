package com.raindropstudio.coshare.feature.auth

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.PresetProjectColors
import com.raindropstudio.coshare.core.ui.theme.buildProjectColorScheme
import com.raindropstudio.coshare.core.ui.theme.tabular

@Composable
internal fun FannedVaultCardsHero(modifier: Modifier = Modifier) {
  val colors = CoShareTheme.colors
  val cyanScheme = buildProjectColorScheme(PresetProjectColors[0].hex, colors.isDark)
  val transition = rememberInfiniteTransition(label = "vault_float")
  val frontFloat by transition.animateFloat(
    initialValue = -4f,
    targetValue = 4f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2800),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "front_float",
  )
  val backFloat by transition.animateFloat(
    initialValue = 3f,
    targetValue = -3f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3400),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "back_float",
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(224.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size(196.dp)
        .background(
          brush = Brush.radialGradient(
            colors = listOf(
              colors.brandPrimary.copy(alpha = 0.28f),
              Color.Transparent,
            ),
          ),
          shape = CircleShape,
        ),
    )

    // Back-left partner round card
    Surface(
      modifier = Modifier
        .size(width = 208.dp, height = 126.dp)
        .offset { IntOffset((-14).dp.roundToPx(), ((-16f + backFloat).dp).roundToPx()) }
        .graphicsLayer { rotationZ = -6f },
      shape = RoundedCornerShape(18.dp),
      color = colors.card.copy(alpha = 0.94f),
      border = BorderStroke(1.dp, colors.surfaceBorder),
      shadowElevation = 4.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.auth_art_round_label),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
          Text(
            text = stringResource(R.string.auth_art_partners_count),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
          )
        }
        Text(
          text = stringResource(R.string.auth_art_round_amount),
          style = MaterialTheme.typography.titleSmall.tabular(),
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
        )
      }
    }

    // Back-right project accent card
    Surface(
      modifier = Modifier
        .size(width = 208.dp, height = 126.dp)
        .offset { IntOffset(14.dp.roundToPx(), ((12f - backFloat).dp).roundToPx()) }
        .graphicsLayer { rotationZ = 6f },
      shape = RoundedCornerShape(18.dp),
      color = Color.Transparent,
      shadowElevation = 6.dp,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(brush = cyanScheme.heroGradient)
          .padding(14.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.auth_art_sample_project),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.92f),
            )
            Text(
              text = stringResource(R.string.auth_art_sample_split),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.92f),
            )
          }
          Text(
            text = stringResource(R.string.auth_art_sample_amount),
            style = MaterialTheme.typography.titleSmall.tabular(),
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }
    }

    // Front royal violet vault card
    Surface(
      modifier = Modifier
        .size(width = 228.dp, height = 144.dp)
        .offset { IntOffset(0, frontFloat.dp.roundToPx()) },
      shape = RoundedCornerShape(20.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
      shadowElevation = 14.dp,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(brush = colors.brandGradient)
          .padding(16.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.auth_art_vault_title),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.88f),
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.White.copy(alpha = 0.22f),
            ) {
              Text(
                text = stringResource(R.string.auth_art_vault_live),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }

          Column {
            Text(
              text = stringResource(R.string.auth_art_vault_balance),
              style = CoShareTextStyles.headlineMedium.tabular(),
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.auth_art_vault_caption),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.82f),
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun OrbitalPartnerNetworkHero(modifier: Modifier = Modifier) {
  val colors = CoShareTheme.colors
  val transition = rememberInfiniteTransition(label = "orbit_spin")
  val orbitAngle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 22000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "orbit_angle",
  )

  val cyan = PresetProjectColors[0].color
  val indigo = PresetProjectColors[1].color
  val amber = PresetProjectColors[5].color
  val berry = PresetProjectColors[3].color

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(224.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(colors.brandPrimary.copy(alpha = 0.26f), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.45f,
          ),
          radius = size.minDimension * 0.45f,
          center = center,
        )

        rotate(degrees = orbitAngle, pivot = center) {
          drawCircle(
            color = colors.brandPrimary.copy(alpha = 0.24f),
            radius = size.minDimension * 0.36f,
            center = center,
            style = Stroke(
              width = 1.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
            ),
          )
        }

        drawCircle(
          color = colors.brandPrimary.copy(alpha = 0.28f),
          radius = size.minDimension * 0.245f,
          center = center,
          style = Stroke(width = 1.5.dp.toPx()),
        )
      }

      // Center SYNC hub
      Surface(
        modifier = Modifier.size(62.dp),
        shape = CircleShape,
        color = colors.brandPrimary,
        shadowElevation = 6.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = stringResource(R.string.auth_art_sync_label),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
          )
          Text(
            text = stringResource(R.string.auth_art_sync_pct),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
          )
        }
      }

      // 4 cardinal partner nodes
      OrbitPartnerNode(
        initial = "T",
        color = cyan,
        modifier = Modifier.offset(y = (-80).dp),
      )
      OrbitPartnerNode(
        initial = "R",
        color = indigo,
        modifier = Modifier.offset(x = 80.dp),
      )
      OrbitPartnerNode(
        initial = "K",
        color = amber,
        modifier = Modifier.offset(y = 80.dp),
      )
      OrbitPartnerNode(
        initial = "N",
        color = berry,
        modifier = Modifier.offset(x = (-80).dp),
      )
    }
  }
}

@Composable
private fun OrbitPartnerNode(
  initial: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.size(32.dp),
    shape = CircleShape,
    color = color,
    border = BorderStroke(2.dp, Color.White),
    shadowElevation = 4.dp,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = initial,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }
  }
}

@Composable
internal fun EquityDonutHero(modifier: Modifier = Modifier) {
  val colors = CoShareTheme.colors
  val violet = PresetProjectColors[2].color
  val cyan = PresetProjectColors[0].color
  val indigo = PresetProjectColors[1].color
  val amber = PresetProjectColors[5].color

  val segments = listOf(
    Triple("Tanvir · 28%", 0.28f, violet),
    Triple("Rahim · 26%", 0.26f, cyan),
    Triple("Karim · 24%", 0.24f, indigo),
    Triple("Nabil · 22%", 0.22f, amber),
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(224.dp)
      .padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
  ) {
    Box(
      modifier = Modifier.size(144.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 18.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
          color = colors.surfaceSoft,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth),
        )

        var startAngle = -90f
        val gap = 4f
        segments.forEach { (_, fraction, segColor) ->
          val sweep = (360f * fraction) - gap
          drawArc(
            color = segColor,
            startAngle = startAngle,
            sweepAngle = sweep.coerceAtLeast(1f),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
          )
          startAngle += 360f * fraction
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = stringResource(R.string.auth_art_donut_total),
          style = MaterialTheme.typography.titleSmall.tabular(),
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
        )
        Text(
          text = stringResource(R.string.auth_art_donut_shares),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
        )
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      segments.forEach { (label, _, segColor) ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .background(color = segColor, shape = CircleShape),
          )
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = colors.textPrimary,
          )
        }
      }
    }
  }
}
