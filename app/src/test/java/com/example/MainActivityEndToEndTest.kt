package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityEndToEndTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `full app launch unlock 3d cover open pages and navigate all tabs`() {
        composeRule.waitForIdle()

        // 1. Verify App Lock overlay appears on startup (no login screen)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pin_key_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("default_pin_hint").assertIsDisplayed()

        // Unlock with default PIN 1234
        composeRule.onNodeWithTag("pin_key_1").performClick()
        composeRule.onNodeWithTag("pin_key_2").performClick()
        composeRule.onNodeWithTag("pin_key_3").performClick()
        composeRule.onNodeWithTag("pin_key_4").performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.waitForIdle()

        // 2. Verify 3D Leather Cover appears and opens on click
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("diary_3d_leather_cover").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("open_diary_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(850)
        composeRule.waitForIdle()

        // 3. Verify 3D Book Pages open inside Journal tab & flip page
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("luxury_diary_page").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Welcome back, Farhan").assertIsDisplayed()
        composeRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("next_page_button"))
        composeRule.onNodeWithTag("next_page_button").performClick()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.waitForIdle()

        // Check Calendar History dialog
        composeRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("book_calendar_button"))
        composeRule.onNodeWithTag("book_calendar_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Calendar & Page History").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // Switch to Feed & Harmony mode
        composeRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("mode_feed_harmony"))
        composeRule.onNodeWithTag("mode_feed_harmony").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Emotional & Mental Harmony").assertIsDisplayed()

        // 4. Navigate to Insights tab
        composeRule.onNodeWithTag("nav_insights").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mindful Insights").assertIsDisplayed()

        // 5. Navigate to Mind Map tab
        composeRule.onNodeWithTag("nav_mind_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mind_map_canvas").assertIsDisplayed()

        // 6. Navigate to Settings tab -> switch theme, font, and paper sound
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_warm_paper").performScrollTo().performClick()
        composeRule.onNodeWithTag("font_choice_handwriting").performScrollTo().performClick()
        composeRule.onNodeWithTag("toggle_paper_sound").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 7. Navigate to New Entry (+) tab -> write & save entry
        composeRule.onNodeWithTag("nav_new_entry").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_entry_list").performScrollToNode(hasTestTag("entry_title_input"))
        composeRule.onNodeWithTag("entry_title_input").performTextInput("Evening Verification Note")
        composeRule.onNodeWithTag("new_entry_list").performScrollToNode(hasTestTag("entry_body_input"))
        composeRule.onNodeWithTag("entry_body_input").performTextInput("Every page, flip, and theme works smoothly.")
        composeRule.onNodeWithTag("new_entry_list").performScrollToNode(hasTestTag("save_journal_button"))
        composeRule.onNodeWithTag("save_journal_button").performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.waitForIdle()

        // Verify returned to Journal
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("journal_list").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
