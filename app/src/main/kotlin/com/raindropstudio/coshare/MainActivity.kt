package com.raindropstudio.coshare

import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.pm.PackageManager
import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.raindropstudio.coshare.core.navigation.TourKey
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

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

  private val lockState: AppLockState by viewModels()

  private var pendingDeepLink: List<CoShareNavKey>?
    get() = lockState.pendingDeepLink
    set(value) { lockState.pendingDeepLink = value }
  private var isAppLocked: Boolean
    get() = lockState.isAppLocked
    set(value) { lockState.isAppLocked = value }
  private var hasEvaluatedInitialColdLock: Boolean
    get() = lockState.hasEvaluatedInitialColdLock
    set(value) { lockState.hasEvaluatedInitialColdLock = value }
  private var hasAutoPromptedCurrentLock: Boolean
    get() = lockState.hasAutoPromptedCurrentLock
    set(value) { lockState.hasAutoPromptedCurrentLock = value }
  private var isActivityResumed by mutableStateOf(false)
  private var biometricErrorMessage by mutableStateOf<String?>(null)
  private var isAppReady by mutableStateOf(false)

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putString(STATE_BACK_STACK, navigator.encodeBackStack())
  }

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = installSplashScreen()
    super.onCreate(savedInstanceState)
    splashScreen.setKeepOnScreenCondition { !isAppReady }
    enableEdgeToEdge()
    // Compose's imePadding is the single source of keyboard insets on API 30+. Letting the
    // system also resize the window double-counts the keyboard and squeezes screens.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
    }
    if (savedInstanceState == null) {
      // Fresh launch only: on recreation (rotation, process restore) the launch intent is still
      // the original one and would re-apply an already-handled notification link.
      pendingDeepLink = NotificationDeepLinkParser.parseIntent(intent)
    } else {
      navigator.restoreBackStack(savedInstanceState.getString(STATE_BACK_STACK))
    }

    setContent {
      val prefsOrNull by preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = null,
      )
      val prefs = prefsOrNull ?: UserPreferences()
      val authState by authRepository.authState.collectAsStateWithLifecycle()
      val windowSizeClass = calculateWindowSizeClass(this)
      val coroutineScope = rememberCoroutineScope()

      // Android 13+ needs a runtime grant before any push notification can appear. Ask once,
      // right after sign-in, so chat and ledger alerts actually reach the user.
      val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
      ) { }
      LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          val prefsStore = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
          val granted = ContextCompat.checkSelfPermission(
            this@MainActivity,
            Manifest.permission.POST_NOTIFICATIONS,
          ) == PackageManager.PERMISSION_GRANTED
          if (!granted && !prefsStore.getBoolean(KEY_ASKED_NOTIFICATIONS, false)) {
            prefsStore.edit().putBoolean(KEY_ASKED_NOTIFICATIONS, true).apply()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          }
        }
      }

      val promptTitle = stringResource(R.string.app_lock_title)
      val promptSubtitle = stringResource(R.string.app_lock_subtitle)
      val cancelledMessage = stringResource(R.string.app_lock_cancelled)

      fun triggerBiometricUnlock() {
        if (biometricAuthenticator.isAuthenticating || !isAppLocked) return
        coroutineScope.launch {
          biometricErrorMessage = null
          when (
            val result = biometricAuthenticator.authenticate(
              activity = this@MainActivity,
              title = promptTitle,
              subtitle = promptSubtitle,
            )
          ) {
            BiometricResult.Success,
            BiometricResult.Unavailable,
            -> {
              isAppLocked = false
              hasAutoPromptedCurrentLock = false
              biometricErrorMessage = null
            }
            BiometricResult.Cancelled -> {
              biometricErrorMessage = cancelledMessage
            }
            is BiometricResult.Failed -> {
              biometricErrorMessage = result.message
            }
          }
        }
      }

      LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isActivityResumed = true
      }

      LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        isActivityResumed = false
      }

      LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (
          !isChangingConfigurations &&
          authState is AuthState.Authenticated &&
          prefsOrNull?.biometricLockEnabled == true &&
          !biometricAuthenticator.isAuthenticating &&
          biometricAuthenticator.canAuthenticate()
        ) {
          isAppLocked = true
          hasAutoPromptedCurrentLock = false
          biometricErrorMessage = null
        }
      }

      // Wait until BOTH AuthState and persisted UserPreferences finish loading before evaluating cold lock
      LaunchedEffect(authState, prefsOrNull) {
        val loadedPrefs = prefsOrNull ?: return@LaunchedEffect
        if (!hasEvaluatedInitialColdLock && authState !is AuthState.Loading) {
          hasEvaluatedInitialColdLock = true
          if (
            authState is AuthState.Authenticated &&
            loadedPrefs.biometricLockEnabled &&
            biometricAuthenticator.canAuthenticate()
          ) {
            isAppLocked = true
            hasAutoPromptedCurrentLock = false
            biometricErrorMessage = null
          }
        }
        if (authState is AuthState.Unauthenticated) {
          isAppLocked = false
          hasAutoPromptedCurrentLock = false
          biometricErrorMessage = null
        }
      }

      LaunchedEffect(isAppLocked, isActivityResumed) {
        if (
          isAppLocked &&
          isActivityResumed &&
          !hasAutoPromptedCurrentLock &&
          !biometricAuthenticator.isAuthenticating
        ) {
          hasAutoPromptedCurrentLock = true
          // Yield briefly so the resumed window gains input focus before launching BiometricPrompt
          delay(80.milliseconds)
          if (isAppLocked && isActivityResumed) {
            triggerBiometricUnlock()
          }
        }
      }

      // Link this phone to the signed-in person in OneSignal (and unlink on sign-out).
      LaunchedEffect(authState, prefs.pushNotificationsEnabled) {
        notificationHelper.syncPush()
      }

      LaunchedEffect(authState, isAppLocked, pendingDeepLink, prefsOrNull) {
        if (prefsOrNull == null) return@LaunchedEffect
        when (authState) {
          AuthState.Loading -> Unit
          AuthState.Unauthenticated -> {
            val top = navigator.backStack.lastOrNull()
            if ((top is CoShareNavKey && top.requiresAuth) || top == null) {
              navigator.replaceAll(AuthKey)
            }
            isAppReady = true
          }
          is AuthState.Authenticated -> {
            val top = navigator.backStack.lastOrNull()
            if (top == null || top == AuthKey) {
              navigator.replaceAll(HomeKey)
              // Each account gets the guided tour once after sign-in; anyone can replay it from Settings.
              val account = (authState as AuthState.Authenticated).user
              val prefsNow = prefsOrNull
              if (prefsNow != null && !account.tourCompleted && account.id !in prefsNow.completedTourUserIds && pendingDeepLink.isNullOrEmpty()) {
                navigator.navigate(TourKey)
              }
            }
            val deepLink = pendingDeepLink
            if (!isAppLocked && !deepLink.isNullOrEmpty()) {
              navigator.setBackStack(deepLink)
              pendingDeepLink = null
            }
            isAppReady = true
          }
        }
      }

      // Prevent Android Recents task-switcher screenshots from exposing balances when App Lock is enabled.
      val biometricEnabled = prefsOrNull?.biometricLockEnabled == true
      LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) {
          window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }

      val resolvedDarkTheme = prefs.themePreference.isDarkResolved()
      val view = LocalView.current
      if (!view.isInEditMode) {
        SideEffect {
          val insetsController = WindowInsetsControllerCompat(window, view)
          insetsController.isAppearanceLightStatusBars = !resolvedDarkTheme
          insetsController.isAppearanceLightNavigationBars = !resolvedDarkTheme
        }
      }

      CompositionLocalProvider(LocalWindowSizeClass provides windowSizeClass) {
        CoShareTheme(
          darkTheme = resolvedDarkTheme,
          fontSizeScale = prefs.fontSizeScale,
        ) {
          val showLockOverlay = isAppLocked && authState is AuthState.Authenticated
          Box(modifier = Modifier.fillMaxSize()) {
            if (isAppReady) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .then(if (showLockOverlay) Modifier.clearAndSetSemantics {} else Modifier),
              ) {
                AppNavigation(
                  navigator = navigator,
                  entryInstallers = entryInstallers,
                )
              }
            }

            if (showLockOverlay) {
              BiometricLockOverlay(
                errorMessage = biometricErrorMessage,
                onUnlockClick = { triggerBiometricUnlock() },
                onSignOutClick = {
                  coroutineScope.launch {
                    isAppLocked = false
                    authRepository.signOut()
                  }
                },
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

private const val STATE_BACK_STACK = "coshare_back_stack"
private const val PREFS_NAME = "coshare_runtime_prefs"
private const val KEY_ASKED_NOTIFICATIONS = "asked_notification_permission"

@Composable
private fun BiometricLockOverlay(
  errorMessage: String?,
  onUnlockClick: () -> Unit,
  onSignOutClick: () -> Unit,
) {
  BackHandler(enabled = true) {}
  val colors = CoShareTheme.colors
  val hintLabel = stringResource(R.string.app_lock_prompt_hint)
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            awaitPointerEvent().changes.forEach { it.consume() }
          }
        }
      }
      .statusBarsPadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 28.dp, vertical = 32.dp),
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
      modifier = Modifier.widthIn(max = 400.dp),
    )
    Spacer(modifier = Modifier.height(28.dp))

    Surface(
      shape = CircleShape,
      color = if (errorMessage != null) colors.negativeSoft else colors.brandSoft,
      border = BorderStroke(
        width = 1.dp,
        color = if (errorMessage != null) colors.negativeBorder else colors.brandPrimary.copy(alpha = 0.28f),
      ),
      modifier = Modifier
        .size(76.dp)
        .clip(CircleShape)
        .clickable(onClick = onUnlockClick),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Rounded.Fingerprint,
          contentDescription = hintLabel,
          tint = if (errorMessage != null) colors.negative else colors.brandPrimary,
          modifier = Modifier.size(40.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = errorMessage ?: hintLabel,
      style = MaterialTheme.typography.bodySmall,
      color = if (errorMessage != null) colors.negative else colors.textSubtle,
      textAlign = TextAlign.Center,
      modifier = Modifier
        .widthIn(max = 400.dp)
        .padding(horizontal = 12.dp),
    )

    Spacer(modifier = Modifier.height(24.dp))
    CoSharePrimaryButton(
      text = stringResource(R.string.app_lock_unlock),
      onClick = onUnlockClick,
      modifier = Modifier
        .fillMaxWidth(0.85f)
        .widthIn(max = 320.dp),
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Fingerprint,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      },
    )
    Spacer(modifier = Modifier.height(8.dp))
    TextButton(onClick = onSignOutClick) {
      Text(
        text = stringResource(R.string.app_lock_sign_out),
        style = MaterialTheme.typography.labelLarge,
        color = colors.textMuted,
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun BiometricLockOverlayPreview() {
  CoShareTheme {
    BiometricLockOverlay(
      errorMessage = null,
      onUnlockClick = {},
      onSignOutClick = {},
    )
  }
}