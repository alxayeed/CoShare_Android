package com.raindropstudio.coshare.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.TourKey
import com.raindropstudio.coshare.core.security.BiometricAuthenticator
import com.raindropstudio.coshare.core.security.BiometricResult
import kotlinx.coroutines.launch

@Composable
fun SettingsRoute(
  navigator: Navigator,
  biometricAuthenticator: BiometricAuthenticator,
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = LocalSnackbarHostState.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  val biometricTitle = stringResource(R.string.settings_biometric_prompt_title)
  val biometricSubtitle = stringResource(R.string.settings_biometric_prompt_subtitle)
  val biometricUnavailable = stringResource(R.string.settings_biometric_unavailable)
  val biometricEnabledToast = stringResource(R.string.settings_biometric_enabled_toast)
  val biometricCancelledToast = stringResource(R.string.settings_biometric_cancelled_toast)

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onAction(SettingsAction.RefreshBiometricAvailability)
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { /* Preferences are already persisted; OS permission grants notification display. */ }

  BackHandler(enabled = uiState.isEditingProfile) {
    viewModel.onAction(SettingsAction.CancelEditMode)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        SettingsEvent.NavigateBack -> {
          navigator.goBack()
        }
        SettingsEvent.RequestPushPermissionIfNeeded -> {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
              context,
              Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          }
        }
        SettingsEvent.NavigateToTour -> navigator.navigate(TourKey)
        SettingsEvent.RequestBiometricEnablePrompt -> {
          val activity = context as? FragmentActivity
          if (activity == null) {
            snackbarHostState.showSnackbar(biometricUnavailable)
          } else {
            coroutineScope.launch {
              when (
                val result = biometricAuthenticator.authenticate(
                  activity = activity,
                  title = biometricTitle,
                  subtitle = biometricSubtitle,
                )
              ) {
                BiometricResult.Success -> {
                  viewModel.onAction(SettingsAction.ConfirmBiometricLockSetting(true))
                  snackbarHostState.showSnackbar(biometricEnabledToast)
                }
                BiometricResult.Unavailable -> {
                  snackbarHostState.showSnackbar(biometricUnavailable)
                }
                is BiometricResult.Failed -> {
                  snackbarHostState.showSnackbar(result.message)
                }
                BiometricResult.Cancelled -> {
                  snackbarHostState.showSnackbar(biometricCancelledToast)
                }
              }
            }
          }
        }
        is SettingsEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message.asString(context))
        }
      }
    }
  }

  SettingsScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    modifier = modifier,
  )
}
