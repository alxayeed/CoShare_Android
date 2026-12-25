package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.local.db.entity.ProjectDetailsEntity
import com.raindropstudio.coshare.data.local.db.entity.ProjectMemberEntity
import com.raindropstudio.coshare.data.remote.dto.AuditLogDto
import com.raindropstudio.coshare.data.remote.dto.CreateInviteResponseDto
import com.raindropstudio.coshare.data.remote.dto.PendingEmailInviteDto
import com.raindropstudio.coshare.data.remote.dto.PermissionInfoDto
import com.raindropstudio.coshare.data.remote.dto.ProjectCapitalSummaryDto
import com.raindropstudio.coshare.data.remote.dto.ProjectDetailsDto
import com.raindropstudio.coshare.data.remote.dto.ProjectMemberDto
import com.raindropstudio.coshare.data.remote.dto.ProjectRoleDto
import com.raindropstudio.coshare.data.remote.dto.UnclaimedPlaceholderSeatDto
import com.raindropstudio.coshare.domain.model.AuditLogItem
import com.raindropstudio.coshare.domain.model.MembershipStatus
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.PendingEmailInvite
import com.raindropstudio.coshare.domain.model.PermissionInfo
import com.raindropstudio.coshare.domain.model.ProjectDetails
import com.raindropstudio.coshare.domain.model.ProjectInviteResult
import com.raindropstudio.coshare.domain.model.ProjectMember
import com.raindropstudio.coshare.domain.model.ProjectRole
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.model.UnclaimedPlaceholderSeat
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

fun ProjectDetailsDto.toDetailsEntity(json: Json, syncedAtMs: Long): ProjectDetailsEntity =
  ProjectDetailsEntity(
    projectId = id,
    name = name,
    description = description,
    projectType = projectType,
    currency = currency,
    colorHex = colorHex,
    partnerCount = partnerCount,
    coverPhotoKey = coverPhotoKey,
    targetCapital = targetCapital,
    targetEndDate = targetEndDate,
    inviteCode = inviteCode,
    inviteCodeExpiresAtIso = inviteCodeExpiresAt,
    status = status,
    createdBy = createdBy,
    myUserId = myUserId,
    myPermissionsJson = json.encodeToString(ListSerializer(String.serializer()), myPermissions),
    emailInvitesJson = json.encodeToString(ListSerializer(PendingEmailInviteDto.serializer()), emailInvites),
    unclaimedSeatsJson = json.encodeToString(ListSerializer(UnclaimedPlaceholderSeatDto.serializer()), unclaimedSeats),
    rolesJson = json.encodeToString(ListSerializer(ProjectRoleDto.serializer()), roles),
    allPermissionsJson = json.encodeToString(ListSerializer(PermissionInfoDto.serializer()), allPermissions),
    updatedAtEpochMs = syncedAtMs,
  )

fun ProjectDetailsDto.toMemberEntities(
  capitalSummary: ProjectCapitalSummaryDto? = null,
): List<ProjectMemberEntity> {
  val totalCapital = MoneyFormatter.parseOrZero(capitalSummary?.totalCapital)
  val capByUserId = capitalSummary?.members?.associateBy { it.userId }.orEmpty()
  return members.mapIndexed { index, member ->
    val capStr = capByUserId[member.userId]?.capital
    val capDec = MoneyFormatter.parseOrNull(capStr)
    val sharePct = if (capDec != null && totalCapital > BigDecimal.ZERO) {
      capDec.multiply(BigDecimal("100"))
        .divide(totalCapital, 1, RoundingMode.HALF_UP)
        .toPlainString()
    } else {
      null
    }
    ProjectMemberEntity(
      memberId = member.memberId,
      projectId = id,
      userId = member.userId,
      fullName = member.fullName,
      email = member.email,
      avatarUrl = member.avatarUrl,
      roleId = member.roleId,
      roleName = member.roleName,
      status = member.status,
      joinedAtIso = member.joinedAt,
      inviteExpiresAtIso = member.inviteExpiresAt,
      capital = capStr,
      sharePercent = sharePct,
      sortOrder = index,
    )
  }
}

