package com.raindropstudio.coshare.domain.usecase

import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ProjectStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckPermissionUseCaseTest {

  private val useCase = CheckPermissionUseCase()

  @Test
  fun invoke_returnsTrueOnlyWhenPermissionPresent() {
    val perms = setOf(ProjectPermissionKey.AUDIT_VIEW, ProjectPermissionKey.CHAT_SEND)
    assertTrue(useCase(perms, ProjectPermissionKey.AUDIT_VIEW))
    assertFalse(useCase(perms, ProjectPermissionKey.PROJECT_ARCHIVE))
  }

  @Test
  fun canEditAndInvite_requireActiveStatusAndPermission() {
    val orgPerms = setOf(ProjectPermissionKey.PROJECT_UPDATE, ProjectPermissionKey.MEMBER_INVITE)
    assertTrue(useCase.canEditProject(orgPerms, ProjectStatus.ACTIVE))
    assertTrue(useCase.canInviteMembers(orgPerms, ProjectStatus.ACTIVE))

    assertFalse(useCase.canEditProject(orgPerms, ProjectStatus.ARCHIVED))
    assertFalse(useCase.canInviteMembers(orgPerms, ProjectStatus.ARCHIVED))
    assertFalse(useCase.canEditProject(emptySet(), ProjectStatus.ACTIVE))
  }

  @Test
  fun canRemoveMember_forbidsRemovingSelfOrOrganizer() {
    val orgPerms = setOf(ProjectPermissionKey.MEMBER_REMOVE)
    assertFalse(
      useCase.canRemoveMember(
        permissions = orgPerms,
        projectStatus = ProjectStatus.ACTIVE,
        targetUserId = "u-1",
        currentUserId = "u-1",
        targetRoleName = "Partner",
      ),
    )
    assertFalse(
      useCase.canRemoveMember(
        permissions = orgPerms,
        projectStatus = ProjectStatus.ACTIVE,
        targetUserId = "u-2",
        currentUserId = "u-1",
        targetRoleName = "Organizer",
      ),
    )
    assertTrue(
      useCase.canRemoveMember(
        permissions = orgPerms,
        projectStatus = ProjectStatus.ACTIVE,
        targetUserId = "u-2",
        currentUserId = "u-1",
        targetRoleName = "Partner",
      ),
    )
  }

  @Test
  fun canReverseEntry_respectsOwnVsAnyScope() {
    val partnerPerms = setOf(ProjectPermissionKey.ENTRY_REVERSE_OWN)
    assertTrue(useCase.canReverseEntry(partnerPerms, "u-1", "u-1"))
    assertFalse(useCase.canReverseEntry(partnerPerms, "u-2", "u-1"))

    val orgPerms = setOf(ProjectPermissionKey.ENTRY_REVERSE_ANY)
    assertTrue(useCase.canReverseEntry(orgPerms, "u-2", "u-1"))
  }
}
