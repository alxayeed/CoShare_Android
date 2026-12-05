package com.raindropstudio.coshare.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.raindropstudio.coshare.core.security.CryptoManager
import com.raindropstudio.coshare.core.security.StringEncryptor
import com.raindropstudio.coshare.data.repository.PreferencesRepositoryImpl
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreBindingsModule {

  @Binds
  @Singleton
  abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

  @Binds
  @Singleton
  abstract fun bindStringEncryptor(impl: CryptoManager): StringEncryptor
}

@Module
@InstallIn(SingletonComponent::class)
object CoreProvidersModule {

  @Provides
  @Singleton
  fun provideJson(): Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
  }

  @Provides
  @Singleton
  @Named("userPrefsStore")
  fun provideUserPrefsDataStore(
    @ApplicationContext context: Context,
  ): DataStore<Preferences> =
    PreferenceDataStoreFactory.create {
      context.preferencesDataStoreFile("coshare_user_prefs")
    }

  @Provides
  @Singleton
  @Named("secureAuthStore")
  fun provideSecureAuthDataStore(
    @ApplicationContext context: Context,
  ): DataStore<Preferences> =
    PreferenceDataStoreFactory.create {
      context.preferencesDataStoreFile("coshare_secure_auth")
    }
}
