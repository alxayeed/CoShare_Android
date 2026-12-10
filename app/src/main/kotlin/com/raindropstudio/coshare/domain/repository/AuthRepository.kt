package com.raindropstudio.coshare.domain.repository

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
  val authState: StateFlow<AuthState>

  suspend fun signInWithGoogle(idToken: String, nonce: String? = null): AppResult<User>

  suspend fun signInDev(email: String, fullName: String): AppResult<User>

  suspend fun refreshProfile(): AppResult<User>

  suspend fun updateProfile(
    fullName: String? = null,
    phoneCountryCode: String? = null,
    phone: String? = null,
    bio: String? = null,
    avatarUrl: String? = null,
  ): AppResult<User>

  suspend fun registerDeviceToken(fcmToken: String): AppResult<Unit>

  /** Tells the server this account has been shown the tour, so it is not offered again anywhere. */
  suspend fun markTourCompleted(): AppResult<Unit>

  suspend fun signOut(): AppResult<Unit>

  suspend fun deleteAccount(): AppResult<Unit>
}
