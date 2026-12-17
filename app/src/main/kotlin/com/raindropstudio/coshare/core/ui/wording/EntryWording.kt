package com.raindropstudio.coshare.core.ui.wording

import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntry
import com.raindropstudio.coshare.domain.model.LedgerEntryType

/**
 * Plain-language description of what an entry means for the people in a project.
 *
 * Shared-business projects speak in everyday words only; the double-entry detail stays in the
 * backend and audit log. Project types aimed at finance-savvy users can later provide their own
 * wording (and detail screens) here without touching the shared-business screens.
 */
object EntryWording {

  fun meaning(entry: LedgerEntry): UiText {
    val name = (entry.attributedMemberName ?: entry.createdByName)
      .trim()
      .substringBefore(' ')
      .ifBlank { entry.createdByName }
    return when (entry.entryType) {
      LedgerEntryType.CAPITAL_DEPOSIT -> UiText.StringResource(R.string.wording_capital_deposit, name)
      LedgerEntryType.EXPENSE -> when (entry.custody) {
        CustodyType.PERSONAL -> UiText.StringResource(R.string.wording_expense_personal, name)
        CustodyType.HELD_CASH -> UiText.StringResource(R.string.wording_expense_held, name)
        else -> UiText.StringResource(R.string.wording_expense_project_cash)
      }
      LedgerEntryType.INCOME -> when (entry.custody) {
        CustodyType.HELD_CASH -> UiText.StringResource(R.string.wording_income_held, name)
        else -> UiText.StringResource(R.string.wording_income_project_cash)
      }
      LedgerEntryType.HANDOVER -> UiText.StringResource(R.string.wording_handover, name)
      LedgerEntryType.ADVANCE_REPAYMENT -> UiText.StringResource(R.string.wording_advance_repayment, name)
      LedgerEntryType.ADVANCE_TO_CAPITAL -> UiText.StringResource(R.string.wording_advance_to_capital, name)
      LedgerEntryType.CAPITAL_SETTLEMENT -> UiText.StringResource(R.string.wording_capital_settlement, name)
      LedgerEntryType.PROFIT_DISTRIBUTION -> UiText.StringResource(R.string.wording_profit_distribution, name)
      LedgerEntryType.SEAT_CLAIM -> UiText.StringResource(R.string.wording_seat_claim, name)
      LedgerEntryType.REVERSAL -> UiText.StringResource(R.string.wording_reversal)
    }
  }
}
