package com.raindropstudio.coshare.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.raindropstudio.coshare.core.security.CryptoManager
import com.raindropstudio.coshare.core.security.StringEncryptor
import com.raindropstudio.coshare.data.remote.source.AuthRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.CoShareAuthRemoteDataSource
import com.raindropstudio.coshare.data.repository.AuthRepositoryImpl
import com.raindropstudio.coshare.data.repository.PreferencesRepositoryImpl
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreBindingsModule {

  @Binds
  @Singleton
  abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

  @Binds
  @Singleton
  abstract fun bindStringEncryptor(impl: CryptoManager): StringEncryptor

  @Binds
  @Singleton
  abstract fun bindAuthRemoteDataSource(impl: CoShareAuthRemoteDataSource): AuthRemoteDataSource

  @Binds
  @Singleton
  abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
}

@Module
@InstallIn(SingletonComponent::class)
object CoreProvidersModule {

  @Provides
  @Singleton
  @ApplicationScope
  fun provideApplicationScope(): CoroutineScope =
    CoroutineScope(SupervisorJob() + Dispatchers.Default)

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
