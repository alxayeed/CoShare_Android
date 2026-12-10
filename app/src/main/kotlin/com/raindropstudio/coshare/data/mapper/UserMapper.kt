package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.remote.dto.UserDto
import com.raindropstudio.coshare.domain.model.User
import java.time.Instant

fun UserDto.toDomain(): User = User(
  id = id,
  email = email,
  phoneCountryCode = phoneCountryCode,
  phone = phone,
  fullName = fullName,
  bio = bio,
  avatarUrl = avatarUrl,
  createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
  tourCompleted = tourCompleted,
)
