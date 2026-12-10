package com.raindropstudio.coshare.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.raindropstudio.coshare.core.security.StringEncryptor
import com.raindropstudio.coshare.core.security.TokenStore
import com.raindropstudio.coshare.data.remote.CoShareHttpException
import com.raindropstudio.coshare.data.remote.dto.AuthSessionDto
import com.raindropstudio.coshare.data.remote.dto.DevAuthRequest
import com.raindropstudio.coshare.data.remote.dto.GoogleAuthRequest
import com.raindropstudio.coshare.data.remote.dto.RegisterDeviceRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProfileRequest
import com.raindropstudio.coshare.data.remote.dto.UserDto
import com.raindropstudio.coshare.data.remote.source.AuthRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.repository.LocalCacheCleaner
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AuthRepositoryImplTest {

  @get:Rule
  val tmpFolder = TemporaryFolder()

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val noopCleaner = object : LocalCacheCleaner {
    override suspend fun clearAll() = Unit
  }

  private val passthroughEncryptor = object : StringEncryptor {
    override fun encrypt(plaintext: String): String = plaintext
    override fun decrypt(ciphertextBase64: String): String = ciphertextBase64
  }

  private fun createTokenStore(): TokenStore {
    val ds = PreferenceDataStoreFactory.create {
      File(tmpFolder.newFolder(), "auth_tokens.preferences_pb")
    }
    return TokenStore(ds, passthroughEncryptor, json)
  }

  @Test
  fun signInDev_persistsSessionAndTransitionsAuthState() = runTest {
    val tokenStore = createTokenStore()
    val fakeRemote = FakeAuthRemoteDataSource()
    val repo = AuthRepositoryImpl(
      remoteDataSource = fakeRemote,
      tokenStore = tokenStore,
      localCacheCleaner = noopCleaner,
      json = json,
      applicationScope = backgroundScope,
    )

    val initialResolved = repo.authState.first { it !is AuthState.Loading }
    assertEquals(AuthState.Unauthenticated, initialResolved)

    val result = repo.signInDev("tanvir@coshare.test", "Tanvir Rahman")
    assertTrue(result is AppResult.Success)
    assertEquals("Tanvir Rahman", (result as AppResult.Success).data.fullName)

    val authenticated = repo.authState.first { it is AuthState.Authenticated } as AuthState.Authenticated
    assertEquals("tanvir@coshare.test", authenticated.user.email)
    assertEquals("access-123", tokenStore.getSession()?.accessToken)

    repo.signOut()
    val signedOut = repo.authState.first { it is AuthState.Unauthenticated }
    assertEquals(AuthState.Unauthenticated, signedOut)
    assertNull(tokenStore.getSession())
  }

  @Test
  fun updateProfile_updatesCachedUserInTokenStore() = runTest {
    val tokenStore = createTokenStore()
    val fakeRemote = FakeAuthRemoteDataSource()
    val repo = AuthRepositoryImpl(
      remoteDataSource = fakeRemote,
      tokenStore = tokenStore,
      localCacheCleaner = noopCleaner,
      json = json,
      applicationScope = backgroundScope,
    )

    repo.signInWithGoogle("google-id-token", "nonce-1")
    val updated = repo.updateProfile(fullName = "Tanvir Updated", bio = "Dairy & Paddy")
    assertTrue(updated is AppResult.Success)
    assertEquals("Tanvir Updated", (updated as AppResult.Success).data.fullName)

    val currentAuth = repo.authState.first {
      it is AuthState.Authenticated && it.user.fullName == "Tanvir Updated"
    } as AuthState.Authenticated
    assertEquals("Dairy & Paddy", currentAuth.user.bio)
  }

  @Test
  fun signInWithGoogle_mapsUnauthorizedError() = runTest {
    val tokenStore = createTokenStore()
    val fakeRemote = FakeAuthRemoteDataSource(failGoogleAuth = true)
    val repo = AuthRepositoryImpl(
      remoteDataSource = fakeRemote,
      tokenStore = tokenStore,
      localCacheCleaner = noopCleaner,
      json = json,
      applicationScope = backgroundScope,
    )

    val result = repo.signInWithGoogle("bad-token")
    assertTrue(result is AppResult.Error && result.error == AppError.Unauthorized)
  }

  private class FakeAuthRemoteDataSource(
    private val failGoogleAuth: Boolean = false,
  ) : AuthRemoteDataSource {
    private var currentUser = UserDto(
      id = "user-1",
      email = "tanvir@coshare.test",
      phoneCountryCode = "+880",
      phone = "1711-000000",
      fullName = "Tanvir Rahman",
      bio = "Agro partner",
      avatarUrl = null,
      createdAt = "2026-12-05T10:00:00Z",
    )

    override suspend fun signInWithGoogle(request: GoogleAuthRequest): AuthSessionDto {
      if (failGoogleAuth) throw CoShareHttpException(401, "auth_failed", "Invalid token")
      return AuthSessionDto(
        accessToken = "access-123",
        refreshToken = "refresh-123",
        expiresIn = 3600L,
        user = currentUser,
      )
    }

    override suspend fun register(request: com.raindropstudio.coshare.data.remote.dto.RegisterRequest): com.raindropstudio.coshare.data.remote.dto.RegisterResponseDto = error("unused")
    override suspend fun signInWithEmail(request: com.raindropstudio.coshare.data.remote.dto.EmailLoginRequest): AuthSessionDto = error("unused")
    override suspend fun resendConfirmation(request: com.raindropstudio.coshare.data.remote.dto.EmailOnlyRequest) = Unit
    override suspend fun forgotPassword(request: com.raindropstudio.coshare.data.remote.dto.EmailOnlyRequest) = Unit
    override suspend fun signInDev(request: DevAuthRequest): AuthSessionDto {
      currentUser = currentUser.copy(email = request.email, fullName = request.fullName)
      return AuthSessionDto(
        accessToken = "access-123",
        refreshToken = "refresh-123",
        expiresIn = 3600L,
        user = currentUser,
      )
    }

    override suspend fun getMyProfile(): UserDto = currentUser

    override suspend fun updateMyProfile(request: UpdateProfileRequest): UserDto {
      currentUser = currentUser.copy(
        fullName = request.fullName ?: currentUser.fullName,
        phoneCountryCode = request.phoneCountryCode ?: currentUser.phoneCountryCode,
        phone = request.phone ?: currentUser.phone,
        bio = request.bio ?: currentUser.bio,
        avatarUrl = request.avatarUrl ?: currentUser.avatarUrl,
      )
      return currentUser
    }

    override suspend fun registerDevice(request: RegisterDeviceRequest) = Unit

    override suspend fun logout() = Unit

    override suspend fun deleteMyAccount() = Unit

    override suspend fun markTourCompleted() = Unit
  }
}
