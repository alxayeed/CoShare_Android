package com.raindropstudio.coshare.core.notifications

import com.raindropstudio.coshare.core.navigation.EntryDetailKey
import com.raindropstudio.coshare.core.navigation.HomeKey
import com.raindropstudio.coshare.core.navigation.InvitePreviewKey
import com.raindropstudio.coshare.core.navigation.ProjectChatKey
import com.raindropstudio.coshare.core.navigation.ProjectDashboardKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationDeepLinkParserTest {

  @Test
  fun parse_chatPayload_routesToChatScreen() {
    val stack = NotificationDeepLinkParser.parse(
      mapOf("type" to "chat", "project_id" to "p-1"),
    )
    assertEquals(
      listOf(
        HomeKey,
        ProjectDashboardKey(projectId = "p-1"),
        ProjectChatKey(projectId = "p-1"),
      ),
      stack,
    )
  }

  @Test
  fun parse_entryPayload_routesToFeedThenEntryDetail() {
    val stack = NotificationDeepLinkParser.parse(
      mapOf("type" to "ledger_entry", "project_id" to "p-1", "entry_id" to "e-9"),
    )
    assertEquals(
      listOf(
        HomeKey,
        ProjectDashboardKey(projectId = "p-1", initialTab = "feed"),
        EntryDetailKey(projectId = "p-1", entryId = "e-9"),
      ),
      stack,
    )
  }

  @Test
  fun parse_capitalCallPayload_routesToSummaryTab() {
    val stack = NotificationDeepLinkParser.parse(
      mapOf("type" to "capital_call", "projectId" to "p-2"),
    )
    assertEquals(
      listOf(HomeKey, ProjectDashboardKey(projectId = "p-2", initialTab = "summary")),
      stack,
    )
  }

  @Test
  fun parse_heldSubmissionPayload_routesToPeopleTab() {
    val stack = NotificationDeepLinkParser.parse(
      mapOf("type" to "held_submission", "project_id" to "p-4"),
    )
    assertEquals(
      listOf(HomeKey, ProjectDashboardKey(projectId = "p-4", initialTab = "people")),
      stack,
    )
  }

  @Test
  fun parse_invitePayload_routesToInvitePreviewByCodeOrProject() {
    assertEquals(
      listOf(HomeKey, InvitePreviewKey(code = "CSH-1234")),
      NotificationDeepLinkParser.parse(mapOf("type" to "invite", "invite_code" to "CSH-1234")),
    )
    assertEquals(
      listOf(HomeKey, InvitePreviewKey(projectId = "p-3")),
      NotificationDeepLinkParser.parse(mapOf("type" to "invite", "project_id" to "p-3")),
    )
  }

  @Test
  fun parse_emptyOrMissingProjectId_returnsNull() {
    assertNull(NotificationDeepLinkParser.parse(emptyMap()))
    assertNull(NotificationDeepLinkParser.parse(mapOf("type" to "chat")))
    assertNull(NotificationDeepLinkParser.parse(mapOf("type" to "invite")))
  }
}
