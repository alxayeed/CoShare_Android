package com.raindropstudio.coshare.core.navigation

import androidx.navigation3.runtime.NavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent

@Module
@InstallIn(ActivityRetainedComponent::class)
object NavigationModule {

  @Provides
  fun provideStartDestination(): NavKey = AuthKey
}
