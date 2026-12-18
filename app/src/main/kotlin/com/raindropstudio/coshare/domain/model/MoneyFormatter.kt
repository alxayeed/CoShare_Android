package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyFormatter {
  private val plainDecimalRegex = Regex("^[+-]?\\d+(\\.\\d+)?$")

  fun parseOrNull(raw: String?, scale: Int = 2): BigDecimal? {
    val cleaned = raw?.trim()?.replace(",", "") ?: return null
    if (cleaned.isEmpty() || cleaned.length > 32) return null
    if (!plainDecimalRegex.matches(cleaned)) return null
    return cleaned.toBigDecimalOrNull()?.setScale(scale, RoundingMode.HALF_UP)
  }

  fun parseOrZero(raw: String?): BigDecimal =
    parseOrNull(raw) ?: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

  fun format(
    amount: BigDecimal,
    currency: String = "BDT",
    includeSign: Boolean = false,
    omitTrailingZeroDecimals: Boolean = true,
  ): String {
    val decimals = CurrencyCatalog.decimalDigitsFor(currency)
    val normalized = amount.setScale(decimals, RoundingMode.HALF_UP)
    val isNegative = normalized < BigDecimal.ZERO
    val absVal = normalized.abs()
    val signPrefix = when {
      isNegative -> "-"
      includeSign && normalized > BigDecimal.ZERO -> "+"
      else -> ""
    }
    val symbol = currencySymbol(currency)

    val plain = absVal.toPlainString()
    val parts = plain.split(".")
    val integerPart = parts[0]
    val fractionalPart = parts.getOrNull(1).orEmpty()

    val grouped = if (CurrencyCatalog.findByCode(currency)?.useSouthAsianGrouping == true) {
      formatSouthAsianGrouping(integerPart)
    } else {
      formatInternationalGrouping(integerPart)
    }

    val allZeroFractional = fractionalPart.isEmpty() || fractionalPart.all { it == '0' }
    val formattedNumber = if (decimals == 0 || (omitTrailingZeroDecimals && allZeroFractional)) {
      grouped
    } else {
      "$grouped.$fractionalPart"
    }

    return "$signPrefix$symbol $formattedNumber"
  }

  fun currencySymbol(currency: String): String =
    CurrencyCatalog.findByCode(currency)?.symbol ?: currency.uppercase()

  private fun formatSouthAsianGrouping(digits: String): String {
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    val rest = digits.dropLast(3)
    val pairs = rest.reversed().chunked(2).joinToString(",").reversed()
    return "$pairs,$lastThree"
  }

  private fun formatInternationalGrouping(digits: String): String {
    if (digits.length <= 3) return digits
    return digits.reversed().chunked(3).joinToString(",").reversed()
  }
}