fun ProjectDetailsEntity.toDomain(
  members: List<ProjectMemberEntity>,
  json: Json,
): ProjectDetails {
  val parsedPerms = runCatching {
    json.decodeFromString(ListSerializer(String.serializer()), myPermissionsJson).toSet()
  }.getOrDefault(emptySet())
  val parsedRoles = runCatching {
    json.decodeFromString(ListSerializer(ProjectRoleDto.serializer()), rolesJson).map { it.toDomain() }
  }.getOrDefault(emptyList())
  val parsedAllPerms = runCatching {
    json.decodeFromString(ListSerializer(PermissionInfoDto.serializer()), allPermissionsJson).map { it.toDomain() }
  }.getOrDefault(emptyList())
  val parsedEmailInvites = runCatching {
    json.decodeFromString(ListSerializer(PendingEmailInviteDto.serializer()), emailInvitesJson).map { it.toDomain() }
  }.getOrDefault(emptyList())
  val parsedUnclaimedSeats = runCatching {
    json.decodeFromString(ListSerializer(UnclaimedPlaceholderSeatDto.serializer()), unclaimedSeatsJson).map { it.toDomain() }
  }.getOrDefault(emptyList())

  return ProjectDetails(
    id = projectId,
    name = name,
    description = description,
    projectType = projectType,
    currency = currency,
    colorHex = colorHex,
    partnerCount = partnerCount,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    inviteCode = inviteCode,
    inviteCodeExpiresAt = parseInstantOrNull(inviteCodeExpiresAtIso),
    status = if (status.equals("archived", ignoreCase = true)) {
      ProjectStatus.ARCHIVED
    } else {
      ProjectStatus.ACTIVE
    },
    createdBy = createdBy,
    myUserId = myUserId,
    myPermissions = parsedPerms,
    members = members.map { it.toDomain() },
    pendingEmailInvites = parsedEmailInvites,
    unclaimedSeats = parsedUnclaimedSeats,
    roles = parsedRoles,
    allPermissions = parsedAllPerms,
  )
}

fun ProjectDetailsDto.toDomain(
  capitalSummary: ProjectCapitalSummaryDto? = null,
): ProjectDetails {
  val totalCapital = MoneyFormatter.parseOrZero(capitalSummary?.totalCapital)
  val capByUserId = capitalSummary?.members?.associateBy { it.userId }.orEmpty()
  return ProjectDetails(
    id = id,
    name = name,
    description = description,
    projectType = projectType,
    currency = currency,
    colorHex = colorHex,
    partnerCount = partnerCount,
    coverPhotoKey = coverPhotoKey,
    targetCapital = MoneyFormatter.parseOrNull(targetCapital),
    targetEndDate = targetEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    inviteCode = inviteCode,
    inviteCodeExpiresAt = parseInstantOrNull(inviteCodeExpiresAt),
    status = if (status.equals("archived", ignoreCase = true)) {
      ProjectStatus.ARCHIVED
    } else {
      ProjectStatus.ACTIVE
    },
    createdBy = createdBy,
    myUserId = myUserId,
    myPermissions = myPermissions.toSet(),
    members = members.map { member ->
      val capDec = MoneyFormatter.parseOrNull(capByUserId[member.userId]?.capital)
      val sharePct = if (capDec != null && totalCapital > BigDecimal.ZERO) {
        capDec.multiply(BigDecimal("100")).divide(totalCapital, 1, RoundingMode.HALF_UP)
      } else {
        null
      }
      member.toDomain(capital = capDec, sharePercent = sharePct)
    },
    pendingEmailInvites = emailInvites.map { it.toDomain() },
    unclaimedSeats = unclaimedSeats.map { it.toDomain() },
    roles = roles.map { it.toDomain() },
    allPermissions = allPermissions.map { it.toDomain() },
  )
}

