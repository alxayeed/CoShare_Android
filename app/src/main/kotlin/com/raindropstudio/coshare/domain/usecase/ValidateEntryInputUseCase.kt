package com.raindropstudio.coshare.domain.usecase

import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.EntryValidationError
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import java.math.BigDecimal
import javax.inject.Inject

class ValidateEntryInputUseCase @Inject constructor() {

  operator fun invoke(
    entryType: LedgerEntryType,
    custody: CustodyType?,
    amount: BigDecimal?,
    description: String,
    currentUserId: String?,
    targetMemberId: String?,
  ): List<EntryValidationError> {
    val errors = mutableListOf<EntryValidationError>()

    if (amount == null || amount <= BigDecimal.ZERO) {
      errors += EntryValidationError.AMOUNT_NOT_POSITIVE
    } else if (amount > MAX_LEDGER_AMOUNT) {
      errors += EntryValidationError.AMOUNT_TOO_LARGE
    }
    if (description.trim().isEmpty()) {
      errors += EntryValidationError.DESCRIPTION_REQUIRED
    }

    when (entryType) {
      LedgerEntryType.EXPENSE -> {
        if (custody !in setOf(CustodyType.VAULT, CustodyType.PERSONAL, CustodyType.HELD_CASH)) {
          errors += EntryValidationError.INVALID_EXPENSE_CUSTODY
        }
      }
      LedgerEntryType.INCOME -> {
        if (custody !in setOf(CustodyType.VAULT, CustodyType.HELD_CASH)) {
          errors += EntryValidationError.INVALID_INCOME_CUSTODY
        }
      }
      LedgerEntryType.CAPITAL_SETTLEMENT -> {
        if (targetMemberId.isNullOrBlank()) {
          errors += EntryValidationError.TARGET_PARTNER_REQUIRED
        } else if (targetMemberId == currentUserId) {
          errors += EntryValidationError.TARGET_PARTNER_CANNOT_BE_SELF
        }
      }
      LedgerEntryType.PROFIT_DISTRIBUTION -> {
        if (targetMemberId.isNullOrBlank()) {
          errors += EntryValidationError.TARGET_PARTNER_REQUIRED
        }
      }
      else -> Unit
    }

    return errors
  }

  companion object {
    // Matches PostgreSQL NUMERIC(15, 2) max magnitude (13 integer + 2 fractional digits, capped at 12 for safety)
    val MAX_LEDGER_AMOUNT: BigDecimal = BigDecimal("999999999999.99")
  }
}
