package com.raindropstudio.coshare.feature.settings

import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.SettingsKey
import com.raindropstudio.coshare.core.security.BiometricAuthenticator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object SettingsNavigationModule {

  @IntoSet
  @Provides
  fun provideSettingsEntries(
    navigator: Navigator,
    biometricAuthenticator: BiometricAuthenticator,
  ): EntryProviderInstaller = {
    entry<SettingsKey> {
      SettingsRoute(
        navigator = navigator,
        biometricAuthenticator = biometricAuthenticator,
      )
    }
  }
}
