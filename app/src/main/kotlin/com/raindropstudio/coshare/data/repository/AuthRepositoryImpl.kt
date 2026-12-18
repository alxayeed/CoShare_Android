package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.core.security.StoredSession
import com.raindropstudio.coshare.core.security.TokenStore
import com.raindropstudio.coshare.data.di.ApplicationScope
import com.raindropstudio.coshare.data.mapper.toDomain
import com.raindropstudio.coshare.data.remote.dto.AuthSessionDto
import com.raindropstudio.coshare.data.remote.dto.DevAuthRequest
import com.raindropstudio.coshare.data.remote.dto.EmailLoginRequest
import com.raindropstudio.coshare.data.remote.dto.EmailOnlyRequest
import com.raindropstudio.coshare.data.remote.dto.RegisterRequest
import com.raindropstudio.coshare.data.remote.dto.GoogleAuthRequest
import com.raindropstudio.coshare.data.remote.dto.RegisterDeviceRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProfileRequest
import com.raindropstudio.coshare.data.remote.dto.UserDto
import com.raindropstudio.coshare.data.remote.safeCall
import com.raindropstudio.coshare.data.remote.source.AuthRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.User
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.LocalCacheCleaner
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json

@Singleton
class AuthRepositoryImpl @Inject constructor(
  private val remoteDataSource: AuthRemoteDataSource,
  private val tokenStore: TokenStore,
  private val localCacheCleaner: LocalCacheCleaner,
  private val json: Json,
  @param:ApplicationScope applicationScope: CoroutineScope,
) : AuthRepository {

  override val authState: StateFlow<AuthState> =
    tokenStore.sessionFlow
      .map { session ->
        val cachedJson = session?.cachedUserJson
        val userDto = cachedJson?.let { raw ->
          runCatching { json.decodeFromString<UserDto>(raw) }.getOrNull()
        }
        if (session != null && userDto != null) {
          AuthState.Authenticated(userDto.toDomain())
        } else {
          AuthState.Unauthenticated
        }
      }
      .stateIn(
        scope = applicationScope,
        started = SharingStarted.Eagerly,
        initialValue = AuthState.Loading,
      )

  override suspend fun signInWithGoogle(idToken: String, nonce: String?): AppResult<User> =
    safeCall(json) {
      val sessionDto = remoteDataSource.signInWithGoogle(GoogleAuthRequest(idToken = idToken, nonce = nonce))
      clearCacheForNewSession(sessionDto.user.id)
      persistSession(sessionDto)
      sessionDto.user.toDomain()
    }

  override suspend fun signInDev(email: String, fullName: String): AppResult<User> =
    safeCall(json) {
      val sessionDto = remoteDataSource.signInDev(DevAuthRequest(email = email, fullName = fullName))
      clearCacheForNewSession(sessionDto.user.id)
      persistSession(sessionDto)
      sessionDto.user.toDomain()
    }

  override suspend fun signInAsGuest(): AppResult<User> =
    safeCall(json) {
      val sessionDto = remoteDataSource.signInAsGuest()
      clearCacheForNewSession(sessionDto.user.id)
      persistSession(sessionDto)
      sessionDto.user.toDomain()
    }

  override suspend fun registerWithEmail(email: String, password: String, fullName: String): AppResult<User?> =
    safeCall(json) {
      val res = remoteDataSource.register(RegisterRequest(email = email, password = password, fullName = fullName))
      val access = res.accessToken
      val refresh = res.refreshToken
      val user = res.user
      if (access != null && refresh != null && user != null) {
        val session = AuthSessionDto(accessToken = access, refreshToken = refresh, expiresIn = res.expiresIn, user = user)
        clearCacheForNewSession(session.user.id)
        persistSession(session)
        session.user.toDomain()
      } else {
        null
      }
    }

  override suspend fun signInWithEmail(email: String, password: String): AppResult<User> =
    safeCall(json) {
      val sessionDto = remoteDataSource.signInWithEmail(EmailLoginRequest(email = email, password = password))
      clearCacheForNewSession(sessionDto.user.id)
      persistSession(sessionDto)
      sessionDto.user.toDomain()
    }

  override suspend fun resendConfirmation(email: String): AppResult<Unit> =
    safeCall(json) { remoteDataSource.resendConfirmation(EmailOnlyRequest(email)) }

  override suspend fun forgotPassword(email: String): AppResult<Unit> =
    safeCall(json) { remoteDataSource.forgotPassword(EmailOnlyRequest(email)) }

  override suspend fun refreshProfile(): AppResult<User> =
    safeCall(json) {
      val userDto = remoteDataSource.getMyProfile()
      tokenStore.updateCachedUserJson(json.encodeToString(UserDto.serializer(), userDto))
      userDto.toDomain()
    }

  override suspend fun updateProfile(
    fullName: String?,
    phoneCountryCode: String?,
    phone: String?,
    bio: String?,
    avatarUrl: String?,
  ): AppResult<User> =
    safeCall(json) {
      val updated = remoteDataSource.updateMyProfile(
        UpdateProfileRequest(
          fullName = fullName,
          phoneCountryCode = phoneCountryCode,
          phone = phone,
          bio = bio,
          avatarUrl = avatarUrl,
        ),
      )
      tokenStore.updateCachedUserJson(json.encodeToString(UserDto.serializer(), updated))
      updated.toDomain()
    }

  override suspend fun registerDeviceToken(fcmToken: String): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.registerDevice(RegisterDeviceRequest(fcmToken = fcmToken))
    }

  override suspend fun markTourCompleted(): AppResult<Unit> =
    safeCall(json) { remoteDataSource.markTourCompleted() }

  override suspend fun signOut(): AppResult<Unit> {
    val remoteRes = safeCall(json) { remoteDataSource.logout() }
    localCacheCleaner.clearAll()
    tokenStore.clearSession()
    return if (remoteRes is AppResult.Error) AppResult.Success(Unit) else remoteRes
  }

  override suspend fun deleteAccount(): AppResult<Unit> =
    safeCall(json) {
      remoteDataSource.deleteMyAccount()
      localCacheCleaner.clearAll()
      tokenStore.clearSession()
    }

  private suspend fun clearCacheForNewSession(newUserId: String) {
    val previousUserId = tokenStore.getSession()?.userId
    if (previousUserId != null && previousUserId == newUserId) {
      localCacheCleaner.clearCachedDataPreservingOutbox()
    } else {
      localCacheCleaner.clearAll()
    }
  }

  private suspend fun persistSession(dto: AuthSessionDto) {
    val serializedUser = json.encodeToString(UserDto.serializer(), dto.user)
    tokenStore.saveSession(
      StoredSession(
        accessToken = dto.accessToken,
        refreshToken = dto.refreshToken,
        expiresAtEpochSeconds = (System.currentTimeMillis() / 1000L) + dto.expiresIn,
        userId = dto.user.id,
        cachedUserJson = serializedUser,
      ),
    )
  }
}
