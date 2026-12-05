package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.remote.dto.UserDto
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class UserMapperTest {

  @Test
  fun toDomain_mapsAllFieldsAndInitials() {
    val dto = UserDto(
      id = "u-1",
      email = "tanvir@gmail.com",
      phoneCountryCode = "+880",
      phone = "1711-000000",
      fullName = "Tanvir Rahman",
      bio = "Agro & seasonal commodity partner",
      avatarUrl = null,
      createdAt = "2026-11-12T10:15:30Z",
    )

    val domain = dto.toDomain()
    assertEquals("u-1", domain.id)
    assertEquals("Tanvir Rahman", domain.fullName)
    assertEquals("TR", domain.initials)
    assertEquals("+880", domain.phoneCountryCode)
    assertEquals(Instant.parse("2026-11-12T10:15:30Z"), domain.createdAt)
  }

  @Test
  fun toDomain_fallsBackToEpochOnInvalidTimestamp() {
    val dto = UserDto(
      id = "u-2",
      fullName = "Karim",
      createdAt = "not-a-timestamp",
    )

    val domain = dto.toDomain()
    assertEquals(Instant.EPOCH, domain.createdAt)
    assertEquals("K", domain.initials)
  }
}
