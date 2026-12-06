package com.raindropstudio.coshare.core.ui.component

import androidx.compose.runtime.Composable
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import java.time.Duration
import java.time.Instant

object InviteTtlFormatter {
  fun toUiText(expiresAt: Instant, now: Instant = Instant.now()): UiText {
    val minutes = Duration.between(now, expiresAt).toMinutes()
    if (minutes <= 0L) {
      return UiText.StringResource(R.string.invite_ttl_expired)
    }
    val hours = minutes / 60L
    if (hours < 1L) {
      return UiText.StringResource(R.string.invite_ttl_soon)
    }
    if (hours < 24L) {
      return UiText.StringResource(R.string.invite_ttl_hours, hours)
    }
    val days = (minutes + 1439L) / 1440L
    return UiText.StringResource(R.string.invite_ttl_days, days)
  }
}

@Composable
fun formatInviteTtl(expiresAt: Instant?): String? =
  expiresAt?.let { InviteTtlFormatter.toUiText(it).asString() }
