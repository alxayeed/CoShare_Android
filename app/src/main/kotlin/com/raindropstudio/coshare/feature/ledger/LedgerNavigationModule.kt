package com.raindropstudio.coshare.feature.ledger

import com.raindropstudio.coshare.core.navigation.AddEditEntryKey
import com.raindropstudio.coshare.core.navigation.EntryDetailKey
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.feature.ledger.detail.EntryDetailRoute
import com.raindropstudio.coshare.feature.ledger.entry.AddEditEntryRoute
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object LedgerNavigationModule {

  @IntoSet
  @Provides
  fun provideLedgerEntries(navigator: Navigator): EntryProviderInstaller = {
    entry<EntryDetailKey> { key ->
      EntryDetailRoute(
        projectId = key.projectId,
        entryId = key.entryId,
        navigator = navigator,
      )
    }

    entry<AddEditEntryKey> { key ->
      AddEditEntryRoute(
        projectId = key.projectId,
        entryId = key.entryId,
        initialEntryType = key.initialEntryType,
        initialAmount = key.initialAmount,
        initialRoundId = key.initialRoundId,
        payDueMode = key.payDueMode,
        navigator = navigator,
      )
    }
  }
}
