package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyFormatterTest {

  @Test
  fun format_bdtAndSouthAsianCurrenciesUseSouthAsianCommaGrouping() {
    assertEquals("৳ 1,25,000", MoneyFormatter.format(BigDecimal("125000.00"), "BDT"))
    assertEquals("৳ 48,500", MoneyFormatter.format(BigDecimal("48500"), "BDT"))
    assertEquals("৳ 500", MoneyFormatter.format(BigDecimal("500.00"), "BDT"))
    assertEquals("₹ 1,25,000", MoneyFormatter.format(BigDecimal("125000"), "INR"))
    assertEquals("₨ 1,25,000", MoneyFormatter.format(BigDecimal("125000"), "PKR"))
    assertEquals("Rs 1,25,000", MoneyFormatter.format(BigDecimal("125000"), "LKR"))
    assertEquals("रू 1,25,000", MoneyFormatter.format(BigDecimal("125000"), "NPR"))
  }

  @Test
  fun format_preservesNonZeroDecimalsAndSigns() {
    assertEquals("+৳ 1,500.75", MoneyFormatter.format(BigDecimal("1500.75"), "BDT", includeSign = true))
    assertEquals("-৳ 2,340.50", MoneyFormatter.format(BigDecimal("-2340.50"), "BDT", includeSign = true))
  }

  @Test
  fun format_internationalCurrenciesUseThreeDigitGroupingAndSymbols() {
    assertEquals("$ 125,000", MoneyFormatter.format(BigDecimal("125000"), "USD"))
    assertEquals("€ 125,000", MoneyFormatter.format(BigDecimal("125000"), "EUR"))
    assertEquals("£ 125,000", MoneyFormatter.format(BigDecimal("125000"), "GBP"))
    assertEquals("د.إ 125,000", MoneyFormatter.format(BigDecimal("125000"), "AED"))
    assertEquals("¥ 125,000", MoneyFormatter.format(BigDecimal("125000"), "JPY"))
    assertEquals("₦ 125,000", MoneyFormatter.format(BigDecimal("125000"), "NGN"))
    assertEquals("R$ 125,000", MoneyFormatter.format(BigDecimal("125000"), "BRL"))
  }

  @Test
  fun currencyCatalog_contains42GlobalCurrenciesAndSupportsSearch() {
    assertEquals(42, CurrencyCatalog.all.size)
    assertEquals(6, CurrencyCatalog.popular.size)
    assertTrue(CurrencyCatalog.search("Bangladesh").any { it.code == "BDT" })
    assertTrue(CurrencyCatalog.search("dirham").any { it.code == "AED" })
    assertTrue(CurrencyCatalog.search("mxn").any { it.code == "MXN" })
    assertEquals("USD", CurrencyCatalog.getOrDefault("UNKNOWN", "USD").code)
  }

  @Test
  fun parseOrNull_stripsCommasAndScalesToTwoDecimals() {
    val parsed = MoneyFormatter.parseOrNull("25,000.5")
    assertEquals(BigDecimal("25000.50"), parsed)
    assertNull(MoneyFormatter.parseOrNull("  "))
    assertNull(MoneyFormatter.parseOrNull("abc"))
  }
}
