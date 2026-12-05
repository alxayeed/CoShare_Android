package com.raindropstudio.coshare

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.AppNavigation
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.ui.adaptive.LocalWindowSizeClass
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.isDarkResolved
import com.raindropstudio.coshare.domain.model.UserPreferences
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

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = UserPreferences(),
      )
      val windowSizeClass = calculateWindowSizeClass(this)

      CompositionLocalProvider(LocalWindowSizeClass provides windowSizeClass) {
        CoShareTheme(
          darkTheme = prefs.themePreference.isDarkResolved(),
          fontSizeScale = prefs.fontSizeScale,
        ) {
          AppNavigation(
            navigator = navigator,
            entryInstallers = entryInstallers,
          )
        }
      }
    }
  }
}
