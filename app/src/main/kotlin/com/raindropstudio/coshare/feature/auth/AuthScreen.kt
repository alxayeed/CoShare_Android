package com.raindropstudio.coshare.feature.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveButtonPair
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareOutlinedButton
import com.raindropstudio.coshare.core.ui.component.AppVersionLabel
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun AuthScreen(
  uiState: AuthUiState,
  onAction: (AuthAction) -> Unit,
  onLaunchGoogleSignIn: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  if (!uiState.isPreferencesLoaded) {
    Box(modifier = modifier.fillMaxSize().background(colors.card))
    return
  }

  val pagerState = rememberPagerState(
    initialPage = uiState.currentSlide,
    pageCount = { OnboardingSlideCount },
  )

  // Buttons and dots change the slide in the state; animate the pager to follow, but never while a
  // finger is dragging it (that made swipes snap back).
  LaunchedEffect(uiState.currentSlide, uiState.showOnboarding) {
    if (uiState.showOnboarding &&
      !pagerState.isScrollInProgress &&
      pagerState.currentPage != uiState.currentSlide
    ) {
      pagerState.animateScrollToPage(uiState.currentSlide)
    }
  }

  // A swipe updates the state once the pager has settled on a page.
  val latestSlide by rememberUpdatedState(uiState.currentSlide)
  LaunchedEffect(pagerState, uiState.showOnboarding) {
    if (!uiState.showOnboarding) return@LaunchedEffect
    snapshotFlow { pagerState.settledPage }
      .distinctUntilChanged()
      .collect { page ->
        if (page != latestSlide) {
          onAction(AuthAction.SelectSlide(page))
        }
      }
  }

  val slides = listOf(
    Pair(R.string.auth_slide_1_title, R.string.auth_slide_1_desc),
    Pair(R.string.auth_slide_2_title, R.string.auth_slide_2_desc),
    Pair(R.string.auth_slide_3_title, R.string.auth_slide_3_desc),
  )

  CoShareAdaptiveContainer(
    modifier = modifier.background(colors.card),
    maxContentWidth = 520.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top brand header + Skip / Back trigger (only shown during first-time onboarding)
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 4.dp,
        alignTrailingToEndWhenWrapped = true,
        leading = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .background(brush = colors.brandGradient, shape = RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_coshare_logo),
                contentDescription = stringResource(R.string.app_name),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleMedium,
              color = colors.textPrimary,
            )
          }
        },
        trailing = {
          if (uiState.showOnboarding && !uiState.isLastSlide) {
            TextButton(
              onClick = { onAction(AuthAction.SkipToSignIn) },
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
              Text(
                text = stringResource(R.string.auth_skip),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
              )
            }
          }
        },
      )

      if (uiState.showOnboarding) {
        // Swipeable hero carousel + copy + indicator dots
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
          ) { page ->
            when (page) {
              0 -> FannedVaultCardsHero()
              1 -> OrbitalPartnerNetworkHero()
              else -> EquityDonutHero()
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          val (titleRes, descRes) = slides[pagerState.currentPage.coerceIn(0, slides.lastIndex)]
          Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(descRes),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      } else {
        // Direct Sign-In hero for returning users after sign-out (never replays onboarding)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          FannedVaultCardsHero()
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.auth_welcome_back_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.auth_welcome_back_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      }

      // Bottom: the same [Back]  dots  [Next] row on every slide, then the sign-in buttons on the last one
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (uiState.showOnboarding) {
          OnboardingNavRow(
            slide = pagerState.currentPage,
            count = OnboardingSlideCount,
            onBack = { onAction(AuthAction.PreviousSlide) },
            onNext = { onAction(AuthAction.NextSlide) },
            onSelect = { onAction(AuthAction.SelectSlide(it)) },
          )
        }

        if (!uiState.showOnboarding || uiState.isLastSlide) {
          CoSharePrimaryButton(
            text = stringResource(R.string.auth_continue_google),
            onClick = onLaunchGoogleSignIn,
            isLoading = uiState.isSigningIn,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
              Icon(
                painter = painterResource(R.drawable.ic_google),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            },
          )

          if (uiState.isDevAuthAvailable) {
            CoShareOutlinedButton(
              onClick = { onAction(AuthAction.OpenDevSignIn) },
              enabled = !uiState.isSigningIn,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = stringResource(R.string.auth_dev_signin_button),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          Text(
            text = stringResource(R.string.auth_signin_footnote),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSubtle,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        AppVersionLabel()
      }
    }
  }

  if (uiState.showDevSignInDialog) {
    DevSignInDialog(
      uiState = uiState,
      onAction = onAction,
    )
  }
}

/**
 * The one navigation row used on every onboarding slide: small Back on the left (hidden on the first
 * slide so the dots never move), the dots in the middle, small Next on the right (hidden on the last
 * slide, where the sign-in button takes over).
 */
@Composable
private fun OnboardingNavRow(
  slide: Int,
  count: Int,
  onBack: () -> Unit,
  onNext: () -> Unit,
  onSelect: (Int) -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 44.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
      if (slide > 0) {
        TextButton(
          onClick = onBack,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Text(
            text = stringResource(R.string.common_back),
            style = MaterialTheme.typography.labelLarge,
            color = colors.textMuted,
          )
        }
      }
    }

    SlideIndicatorDots(count = count, selectedIndex = slide, onSelect = onSelect)

    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
      if (slide < count - 1) {
        CoSharePrimaryButton(
          text = stringResource(R.string.auth_next),
          onClick = onNext,
          modifier = Modifier.defaultMinSize(minHeight = 40.dp),
        )
      }
    }
  }
}

