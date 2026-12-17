package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.remote.dto.InvitePartnerDto
import com.raindropstudio.coshare.data.remote.dto.PendingInviteDto
import com.raindropstudio.coshare.data.remote.dto.ProjectOverviewDto
import com.raindropstudio.coshare.data.remote.dto.ProjectsOverviewDto
import com.raindropstudio.coshare.domain.model.ProjectStatus
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectMapperTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun decodesNumericAndStringDecimalsAndMapsBigDecimal() {
    val raw = """
      {
        "portfolio_net_position": 80900.5,
        "projects": [
          {
            "id": "p-1",
            "name": "Bogra Agro Batch 01",
            "description": "Seasonal venture",
            "project_type": "shared_business",
            "currency": "BDT",
            "color_hex": "#0891B2",
            "target_capital": 100000,
            "target_end_date": "2027-04-30",
            "status": "active",
            "role_name": "Organizer",
            "member_count": 4,
            "vault_balance": "48500.00",
            "total_expenses": "21500.00",
            "my_net_position": 26400
          }
        ],
        "pending_invites": []
      }
    """.trimIndent()

    val dto = json.decodeFromString(ProjectsOverviewDto.serializer(), raw)
    assertEquals("80900.5", dto.portfolioNetPosition)
    val model = dto.projects.single().toDomain()
    assertEquals(ProjectStatus.ACTIVE, model.status)
    assertEquals(BigDecimal("100000.00"), model.targetCapital)
    assertEquals(LocalDate.of(2027, 4, 30), model.targetEndDate)
    assertEquals(BigDecimal("48500.00"), model.vaultBalance)
    assertEquals(BigDecimal("21500.00"), model.totalExpenses)
    assertEquals(BigDecimal("26400.00"), model.myNetPosition)
  }

  @Test
  fun pendingInvite_roundTripsThroughEntityWithPartners() {
    val dto = PendingInviteDto(
      memberId = "m-1",
      projectId = "p-2",
      projectName = "Gazipur Dairy Pool",
      description = "12 dairy cows",
      currency = "BDT",
      colorHex = "#0D9488",
      targetCapital = "100000",
      targetEndDate = "2027-04-30",
      memberCount = 5,
      partners = listOf(
        InvitePartnerDto(userId = "u-1", fullName = "Rahim Uddin", roleName = "Organizer"),
      ),
    )

    val entity = dto.toEntity(json)
    val domain = entity.toDomain(json)

    assertEquals("Gazipur Dairy Pool", domain.projectName)
    assertEquals(1, domain.partners.size)
    assertEquals("Rahim Uddin", domain.partners.single().fullName)
    assertEquals(BigDecimal("100000.00"), domain.targetCapital)
  }

  @Test
  fun projectOverviewEntity_roundTripsWithoutPrecisionLoss() {
    val dto = ProjectOverviewDto(
      id = "p-3",
      name = "Cold Storage",
      currency = "BDT",
      colorHex = "#4F46E5",
      vaultBalance = "112000.25",
      totalExpenses = "45600.50",
      myNetPosition = "31000.75",
    )
    val model = dto.toEntity(sortOrder = 0, syncedAtMs = 1234L).toDomain()
    assertEquals(BigDecimal("112000.25"), model.vaultBalance)
    assertEquals(BigDecimal("45600.50"), model.totalExpenses)
    assertEquals(BigDecimal("31000.75"), model.myNetPosition)
  }
}
