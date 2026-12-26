package com.raindropstudio.coshare.core.notifications

import android.content.Intent
import com.raindropstudio.coshare.core.navigation.CoShareNavKey
import com.raindropstudio.coshare.core.navigation.EntryDetailKey
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.InvitePreviewKey
import com.raindropstudio.coshare.core.navigation.ProjectChatKey
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey

object NotificationDeepLinkParser {
  const val EXTRA_TYPE = "coshare_notif_type"
  const val EXTRA_PROJECT_ID = "coshare_notif_project_id"
  const val EXTRA_ENTRY_ID = "coshare_notif_entry_id"
  const val EXTRA_INVITE_CODE = "coshare_notif_invite_code"

  fun parse(data: Map<String, String>): List<CoShareNavKey>? {
    if (data.isEmpty()) return null
    val type = (data["type"] ?: data["screen"] ?: data[EXTRA_TYPE])?.trim()?.lowercase()
    val projectId = (data["project_id"] ?: data["projectId"] ?: data[EXTRA_PROJECT_ID])?.trim()?.takeIf { it.isNotEmpty() }
    val entryId = (data["entry_id"] ?: data["entryId"] ?: data[EXTRA_ENTRY_ID])?.trim()?.takeIf { it.isNotEmpty() }
    val inviteCode = (data["invite_code"] ?: data["inviteCode"] ?: data[EXTRA_INVITE_CODE])?.trim()?.takeIf { it.isNotEmpty() }

    if (type == "invite") {
      return when {
        inviteCode != null -> listOf(HomeKey, InvitePreviewKey(code = inviteCode))
        projectId != null -> listOf(HomeKey, InvitePreviewKey(projectId = projectId))
        else -> null
      }
    }

    if (projectId == null) return null

    return when (type) {
      "chat" -> listOf(
        HomeKey,
        ProjectDashboardKey(projectId = projectId),
        ProjectChatKey(projectId = projectId),
      )
      "entry",
      "ledger_entry",
      "entry_detail",
      -> if (entryId != null) {
        listOf(
          HomeKey,
          ProjectDashboardKey(projectId = projectId, initialTab = "feed"),
          EntryDetailKey(projectId = projectId, entryId = entryId),
        )
      } else {
        listOf(
          HomeKey,
          ProjectDashboardKey(projectId = projectId, initialTab = "feed"),
        )
      }
      "capital_call",
      "settlement",
      "summary",
      -> listOf(
        HomeKey,
        ProjectDashboardKey(projectId = projectId, initialTab = "summary"),
      )
      "feed" -> listOf(
        HomeKey,
        ProjectDashboardKey(projectId = projectId, initialTab = "feed"),
      )
      "held_submission" -> listOf(
        HomeKey,
        ProjectDashboardKey(projectId = projectId, initialTab = "people"),
      )
      else -> listOf(
        HomeKey,
        ProjectDashboardKey(projectId = projectId),
      )
    }
  }

  fun parseIntent(intent: Intent?): List<CoShareNavKey>? {
    if (intent == null) return null
    val map = buildMap {
      intent.getStringExtra(EXTRA_TYPE)?.let { put("type", it) }
      intent.getStringExtra(EXTRA_PROJECT_ID)?.let { put("project_id", it) }
      intent.getStringExtra(EXTRA_ENTRY_ID)?.let { put("entry_id", it) }
      intent.getStringExtra(EXTRA_INVITE_CODE)?.let { put("invite_code", it) }
      intent.getStringExtra("type")?.let { putIfAbsent("type", it) }
      intent.getStringExtra("project_id")?.let { putIfAbsent("project_id", it) }
      intent.getStringExtra("entry_id")?.let { putIfAbsent("entry_id", it) }
      intent.getStringExtra("invite_code")?.let { putIfAbsent("invite_code", it) }
    }
    return parse(map)
  }

  fun writeToIntent(intent: Intent, data: Map<String, String>) {
    (data["type"] ?: data["screen"])?.let { intent.putExtra(EXTRA_TYPE, it) }
    (data["project_id"] ?: data["projectId"])?.let { intent.putExtra(EXTRA_PROJECT_ID, it) }
    (data["entry_id"] ?: data["entryId"])?.let { intent.putExtra(EXTRA_ENTRY_ID, it) }
    (data["invite_code"] ?: data["inviteCode"])?.let { intent.putExtra(EXTRA_INVITE_CODE, it) }
  }
}
