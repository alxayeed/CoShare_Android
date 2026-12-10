package com.raindropstudio.coshare.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GoogleAuthRequest(
  @SerialName("id_token") val idToken: String,
  val nonce: String? = null,
)

@Serializable
data class DevAuthRequest(
  val email: String,
  @SerialName("full_name") val fullName: String,
)

@Serializable
data class UpdateProfileRequest(
  @SerialName("full_name") val fullName: String? = null,
  @SerialName("phone_country_code") val phoneCountryCode: String? = null,
  val phone: String? = null,
  val bio: String? = null,
  @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class RegisterDeviceRequest(
  @SerialName("fcm_token") val fcmToken: String,
  val platform: String = "android",
)

@Serializable
data class UserDto(
  val id: String,
  val email: String? = null,
  @SerialName("phone_country_code") val phoneCountryCode: String? = null,
  val phone: String? = null,
  @SerialName("full_name") val fullName: String,
  val bio: String? = null,
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @SerialName("created_at") val createdAt: String,
  @SerialName("tour_completed") val tourCompleted: Boolean = false,
)

@Serializable
data class AuthSessionDto(
  @SerialName("access_token") val accessToken: String,
  @SerialName("refresh_token") val refreshToken: String,
  @SerialName("expires_in") val expiresIn: Long = 3600L,
  val user: UserDto,
)

@Serializable
data class RegisterRequest(
  val email: String,
  val password: String,
  @SerialName("full_name") val fullName: String,
)

@Serializable
data class EmailLoginRequest(
  val email: String,
  val password: String,
)

@Serializable
data class EmailOnlyRequest(
  val email: String,
)

/** Either a signed-in session (confirmation off) or `status = confirmation_required`. */
@Serializable
data class RegisterResponseDto(
  @SerialName("access_token") val accessToken: String? = null,
  @SerialName("refresh_token") val refreshToken: String? = null,
  @SerialName("expires_in") val expiresIn: Long = 3600L,
  val user: UserDto? = null,
  val status: String? = null,
)
