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
      // Top brand header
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
        trailing = {},
      )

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

      // Bottom: the same [Back]  dots  [Next] row on every slide, then the sign-in buttons on the last one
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

        CoShareOutlinedButton(
          onClick = { onAction(AuthAction.OpenEmailAuth) },
          enabled = !anyBusy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.auth_use_email),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
        }

        TextButton(
          onClick = { onAction(AuthAction.ContinueAsGuest) },
          enabled = !anyBusy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = if (uiState.isGuestSigningIn) {
              "Setting up demo workspace…"
            } else {
              "Continue as Guest (Try Demo Project)"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.brandPrimary,
          )
        }

        if (uiState.isDevAuthAvailable) {
          CoShareOutlinedButton(
            onClick = { onAction(AuthAction.OpenDevSignIn) },
            enabled = !anyBusy,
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

        AppVersionLabel()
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
          )
        }
        CoShareTextField(
          label = stringResource(R.string.auth_email_address_label),
          value = uiState.emailAddress,
          onValueChange = { onAction(AuthAction.UpdateEmailAddress(it)) },
          keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Email,
          ),
        )
        if (mode != EmailAuthMode.FORGOT) {
          CoShareTextField(
            label = stringResource(R.string.auth_email_password_label),
            value = uiState.emailPassword,
            onValueChange = { onAction(AuthAction.UpdateEmailPassword(it)) },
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
