package com.raindropstudio.coshare.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface CoShareNavKey : NavKey {
  val requiresAuth: Boolean get() = true
}

@Serializable
data object AuthKey : CoShareNavKey {
  override val requiresAuth: Boolean = false
}

@Serializable
data object HomeKey : CoShareNavKey

@Serializable
data class InvitePreviewKey(
  val code: String? = null,
  val projectId: String? = null,
) : CoShareNavKey

@Serializable
data class CreateEditProjectKey(val projectId: String? = null) : CoShareNavKey

@Serializable
data class ProjectDashboardKey(
  val projectId: String,
  val initialTab: String = "summary",
) : CoShareNavKey

@Serializable
data object ChatInboxKey : CoShareNavKey

@Serializable
data class ProjectChatKey(
  val projectId: String,
  val discussEntryId: String? = null,
) : CoShareNavKey

@Serializable
data class ProjectDetailsKey(val projectId: String) : CoShareNavKey

@Serializable
data class RolesPermissionsKey(val projectId: String) : CoShareNavKey

@Serializable
data class AuditLogKey(val projectId: String) : CoShareNavKey

@Serializable
data class AddEditEntryKey(
  val projectId: String,
  val entryId: String? = null,
  val initialEntryType: String? = null,
  val initialAmount: String? = null,
  val initialRoundId: String? = null,
  val initialTargetKey: String? = null,
  val lockTarget: Boolean = false,
  val payDueMode: Boolean = false,
) : CoShareNavKey

@Serializable
data class EntryDetailKey(
  val projectId: String,
  val entryId: String,
) : CoShareNavKey

@Serializable
data object SettingsKey : CoShareNavKey

@Serializable
data object TourKey : CoShareNavKey
