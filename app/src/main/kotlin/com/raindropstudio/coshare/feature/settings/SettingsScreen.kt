package com.raindropstudio.coshare.feature.settings

import androidx.annotation.DrawableRes
import androidx.compose.ui.platform.LocalContext
import com.raindropstudio.coshare.core.ui.WebLinks
import com.raindropstudio.coshare.core.ui.openWebPage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.component.AppVersionLabel
import com.raindropstudio.coshare.core.ui.component.CoShareBottomSheetPicker
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareCircleIconButton
import com.raindropstudio.coshare.core.ui.component.CoShareCurrencyPickerSheet
import com.raindropstudio.coshare.core.ui.component.CoShareDangerButton
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.component.CoShareSegmentedControl
import com.raindropstudio.coshare.core.ui.component.CoShareTextField
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.PickerOption
import com.raindropstudio.coshare.core.ui.component.SegmentItem
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.CurrencyCatalog
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference

@Composable
fun SettingsScreen(
  uiState: SettingsUiState,
  onAction: (SettingsAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val displayName = uiState.fullName.ifBlank { stringResource(R.string.app_name) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(colors.canvas)
      .imePadding(),
  ) {
    CoShareTopAppBar(
      title = stringResource(
        if (uiState.isEditingProfile) R.string.settings_edit_profile_title else R.string.settings_title,
      ),
      onBackClick = { onAction(SettingsAction.Back) },
      backLabel = if (uiState.isEditingProfile) stringResource(R.string.common_cancel) else null,
      trailingContent = {
        if (uiState.isEditingProfile) {
          Surface(
            onClick = { onAction(SettingsAction.SaveProfile) },
            enabled = !uiState.isSavingProfile,
            shape = CircleShape,
            color = if (uiState.isSavingProfile) colors.surfaceSoft else colors.brandSoft,
            border = BorderStroke(1.dp, colors.brandPrimary.copy(alpha = 0.25f)),
          ) {
            Text(
              text = stringResource(R.string.common_save),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (uiState.isSavingProfile) colors.textSubtle else colors.brandPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        } else {
          CoShareCircleIconButton(
            onClick = { onAction(SettingsAction.EnterEditMode) },
            contentDescription = stringResource(R.string.common_edit),
            iconRes = R.drawable.ic_v2_edit,
          )
        }
      },
    )

    val viewScrollState = rememberScrollState()
    val editScrollState = rememberScrollState()

    CoShareAdaptiveContainer(
      maxContentWidth = 680.dp,
      modifier = Modifier.weight(1f),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(if (uiState.isEditingProfile) editScrollState else viewScrollState)
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        ProfileHeader(
          displayName = displayName,
          email = uiState.email,
          avatarUrl = uiState.avatarUrl,
          isGoogleAccount = uiState.isGoogleAccount,
          isGuestAccount = uiState.isGuestAccount,
          projectsCount = uiState.projectsCount,
        )

        if (uiState.isEditingProfile) {
          EditProfileSection(
            uiState = uiState,
            onAction = onAction,
          )
        } else {
          ViewProfileSection(
            uiState = uiState,
            onAction = onAction,
          )
        }

        AppVersionLabel()
      }
    }
  }

  if (uiState.showCountryPicker) {
    CoShareBottomSheetPicker(
      title = stringResource(R.string.settings_country_code_label),
      options = DEFAULT_COUNTRY_CODES.map { option ->
        PickerOption(
          key = option.code,
          title = option.label,
          subtitle = option.countryName,
        )
      },
      selectedKey = uiState.editCountryCode,
      onSelect = { code -> onAction(SettingsAction.SelectCountryCode(code)) },
      onDismiss = { onAction(SettingsAction.OpenCountryPicker(false)) },
      useProjectAccent = false,
    )
  }

  if (uiState.showCurrencyPicker) {
    CoShareCurrencyPickerSheet(
      title = stringResource(R.string.currency_picker_default_title),
      selectedCode = uiState.defaultCurrency,
      onSelect = { code -> onAction(SettingsAction.SelectDefaultCurrency(code)) },
      onDismiss = { onAction(SettingsAction.OpenCurrencyPicker(false)) },
      useProjectAccent = false,
    )
  }

  if (uiState.showSignOutOutboxWarning) {
    AlertDialog(
      onDismissRequest = { onAction(SettingsAction.DismissSignOutWarning) },
      containerColor = colors.card,
      titleContentColor = colors.textPrimary,
      textContentColor = colors.textMuted,
      title = {
        Text(
          text = stringResource(
            if (uiState.pendingOutboxCount > 0) {
              R.string.settings_sign_out_outbox_title
            } else {
              R.string.settings_sign_out_guest_title
            },
          ),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = if (uiState.pendingOutboxCount > 0) {
            stringResource(R.string.settings_sign_out_outbox_body, uiState.pendingOutboxCount)
          } else {
            stringResource(R.string.settings_sign_out_guest_body)
          },
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        CoShareDangerButton(
          text = stringResource(R.string.settings_sign_out_anyway),
          onClick = { onAction(SettingsAction.ConfirmSignOutForce) },
          enabled = !uiState.isSigningOut,
        )
      },
      dismissButton = {
        TextButton(onClick = { onAction(SettingsAction.DismissSignOutWarning) }) {
          Text(
            text = stringResource(R.string.common_cancel),
            style = MaterialTheme.typography.labelLarge,
            color = colors.textMuted,
          )
        }
      },
    )
  }

  if (uiState.showDeleteDialog) {
    DeleteAccountDialog(
      confirmInput = uiState.deleteConfirmInput,
      errorText = uiState.deleteError?.asString(),
      isDeleting = uiState.isDeletingAccount,
      onConfirmInputChange = { onAction(SettingsAction.UpdateDeleteConfirmInput(it)) },
      onConfirm = { onAction(SettingsAction.ConfirmDeleteAccount) },
      onDismiss = { onAction(SettingsAction.OpenDeleteDialog(false)) },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileHeader(
  displayName: String,
  email: String?,
  avatarUrl: String?,
  isGoogleAccount: Boolean,
  isGuestAccount: Boolean = false,
  projectsCount: Int,
) {
  val colors = CoShareTheme.colors
  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      PartnerAvatar(
        name = displayName,
        avatarUrl = avatarUrl,
        size = 48.dp,
        backgroundBrush = colors.brandGradient,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!email.isNullOrBlank()) {
          Text(
            text = email,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = if (isGoogleAccount) colors.brandSoft else colors.surfaceSoft,
            border = BorderStroke(
              1.dp,
              if (isGoogleAccount) colors.brandPrimary.copy(alpha = 0.25f) else colors.surfaceBorder,
            ),
          ) {
            Text(
              text = stringResource(
                when {
                  isGuestAccount -> R.string.settings_guest_account
                  isGoogleAccount -> R.string.settings_google_verified
                  else -> R.string.settings_dev_account
                },
              ),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (isGoogleAccount) colors.brandPrimary else colors.textMuted,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          Surface(
            shape = CircleShape,
            color = colors.surfaceSoft,
            border = BorderStroke(1.dp, colors.surfaceBorder),
          ) {
            Text(
              text = if (projectsCount == 1) {
                stringResource(R.string.settings_projects_count_one)
              } else {
                stringResource(R.string.settings_projects_count_many, projectsCount)
              },
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = colors.textPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ViewProfileSection(
  uiState: SettingsUiState,
  onAction: (SettingsAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val context = LocalContext.current
  val formattedPhone = if (uiState.phone.isNotBlank()) {
    "${uiState.phoneCountryCode} ${uiState.phone}"
  } else {
    stringResource(R.string.settings_phone_empty)
  }

  // Profile details card
  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
  ) {
    ProfileDetailRow(
      iconRes = R.drawable.ic_phone,
      label = stringResource(R.string.settings_phone_label),
      value = formattedPhone,
      isMuted = uiState.phone.isBlank(),
      isTabular = uiState.phone.isNotBlank(),
    )
    CoShareDivider()
    ProfileDetailRow(
      iconRes = R.drawable.ic_bio,
      label = stringResource(R.string.settings_bio_label),
      value = uiState.bio.ifBlank { stringResource(R.string.settings_bio_empty) },
      isMuted = uiState.bio.isBlank(),
    )
    CoShareDivider()
    ProfileDetailRow(
      iconRes = R.drawable.ic_v2_calendar,
      label = stringResource(R.string.settings_member_since_label),
      value = uiState.memberSinceLabel.ifBlank { "—" },
      isMuted = uiState.memberSinceLabel.isBlank(),
    )
  }

  // Primary Preferences card (mirrors V2 renderSettings layout)
  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
  ) {
    DefaultCurrencyRow(
      currencyCode = uiState.defaultCurrency,
      onClick = { onAction(SettingsAction.OpenCurrencyPicker(true)) },
    )
    CoShareDivider()
    PreferenceSegmentedRow(
      iconRes = if (uiState.themePreference == ThemePreference.DARK) R.drawable.ic_v2_moon else R.drawable.ic_v2_sun,
      title = stringResource(R.string.settings_theme_label),
      subtitle = stringResource(R.string.settings_theme_desc),
      items = listOf(
        SegmentItem(ThemePreference.SYSTEM, stringResource(R.string.settings_theme_system)),
        SegmentItem(ThemePreference.LIGHT, stringResource(R.string.settings_theme_light)),
        SegmentItem(ThemePreference.DARK, stringResource(R.string.settings_theme_dark)),
      ),
      selectedKey = uiState.themePreference,
      onSelect = { onAction(SettingsAction.SelectTheme(it)) },
    )
    CoShareDivider()
    PreferenceSwitchRow(
      iconRes = R.drawable.ic_v2_bell,
      title = stringResource(R.string.settings_push_label),
      subtitle = stringResource(R.string.settings_push_desc),
      checked = uiState.pushNotificationsEnabled,
      onCheckedChange = { onAction(SettingsAction.TogglePushNotifications(it)) },
    )
    CoShareDivider()
    PreferenceSwitchRow(
      iconRes = R.drawable.ic_v2_shield,
      title = stringResource(R.string.settings_biometric_label),
      subtitle = stringResource(
        if (uiState.canUseBiometrics) {
          R.string.settings_biometric_desc
        } else {
          R.string.settings_biometric_unavailable
        },
      ),
      checked = uiState.biometricLockEnabled,
      onCheckedChange = { onAction(SettingsAction.ToggleBiometricLock(it)) },
    )
    CoShareDivider()
    PreferenceSegmentedRow(
      iconRes = R.drawable.ic_v2_spark,
      title = stringResource(R.string.settings_font_size_label),
      subtitle = stringResource(R.string.settings_font_size_desc),
      items = listOf(
        SegmentItem(FontSizeScale.SMALL, stringResource(R.string.settings_font_small)),
        SegmentItem(FontSizeScale.MEDIUM, stringResource(R.string.settings_font_medium)),
        SegmentItem(FontSizeScale.LARGE, stringResource(R.string.settings_font_large)),
      ),
      selectedKey = uiState.fontSizeScale,
      onSelect = { onAction(SettingsAction.SelectFontSize(it)) },
    )
  }

  // Quick tour & Legal card
  CoShareCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
  ) {
    TourLinkRow(onClick = { onAction(SettingsAction.OpenTour) })
    CoShareDivider()
    SettingsLinkRow(
      iconRes = R.drawable.ic_v2_shield,
      title = stringResource(R.string.settings_privacy_label),
      subtitle = stringResource(R.string.settings_privacy_desc),
      onClick = { openWebPage(context, WebLinks.PRIVACY_POLICY) },
    )
    CoShareDivider()
    SettingsLinkRow(
      iconRes = R.drawable.ic_v2_info,
      title = stringResource(R.string.settings_delete_web_label),
      subtitle = stringResource(R.string.settings_delete_web_desc),
      onClick = { openWebPage(context, WebLinks.DELETE_ACCOUNT) },
    )
  }

  // Sign out & Delete account grouped V2 card
  CoShareCard(
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = 10.dp),
    shape = RoundedCornerShape(20.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(
          enabled = !uiState.isSigningOut && !uiState.isDeletingAccount,
          role = Role.Button,
          onClick = { onAction(SettingsAction.SignOut) },
        )
        .padding(horizontal = 16.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(colors.negativeSoft),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_v2_log_out),
          contentDescription = null,
          tint = colors.negative,
          modifier = Modifier.size(16.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.settings_sign_out),
          style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = colors.negative,
        )
        Text(
          text = stringResource(R.string.settings_sign_out_desc),
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
        )
      }
    }
    CoShareDivider()
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(
          enabled = !uiState.isSigningOut && !uiState.isDeletingAccount,
          role = Role.Button,
          onClick = { onAction(SettingsAction.OpenDeleteDialog(true)) },
        )
        .padding(horizontal = 16.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(colors.negativeSoft),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_trash),
          contentDescription = null,
          tint = colors.negative,
          modifier = Modifier.size(16.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.settings_delete_account),
          style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = colors.negative,
        )
        Text(
          text = stringResource(R.string.settings_delete_web_desc),
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
        )
      }
      Icon(
        painter = painterResource(R.drawable.ic_v2_chev_right),
        contentDescription = null,
        tint = colors.textSubtle,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}

@Composable
private fun EditProfileSection(
  uiState: SettingsUiState,
  onAction: (SettingsAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  val selectedDial = DEFAULT_COUNTRY_CODES.firstOrNull { it.code == uiState.editCountryCode }

  CoShareTextField(
    label = stringResource(R.string.settings_full_name_label),
    value = uiState.editFullName,
    onValueChange = { onAction(SettingsAction.UpdateFullName(it)) },
    placeholder = stringResource(R.string.settings_full_name_placeholder),
    errorText = uiState.fullNameError?.asString(),
    isRequired = true,
    keyboardOptions = KeyboardOptions(
      capitalization = KeyboardCapitalization.Words,
      imeAction = ImeAction.Next,
    ),
  )

  Column {
    Text(
      text = stringResource(R.string.settings_phone_number_label),
      style = MaterialTheme.typography.labelMedium,
      color = colors.textMuted,
    )
    Spacer(modifier = Modifier.height(6.dp))
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val stackPhoneInputs = maxWidth < (290.dp * fontScale)
      if (stackPhoneInputs) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            onClick = { onAction(SettingsAction.OpenCountryPicker(true)) },
            shape = RoundedCornerShape(16.dp),
            color = colors.inputBg,
            border = BorderStroke(1.dp, colors.inputBorder),
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 52.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = selectedDial?.label ?: uiState.editCountryCode,
                style = MaterialTheme.typography.bodyMedium.tabular(),
                color = colors.textPrimary,
              )
              Icon(
                painter = painterResource(R.drawable.ic_v2_chev_down),
                contentDescription = stringResource(R.string.settings_country_code_label),
                tint = colors.textMuted,
                modifier = Modifier.size(12.dp),
              )
            }
          }

          CoShareTextField(
            label = "",
            value = uiState.editPhone,
            onValueChange = { onAction(SettingsAction.UpdatePhone(it)) },
            placeholder = stringResource(R.string.settings_phone_number_placeholder),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Phone,
              imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = { onAction(SettingsAction.OpenCountryPicker(true)) },
            shape = RoundedCornerShape(16.dp),
            color = colors.inputBg,
            border = BorderStroke(1.dp, colors.inputBorder),
            modifier = Modifier.defaultMinSize(minHeight = 56.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = selectedDial?.label ?: uiState.editCountryCode,
                style = MaterialTheme.typography.bodyMedium.tabular(),
                color = colors.textPrimary,
              )
              Icon(
                painter = painterResource(R.drawable.ic_v2_chev_down),
                contentDescription = stringResource(R.string.settings_country_code_label),
                tint = colors.textMuted,
                modifier = Modifier.size(12.dp),
              )
            }
          }

          CoShareTextField(
            label = "",
            value = uiState.editPhone,
            onValueChange = { onAction(SettingsAction.UpdatePhone(it)) },
            placeholder = stringResource(R.string.settings_phone_number_placeholder),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Phone,
              imeAction = ImeAction.Next,
            ),
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }

  CoShareTextField(
    label = stringResource(R.string.settings_bio_input_label),
    value = uiState.editBio,
    onValueChange = { onAction(SettingsAction.UpdateBio(it)) },
    placeholder = stringResource(R.string.settings_bio_input_placeholder),
    singleLine = false,
    minLines = 2,
    maxLines = 4,
    keyboardOptions = KeyboardOptions(
      capitalization = KeyboardCapitalization.Sentences,
      imeAction = ImeAction.Next,
    ),
  )

  CoShareTextField(
    label = stringResource(R.string.settings_avatar_url_label),
    value = uiState.editAvatarUrl,
    onValueChange = { onAction(SettingsAction.UpdateAvatarUrl(it)) },
    placeholder = stringResource(R.string.settings_avatar_url_placeholder),
    keyboardOptions = KeyboardOptions(
      keyboardType = KeyboardType.Uri,
      imeAction = ImeAction.Done,
    ),
  )

  if (!uiState.email.isNullOrBlank()) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = colors.surfaceSoft,
      border = BorderStroke(1.dp, colors.surfaceBorder),
    ) {
      Text(
        text = stringResource(R.string.settings_email_managed_note, uiState.email),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      )
    }
  }

  Spacer(modifier = Modifier.height(6.dp))

  CoSharePrimaryButton(
    text = stringResource(R.string.settings_save_changes),
    onClick = { onAction(SettingsAction.SaveProfile) },
    isLoading = uiState.isSavingProfile,
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = 12.dp),
  )
}

@Composable
private fun ProfileDetailRow(
  @DrawableRes iconRes: Int,
  label: String,
  value: String,
  isMuted: Boolean = false,
  isTabular: Boolean = false,
) {
  val colors = CoShareTheme.colors
  val baseValueStyle = MaterialTheme.typography.bodySmall
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(colors.surfaceSoft),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = colors.textMuted,
        modifier = Modifier.size(16.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = colors.textPrimary,
      )
      Text(
        text = value,
        style = if (isTabular) baseValueStyle.tabular() else baseValueStyle,
        color = if (isMuted) colors.textSubtle else colors.textMuted,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DefaultCurrencyRow(
  currencyCode: String,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val currency = CurrencyCatalog.getOrDefault(currencyCode)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(colors.brandSoft),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = currency.symbol,
        style = MaterialTheme.typography.labelLarge.tabular(),
        fontWeight = FontWeight.Bold,
        color = colors.brandPrimary,
        maxLines = 1,
      )
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = stringResource(R.string.settings_default_currency_label),
        style = MaterialTheme.typography.titleSmall,
        color = colors.textPrimary,
      )
      Text(
        text = stringResource(R.string.settings_default_currency_desc, currency.country),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.brandSoft,
      ) {
        Text(
          text = stringResource(
            R.string.settings_default_currency_badge,
            currency.code,
            currency.symbol,
          ),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = colors.brandPrimary,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
      Icon(
        painter = painterResource(R.drawable.ic_v2_chev_right),
        contentDescription = null,
        tint = colors.textMuted,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}

@Composable
private fun SettingsLinkRow(
  @DrawableRes iconRes: Int,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(colors.surfaceSoft),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = colors.textMuted,
        modifier = Modifier.size(16.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
    }
    Icon(
      painter = painterResource(R.drawable.ic_v2_chev_right),
      contentDescription = null,
      tint = colors.textSubtle,
      modifier = Modifier.size(14.dp),
    )
  }
}

@Composable
private fun TourLinkRow(onClick: () -> Unit) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(colors.surfaceSoft),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_v2_compass),
        contentDescription = null,
        tint = colors.textMuted,
        modifier = Modifier.size(16.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = stringResource(R.string.settings_tour_label),
        style = MaterialTheme.typography.titleSmall,
        color = colors.textPrimary,
      )
      Text(
        text = stringResource(R.string.settings_tour_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
    }
    Icon(
      painter = painterResource(R.drawable.ic_v2_chev_right),
      contentDescription = null,
      tint = colors.textSubtle,
      modifier = Modifier.size(14.dp),
    )
  }
}

@Composable
private fun PreferenceSwitchRow(
  @DrawableRes iconRes: Int,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(colors.surfaceSoft),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = colors.textMuted,
        modifier = Modifier.size(16.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = colors.textPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.brandPrimary,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = colors.surfaceBorder,
        uncheckedBorderColor = Color.Transparent,
      ),
    )
  }
}

