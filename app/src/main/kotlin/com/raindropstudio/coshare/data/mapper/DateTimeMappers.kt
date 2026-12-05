package com.raindropstudio.coshare.data.mapper

import java.time.Instant
import java.time.OffsetDateTime

fun parseInstantOrNull(raw: String?): Instant? {
  val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
  val isoNormalized = if (trimmed.length > 10 && trimmed[10] == ' ') {
    trimmed.substring(0, 10) + 'T' + trimmed.substring(11)
  } else {
    trimmed
  }
  return runCatching { OffsetDateTime.parse(isoNormalized).toInstant() }
    .recoverCatching { Instant.parse(isoNormalized) }
    .getOrNull()
}
