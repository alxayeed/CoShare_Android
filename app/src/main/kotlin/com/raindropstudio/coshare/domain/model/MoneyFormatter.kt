package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyFormatter {
  fun parseOrNull(raw: String?): BigDecimal? {
    val cleaned = raw?.trim()?.replace(",", "") ?: return null
    if (cleaned.isEmpty()) return null
    return cleaned.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)
  }

  fun parseOrZero(raw: String?): BigDecimal =
    parseOrNull(raw) ?: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

  fun format(
    amount: BigDecimal,
    currency: String = "BDT",
    includeSign: Boolean = false,
    omitTrailingZeroDecimals: Boolean = true,
  ): String {
    val normalized = amount.setScale(2, RoundingMode.HALF_UP)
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
    val fractionalPart = parts.getOrNull(1) ?: "00"

    val grouped = if (currency.equals("BDT", ignoreCase = true) || currency.equals("INR", ignoreCase = true)) {
      formatSouthAsianGrouping(integerPart)
    } else {
      formatInternationalGrouping(integerPart)
    }

    val formattedNumber = if (omitTrailingZeroDecimals && fractionalPart == "00") {
      grouped
    } else {
      "$grouped.$fractionalPart"
    }

    return "$signPrefix$symbol $formattedNumber"
  }

  fun currencySymbol(currency: String): String = when (currency.uppercase()) {
    "BDT" -> "৳"
    "USD" -> "$"
    "EUR" -> "€"
    "GBP" -> "£"
    "INR" -> "₹"
    else -> currency.uppercase()
  }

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
