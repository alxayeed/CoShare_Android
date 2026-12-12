package com.raindropstudio.coshare.feature.chat.conversation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.AnnotatedString
import com.raindropstudio.coshare.core.ui.theme.CoShareColors
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProjectChatMentionUiTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun composerMentionStyling_highlightsSelectedMembersAndAllInTextbox() {
    lateinit var styled: AnnotatedString
    composeRule.setContent {
      CoShareTheme(accentHex = "#0891B2") {
        val colors: CoShareColors = CoShareTheme.colors
        styled = buildComposerMentionAnnotatedText(
          input = AnnotatedString("Hey @Rahim Uddin and @All check this"),
          knownNames = listOf("Rahim Uddin", "Karim Mia"),
          colors = colors,
        )
      }
    }
    composeRule.waitForIdle()
    assertEquals(2, styled.spanStyles.size)
    assertEquals("@Rahim Uddin", styled.text.substring(styled.spanStyles[0].start, styled.spanStyles[0].end))
    assertEquals("@All", styled.text.substring(styled.spanStyles[1].start, styled.spanStyles[1].end))
  }

  @Test
  fun mentionSuggestions_showAllAndPartners_andSelectionEmitsAction() {
    val actions = mutableListOf<ProjectChatAction>()
    val state = ProjectChatUiState(
      projectId = "p-1",
      projectName = "Sylhet Eco Cottage",
      memberCount = 3,
      items = listOf(
        ChatTimelineItem.MessageItem(
          stableKey = "m1",
          id = "m1",
          senderName = "Rahim Uddin",
          senderShortName = "Rahim",
          senderAvatarUrl = null,
          isOrganizerSender = false,
          isMine = false,
          content = "@Tanvir Rahman please check",
          timeLabel = "6:42 PM",
          deliveryStatus = ChatDeliveryStatus.SENT,
          seenByNames = null,
          mentionsMe = true,
          isUnreadMentionForMe = true,
          mentionHighlightNames = listOf("Tanvir Rahman", "Rahim Uddin"),
          myFullName = "Tanvir Rahman",
          referencedEntry = null,
        ),
      ),
      composerText = "Hey @",
      composerCursorPosition = 5,
      mentionSuggestions = listOf(
        ChatMentionSuggestionUi.All(partnerCount = 2),
        ChatMentionSuggestionUi.Member(
          userId = "u2",
          fullName = "Rahim Uddin",
          avatarUrl = null,
          roleName = "Partner",
        ),
      ),
      unreadMentionMessageIds = listOf("m1"),
      isLoading = false,
      isReady = true,
    )

    composeRule.setContent {
      CoShareTheme(accentHex = "#0891B2") {
        ProjectChatScreen(
          uiState = state,
          onAction = { actions += it },
          onBackClick = {},
        )
      }
    }

    composeRule.onNodeWithText("@ you").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Jump to unread mention").assertIsDisplayed()
    composeRule.onNodeWithText("Notify all 2 partners").assertIsDisplayed()
    composeRule.onNodeWithText("Rahim Uddin").assertIsDisplayed()

    composeRule.onNodeWithText("Rahim Uddin").performClick()
    assertEquals(
      ProjectChatAction.SelectMention(
        ChatMentionSuggestionUi.Member(
          userId = "u2",
          fullName = "Rahim Uddin",
          avatarUrl = null,
          roleName = "Partner",
        ),
      ),
      actions.last(),
    )
  }
}
