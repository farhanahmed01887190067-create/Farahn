package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiLoadState
import com.example.data.AppDatabase
import com.example.data.DiarySettings
import com.example.data.JournalRepository
import com.example.data.SampleDiarySeeder
import com.example.ui.components.DIARY_PAGE_CAPACITY_CHARS
import com.example.ui.components.LuxuryLeatherCoverStage
import com.example.ui.components.LuxuryPageFlipBook
import com.example.ui.lock.AppLockOverlay
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.MindMapScreen
import com.example.ui.screens.NewEntryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DiaryFontChoice
import com.example.ui.theme.FarhanDiaryTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name is Farhan Diary`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Farhan Diary", appName)
    }

    @Test
    fun `room repository seeds 7 day streak and exports imports json`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = JournalRepository(db.journalDao())
            repo.ensureSeeded()
            val entries = repo.getAllOnce()
            assertEquals(7, entries.size)
            assertEquals(7, repo.calculateConsecutiveStreak(entries))

            val json = repo.exportToJson(entries)
            assertTrue(json.contains("Rain Against the Study Window"))

            val text = repo.exportToPlainText(entries)
            assertTrue(text.contains("FARHAN DIARY"))

            val duplicateCount = repo.importFromJson(json)
            assertEquals(0, duplicateCount)

            val newJson = """
                [{"title":"Evening Tea","content":"Peaceful cup","timestamp":1733900000000,"mood":"Calm","tagsCsv":"Calm,Tea","harmonyScore":87}]
            """.trimIndent()
            val imported = repo.importFromJson(newJson)
            assertEquals(1, imported)
            assertEquals(8, repo.getAllOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `app lock pin pad rejects wrong pin and unlocks on 1234`() {
        var unlocked = false
        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = true) {
                AppLockOverlay(
                    expectedPin = "1234",
                    isBiometricEnabled = true,
                    showDefaultPinHint = true,
                    onUnlocked = { unlocked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("default_pin_hint").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_face_unlock_pill").performScrollTo().assertIsDisplayed()

        // Enter wrong PIN 9999
        repeat(4) { composeTestRule.onNodeWithTag("pin_key_9").performClick() }
        composeTestRule.mainClock.advanceTimeBy(450)
        composeTestRule.waitForIdle()
        assertEquals(false, unlocked)

        // Enter correct PIN 1234
        composeTestRule.onNodeWithTag("pin_key_1").performClick()
        composeTestRule.onNodeWithTag("pin_key_2").performClick()
        composeTestRule.onNodeWithTag("pin_key_3").performClick()
        composeTestRule.onNodeWithTag("pin_key_4").performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.waitForIdle()
        assertEquals(true, unlocked)
    }

    @Test
    fun `3d leather cover opens diary on click`() {
        var coverOpened = false
        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = true) {
                LuxuryLeatherCoverStage(
                    entryCount = 7,
                    streakDays = 7,
                    onOpenDiary = { coverOpened = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("diary_3d_leather_cover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_diary_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()
        assertTrue(coverOpened)
    }

    @Test
    fun `journal screen renders 3d book pages and switches to feed harmony`() {
        val sampleEntries = SampleDiarySeeder.createInitialEntries()
        var soundPlayed = 0
        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = true) {
                JournalScreen(
                    entries = sampleEntries,
                    streakDays = 7,
                    isDiaryCoverOpen = true,
                    searchQuery = "",
                    selectedMood = null,
                    dailyInsightState = AiLoadState.Idle,
                    onOpenDiaryCover = {},
                    onCloseDiaryCover = {},
                    onPlayPageSound = { soundPlayed++ },
                    onSavePageEntry = {},
                    onSearchQueryChange = {},
                    onMoodFilterChange = {},
                    onLockClick = {},
                    onRefreshInsight = {},
                    onUseInsightPrompt = {},
                    onEntryClick = {},
                    onNewEntryClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Welcome back, Farhan").assertIsDisplayed()
        composeTestRule.onNodeWithTag("streak_badge").assertIsDisplayed()

        // 3D Book Pages mode is active by default once cover is open
        composeTestRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("luxury_diary_page"))
        composeTestRule.onNodeWithTag("luxury_diary_page").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("next_page_button"))
        composeTestRule.onNodeWithTag("next_page_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()
        assertTrue(soundPlayed >= 1)

        // Switch to Feed & Harmony mode
        composeTestRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("mode_feed_harmony"))
        composeTestRule.onNodeWithTag("mode_feed_harmony").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Emotional & Mental Harmony").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("ai_insight_card"))
        composeTestRule.onNodeWithTag("ai_insight_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_list").performScrollToNode(hasTestTag("journal_card_1"))
        composeTestRule.onNodeWithTag("journal_card_1").assertIsDisplayed()
    }

    @Test
    fun `luxury book auto turns to fresh page when page capacity reaches 100 percent`() {
        val shortEntry = SampleDiarySeeder.createInitialEntries().first().copy(
            content = "A".repeat(DIARY_PAGE_CAPACITY_CHARS - 5)
        )
        var saveCount = 0
        var soundPlayed = 0

        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = false, fontChoice = DiaryFontChoice.HANDWRITING) {
                LuxuryPageFlipBook(
                    entries = listOf(shortEntry),
                    onPlayPageSound = { soundPlayed++ },
                    onSavePageEntry = { saveCount++ },
                    onOpenFullDetail = {},
                    onOpenCalendarHistory = {},
                    selectedPageIndex = 0,
                    onPageIndexChange = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("book_write_toggle").performClick()
        composeTestRule.waitForIdle()

        // Append enough characters to cross DIARY_PAGE_CAPACITY_CHARS (100%)
        composeTestRule.onNodeWithTag("book_page_body_input").performTextInput("123456")
        composeTestRule.mainClock.advanceTimeBy(450)
        composeTestRule.waitForIdle()

        assertTrue(saveCount >= 2)
        assertTrue(soundPlayed >= 1)
    }

    @Test
    fun `new entry screen accepts input and saves`() {
        val sampleEntries = SampleDiarySeeder.createInitialEntries()
        var savedCalled = false
        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = false) {
                NewEntryScreen(
                    existingEntry = null,
                    allEntries = sampleEntries,
                    initialPrompt = null,
                    reflectionState = AiLoadState.Idle,
                    onClearInitialPrompt = {},
                    onRequestAiReflection = { _, _, _, _, _ -> },
                    onSaveEntry = { savedCalled = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("new_entry_list").performScrollToNode(hasTestTag("entry_title_input"))
        composeTestRule.onNodeWithTag("entry_title_input").performTextInput("Quiet Midnight Note")
        composeTestRule.onNodeWithTag("new_entry_list").performScrollToNode(hasTestTag("entry_body_input"))
        composeTestRule.onNodeWithTag("entry_body_input").performTextInput("Feeling calm and grateful tonight.")
        composeTestRule.onNodeWithTag("new_entry_list").performScrollToNode(hasTestTag("save_journal_button"))
        composeTestRule.onNodeWithTag("save_journal_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(savedCalled)
    }

    @Test
    fun `settings screen switches theme typography and sound toggle`() {
        val sampleEntries = SampleDiarySeeder.createInitialEntries()
        var themeToggledToLight = false
        var selectedFont: DiaryFontChoice? = null
        var soundMuted = false

        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = true) {
                SettingsScreen(
                    settings = DiarySettings(),
                    entryCount = sampleEntries.size,
                    onSetDarkTheme = { isDark -> if (!isDark) themeToggledToLight = true },
                    onSetFontChoice = { selectedFont = it },
                    onSetSoundEnabled = { enabled -> if (!enabled) soundMuted = true },
                    onSetAppLockEnabled = {},
                    onSetBiometricEnabled = {},
                    onUpdatePinCode = {},
                    onLockNow = {},
                    onBuildJsonExport = { "{}" },
                    onBuildTextExport = { "" },
                    onImportJson = {},
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_warm_paper").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("font_choice_handwriting").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("toggle_paper_sound").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(themeToggledToLight)
        assertEquals(DiaryFontChoice.HANDWRITING, selectedFont)
        assertTrue(soundMuted)
    }

    @Test
    fun `insights screen renders stats and rhythm chart`() {
        val sampleEntries = SampleDiarySeeder.createInitialEntries()
        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = true) {
                InsightsScreen(
                    entries = sampleEntries,
                    streakDays = 7,
                    dailyInsightState = AiLoadState.Idle
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mindful Insights").assertIsDisplayed()
        composeTestRule.onNodeWithText("7-Day Writing & Harmony Rhythm").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `mind map screen renders interactive canvas`() {
        val sampleEntries = SampleDiarySeeder.createInitialEntries()
        composeTestRule.setContent {
            FarhanDiaryTheme(darkTheme = true) {
                MindMapScreen(
                    entries = sampleEntries,
                    onOpenEntry = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mind Map").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_canvas").assertIsDisplayed()
    }
}
