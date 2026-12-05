package com.raindropstudio.coshare.domain.usecase

import com.raindropstudio.coshare.domain.model.CapitalSettlementPreview
import com.raindropstudio.coshare.domain.model.MemberSummary
import java.math.BigDecimal
import javax.inject.Inject

class PreviewCapitalSettlementUseCase @Inject constructor() {

  operator fun invoke(
    receiver: MemberSummary,
    payer: MemberSummary,
    amount: BigDecimal,
  ): CapitalSettlementPreview {
    // Server debits 3010 on actor (receiver) and credits 3010 on target_member (payer),
    // keeping total project capital & average active capital constant.
    return CapitalSettlementPreview(
      receiverName = receiver.fullName,
      payerName = payer.fullName,
      amount = amount,
      receiverCapitalBefore = receiver.capital,
      receiverCapitalAfter = receiver.capital - amount,
      receiverGapBefore = receiver.capitalGap,
      receiverGapAfter = receiver.capitalGap - amount,
      payerCapitalBefore = payer.capital,
      payerCapitalAfter = payer.capital + amount,
      payerGapBefore = payer.capitalGap,
      payerGapAfter = payer.capitalGap + amount,
    )
  }
}
