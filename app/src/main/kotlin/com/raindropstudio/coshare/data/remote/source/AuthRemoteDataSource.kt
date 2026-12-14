package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.data.remote.CoShareApiClient
import com.raindropstudio.coshare.data.remote.dto.AuthSessionDto
import com.raindropstudio.coshare.data.remote.dto.DevAuthRequest
import com.raindropstudio.coshare.data.remote.dto.EmailLoginRequest
import com.raindropstudio.coshare.data.remote.dto.EmailOnlyRequest
import com.raindropstudio.coshare.data.remote.dto.RegisterRequest
import com.raindropstudio.coshare.data.remote.dto.RegisterResponseDto
import com.raindropstudio.coshare.data.remote.dto.GoogleAuthRequest
import com.raindropstudio.coshare.data.remote.dto.RegisterDeviceRequest
import com.raindropstudio.coshare.data.remote.dto.UpdateProfileRequest
import com.raindropstudio.coshare.data.remote.dto.UserDto
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRemoteDataSource {
  suspend fun signInWithGoogle(request: GoogleAuthRequest): AuthSessionDto

  suspend fun signInDev(request: DevAuthRequest): AuthSessionDto

  suspend fun signInAsGuest(): AuthSessionDto =
    throw UnsupportedOperationException("Guest sign-in not implemented")

  suspend fun register(request: RegisterRequest): RegisterResponseDto

  suspend fun signInWithEmail(request: EmailLoginRequest): AuthSessionDto

  suspend fun resendConfirmation(request: EmailOnlyRequest)

  suspend fun forgotPassword(request: EmailOnlyRequest)

  suspend fun getMyProfile(): UserDto

  suspend fun updateMyProfile(request: UpdateProfileRequest): UserDto

  suspend fun registerDevice(request: RegisterDeviceRequest)

  suspend fun logout()

  suspend fun deleteMyAccount()

  suspend fun markTourCompleted()
}

@Singleton
class CoShareAuthRemoteDataSource @Inject constructor(
  private val apiClient: CoShareApiClient,
) : AuthRemoteDataSource {
  override suspend fun signInWithGoogle(request: GoogleAuthRequest): AuthSessionDto =
    apiClient.postPublic("/v1/auth/google", request)

  override suspend fun signInDev(request: DevAuthRequest): AuthSessionDto =
    apiClient.postPublic("/v1/auth/dev", request)

  override suspend fun signInAsGuest(): AuthSessionDto =
    apiClient.postPublic("/v1/auth/guest", emptyMap<String, String>())

  override suspend fun register(request: RegisterRequest): RegisterResponseDto =
    apiClient.postPublic("/v1/auth/register", request)

  override suspend fun signInWithEmail(request: EmailLoginRequest): AuthSessionDto =
    apiClient.postPublic("/v1/auth/login", request)

  override suspend fun resendConfirmation(request: EmailOnlyRequest) {
    apiClient.postPublicUnit("/v1/auth/resend-confirmation", request)
  }

  override suspend fun forgotPassword(request: EmailOnlyRequest) {
    apiClient.postPublicUnit("/v1/auth/forgot-password", request)
  }

  override suspend fun getMyProfile(): UserDto =
    apiClient.get("/v1/users/me")

  override suspend fun updateMyProfile(request: UpdateProfileRequest): UserDto =
    apiClient.patch("/v1/users/me", request)

  override suspend fun registerDevice(request: RegisterDeviceRequest) {
    apiClient.putUnit("/v1/users/me/devices", request)
  }

  override suspend fun logout() {
    apiClient.postEmptyUnit("/v1/auth/logout")
  }

  override suspend fun deleteMyAccount() {
    apiClient.deleteUnit("/v1/users/me")
  }

  override suspend fun markTourCompleted() {
    apiClient.postEmptyUnit("/v1/users/me/tour-completed")
  }
}
