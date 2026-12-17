package com.raindropstudio.coshare.feature.tour

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raindropstudio.coshare.core.navigation.EntryProviderInstaller
import com.raindropstudio.coshare.core.navigation.Navigator
import com.raindropstudio.coshare.core.navigation.TourKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object TourNavigationModule {

  @IntoSet
  @Provides
  fun provideTourEntries(navigator: Navigator): EntryProviderInstaller = {
    entry<TourKey> {
      val viewModel: TourViewModel = hiltViewModel()
      val (first, full) = viewModel.name.value
      val currency by viewModel.defaultCurrency.collectAsStateWithLifecycle()
      // Counts as seen as soon as it opens, so leaving it half-way never brings it back.
      LaunchedEffect(Unit) { viewModel.markCompleted() }
      TourScreen(
        firstName = first,
        fullName = full,
        currency = currency,
        onFinish = {
          viewModel.markCompleted()
          navigator.goBack()
        },
      )
    }
  }
}
