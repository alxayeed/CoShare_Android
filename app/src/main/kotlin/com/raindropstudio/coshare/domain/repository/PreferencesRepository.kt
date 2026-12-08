package com.raindropstudio.coshare.domain.repository

import com.raindropstudio.coshare.domain.model.ChatViewStyle
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
  val preferences: Flow<UserPreferences>

  suspend fun setThemePreference(theme: ThemePreference)

  suspend fun setFontSizeScale(scale: FontSizeScale)

  suspend fun setPushNotificationsEnabled(enabled: Boolean)

  suspend fun setBiometricLockEnabled(enabled: Boolean)

  suspend fun setDefaultFeedView(style: FeedViewStyle)

  suspend fun setChatStyle(style: ChatViewStyle)

  suspend fun markOnboardingCompleted(userId: String)
}
