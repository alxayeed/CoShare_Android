package com.raindropstudio.coshare.feature.project.dashboard

import com.raindropstudio.coshare.core.navigation.ChatInboxKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectChatKey
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey
import com.raindropstudio.coshare.feature.project.chat.ChatInboxRoute
import com.raindropstudio.coshare.feature.project.chat.ChatTabRoute
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object ProjectDashboardNavigationModule {

  @IntoSet
  @Provides
  fun provideProjectDashboardEntries(navigator: Navigator): EntryProviderInstaller = {
    entry<ProjectDashboardKey> { key ->
      ProjectDashboardRoute(
        projectId = key.projectId,
        initialTab = key.initialTab,
        navigator = navigator,
      )
    }
    entry<ChatInboxKey> {
      ChatInboxRoute(navigator = navigator)
    }
    entry<ProjectChatKey> { key ->
      ChatTabRoute(
        projectId = key.projectId,
        initialReferencedEntryId = key.discussEntryId,
        navigator = navigator,
      )
    }
  }
}
