package com.raindropstudio.coshare.domain.usecase

import com.raindropstudio.coshare.domain.model.MemberSummary
import com.raindropstudio.coshare.domain.model.MembershipStatus
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewCapitalSettlementUseCaseTest {

  private val useCase = PreviewCapitalSettlementUseCase()

  @Test
  fun computesBeforeAndAfterCapitalsAndGapsAccurately() {
    val tanvir = MemberSummary(
      memberId = "m-1",
      userId = "u-1",
      fullName = "Tanvir Rahman",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Organizer",
      capital = BigDecimal("21500.00"),
      profitShare = BigDecimal("3700.00"),
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal("1200.00"),
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("26400.00"),
      capitalGap = BigDecimal("1500.00"),
    )
    val karim = MemberSummary(
      memberId = "m-3",
      userId = "u-3",
      fullName = "Karim Mia",
      avatarUrl = null,
      status = MembershipStatus.ACTIVE,
      roleName = "Partner",
      capital = BigDecimal("18500.00"),
      profitShare = BigDecimal("3100.00"),
      drawings = BigDecimal.ZERO,
      advancesOwed = BigDecimal.ZERO,
      cashHeld = BigDecimal.ZERO,
      netPosition = BigDecimal("21600.00"),
      capitalGap = BigDecimal("-1500.00"),
    )

    val preview = useCase(receiver = tanvir, payer = karim, amount = BigDecimal("1500.00"))

    assertEquals(BigDecimal("20000.00"), preview.receiverCapitalAfter)
    assertEquals(BigDecimal("0.00"), preview.receiverGapAfter)
    assertEquals(BigDecimal("20000.00"), preview.payerCapitalAfter)
    assertEquals(BigDecimal("0.00"), preview.payerGapAfter)
  }
}