fun ProjectMemberDto.toDomain(
  capital: BigDecimal? = null,
  sharePercent: BigDecimal? = null,
): ProjectMember = ProjectMember(
  memberId = memberId,
  userId = userId,
  fullName = fullName,
  email = email,
  avatarUrl = avatarUrl,
  roleId = roleId,
  roleName = roleName,
  status = MembershipStatus.fromWire(status) ?: MembershipStatus.ACTIVE,
  joinedAt = parseInstantOrNull(joinedAt),
  inviteExpiresAt = parseInstantOrNull(inviteExpiresAt),
  capital = capital,
  sharePercent = sharePercent,
)

fun ProjectMemberEntity.toDomain(): ProjectMember =
  ProjectMember(
    memberId = memberId,
    userId = userId,
    fullName = fullName,
    email = email,
    avatarUrl = avatarUrl,
    roleId = roleId,
    roleName = roleName,
    status = MembershipStatus.fromWire(status) ?: MembershipStatus.ACTIVE,
    joinedAt = parseInstantOrNull(joinedAtIso),
    inviteExpiresAt = parseInstantOrNull(inviteExpiresAtIso),
    capital = MoneyFormatter.parseOrNull(capital),
    sharePercent = MoneyFormatter.parseOrNull(sharePercent),
  )

fun PendingEmailInviteDto.toDomain(): PendingEmailInvite =
  PendingEmailInvite(
    id = id,
    email = email,
    roleName = roleName,
    expiresAt = parseInstantOrNull(expiresAt) ?: Instant.EPOCH,
    createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
    placeholderSeatId = placeholderSeatId,
  )

fun UnclaimedPlaceholderSeatDto.toDomain(): UnclaimedPlaceholderSeat =
  UnclaimedPlaceholderSeat(
    id = id,
    seatNumber = seatNumber,
    label = label,
    capital = MoneyFormatter.parseOrZero(capital),
    waivedAmount = MoneyFormatter.parseOrZero(waivedAmount),
  )

fun ProjectRoleDto.toDomain(): ProjectRole =
  ProjectRole(
    id = id,
    name = name,
    isSystemDefault = isSystemDefault,
    permissions = permissions.toSet(),
  )

fun PermissionInfoDto.toDomain(): PermissionInfo =
  PermissionInfo(
    key = key,
    description = description,
    module = module,
  )

fun CreateInviteResponseDto.toDomain(): ProjectInviteResult =
  ProjectInviteResult(
    inviteCode = inviteCode,
    invitedUserId = invitedUserId,
    inviteCodeExpiresAt = parseInstantOrNull(inviteCodeExpiresAt),
    pendingRegistration = pendingRegistration,
    emailInviteId = emailInviteId,
    expiresAt = parseInstantOrNull(expiresAt),
  )

fun AuditLogDto.toDomain(): AuditLogItem =
  AuditLogItem(
    id = id,
    actorId = actorId,
    actorName = actorName,
    action = action,
    entityType = entityType,
    entityId = entityId,
    beforeStateSummary = beforeState.formatAuditStateSummary(other = afterState),
    afterStateSummary = afterState.formatAuditStateSummary(other = beforeState),
    createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
  )

private val IgnoredAuditKeys = setOf(
  "id",
  "project_id",
  "created_by",
  "created_at",
  "updated_at",
  "settings",
  "invite_code",
)

private fun JsonObject?.formatAuditStateSummary(other: JsonObject? = null): String? {
  if (this == null || isEmpty()) return null
  val filtered = entries
    .filterNot { it.key in IgnoredAuditKeys }
    .let { list ->
      if (other != null) {
        val changed = list.filter { (key, value) -> other[key] != value }
        changed.ifEmpty { list }
      } else {
        list
      }
    }
    .take(4)

  return filtered
    .joinToString(" · ") { (key, value) ->
      val cleanKey = key.replace('_', ' ')
      val cleanValue = when (value) {
        is JsonPrimitive -> value.content
        else -> value.toString()
      }
      "$cleanKey: $cleanValue"
    }
    .takeIf { it.isNotBlank() }
}
