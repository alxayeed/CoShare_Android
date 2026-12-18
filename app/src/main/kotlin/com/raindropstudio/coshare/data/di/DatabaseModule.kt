package com.raindropstudio.coshare.data.di

import android.content.Context
import androidx.room.Room
import com.raindropstudio.coshare.BuildConfig
import com.raindropstudio.coshare.data.local.db.CoShareDatabase
import com.raindropstudio.coshare.data.local.db.dao.ChatDao
import com.raindropstudio.coshare.data.local.db.dao.LedgerDao
import com.raindropstudio.coshare.data.local.db.dao.ProjectDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

  @Provides
  @Singleton
  fun provideDatabase(@ApplicationContext context: Context): CoShareDatabase =
    Room.databaseBuilder(
      context,
      CoShareDatabase::class.java,
      "coshare_${BuildConfig.FLAVOR_ENV}.db",
    ).apply {
      if (BuildConfig.DEBUG) {
        fallbackToDestructiveMigration(dropAllTables = true)
      }
    }.build()

  @Provides
  fun provideProjectDao(db: CoShareDatabase): ProjectDao = db.projectDao()

  @Provides
  fun provideLedgerDao(db: CoShareDatabase): LedgerDao = db.ledgerDao()

  @Provides
  fun provideChatDao(db: CoShareDatabase): ChatDao = db.chatDao()
}
