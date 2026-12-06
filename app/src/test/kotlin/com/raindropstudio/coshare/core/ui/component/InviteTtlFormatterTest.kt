package com.raindropstudio.coshare.core.ui.component

import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class InviteTtlFormatterTest {

  private val now = Instant.parse("2026-12-06T12:00:00Z")

  @Test
  fun pastOrZeroRemaining_returnsExpired() {
    val result = InviteTtlFormatter.toUiText(now, now) as UiText.StringResource
    assertEquals(R.string.invite_ttl_expired, result.resId)

    val pastResult = InviteTtlFormatter.toUiText(now.minus(5, ChronoUnit.MINUTES), now) as UiText.StringResource
    assertEquals(R.string.invite_ttl_expired, pastResult.resId)
  }

  @Test
  fun underOneHourRemaining_returnsExpiresSoon() {
    val result = InviteTtlFormatter.toUiText(now.plus(45, ChronoUnit.MINUTES), now) as UiText.StringResource
    assertEquals(R.string.invite_ttl_soon, result.resId)
  }

  @Test
  fun underTwentyFourHoursRemaining_returnsHours() {
    val result = InviteTtlFormatter.toUiText(now.plus(8, ChronoUnit.HOURS), now) as UiText.StringResource
    assertEquals(R.string.invite_ttl_hours, result.resId)
    assertEquals(8L, result.args.single())
  }

  @Test
  fun multiDayRemaining_roundsUpPartialDays() {
    val sevenDaysMinusMinute = now.plus(7, ChronoUnit.DAYS).minus(1, ChronoUnit.MINUTES)
    val result = InviteTtlFormatter.toUiText(sevenDaysMinusMinute, now) as UiText.StringResource
    assertEquals(R.string.invite_ttl_days, result.resId)
    assertEquals(7L, result.args.single())
  }
}
