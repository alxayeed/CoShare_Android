package com.raindropstudio.coshare.feature.chat

import com.raindropstudio.coshare.core.navigation.ChatInboxKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.ProjectChatKey
import com.raindropstudio.coshare.feature.chat.conversation.ProjectChatRoute
import com.raindropstudio.coshare.feature.chat.inbox.ChatInboxRoute
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object ChatNavigationModule {

  @IntoSet
  @Provides
  fun provideChatEntries(navigator: Navigator): EntryProviderInstaller = {
    entry<ChatInboxKey> {
      ChatInboxRoute(navigator = navigator)
    }
    entry<ProjectChatKey> { key ->
      ProjectChatRoute(
        projectId = key.projectId,
        initialReferencedEntryId = key.discussEntryId,
        navigator = navigator,
      )
    }
  }
}
