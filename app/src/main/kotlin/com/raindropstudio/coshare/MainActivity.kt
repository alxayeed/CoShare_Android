package com.raindropstudio.coshare

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.AppNavigation
import com.raindropstudio.coshare.core.navigation.AuthKey
import com.raindropstudio.coshare.core.navigation.CoShareNavKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.ui.adaptive.LocalWindowSizeClass
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.isDarkResolved
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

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

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = UserPreferences(),
      )
      val authState by authRepository.authState.collectAsStateWithLifecycle()
      val windowSizeClass = calculateWindowSizeClass(this)

      LaunchedEffect(authState) {
        when (authState) {
          AuthState.Loading -> Unit
          AuthState.Unauthenticated -> {
            val top = navigator.backStack.lastOrNull()
            if (top is CoShareNavKey && top.requiresAuth) {
              navigator.replaceAll(AuthKey)
            } else if (top == null) {
              navigator.replaceAll(AuthKey)
            }
          }
          is AuthState.Authenticated -> {
            val top = navigator.backStack.lastOrNull()
            if (top == null || top == AuthKey) {
              navigator.replaceAll(HomeKey)
            }
          }
        }
      }

      CompositionLocalProvider(LocalWindowSizeClass provides windowSizeClass) {
        CoShareTheme(
          darkTheme = prefs.themePreference.isDarkResolved(),
          fontSizeScale = prefs.fontSizeScale,
        ) {
          if (authState is AuthState.Loading) {
            AuthLoadingSplash()
          } else {
            AppNavigation(
              navigator = navigator,
              entryInstallers = entryInstallers,
            )
          }
        }
      }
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
