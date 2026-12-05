package com.raindropstudio.coshare.domain.usecase

import com.raindropstudio.coshare.domain.model.CustodyType
import com.raindropstudio.coshare.domain.model.EntryValidationError
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateEntryInputUseCaseTest {

  private val useCase = ValidateEntryInputUseCase()

  @Test
  fun rejectsZeroAmountAndEmptyDescription() {
    val errors = useCase(
      entryType = LedgerEntryType.CAPITAL_DEPOSIT,
      custody = CustodyType.VAULT,
      amount = BigDecimal.ZERO,
      description = "   ",
      currentUserId = "u-1",
      targetMemberId = null,
    )

    assertTrue(errors.contains(EntryValidationError.AMOUNT_NOT_POSITIVE))
    assertTrue(errors.contains(EntryValidationError.DESCRIPTION_REQUIRED))
  }

  @Test
  fun acceptsValidExpenseWithPersonalCustody() {
    val errors = useCase(
      entryType = LedgerEntryType.EXPENSE,
      custody = CustodyType.PERSONAL,
      amount = BigDecimal("1200.50"),
      description = "Bought 4 bags of urea",
      currentUserId = "u-1",
      targetMemberId = null,
    )

    assertTrue(errors.isEmpty())
  }

  @Test
  fun rejectsIncomeWithPersonalCustody() {
    val errors = useCase(
      entryType = LedgerEntryType.INCOME,
      custody = CustodyType.PERSONAL,
      amount = BigDecimal("5000"),
      description = "Batch A sale",
      currentUserId = "u-1",
      targetMemberId = null,
    )

    assertEquals(listOf(EntryValidationError.INVALID_INCOME_CUSTODY), errors)
  }

  @Test
  fun rejectsSelfSettlementAndRequiresDistinctPartner() {
    val selfError = useCase(
      entryType = LedgerEntryType.CAPITAL_SETTLEMENT,
      custody = null,
      amount = BigDecimal("1500"),
      description = "Settlement",
      currentUserId = "u-1",
      targetMemberId = "u-1",
    )
    assertEquals(listOf(EntryValidationError.TARGET_PARTNER_CANNOT_BE_SELF), selfError)

    val missingPartner = useCase(
      entryType = LedgerEntryType.CAPITAL_SETTLEMENT,
      custody = null,
      amount = BigDecimal("1500"),
      description = "Settlement",
      currentUserId = "u-1",
      targetMemberId = null,
    )
    assertEquals(listOf(EntryValidationError.TARGET_PARTNER_REQUIRED), missingPartner)
  }
}
