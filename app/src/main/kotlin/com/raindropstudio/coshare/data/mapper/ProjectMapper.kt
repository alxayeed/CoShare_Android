package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.local.db.entity.PendingInviteEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectEntity
import com.raindropstudio.coshare.data.remote.dto.CreateProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.InvitePartnerDto
import com.raindropstudio.coshare.data.remote.dto.InvitePreviewDto
import com.raindropstudio.coshare.data.remote.dto.JoinProjectResponseDto
import com.raindropstudio.coshare.data.remote.dto.PendingInviteDto
import com.raindropstudio.coshare.data.remote.dto.ProjectOverviewDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRowDto
import com.raindropstudio.coshare.domain.model.CreatedProjectResult
import com.raindropstudio.coshare.domain.model.InvitePartner
import com.raindropstudio.coshare.domain.model.InvitePreview
import com.raindropstudio.coshare.domain.model.JoinProjectResult
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.PendingInvite
import com.raindropstudio.coshare.domain.model.ProjectEditable
import com.raindropstudio.coshare.domain.model.ProjectOverview
import com.raindropstudio.coshare.domain.model.ProjectStatus
import java.time.LocalDate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

fun ProjectOverviewDto.toEntity(sortOrder: Int, syncedAtMs: Long): ProjectEntity =
  ProjectEntity(
    id = id,
    name = name,
    description = description,
    projectType = projectType,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = targetCapital,
    targetEndDate = targetEndDate,
    status = status,
    roleName = roleName,
    memberCount = memberCount,
    vaultBalance = vaultBalance,
    totalExpenses = totalExpenses,
    myNetPosition = myNetPosition,
    sortOrder = sortOrder,
    updatedAtEpochMs = syncedAtMs,
  )

fun ProjectEntity.toDomain(): ProjectOverview =
  ProjectOverview(
    id = id,
    name = name,
    description = description,
    projectType = projectType,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    status = if (status.equals("archived", ignoreCase = true)) {
      ProjectStatus.ARCHIVED
    } else {
      ProjectStatus.ACTIVE
    },
    roleName = roleName,
    memberCount = memberCount,
    vaultBalance = MoneyFormatter.parseOrZero(vaultBalance),
    totalExpenses = MoneyFormatter.parseOrZero(totalExpenses),
    myNetPosition = MoneyFormatter.parseOrZero(myNetPosition),
  )

fun ProjectOverviewDto.toDomain(): ProjectOverview =
  ProjectOverview(
    id = id,
    name = name,
    description = description,
    projectType = projectType,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    status = if (status.equals("archived", ignoreCase = true)) {
      ProjectStatus.ARCHIVED
    } else {
      ProjectStatus.ACTIVE
    },
    roleName = roleName,
    memberCount = memberCount,
    vaultBalance = MoneyFormatter.parseOrZero(vaultBalance),
    totalExpenses = MoneyFormatter.parseOrZero(totalExpenses),
    myNetPosition = MoneyFormatter.parseOrZero(myNetPosition),
  )

fun InvitePartnerDto.toDomain(): InvitePartner =
  InvitePartner(
    userId = userId,
    fullName = fullName,
    avatarUrl = avatarUrl,
    roleName = roleName,
  )

fun PendingInviteDto.toEntity(json: Json): PendingInviteEntity =
  PendingInviteEntity(
    memberId = memberId,
    projectId = projectId,
    projectName = projectName,
    description = description,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = targetCapital,
    targetEndDate = targetEndDate,
    expiresAtIso = expiresAt,
    memberCount = memberCount,
    partnersJson = json.encodeToString(ListSerializer(InvitePartnerDto.serializer()), partners),
  )

fun PendingInviteEntity.toDomain(json: Json): PendingInvite {
  val parsedPartners = runCatching {
    json.decodeFromString(ListSerializer(InvitePartnerDto.serializer()), partnersJson)
      .map { it.toDomain() }
  }.getOrDefault(emptyList())
  return PendingInvite(
    memberId = memberId,
    projectId = projectId,
    projectName = projectName,
    description = description,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    memberCount = memberCount,
    partners = parsedPartners,
    expiresAt = parseInstantOrNull(expiresAtIso),
  )
}

fun PendingInviteDto.toDomain(): PendingInvite =
  PendingInvite(
    memberId = memberId,
    projectId = projectId,
    projectName = projectName,
    description = description,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    memberCount = memberCount,
    partners = partners.map { it.toDomain() },
    expiresAt = parseInstantOrNull(expiresAt),
  )

fun PendingInvite.toInvitePreview(): InvitePreview =
  InvitePreview(
    projectId = projectId,
    projectName = projectName,
    description = description,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = targetCapital,
    targetEndDate = targetEndDate,
    myMembershipStatus = MembershipStatus.INVITED,
    partners = partners,
    memberId = memberId,
    expiresAt = expiresAt,
  )

fun InvitePreviewDto.toDomain(): InvitePreview =
  InvitePreview(
    projectId = projectId,
    projectName = projectName,
    description = description,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    myMembershipStatus = MembershipStatus.fromWire(myMembershipStatus),
    partners = partners.map { it.toDomain() },
    inviteCodeExpiresAt = parseInstantOrNull(inviteCodeExpiresAt),
  )

fun ProjectRowDto.toEditableDomain(): ProjectEditable =
  ProjectEditable(
    id = id,
    name = name,
    description = description,
    projectType = projectType,
    currency = currency,
    colorHex = colorHex,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    status = if (status.equals("archived", ignoreCase = true)) {
      ProjectStatus.ARCHIVED
    } else {
      ProjectStatus.ACTIVE
    },
    partnerCount = partnerCount,
  )

fun CreateProjectResponseDto.toDomain(): CreatedProjectResult =
  CreatedProjectResult(id = id, inviteCode = inviteCode)

fun JoinProjectResponseDto.toDomain(): JoinProjectResult =
  JoinProjectResult(projectId = projectId, projectName = projectName, memberId = memberId)
