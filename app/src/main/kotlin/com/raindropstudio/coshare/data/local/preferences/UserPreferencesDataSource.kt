package com.raindropstudio.coshare.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.raindropstudio.coshare.domain.model.CurrencyCatalog
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UserPreferences
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class UserPreferencesDataSource @Inject constructor(
  @param:Named("userPrefsStore") private val dataStore: DataStore<Preferences>,
) {
  val preferences: Flow<UserPreferences> =
    dataStore.data.map { prefs ->
      val completedUsers = prefs[KEY_COMPLETED_ONBOARDING_USERS] ?: emptySet()
      val hasCompleted = prefs[KEY_HAS_COMPLETED_ONBOARDING] ?: completedUsers.isNotEmpty()
      UserPreferences(
        themePreference = enumValueOrDefault(prefs[KEY_THEME], ThemePreference.SYSTEM),
        fontSizeScale = enumValueOrDefault(prefs[KEY_FONT_SIZE], FontSizeScale.MEDIUM),
        pushNotificationsEnabled = prefs[KEY_PUSH_ENABLED] ?: true,
        biometricLockEnabled = prefs[KEY_BIOMETRIC_ENABLED] ?: false,
        defaultFeedView = enumValueOrDefault(prefs[KEY_FEED_VIEW], FeedViewStyle.MEMO),
        defaultCurrency = prefs[KEY_DEFAULT_CURRENCY]?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
          ?: CurrencyCatalog.DEFAULT_CODE,
        hasCompletedOnboarding = hasCompleted,
        completedOnboardingUserIds = completedUsers,
        completedTourUserIds = prefs[KEY_COMPLETED_TOUR_USERS] ?: emptySet(),
      )
    }

  suspend fun setThemePreference(theme: ThemePreference) {
    dataStore.edit { it[KEY_THEME] = theme.name }
  }

  suspend fun setFontSizeScale(scale: FontSizeScale) {
    dataStore.edit { it[KEY_FONT_SIZE] = scale.name }
  }

  suspend fun setPushNotificationsEnabled(enabled: Boolean) {
    dataStore.edit { it[KEY_PUSH_ENABLED] = enabled }
  }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    dataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setDefaultFeedView(style: FeedViewStyle) {
    dataStore.edit { it[KEY_FEED_VIEW] = style.name }
  }

  suspend fun setDefaultCurrency(currencyCode: String) {
    val clean = currencyCode.trim().uppercase()
    if (clean.isEmpty()) return
    dataStore.edit { it[KEY_DEFAULT_CURRENCY] = clean }
  }

  suspend fun markOnboardingCompleted(userId: String) {
    dataStore.edit { prefs ->
      prefs[KEY_HAS_COMPLETED_ONBOARDING] = true
      if (userId.isNotBlank()) {
        val current = prefs[KEY_COMPLETED_ONBOARDING_USERS] ?: emptySet()
        prefs[KEY_COMPLETED_ONBOARDING_USERS] = current + userId
      }
    }
  }

  suspend fun markTourCompleted(userId: String) {
    if (userId.isBlank()) return
    dataStore.edit { prefs ->
      val current = prefs[KEY_COMPLETED_TOUR_USERS] ?: emptySet()
      prefs[KEY_COMPLETED_TOUR_USERS] = current + userId
    }
  }

  private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T =
    raw?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

  private companion object {
    val KEY_THEME = stringPreferencesKey("theme_preference")
    val KEY_FONT_SIZE = stringPreferencesKey("font_size_scale")
    val KEY_PUSH_ENABLED = booleanPreferencesKey("push_notifications_enabled")
    val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
    val KEY_FEED_VIEW = stringPreferencesKey("default_feed_view")
    val KEY_DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
    val KEY_HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    val KEY_COMPLETED_ONBOARDING_USERS = stringSetPreferencesKey("completed_onboarding_user_ids")
    val KEY_COMPLETED_TOUR_USERS = stringSetPreferencesKey("completed_tour_user_ids")
  }
}
