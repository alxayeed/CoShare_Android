package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {

  @Test
  fun format_bdtUsesSouthAsianCommaGrouping() {
    assertEquals("৳ 1,25,000", MoneyFormatter.format(BigDecimal("125000.00"), "BDT"))
    assertEquals("৳ 48,500", MoneyFormatter.format(BigDecimal("48500"), "BDT"))
    assertEquals("৳ 500", MoneyFormatter.format(BigDecimal("500.00"), "BDT"))
  }

  @Test
  fun format_preservesNonZeroDecimalsAndSigns() {
    assertEquals("+৳ 1,500.75", MoneyFormatter.format(BigDecimal("1500.75"), "BDT", includeSign = true))
    assertEquals("-৳ 2,340.50", MoneyFormatter.format(BigDecimal("-2340.50"), "BDT", includeSign = true))
  }

  @Test
  fun format_usdUsesThreeDigitGrouping() {
    assertEquals("$ 125,000", MoneyFormatter.format(BigDecimal("125000"), "USD"))
  }

  @Test
  fun parseOrNull_stripsCommasAndScalesToTwoDecimals() {
    val parsed = MoneyFormatter.parseOrNull("25,000.5")
    assertEquals(BigDecimal("25000.50"), parsed)
    assertNull(MoneyFormatter.parseOrNull("  "))
    assertNull(MoneyFormatter.parseOrNull("abc"))
  }
}
