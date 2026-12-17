package com.raindropstudio.coshare.feature.auth

import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.FeedViewStyle
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference
import com.raindropstudio.coshare.domain.model.User
import com.raindropstudio.coshare.domain.model.UserPreferences
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

  private val dispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun signInScreen_isShownDirectlyWithNoIntroSlides() = runTest {
    val vm = AuthViewModel(FakeAuthRepository(), FakePreferencesRepository())
    advanceUntilIdle()

    assertTrue(vm.uiState.value.isPreferencesLoaded)
  }

  @Test
  fun submitDevSignIn_validatesEmptyInputAndCallsRepository() = runTest {
    val repo = FakeAuthRepository()
    val vm = AuthViewModel(repo, FakePreferencesRepository())

    vm.onAction(AuthAction.UpdateDevEmail("   "))
    vm.onAction(AuthAction.SubmitDevSignIn)
    assertTrue(vm.uiState.value.errorMessage is UiText.StringResource)
    assertEquals(
      R.string.auth_dev_validation_empty,
      (vm.uiState.value.errorMessage as UiText.StringResource).resId,
    )

    vm.onAction(AuthAction.SelectDevPreset(DevPresetAccounts[1]))
    vm.onAction(AuthAction.SubmitDevSignIn)
    advanceUntilIdle()

    assertFalse(vm.uiState.value.isSigningIn)
    assertNull(vm.uiState.value.errorMessage)
    assertEquals("rahim@coshare.test", repo.lastDevEmail)
  }

  @Test
  fun register_withShortPassword_isRejectedBeforeCallingServer() = runTest {
    val repo = FakeAuthRepository()
    val vm = AuthViewModel(repo, FakePreferencesRepository())
    vm.onAction(AuthAction.OpenEmailAuth)
    vm.onAction(AuthAction.SetEmailMode(EmailAuthMode.REGISTER))
    vm.onAction(AuthAction.UpdateEmailName("Reviewer"))
    vm.onAction(AuthAction.UpdateEmailAddress("reviewer@example.com"))
    vm.onAction(AuthAction.UpdateEmailPassword("short"))
    vm.onAction(AuthAction.SubmitEmailAuth)
    advanceUntilIdle()
    assertEquals(R.string.auth_email_password_short, (vm.uiState.value.emailError as UiText.StringResource).resId)
    assertEquals(null, repo.lastRegisterEmail)
  }

  @Test
  fun register_whenEmailMustBeConfirmed_showsCheckInboxAndSwitchesToSignIn() = runTest {
    val repo = FakeAuthRepository()
    val vm = AuthViewModel(repo, FakePreferencesRepository())
    vm.onAction(AuthAction.OpenEmailAuth)
    vm.onAction(AuthAction.SetEmailMode(EmailAuthMode.REGISTER))
    vm.onAction(AuthAction.UpdateEmailName("Reviewer"))
    vm.onAction(AuthAction.UpdateEmailAddress("reviewer@example.com"))
    vm.onAction(AuthAction.UpdateEmailPassword("longenough1"))
    vm.onAction(AuthAction.SubmitEmailAuth)
    advanceUntilIdle()
    val state = vm.uiState.value
    assertEquals("reviewer@example.com", repo.lastRegisterEmail)
    assertEquals(EmailAuthMode.SIGN_IN, state.emailMode)
    assertTrue(state.showEmailDialog)
    assertTrue(state.canResendConfirmation)
    assertEquals(R.string.auth_email_check_inbox, (state.emailInfo as UiText.StringResource).resId)
  }

  @Test
  fun signInWithEmail_unconfirmedAccount_offersResend() = runTest {
    val repo = FakeAuthRepository(nextError = AppError.Forbidden("Please confirm your email first."))
    val vm = AuthViewModel(repo, FakePreferencesRepository())
    vm.onAction(AuthAction.OpenEmailAuth)
    vm.onAction(AuthAction.UpdateEmailAddress("reviewer@example.com"))
    vm.onAction(AuthAction.UpdateEmailPassword("longenough1"))
    vm.onAction(AuthAction.SubmitEmailAuth)
    advanceUntilIdle()
    assertTrue(vm.uiState.value.canResendConfirmation)
  }

  @Test
  fun submitGoogleToken_surfacesMappedErrorOnFailure() = runTest {
    val repo = FakeAuthRepository(nextError = AppError.NetworkUnavailable)
    val vm = AuthViewModel(repo, FakePreferencesRepository())

    vm.onAction(AuthAction.SubmitGoogleToken(idToken = "id-tok", nonce = "nonce-1"))
    advanceUntilIdle()

    assertFalse(vm.uiState.value.isSigningIn)
    val msg = vm.uiState.value.errorMessage as UiText.StringResource
    assertEquals(R.string.error_network_unavailable, msg.resId)
  }

  private class FakePreferencesRepository : PreferencesRepository {
    private val flow = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = flow

    override suspend fun setThemePreference(theme: ThemePreference) = Unit
    override suspend fun setFontSizeScale(scale: FontSizeScale) = Unit
    override suspend fun setPushNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
    override suspend fun setDefaultFeedView(style: FeedViewStyle) = Unit
    override suspend fun setDefaultCurrency(currencyCode: String) = Unit
    override suspend fun markOnboardingCompleted(userId: String) {
      flow.update {
        it.copy(
          hasCompletedOnboarding = true,
          completedOnboardingUserIds = it.completedOnboardingUserIds + userId,
        )
      }
    }

    override suspend fun markTourCompleted(userId: String) {
      flow.update { it.copy(completedTourUserIds = it.completedTourUserIds + userId) }
    }
  }

  private class FakeAuthRepository(
    private val nextError: AppError? = null,
  ) : AuthRepository {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    override val authState: StateFlow<AuthState> = _authState

    var lastDevEmail: String? = null

    private val sampleUser = User(
      id = "u1",
      email = "tanvir@coshare.test",
      phoneCountryCode = null,
      phone = null,
      fullName = "Tanvir Rahman",
      bio = null,
      avatarUrl = null,
      createdAt = Instant.EPOCH,
    )

    override suspend fun signInWithGoogle(idToken: String, nonce: String?): AppResult<User> {
      if (nextError != null) return AppResult.Error(nextError)
      _authState.value = AuthState.Authenticated(sampleUser)
      return AppResult.Success(sampleUser)
    }

    override suspend fun signInDev(email: String, fullName: String): AppResult<User> {
      lastDevEmail = email
      if (nextError != null) return AppResult.Error(nextError)
      val user = sampleUser.copy(email = email, fullName = fullName)
      _authState.value = AuthState.Authenticated(user)
      return AppResult.Success(user)
    }

    var registerReturnsUser = false
    var lastRegisterEmail: String? = null

    override suspend fun registerWithEmail(email: String, password: String, fullName: String): AppResult<User?> {
      lastRegisterEmail = email
      if (nextError != null) return AppResult.Error(nextError)
      return AppResult.Success(if (registerReturnsUser) sampleUser else null)
    }

    override suspend fun signInWithEmail(email: String, password: String): AppResult<User> {
      if (nextError != null) return AppResult.Error(nextError)
      _authState.value = AuthState.Authenticated(sampleUser)
      return AppResult.Success(sampleUser)
    }

    override suspend fun resendConfirmation(email: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun forgotPassword(email: String): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun refreshProfile(): AppResult<User> = AppResult.Success(sampleUser)

    override suspend fun updateProfile(
      fullName: String?,
      phoneCountryCode: String?,
      phone: String?,
      bio: String?,
      avatarUrl: String?,
    ): AppResult<User> = AppResult.Success(sampleUser)

    override suspend fun registerDeviceToken(fcmToken: String) = AppResult.Success(Unit)
    override suspend fun markTourCompleted(): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun signOut(): AppResult<Unit> {
      _authState.value = AuthState.Unauthenticated
      return AppResult.Success(Unit)
    }

    override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)
  }
}
