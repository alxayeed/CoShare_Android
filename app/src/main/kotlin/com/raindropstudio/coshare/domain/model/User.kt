package com.raindropstudio.coshare.domain.model

import java.time.Instant

data class User(
  val id: String,
  val email: String?,
  val phoneCountryCode: String?,
  val phone: String?,
  val fullName: String,
  val bio: String?,
  val avatarUrl: String?,
  val createdAt: Instant,
) {
  val initials: String
    get() =
      fullName
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "CS" }
}