@Composable
private fun SlideIndicatorDots(
  count: Int,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(count) { idx ->
      val selected = idx == selectedIndex
      val width by animateDpAsState(targetValue = if (selected) 24.dp else 6.dp, label = "dot_w")
      val dotColor by animateColorAsState(
        targetValue = if (selected) colors.brandPrimary else colors.surfaceBorder,
        label = "dot_color",
      )
      Box(
        modifier = Modifier
          .width(width)
          .height(6.dp)
          .clip(CircleShape)
          .background(dotColor)
          .semantics { contentDescription = "Slide ${idx + 1}" }
          .clickable(role = Role.Tab) { onSelect(idx) },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DevSignInDialog(
  uiState: AuthUiState,
  onAction: (AuthAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  AlertDialog(
    onDismissRequest = { onAction(AuthAction.DismissDevSignIn) },
    containerColor = colors.card,
    titleContentColor = colors.textPrimary,
    textContentColor = colors.textMuted,
    title = {
      Text(
        text = stringResource(R.string.auth_dev_signin_title),
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.auth_dev_signin_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          DevPresetAccounts.forEach { preset ->
            val selected = uiState.devEmail.equals(preset.email, ignoreCase = true)
            Surface(
              onClick = { onAction(AuthAction.SelectDevPreset(preset)) },
              shape = RoundedCornerShape(50),
              color = if (selected) colors.brandSoft else colors.surfaceSoft,
              border = BorderStroke(
                1.dp,
                if (selected) colors.brandPrimary else colors.surfaceBorder,
              ),
            ) {
              Text(
                text = preset.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.brandPrimary else colors.textPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        CoShareTextField(
          label = stringResource(R.string.auth_dev_name_label),
          value = uiState.devFullName,
          onValueChange = { onAction(AuthAction.UpdateDevFullName(it)) },
        )

        CoShareTextField(
          label = stringResource(R.string.auth_dev_email_label),
          value = uiState.devEmail,
          onValueChange = { onAction(AuthAction.UpdateDevEmail(it)) },
        )
      }
    },
    confirmButton = {
      CoSharePrimaryButton(
        text = stringResource(R.string.auth_dev_submit),
        onClick = { onAction(AuthAction.SubmitDevSignIn) },
      )
    },
    dismissButton = {
      TextButton(onClick = { onAction(AuthAction.DismissDevSignIn) }) {
        Text(
          text = stringResource(R.string.common_cancel),
          style = MaterialTheme.typography.labelLarge,
          color = colors.textMuted,
        )
      }
    },
  )
}

@PreviewLightDark
@Composable
private fun AuthScreenSlide1Preview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.card) {
      AuthScreen(
        uiState = AuthUiState(isPreferencesLoaded = true, currentSlide = 0, isDevAuthAvailable = true),
        onAction = {},
        onLaunchGoogleSignIn = {},
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun AuthScreenSlide2Preview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.card) {
      AuthScreen(
        uiState = AuthUiState(isPreferencesLoaded = true, currentSlide = 1, isDevAuthAvailable = true),
        onAction = {},
        onLaunchGoogleSignIn = {},
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun AuthScreenSlide3SignInPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.card) {
      AuthScreen(
        uiState = AuthUiState(isPreferencesLoaded = true, currentSlide = 2, isDevAuthAvailable = true),
        onAction = {},
        onLaunchGoogleSignIn = {},
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun AuthScreenReturningSignInPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.card) {
      AuthScreen(
        uiState = AuthUiState(
          isPreferencesLoaded = true,
          showOnboarding = false,
          currentSlide = 2,
          isDevAuthAvailable = true,
        ),
        onAction = {},
        onLaunchGoogleSignIn = {},
      )
    }
  }
}
