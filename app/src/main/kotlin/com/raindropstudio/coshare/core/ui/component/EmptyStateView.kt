package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveButtonPair
import com.raindropstudio.coshare.core.ui.adaptive.LocalWindowSizeClass
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.CurrencyCatalog

enum class EmptyStateVariant {
  DEFAULT,
  HERO,
  COMPACT,
}

data class EmptyStateChip(
  val label: String,
  val onClick: () -> Unit,
)

@Composable
fun EmptyStateView(
  title: String,
  message: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  secondaryActionLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null,
  chips: List<EmptyStateChip> = emptyList(),
  variant: EmptyStateVariant = EmptyStateVariant.DEFAULT,
  illustration: CoShareIllustrationKind? = null,
  currencyCode: String = CurrencyCatalog.DEFAULT_CODE,
  useProjectAccent: Boolean = false,
  icon: (@Composable () -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  val isShortViewport = LocalWindowSizeClass.current.heightSizeClass == WindowHeightSizeClass.Compact
  val accentSoft = if (useProjectAccent) colors.project.primarySoft else colors.brandSoft
  val accentText = if (useProjectAccent) colors.project.primaryText else colors.brandPrimary
  val accentBorder = if (useProjectAccent) colors.project.primaryBorder else colors.brandBannerBorder

  val horizontalPadding = when (variant) {
    EmptyStateVariant.COMPACT -> 12.dp
    else -> 16.dp
  }
  val topPadding = when {
    isShortViewport -> 12.dp
    variant == EmptyStateVariant.HERO -> 24.dp
    variant == EmptyStateVariant.COMPACT -> 12.dp
    else -> 20.dp
  }
  val bottomPadding = when {
    isShortViewport -> 12.dp
    variant == EmptyStateVariant.HERO -> 20.dp
    variant == EmptyStateVariant.COMPACT -> 12.dp
    else -> 20.dp
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 520.dp)
      .then(
        if (variant == EmptyStateVariant.HERO) {
          Modifier.drawBehind {
            val glowRadius = minOf(size.width * 0.44f, 180.dp.toPx()).coerceAtLeast(1f)
            val glowCenter = Offset(size.width / 2f, minOf(size.height * 0.28f, 112.dp.toPx()))
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(accentSoft.copy(alpha = accentSoft.alpha * 0.7f), Color.Transparent),
                center = glowCenter,
                radius = glowRadius,
              ),
              radius = glowRadius,
              center = glowCenter,
            )
          }
        } else {
          Modifier
        },
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            start = horizontalPadding,
            end = horizontalPadding,
            top = topPadding,
            bottom = bottomPadding,
          ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        when {
          illustration != null -> {
            BoxWithConstraints(
              modifier = Modifier.fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              val baseMax = when {
                isShortViewport -> 152.dp
                variant == EmptyStateVariant.COMPACT -> 168.dp
                variant == EmptyStateVariant.HERO -> 208.dp
                else -> 196.dp
              }
              val effectiveMax = minOf(baseMax, maxWidth)
              CoShareIllustration(
                kind = illustration,
                currencyCode = currencyCode,
                useProjectAccent = useProjectAccent,
                maxWidth = effectiveMax,
              )
            }
            Spacer(modifier = Modifier.height(if (isShortViewport) 8.dp else 12.dp))
          }
          icon != null -> {
            icon()
            Spacer(modifier = Modifier.height(12.dp))
          }
        }

        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
          ),
          color = colors.textPrimary,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = message,
          style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 12.5.sp,
            lineHeight = 18.5.sp,
          ),
          color = colors.textMuted,
          textAlign = TextAlign.Center,
          modifier = Modifier.widthIn(max = 300.dp),
        )

        if (chips.isNotEmpty()) {
          Spacer(modifier = Modifier.height(14.dp))
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            chips.forEach { chip ->
              Surface(
                shape = CircleShape,
                color = accentSoft,
                border = BorderStroke(1.dp, accentBorder),
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable(role = Role.Button, onClick = chip.onClick),
              ) {
                Text(
                  text = chip.label,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = accentText,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
          }
        }

        val hasPrimary = !actionLabel.isNullOrBlank() && onAction != null
        val hasSecondary = !secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null
        if (hasPrimary && hasSecondary) {
          Spacer(modifier = Modifier.height(16.dp))
          CoShareAdaptiveButtonPair(
            spacing = 8.dp,
            stackThreshold = 292.dp,
            secondaryButton = { btnModifier ->
              CoShareSoftButton(
                text = secondaryActionLabel,
                onClick = onSecondaryAction,
                modifier = btnModifier,
              )
            },
            primaryButton = { btnModifier ->
              CoSharePrimaryButton(
                text = actionLabel,
                onClick = onAction,
                useProjectAccent = useProjectAccent,
                modifier = btnModifier,
              )
            },
          )
        } else if (hasPrimary) {
          Spacer(modifier = Modifier.height(16.dp))
          CoSharePrimaryButton(
            text = actionLabel,
            onClick = onAction,
            useProjectAccent = useProjectAccent,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 320.dp),
          )
        } else if (hasSecondary) {
          Spacer(modifier = Modifier.height(16.dp))
          CoShareSoftButton(
            text = secondaryActionLabel,
            onClick = onSecondaryAction,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 320.dp),
          )
        }
      }
    }
}

@PreviewLightDark
@Composable
private fun EmptyStateViewPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      EmptyStateView(
        title = "No ventures yet",
        message = "Create a new venture with your partners or join one using an invite code.",
        actionLabel = "Create Venture",
        onAction = {},
        secondaryActionLabel = "Join via Code",
        onSecondaryAction = {},
        variant = EmptyStateVariant.HERO,
        illustration = CoShareIllustrationKind.HOME,
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}
