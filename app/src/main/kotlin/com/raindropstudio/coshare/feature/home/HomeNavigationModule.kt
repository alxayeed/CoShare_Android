package com.raindropstudio.coshare.feature.home

import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.InvitePreviewKey
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.feature.home.invite.InvitePreviewRoute
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object HomeNavigationModule {

  @IntoSet
  @Provides
  fun provideHomeEntries(navigator: Navigator): EntryProviderInstaller = {
    entry<HomeKey> {
      HomeRoute(navigator = navigator)
    }

    entry<InvitePreviewKey> { key ->
      InvitePreviewRoute(
        inviteCode = key.code,
        projectId = key.projectId,
        navigator = navigator,
      )
    }
  }
}
