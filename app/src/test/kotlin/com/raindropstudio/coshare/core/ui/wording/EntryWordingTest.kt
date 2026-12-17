package com.raindropstudio.coshare.core.ui.wording

import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.feature.ledger.sampleLedgerEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class EntryWordingTest {

  private fun resOf(type: LedgerEntryType, custody: CustodyType?): Int {
    val text = EntryWording.meaning(
      sampleLedgerEntry().copy(entryType = type, custody = custody, attributedMemberName = "Rahim Uddin"),
    )
    return (text as UiText.StringResource).resId
  }

  @Test
  fun everyEntryTypeHasPlainLanguageMeaning() {
    assertEquals(R.string.wording_capital_deposit, resOf(LedgerEntryType.CAPITAL_DEPOSIT, CustodyType.VAULT))
    assertEquals(R.string.wording_expense_project_cash, resOf(LedgerEntryType.EXPENSE, CustodyType.VAULT))
    assertEquals(R.string.wording_expense_personal, resOf(LedgerEntryType.EXPENSE, CustodyType.PERSONAL))
    assertEquals(R.string.wording_expense_held, resOf(LedgerEntryType.EXPENSE, CustodyType.HELD_CASH))
    assertEquals(R.string.wording_income_project_cash, resOf(LedgerEntryType.INCOME, CustodyType.VAULT))
    assertEquals(R.string.wording_income_held, resOf(LedgerEntryType.INCOME, CustodyType.HELD_CASH))
    assertEquals(R.string.wording_handover, resOf(LedgerEntryType.HANDOVER, null))
    assertEquals(R.string.wording_advance_repayment, resOf(LedgerEntryType.ADVANCE_REPAYMENT, null))
    assertEquals(R.string.wording_advance_to_capital, resOf(LedgerEntryType.ADVANCE_TO_CAPITAL, null))
    assertEquals(R.string.wording_capital_settlement, resOf(LedgerEntryType.CAPITAL_SETTLEMENT, null))
    assertEquals(R.string.wording_profit_distribution, resOf(LedgerEntryType.PROFIT_DISTRIBUTION, null))
    assertEquals(R.string.wording_seat_claim, resOf(LedgerEntryType.SEAT_CLAIM, null))
    assertEquals(R.string.wording_reversal, resOf(LedgerEntryType.REVERSAL, null))
  }

  @Test
  fun usesPartnersFirstNameAndNoAccountingJargon() {
    val text = EntryWording.meaning(
      sampleLedgerEntry().copy(
        entryType = LedgerEntryType.EXPENSE,
        custody = CustodyType.PERSONAL,
        attributedMemberName = "Rahim Uddin",
      ),
    ) as UiText.StringResource
    assertEquals("Rahim", text.args.single())
  }
}
