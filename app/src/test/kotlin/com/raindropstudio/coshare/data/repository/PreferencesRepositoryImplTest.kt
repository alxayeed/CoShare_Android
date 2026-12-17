package com.raindropstudio.coshare.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.raindropstudio.coshare.data.local.preferences.UserPreferencesDataSource
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.UserPreferences
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreferencesRepositoryImplTest {

  @get:Rule
  val tmpFolder = TemporaryFolder()

  @Test
  fun updatesPreferencesIndividuallyAndPersistsDefaults() = runTest {
    val ds = PreferenceDataStoreFactory.create {
      File(tmpFolder.newFolder(), "test_prefs.preferences_pb")
    }
    val repo = PreferencesRepositoryImpl(UserPreferencesDataSource(ds))

    assertEquals(UserPreferences(), repo.preferences.first())

    repo.setThemePreference(ThemePreference.DARK)
    repo.setFontSizeScale(FontSizeScale.LARGE)
    repo.setPushNotificationsEnabled(enabled = false)
    repo.setBiometricLockEnabled(enabled = true)
    repo.setDefaultFeedView(FeedViewStyle.CARDS)
    repo.setDefaultCurrency("usd")
    repo.markOnboardingCompleted("user-42")
    repo.markTourCompleted("user-42")
    repo.markTourCompleted("")

    assertEquals(
      UserPreferences(
        themePreference = ThemePreference.DARK,
        fontSizeScale = FontSizeScale.LARGE,
        pushNotificationsEnabled = false,
        biometricLockEnabled = true,
        defaultFeedView = FeedViewStyle.CARDS,
        defaultCurrency = "USD",
        hasCompletedOnboarding = true,
        completedOnboardingUserIds = setOf("user-42"),
        completedTourUserIds = setOf("user-42"),
      ),
      repo.preferences.first(),
    )
  }
}
