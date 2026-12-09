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

enum class ChatViewStyle {
  BLENDED,
  BUBBLES,
  THREAD,
}

data class UserPreferences(
  val themePreference: ThemePreference = ThemePreference.LIGHT,
  val fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
  val pushNotificationsEnabled: Boolean = true,
  val biometricLockEnabled: Boolean = false,
  val defaultFeedView: FeedViewStyle = FeedViewStyle.MEMO,
  val chatStyle: ChatViewStyle = ChatViewStyle.BLENDED,
  val hasCompletedOnboarding: Boolean = false,
  val completedOnboardingUserIds: Set<String> = emptySet(),
)
