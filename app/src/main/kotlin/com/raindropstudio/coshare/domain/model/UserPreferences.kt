package com.raindropstudio.coshare.domain.model

enum class ThemePreference {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class FontSizeScale {
  SMALL,
  MEDIUM,
  LARGE,
}

enum class FeedViewStyle {
  MEMO,
  CARDS,
}

data class UserPreferences(
  val themePreference: ThemePreference = ThemePreference.SYSTEM,
  val fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
  val pushNotificationsEnabled: Boolean = true,
  val biometricLockEnabled: Boolean = false,
  val defaultFeedView: FeedViewStyle = FeedViewStyle.MEMO,
  val defaultCurrency: String = CurrencyCatalog.DEFAULT_CODE,
  val hasCompletedOnboarding: Boolean = false,
  val completedOnboardingUserIds: Set<String> = emptySet(),
  /** Accounts that have already finished or skipped the "Take the tour" walkthrough. */
  val completedTourUserIds: Set<String> = emptySet(),
)
