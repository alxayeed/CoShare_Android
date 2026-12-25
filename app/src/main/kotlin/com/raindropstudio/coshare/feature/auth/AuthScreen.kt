package com.raindropstudio.coshare.feature.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.component.AppVersionLabel
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareIllustration
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareSoftButton
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun AuthScreen(
  uiState: AuthUiState,
  onAction: (AuthAction) -> Unit,
  onLaunchGoogleSignIn: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  if (!uiState.isPreferencesLoaded) {
    Box(modifier = modifier.fillMaxSize().background(colors.canvas))
    return
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(colors.canvas),
  ) {
    // V2 Ambient top-right cyan radial glow matching renderWelcome()
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 60.dp, y = (-60).dp)
        .size(260.dp)
        .background(
          brush = Brush.radialGradient(
            colors = listOf(colors.brandPrimary.copy(alpha = 0.24f), Color.Transparent),
          ),
          shape = CircleShape,
        ),
    )

    CoShareAdaptiveContainer(
      modifier = Modifier.fillMaxSize(),
      maxContentWidth = 520.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .safeDrawingPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          // Brand pill badge
          Surface(
            shape = CircleShape,
            color = colors.card,
            border = BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
          ) {
            Row(
              modifier = Modifier.padding(start = 7.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .background(brush = colors.brandButtonGradient, shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_logo),
                  contentDescription = stringResource(R.string.app_name),
                  tint = Color.White,
                  modifier = Modifier.size(14.dp),
                )
              }
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = (-0.15).sp,
                ),
                color = colors.textPrimary,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          CoShareIllustration(
            kind = CoShareIllustrationKind.WELCOME,
            useProjectAccent = false,
            maxWidth = 228.dp,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Display Headline
          Text(
            text = stringResource(R.string.auth_welcome_headline_top),
            style = MaterialTheme.typography.displayMedium.copy(
              fontSize = 28.sp,
              lineHeight = 32.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-1.0).sp,
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
          Text(
            text = stringResource(R.string.auth_welcome_headline_accent),
            style = MaterialTheme.typography.displayMedium.copy(
              fontSize = 28.sp,
              lineHeight = 32.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-1.0).sp,
            ),
            color = colors.brandPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(modifier = Modifier.height(9.dp))

          Text(
            text = stringResource(R.string.auth_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge.copy(
              fontSize = 13.sp,
              lineHeight = 19.5.sp,
            ),
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(modifier = Modifier.height(16.dp))

          // 3 V2 Feature Highlights
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WelcomeFeatureCard(
              iconRes = R.drawable.ic_v2_spark,
              title = stringResource(R.string.auth_feature_1_title),
              description = stringResource(R.string.auth_feature_1_desc),
            )
            WelcomeFeatureCard(
              iconRes = R.drawable.ic_v2_receipt,
              title = stringResource(R.string.auth_feature_2_title),
              description = stringResource(R.string.auth_feature_2_desc),
            )
            WelcomeFeatureCard(
              iconRes = R.drawable.ic_v2_shield,
              title = stringResource(R.string.auth_feature_3_title),
              description = stringResource(R.string.auth_feature_3_desc),
            )
          }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Bottom CTAs matching V2 welcome footer
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val anyBusy = uiState.isSigningIn || uiState.isGuestSigningIn

          CoSharePrimaryButton(
            text = stringResource(R.string.auth_continue_google),
            onClick = onLaunchGoogleSignIn,
            isLoading = uiState.isSigningIn,
            enabled = !anyBusy,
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

          CoShareSoftButton(
            text = stringResource(R.string.auth_use_email),
            onClick = { onAction(AuthAction.OpenEmailAuth) },
            enabled = !anyBusy,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = { onAction(AuthAction.ContinueAsGuest) },
              enabled = !anyBusy,
            ) {
              Text(
                text = stringResource(
                  if (uiState.isGuestSigningIn) R.string.auth_guest_loading else R.string.auth_guest_cta,
                ),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.Bold,
                color = colors.brandPrimary,
              )
            }
          }

          if (uiState.isDevAuthAvailable) {
            CoShareSoftButton(
              text = stringResource(R.string.auth_dev_signin_button),
              onClick = { onAction(AuthAction.OpenDevSignIn) },
              enabled = !anyBusy,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Text(
            text = stringResource(R.string.auth_signin_footnote),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = colors.textSubtle,
            textAlign = TextAlign.Center,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 2.dp),
          )

          AppVersionLabel()
        }
      }
    }
  }

  if (uiState.showEmailDialog) {
    EmailAuthDialog(uiState = uiState, onAction = onAction)
  }

  if (uiState.showDevSignInDialog) {
    DevSignInDialog(
      uiState = uiState,
      onAction = onAction,
    )
  }
}

