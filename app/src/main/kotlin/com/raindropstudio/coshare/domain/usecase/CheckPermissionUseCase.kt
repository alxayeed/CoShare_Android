package com.raindropstudio.coshare.domain.usecase

import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectStatus
import javax.inject.Inject

class CheckPermissionUseCase @Inject constructor() {

  operator fun invoke(
    permissions: Set<String>,
    requiredPermission: String,
  ): Boolean = permissions.contains(requiredPermission)

  fun hasAny(
    permissions: Set<String>,
    vararg requiredPermissions: String,
  ): Boolean = requiredPermissions.any { permissions.contains(it) }

  fun canEditProject(
    permissions: Set<String>,
    projectStatus: ProjectStatus,
  ): Boolean = projectStatus == ProjectStatus.ACTIVE &&
    permissions.contains(ProjectPermissionKey.PROJECT_UPDATE)

  fun canInviteMembers(
    permissions: Set<String>,
    projectStatus: ProjectStatus,
  ): Boolean = projectStatus == ProjectStatus.ACTIVE &&
    permissions.contains(ProjectPermissionKey.MEMBER_INVITE)

  fun canApproveJoinRequests(
    permissions: Set<String>,
    projectStatus: ProjectStatus,
  ): Boolean = projectStatus == ProjectStatus.ACTIVE &&
    permissions.contains(ProjectPermissionKey.MEMBER_APPROVE)

  fun canRemoveMember(
    permissions: Set<String>,
    projectStatus: ProjectStatus,
    targetUserId: String,
    currentUserId: String,
    targetRoleName: String,
  ): Boolean = projectStatus == ProjectStatus.ACTIVE &&
    targetUserId != currentUserId &&
    !targetRoleName.equals("Organizer", ignoreCase = true) &&
    permissions.contains(ProjectPermissionKey.MEMBER_REMOVE)

  fun canReverseEntry(
    permissions: Set<String>,
    entryCreatedByUserId: String,
    currentUserId: String,
    projectStatus: ProjectStatus = ProjectStatus.ACTIVE,
  ): Boolean =
    projectStatus == ProjectStatus.ACTIVE && (
      permissions.contains(ProjectPermissionKey.ENTRY_REVERSE_ANY) ||
        (entryCreatedByUserId == currentUserId &&
          permissions.contains(ProjectPermissionKey.ENTRY_REVERSE_OWN))
      )

  fun canManageRoles(
    permissions: Set<String>,
    projectStatus: ProjectStatus = ProjectStatus.ACTIVE,
  ): Boolean = projectStatus == ProjectStatus.ACTIVE &&
    permissions.contains(ProjectPermissionKey.ROLE_MANAGE)

  fun canTransferOwnership(
    permissions: Set<String>,
    projectStatus: ProjectStatus = ProjectStatus.ACTIVE,
  ): Boolean = projectStatus == ProjectStatus.ACTIVE &&
    permissions.contains(ProjectPermissionKey.PROJECT_TRANSFER_OWNERSHIP)
}
