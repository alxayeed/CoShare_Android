package com.raindropstudio.coshare.feature.project.createedit

import com.raindropstudio.coshare.core.navigation.CreateEditProjectKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object CreateEditProjectNavigationModule {

  @IntoSet
  @Provides
  fun provideCreateEditProjectEntry(navigator: Navigator): EntryProviderInstaller = {
    entry<CreateEditProjectKey> { key ->
      CreateEditProjectRoute(
        projectId = key.projectId,
        navigator = navigator,
      )
    }
  }
}