@Composable
private fun WelcomeFeatureCard(
  @DrawableRes iconRes: Int,
  title: String,
  description: String,
) {
  val colors = CoShareTheme.colors
  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(colors.brandSoft),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = null,
          tint = colors.brandPrimary,
          modifier = Modifier.size(16.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = colors.textPrimary,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
          color = colors.textMuted,
          modifier = Modifier.padding(top = 1.dp),
        )
      }
    }
  }
}

@Composable
private fun EmailAuthDialog(
  uiState: AuthUiState,
  onAction: (AuthAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val mode = uiState.emailMode
  AlertDialog(
    onDismissRequest = { onAction(AuthAction.DismissEmailAuth) },
    containerColor = colors.card,
    titleContentColor = colors.textPrimary,
    textContentColor = colors.textMuted,
    title = {
      Text(
        text = stringResource(
          when (mode) {
            EmailAuthMode.SIGN_IN -> R.string.auth_email_title_signin
            EmailAuthMode.REGISTER -> R.string.auth_email_title_register
            EmailAuthMode.FORGOT -> R.string.auth_email_title_forgot
          },
        ),
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        uiState.emailInfo?.let {
          Text(text = it.asString(), style = MaterialTheme.typography.bodyMedium, color = colors.brandPrimary)
        }
        if (mode == EmailAuthMode.REGISTER) {
          CoShareTextField(
            label = stringResource(R.string.auth_email_name_label),
            value = uiState.emailName,
            onValueChange = { onAction(AuthAction.UpdateEmailName(it)) },
            isRequired = true,
          )
        }
        CoShareTextField(
          label = stringResource(R.string.auth_email_address_label),
          value = uiState.emailAddress,
          onValueChange = { onAction(AuthAction.UpdateEmailAddress(it)) },
          isRequired = true,
          keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Email,
          ),
        )
        if (mode != EmailAuthMode.FORGOT) {
          CoShareTextField(
            label = stringResource(R.string.auth_email_password_label),
            value = uiState.emailPassword,
            onValueChange = { onAction(AuthAction.UpdateEmailPassword(it)) },
            isRequired = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
              keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
            ),
          )
        }
        uiState.emailError?.let {
          Text(text = it.asString(), style = MaterialTheme.typography.labelMedium, color = colors.negative)
        }
        if (uiState.canResendConfirmation) {
          TextButton(onClick = { onAction(AuthAction.ResendConfirmation) }) {
            Text(stringResource(R.string.auth_email_resend), style = MaterialTheme.typography.labelLarge, color = colors.brandPrimary)
          }
        }
        if (mode == EmailAuthMode.SIGN_IN) {
          TextButton(onClick = { onAction(AuthAction.SetEmailMode(EmailAuthMode.FORGOT)) }) {
            Text(stringResource(R.string.auth_email_to_forgot), style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
          }
        }
        TextButton(
          onClick = {
            onAction(
              AuthAction.SetEmailMode(
                if (mode == EmailAuthMode.REGISTER) EmailAuthMode.SIGN_IN else EmailAuthMode.REGISTER,
              ),
            )
          },
        ) {
          Text(
            stringResource(
              if (mode == EmailAuthMode.REGISTER) R.string.auth_email_to_signin else R.string.auth_email_to_register,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = colors.brandPrimary,
          )
        }
        Text(
          text = stringResource(R.string.auth_email_same_account_hint),
          style = MaterialTheme.typography.labelSmall,
          color = colors.textSubtle,
        )
      }
    },
    confirmButton = {
      CoSharePrimaryButton(
        text = stringResource(
          when (mode) {
            EmailAuthMode.SIGN_IN -> R.string.auth_email_signin_button
            EmailAuthMode.REGISTER -> R.string.auth_email_register_button
            EmailAuthMode.FORGOT -> R.string.auth_email_forgot_button
          },
        ),
        onClick = { onAction(AuthAction.SubmitEmailAuth) },
        isLoading = uiState.isEmailBusy,
      )
    },
    dismissButton = {
      TextButton(onClick = { onAction(AuthAction.DismissEmailAuth) }) {
        Text(
          text = stringResource(R.string.common_cancel),
          style = MaterialTheme.typography.labelLarge,
          color = colors.textMuted,
        )
      }
    },
  )
}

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
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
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
          isRequired = true,
        )

        CoShareTextField(
          label = stringResource(R.string.auth_dev_email_label),
          value = uiState.devEmail,
          onValueChange = { onAction(AuthAction.UpdateDevEmail(it)) },
          isRequired = true,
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
private fun AuthScreenSignInPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.card) {
      AuthScreen(
        uiState = AuthUiState(
          isPreferencesLoaded = true,
          isDevAuthAvailable = true,
        ),
        onAction = {},
        onLaunchGoogleSignIn = {},
      )
    }
  }
}
