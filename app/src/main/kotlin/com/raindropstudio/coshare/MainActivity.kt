package com.raindropstudio.coshare

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.notifications.CoShareNotificationHelper
import com.raindropstudio.coshare.core.notifications.NotificationDeepLinkParser
import com.raindropstudio.coshare.core.navigation.AppNavigation
import com.raindropstudio.coshare.core.navigation.AuthKey
import com.raindropstudio.coshare.core.navigation.CoShareNavKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.security.BiometricAuthenticator
import com.raindropstudio.coshare.core.security.BiometricResult
import com.raindropstudio.coshare.core.ui.adaptive.LocalWindowSizeClass
import com.raindropstudio.coshare.core.ui.component.CoSharePrimaryButton
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.isDarkResolved
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

  @Inject
  lateinit var navigator: Navigator

  @Inject
  lateinit var entryInstallers: Set<@JvmSuppressWildcards EntryProviderInstaller>

  @Inject
  lateinit var preferencesRepository: PreferencesRepository

  @Inject
  lateinit var authRepository: AuthRepository

  @Inject
  lateinit var biometricAuthenticator: BiometricAuthenticator

  @Inject
  lateinit var notificationHelper: CoShareNotificationHelper

  private var pendingDeepLink by mutableStateOf<List<CoShareNavKey>?>(null)
  private var isAppLocked by mutableStateOf(false)
  private var hasAppliedInitialColdLock by mutableStateOf(false)
  private var isAuthenticatingBiometrics by mutableStateOf(false)

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    pendingDeepLink = NotificationDeepLinkParser.parseIntent(intent)
    notificationHelper.ensureChannel()

    setContent {
      val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = UserPreferences(),
      )
      val authState by authRepository.authState.collectAsStateWithLifecycle()
      val windowSizeClass = calculateWindowSizeClass(this)
      val coroutineScope = rememberCoroutineScope()

      val promptTitle = stringResource(R.string.app_lock_title)
      val promptSubtitle = stringResource(R.string.app_lock_subtitle)

      fun triggerBiometricUnlock() {
        if (isAuthenticatingBiometrics || !isAppLocked) return
        coroutineScope.launch {
          isAuthenticatingBiometrics = true
          val result = biometricAuthenticator.authenticate(
            activity = this@MainActivity,
            title = promptTitle,
            subtitle = promptSubtitle,
          )
          isAuthenticatingBiometrics = false
          if (result is BiometricResult.Success || result is BiometricResult.Unavailable) {
            isAppLocked = false
          }
        }
      }

      LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (
          authState is AuthState.Authenticated &&
          prefs.biometricLockEnabled &&
          !isAuthenticatingBiometrics &&
          biometricAuthenticator.canAuthenticate()
        ) {
          isAppLocked = true
        }
      }

      LaunchedEffect(authState, prefs.biometricLockEnabled) {
        if (!hasAppliedInitialColdLock && authState !is AuthState.Loading) {
          hasAppliedInitialColdLock = true
          if (
            authState is AuthState.Authenticated &&
            prefs.biometricLockEnabled &&
            biometricAuthenticator.canAuthenticate()
          ) {
            isAppLocked = true
          }
        }
        if (authState !is AuthState.Authenticated) {
          isAppLocked = false
        }
      }

      LaunchedEffect(isAppLocked) {
        if (isAppLocked) {
          triggerBiometricUnlock()
        }
      }

      LaunchedEffect(authState, prefs.pushNotificationsEnabled) {
        if (authState is AuthState.Authenticated && prefs.pushNotificationsEnabled) {
          notificationHelper.syncFcmToken()
        }
      }

      LaunchedEffect(authState, isAppLocked, pendingDeepLink) {
        when (authState) {
          AuthState.Loading -> Unit
          AuthState.Unauthenticated -> {
            val top = navigator.backStack.lastOrNull()
            if ((top is CoShareNavKey && top.requiresAuth) || top == null) {
              navigator.replaceAll(AuthKey)
            }
          }
          is AuthState.Authenticated -> {
            val top = navigator.backStack.lastOrNull()
            if (top == null || top == AuthKey) {
              navigator.replaceAll(HomeKey)
            }
            val deepLink = pendingDeepLink
            if (!isAppLocked && !deepLink.isNullOrEmpty()) {
              navigator.setBackStack(deepLink)
              pendingDeepLink = null
            }
          }
        }
      }

      CompositionLocalProvider(LocalWindowSizeClass provides windowSizeClass) {
        CoShareTheme(
          darkTheme = prefs.themePreference.isDarkResolved(),
          fontSizeScale = prefs.fontSizeScale,
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            if (authState is AuthState.Loading) {
              AuthLoadingSplash()
            } else {
              AppNavigation(
                navigator = navigator,
                entryInstallers = entryInstallers,
              )
            }

            if (isAppLocked && authState is AuthState.Authenticated) {
              BiometricLockOverlay(
                onUnlockClick = { triggerBiometricUnlock() },
              )
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    NotificationDeepLinkParser.parseIntent(intent)?.let { deepLink ->
      pendingDeepLink = deepLink
    }
  }
}

@Composable
private fun AuthLoadingSplash() {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(64.dp)
        .background(brush = colors.brandGradient, shape = RoundedCornerShape(18.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_coshare_logo),
        contentDescription = stringResource(R.string.app_name),
        tint = Color.White,
        modifier = Modifier.size(36.dp),
      )
    }
  }
}

@Composable
private fun BiometricLockOverlay(
  onUnlockClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(72.dp)
        .background(brush = colors.brandGradient, shape = RoundedCornerShape(22.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_coshare_logo),
        contentDescription = stringResource(R.string.app_name),
        tint = Color.White,
        modifier = Modifier.size(40.dp),
      )
    }
    Spacer(modifier = Modifier.height(20.dp))
    Text(
      text = stringResource(R.string.app_lock_title),
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
      color = colors.textPrimary,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.app_lock_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textMuted,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(28.dp))
    CoSharePrimaryButton(
      text = stringResource(R.string.app_lock_unlock),
      onClick = onUnlockClick,
      modifier = Modifier.fillMaxWidth(0.75f),
    )
  }
}
