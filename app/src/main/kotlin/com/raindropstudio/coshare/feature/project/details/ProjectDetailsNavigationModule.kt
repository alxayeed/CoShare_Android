package com.raindropstudio.coshare.feature.project.details

import com.raindropstudio.coshare.core.navigation.AuditLogKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectDetailsKey
import com.raindropstudio.coshare.core.navigation.RolesPermissionsKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object ProjectDetailsNavigationModule {

  @IntoSet
  @Provides
  fun provideProjectDetailsEntries(navigator: Navigator): EntryProviderInstaller = {
    entry<ProjectDetailsKey> { key ->
      ProjectDetailsRoute(
        projectId = key.projectId,
        navigator = navigator,
      )
    }

    entry<RolesPermissionsKey> { key ->
      RolesPermissionsRoute(
        projectId = key.projectId,
        navigator = navigator,
      )
    }

    entry<AuditLogKey> { key ->
      AuditLogRoute(
        projectId = key.projectId,
        navigator = navigator,
      )
    }
  }
}
