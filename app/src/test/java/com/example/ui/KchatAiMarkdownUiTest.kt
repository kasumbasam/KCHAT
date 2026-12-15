package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.LinkAnnotation
import com.example.data.AiMessage
import com.example.ui.theme.KchatTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KchatAiMarkdownUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `markdown parser strips raw syntax and attaches clickable URL annotations`() {
        val input = "**Jose Chameleone** is reported *alive* per [Daily Monitor](https://www.monitor.co.ug/article)."
        val annotated = KchatMarkdownParser.buildInlineAnnotatedString(
            input = input,
            linkColor = Color.Cyan,
            codeBackground = Color.DarkGray
        )

        val rendered = annotated.text
        assertEquals("Jose Chameleone is reported alive per Daily Monitor.", rendered)
        assertFalse(rendered.contains("**"))
        assertFalse(rendered.contains("[Daily Monitor]"))

        val links = annotated.getLinkAnnotations(0, rendered.length)
        assertEquals(1, links.size)
        val urlAnnotation = links.first().item as LinkAnnotation.Url
        assertEquals("https://www.monitor.co.ug/article", urlAnnotation.url)
    }

    @Test
    fun `KchatAiScreen renders formatted Markdown without raw symbols and preserves controls`() {
        val messages = listOf(
            AiMessage(id = "m1", ownerId = "u1", role = "user", content = "Is Jose Chameleone alive?"),
            AiMessage(
                id = "m2",
                ownerId = "u1",
                role = "model",
                content = "**Confirmed update:** Recent December 2026 coverage reports he is alive.\n\n### Sources\n- [Daily Monitor — Latest report](https://www.monitor.co.ug/article)"
            )
        )

        composeRule.setContent {
            KchatTheme {
                KchatAiScreen(
                    conversations = emptyList(),
                    activeConversationId = "c1",
                    messages = messages,
                    streamingText = "",
                    isBusy = false,
                    aiImageState = null,
                    memories = emptyList(),
                    onBack = {},
                    onSendPrompt = {},
                    onGenerateImage = {},
                    onClearAiImage = {},
                    onSelectConversation = {},
                    onNewChat = {},
                    onDeleteConversation = {},
                    onAddMemory = {},
                    onDeleteMemory = {},
                    onOpenUrl = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_history_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_memories_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_prompt_input").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_send_button").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmed update: Recent December 2026 coverage reports he is alive.", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Sources").assertIsDisplayed()
        composeRule.onNodeWithText("Daily Monitor — Latest report").assertIsDisplayed()
    }
}
