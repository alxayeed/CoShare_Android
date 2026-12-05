package com.raindropstudio.coshare.feature.auth

import com.raindropstudio.coshare.core.navigation.AuthKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object AuthNavigationModule {

  @IntoSet
  @Provides
  fun provideAuthEntry(): EntryProviderInstaller = {
    entry<AuthKey> {
      AuthRoute()
    }
  }
}
