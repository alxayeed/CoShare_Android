package com.raindropstudio.coshare.feature.tour

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.feature.home.HomeScreen
import com.raindropstudio.coshare.feature.chat.conversation.ProjectChatScreen
import com.raindropstudio.coshare.feature.project.dashboard.DashboardTab
import com.raindropstudio.coshare.feature.project.dashboard.ProjectDashboardScreen
import com.raindropstudio.coshare.feature.project.details.ProjectDetailsScreen
import kotlin.math.roundToInt

private const val WELCOME = 0

/**
 * The guided tour: the real screens filled with sample data, a dimmed overlay with a cut-out around
 * the control being explained, and a small card with the explanation. Nothing is read or saved.
 */
@Composable
fun TourScreen(
  firstName: String,
  fullName: String,
  onFinish: () -> Unit,
  modifier: Modifier = Modifier,
  currency: String = com.raindropstudio.coshare.domain.model.CurrencyCatalog.DEFAULT_CODE,
) {
  val steps = TourSteps.all
  val doneIndex = steps.size + 1
  var index by rememberSaveable { mutableIntStateOf(WELCOME) }
  val step = steps.getOrNull(index - 1)
  val registries = remember { TourScreen.entries.associateWith { TourRegistry() } }
  val snackbar = remember { SnackbarHostState() }
  val screenToShow = step?.screen ?: TourScreen.HOME

  BackHandler { onFinish() }
  registries.getValue(screenToShow).active = step?.target

  Box(modifier = modifier.fillMaxSize()) {
    if (step != null) {
      Box(modifier = Modifier.fillMaxSize().clearAndSetSemantics {}) {
        CompositionLocalProvider(LocalTourRegistry provides registries.getValue(screenToShow)) {
          when (screenToShow) {
            TourScreen.HOME -> HomeScreen(TourSampleData.home(firstName, fullName, currency), onAction = {})
            TourScreen.FEED -> ProjectDashboardScreen(
              TourSampleData.dashboard(DashboardTab.FEED, currency), onAction = {}, onBackClick = {}, snackbarHostState = snackbar,
            )
            TourScreen.SUMMARY -> ProjectDashboardScreen(
              TourSampleData.dashboard(DashboardTab.SUMMARY, currency), onAction = {}, onBackClick = {}, snackbarHostState = snackbar,
            )
            TourScreen.CHAT -> ProjectChatScreen(TourSampleData.chat(currency), onAction = {}, onBackClick = {})
            TourScreen.DETAILS -> ProjectDetailsScreen(TourSampleData.details(currency), onAction = {})
          }
        }
      }
    } else {
      val colors = CoShareTheme.colors
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(colors.canvas),
      ) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 60.dp, y = (-60).dp)
            .size(260.dp)
            .background(
              brush = Brush.radialGradient(
                colors = listOf(colors.brandPrimary.copy(alpha = 0.22f), Color.Transparent),
              ),
              shape = CircleShape,
            ),
        )
      }
    }

    TourOverlay(
      step = step,
      index = index,
      total = steps.size,
      isWelcome = index == WELCOME,
      isDone = index == doneIndex,
      firstName = firstName,
      registry = registries.getValue(screenToShow),
      onNext = { if (index >= doneIndex) onFinish() else index += 1 },
      onBack = { if (index > 1) index -= 1 },
      onSkip = onFinish,
    )
  }
}