@Composable
private fun <T> PreferenceSegmentedRow(
  @DrawableRes iconRes: Int,
  title: String,
  subtitle: String,
  items: List<SegmentItem<T>>,
  selectedKey: T,
  onSelect: (T) -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(colors.surfaceSoft),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = null,
          tint = colors.textMuted,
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
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
        )
      }
    }
    CoShareSegmentedControl(
      items = items,
      selectedKey = selectedKey,
      onSelect = onSelect,
      useProjectAccent = false,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
private fun DeleteAccountDialog(
  confirmInput: String,
  errorText: String?,
  isDeleting: Boolean,
  onConfirmInputChange: (String) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  AlertDialog(
    onDismissRequest = { if (!isDeleting) onDismiss() },
    containerColor = colors.card,
    titleContentColor = colors.textPrimary,
    textContentColor = colors.textMuted,
    title = {
      Text(
        text = stringResource(R.string.settings_delete_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.settings_delete_body),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
        CoShareTextField(
          label = stringResource(R.string.settings_delete_confirm_hint),
          value = confirmInput,
          onValueChange = onConfirmInputChange,
          placeholder = stringResource(R.string.settings_delete_confirm_word),
          errorText = errorText,
          isRequired = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Done,
          ),
        )
      }
    },
    confirmButton = {
      CoShareDangerButton(
        text = stringResource(R.string.settings_delete_confirm_cta),
        onClick = onConfirm,
        enabled = !isDeleting,
      )
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isDeleting,
      ) {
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
private fun SettingsViewPreview() {
  CoShareTheme {
    SettingsScreen(
      uiState = SettingsUiState(
        fullName = "Tanvir Rahman",
        email = "tanvir@gmail.com",
        phoneCountryCode = "+880",
        phone = "1711-000000",
        bio = "Agro & seasonal commodity partner",
        memberSinceLabel = "Nov 2026",
        projectsCount = 3,
        isGoogleAccount = true,
        themePreference = ThemePreference.LIGHT,
        pushNotificationsEnabled = true,
        biometricLockEnabled = true,
        fontSizeScale = FontSizeScale.MEDIUM,
      ),
      onAction = {},
    )
  }
}

@PreviewLightDark
@Composable
private fun SettingsEditPreview() {
  CoShareTheme {
    SettingsScreen(
      uiState = SettingsUiState(
        fullName = "Tanvir Rahman",
        email = "tanvir@gmail.com",
        projectsCount = 3,
        isGoogleAccount = true,
        isEditingProfile = true,
        editFullName = "Tanvir Rahman",
        editCountryCode = "+880",
        editPhone = "1711-000000",
        editBio = "Agro & seasonal commodity partner",
        editAvatarUrl = "",
      ),
      onAction = {},
    )
  }
}
