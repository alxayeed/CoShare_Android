package com.raindropstudio.coshare.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.core.media.ReceiptPhotoStorage
import com.raindropstudio.coshare.core.notifications.CoShareNotificationHelper
import com.raindropstudio.coshare.core.notifications.DevicePushRegistrar
import com.raindropstudio.coshare.core.security.BiometricAuthenticator
import com.raindropstudio.coshare.core.security.BiometricCapabilityChecker
import com.raindropstudio.coshare.core.security.CryptoManager
import com.raindropstudio.coshare.core.security.StringEncryptor
import com.raindropstudio.coshare.core.sync.AndroidNetworkConnectivityChecker
import com.raindropstudio.coshare.core.sync.NetworkConnectivityChecker
import com.raindropstudio.coshare.core.sync.SyncScheduler
import com.raindropstudio.coshare.core.sync.WorkManagerSyncScheduler
import com.raindropstudio.coshare.data.remote.source.AuthRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.ChatRealtimeSource
import com.raindropstudio.coshare.data.remote.source.ChatRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.CoShareAuthRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.CoShareChatRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.CoShareLedgerRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.CoShareProjectRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.LedgerRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.ProjectRemoteDataSource
import com.raindropstudio.coshare.data.remote.source.SupabaseChatRealtimeSource
import com.raindropstudio.coshare.data.repository.AuthRepositoryImpl
import com.raindropstudio.coshare.data.repository.ChatRepositoryImpl
import com.raindropstudio.coshare.data.repository.LedgerRepositoryImpl
import com.raindropstudio.coshare.data.repository.PreferencesRepositoryImpl
import com.raindropstudio.coshare.data.repository.ProjectRepositoryImpl
import com.raindropstudio.coshare.data.repository.RoomCacheCleaner
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.repository.LedgerRepository
import com.raindropstudio.coshare.domain.repository.LocalCacheCleaner
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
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
  abstract fun bindBiometricCapabilityChecker(impl: BiometricAuthenticator): BiometricCapabilityChecker

  @Binds
  @Singleton
  abstract fun bindDevicePushRegistrar(impl: CoShareNotificationHelper): DevicePushRegistrar

  @Binds
  @Singleton
  abstract fun bindAuthRemoteDataSource(impl: CoShareAuthRemoteDataSource): AuthRemoteDataSource

  @Binds
  @Singleton
  abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

  @Binds
  @Singleton
  abstract fun bindProjectRemoteDataSource(impl: CoShareProjectRemoteDataSource): ProjectRemoteDataSource

  @Binds
  @Singleton
  abstract fun bindProjectRepository(impl: ProjectRepositoryImpl): ProjectRepository

  @Binds
  @Singleton
  abstract fun bindLedgerRemoteDataSource(impl: CoShareLedgerRemoteDataSource): LedgerRemoteDataSource

  @Binds
  @Singleton
  abstract fun bindLedgerRepository(impl: LedgerRepositoryImpl): LedgerRepository

  @Binds
  @Singleton
  abstract fun bindChatRemoteDataSource(impl: CoShareChatRemoteDataSource): ChatRemoteDataSource

  @Binds
  @Singleton
  abstract fun bindChatRealtimeSource(impl: SupabaseChatRealtimeSource): ChatRealtimeSource

  @Binds
  @Singleton
  abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

  @Binds
  @Singleton
  abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler

  @Binds
  @Singleton
  abstract fun bindNetworkConnectivityChecker(
    impl: AndroidNetworkConnectivityChecker,
  ): NetworkConnectivityChecker

  @Binds
  @Singleton
  abstract fun bindReceiptFileStorage(impl: ReceiptPhotoStorage): ReceiptFileStorage

  @Binds
  @Singleton
  abstract fun bindLocalCacheCleaner(impl: RoomCacheCleaner): LocalCacheCleaner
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
      context.preferencesDataStoreFile(
        "coshare_secure_auth_${com.raindropstudio.coshare.BuildConfig.FLAVOR_ENV}",
      )
    }
}
