package com.raindropstudio.coshare.feature.project.chat

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.feature.home.HomeAction
import com.raindropstudio.coshare.feature.home.HomeScreen
import com.raindropstudio.coshare.feature.home.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ChatInboxUiTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun homeHeaderInboxButton_showsCombinedUnreadCountAndMentionBadge() {
    val actions = mutableListOf<HomeAction>()
    composeRule.setContent {
      CoShareTheme {
        HomeScreen(
          uiState = HomeUiState(
            userFirstName = "Tanvir",
            userFullName = "Tanvir Rahman",
            isLoading = false,
            unreadChatCount = 7,
            unreadMentionCount = 2,
          ),
          onAction = { actions += it },
        )
      }
    }

    composeRule.onNodeWithText("7").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Unread mentions across projects").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Open chat inbox").performClick()

    assertEquals(HomeAction.OpenChatInbox, actions.last())
  }

  @Test
  fun chatInboxScreen_rendersRowsFiltersAndEmitsOpenProjectChat() {
    val actions = mutableListOf<ChatInboxAction>()
    val rows = listOf(
      ChatInboxRowUi(
        projectId = "p-1",
        projectName = "Bogra Agro",
        colorHex = "#0891B2",
        previewText = UiText.DynamicString("Rahim: Uploaded fertilizer receipt"),
        timeLabel = UiText.DynamicString("6:42 PM"),
        unreadCount = 4,
        unreadMentionCount = 1,
      ),
    )

    composeRule.setContent {
      CoShareTheme {
        ChatInboxScreen(
          uiState = ChatInboxUiState(
            items = rows,
            visibleItems = rows,
            totalUnreadCount = 4,
            totalUnreadMentionCount = 1,
            isLoading = false,
          ),
          onAction = { actions += it },
          onBackClick = {},
        )
      }
    }

    composeRule.onNodeWithText("Chat Inbox").assertIsDisplayed()
    composeRule.onNodeWithText("4 unread across 1 chats").assertIsDisplayed()
    composeRule.onNodeWithText("Bogra Agro").assertIsDisplayed()
    composeRule.onNodeWithText("Rahim: Uploaded fertilizer receipt").assertIsDisplayed()
    composeRule.onNodeWithText("@").assertIsDisplayed()

    composeRule.onNodeWithText("Unread").performClick()
    assertEquals(ChatInboxAction.SelectFilter(ChatInboxFilter.UNREAD), actions.last())

    composeRule.onNodeWithText("Bogra Agro").performClick()
    assertEquals(ChatInboxAction.OpenProjectChat("p-1"), actions.last())
  }
}