@Composable
private fun TourOverlay(
  step: TourStep?,
  index: Int,
  total: Int,
  isWelcome: Boolean,
  isDone: Boolean,
  firstName: String,
  registry: TourRegistry,
  onNext: () -> Unit,
  onBack: () -> Unit,
  onSkip: () -> Unit,
) {
  val density = LocalDensity.current
  var origin by remember { mutableStateOf(Offset.Zero) }
  var size by remember { mutableStateOf(Size.Zero) }
  val targetRect = step?.let { registry.boundsOf(it.target) }?.translate(-origin.x, -origin.y)
  val padPx = with(density) { 6.dp.toPx() }
  val hole = targetRect?.inflate(padPx)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .onGloballyPositioned {
        origin = it.positionInRoot()
        size = Size(it.size.width.toFloat(), it.size.height.toFloat())
      },
  ) {
    // Sits below the card and buttons (siblings are hit-tested front to back), so only touches that
    // miss the card land here and are swallowed; the sample screens underneath stay untouchable.
    Box(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              awaitPointerEvent().changes.forEach { it.consume() }
            }
          }
        },
    )
    if (step != null) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
      ) {
        drawRect(Color(0xD9080810))
        if (hole != null) {
          val corner = CornerRadius(
            if (step.target == TourTarget.HOME_FAB || step.target == TourTarget.RECORD_MONEY) {
              hole.height / 2f
            } else {
              (cornerDpFor(step.target) + 6).dp.toPx()
            },
          )
          drawRoundRect(Color.Black, hole.topLeft, hole.size, corner, blendMode = BlendMode.Clear)
          drawRoundRect(Color.White, hole.topLeft, hole.size, corner, style = Stroke(width = 2.dp.toPx()))
        }
      }

      Text(
        text = stringResource(R.string.tour_sample_chip),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .padding(top = 6.dp)
          .clip(RoundedCornerShape(50))
          .background(Color(0x99000000))
          .padding(horizontal = 10.dp, vertical = 4.dp),
      )
    }

    when {
      isWelcome -> CenterCard(
        title = stringResource(R.string.tour_welcome_title, firstName),
        body = stringResource(R.string.tour_welcome_body),
        primary = stringResource(R.string.tour_start),
        onPrimary = onNext,
        secondary = stringResource(R.string.tour_maybe_later),
        onSecondary = onSkip,
        secondaryOutlined = true,
      )
      isDone -> CenterCard(
        title = stringResource(R.string.tour_done_title),
        body = stringResource(R.string.tour_done_body),
        primary = stringResource(R.string.tour_done_button),
        onPrimary = onNext,
        secondary = stringResource(R.string.tour_back),
        onSecondary = onBack,
        secondaryOutlined = false,
      )
      step != null -> {
        val below = hole == null || hole.center.y < size.height / 2f
        TooltipCard(
          index = index,
          total = total,
          title = stringResource(step.titleRes),
          body = stringResource(step.bodyRes),
          isLast = index == total,
          onNext = onNext,
          onBack = onBack,
          onSkip = onSkip,
          modifier = Modifier
            .align(if (hole == null) Alignment.Center else Alignment.TopStart)
            .then(
              if (hole == null) {
                Modifier
              } else {
                val gap = with(density) { 12.dp.toPx() }
                Modifier
                  .offset {
                    // Below the control when it is in the upper half, otherwise above it.
                    val estimatedHeight = with(density) { 190.dp.toPx() }
                    val y = if (below) hole.bottom + gap else hole.top - gap - estimatedHeight
                    IntOffset(0, y.coerceIn(0f, (size.height - estimatedHeight).coerceAtLeast(0f)).roundToInt())
                  }
              },
            ),
        )
      }
    }
  }
}

/** Corner radius of the real control each step points at, so the ring hugs it evenly. */
private fun cornerDpFor(target: TourTarget?): Int = when (target) {
  TourTarget.HOME_PROJECT -> 18
  TourTarget.SUMMARY_CASH -> 28
  TourTarget.FEED_FILTERS -> 16
  else -> 20
}

@Composable
private fun StepDots(index: Int, total: Int) {
  val colors = CoShareTheme.colors
  Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
    repeat(total) { i ->
      Box(
        modifier = Modifier
          .height(6.dp)
          .width(if (i + 1 == index) 22.dp else 6.dp)
          .clip(CircleShape)
          .background(if (i + 1 == index) colors.brandPrimary else colors.surfaceBorder),
      )
    }
  }
}

@Composable
private fun TooltipCard(
  index: Int,
  total: Int,
  title: String,
  body: String,
  isLast: Boolean,
  onNext: () -> Unit,
  onBack: () -> Unit,
  onSkip: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .shadow(18.dp, RoundedCornerShape(20.dp))
      .clip(RoundedCornerShape(20.dp))
      .background(colors.card)
      .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
      .padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
      Text(
        text = stringResource(R.string.tour_step_counter, index, total),
        style = MaterialTheme.typography.labelSmall,
        color = colors.brandPrimary,
        fontWeight = FontWeight.Bold,
      )
      StepDots(index, total)
    }
    Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)
    Text(text = body, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = stringResource(R.string.tour_skip),
        style = MaterialTheme.typography.labelLarge,
        color = colors.textMuted,
        modifier = Modifier.clickable(onClick = onSkip).padding(vertical = 8.dp),
      )
      Spacer(Modifier.weight(1f))
      if (index > 1) {
        Text(
          text = stringResource(R.string.tour_back),
          style = MaterialTheme.typography.labelLarge,
          color = colors.textPrimary,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp),
        )
      }
      PillButton(text = stringResource(if (isLast) R.string.tour_finish else R.string.tour_next), onClick = onNext)
    }
  }
}

@Composable
private fun CenterCard(
  title: String,
  body: String,
  primary: String,
  onPrimary: () -> Unit,
  secondary: String?,
  onSecondary: () -> Unit,
  secondaryOutlined: Boolean,
) {
  val colors = CoShareTheme.colors
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .shadow(20.dp, RoundedCornerShape(24.dp))
        .clip(RoundedCornerShape(24.dp))
        .background(colors.card)
        .border(1.dp, colors.cardBorder, RoundedCornerShape(24.dp))
        .padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(text = title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)
      Text(text = body, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (secondary != null) {
          val shape = RoundedCornerShape(14.dp)
          Box(
            modifier = Modifier
              .then(if (secondaryOutlined) Modifier.weight(1f) else Modifier)
              .clip(shape)
              .then(if (secondaryOutlined) Modifier.background(colors.surfaceSoft).border(1.dp, colors.surfaceBorder, shape) else Modifier)
              .clickable(onClick = onSecondary)
              .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(text = secondary, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
          }
        }
        PillButton(text = primary, onClick = onPrimary, modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val colors = CoShareTheme.colors
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(colors.brandGradient)
      .clickable(onClick = onClick)
      .padding(horizontal = 22.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
  }
}
