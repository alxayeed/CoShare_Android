package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.data.local.preferences.UserPreferencesDataSource
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
  private val dataSource: UserPreferencesDataSource,
) : PreferencesRepository {
  override val preferences: Flow<UserPreferences> = dataSource.preferences

  override suspend fun setThemePreference(theme: ThemePreference) =
    dataSource.setThemePreference(theme)

  override suspend fun setFontSizeScale(scale: FontSizeScale) =
    dataSource.setFontSizeScale(scale)

  override suspend fun setPushNotificationsEnabled(enabled: Boolean) =
    dataSource.setPushNotificationsEnabled(enabled)

  override suspend fun setBiometricLockEnabled(enabled: Boolean) =
    dataSource.setBiometricLockEnabled(enabled)

  override suspend fun setDefaultFeedView(style: FeedViewStyle) =
    dataSource.setDefaultFeedView(style)

  override suspend fun setDefaultCurrency(currencyCode: String) =
    dataSource.setDefaultCurrency(currencyCode)

  override suspend fun markOnboardingCompleted(userId: String) =
    dataSource.markOnboardingCompleted(userId)

  override suspend fun markTourCompleted(userId: String) =
    dataSource.markTourCompleted(userId)
}
