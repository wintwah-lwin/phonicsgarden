package com.example.phonicsgarden.ui.learn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.engine.Soundboard
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LearnContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val board = SoundboardState(sections = Soundboard.sections(SeedData.graphemes), reducedMotion = true)
    private var tapped: Grapheme? = null
    private var flashcards = false
    private var stories = false

    private fun show(state: SoundboardState = board, playTimeUp: Boolean = false) {
        composeRule.setContent {
            PhonicsGardenTheme {
                LearnContent(
                    state = state,
                    playTimeUp = playTimeUp,
                    onTapSound = { tapped = it },
                    onFlashcards = { flashcards = true },
                    onStories = { stories = true }
                )
            }
        }
    }

    @Test
    fun offersFlashcardsAndStories() {
        show()

        composeRule.onNodeWithText("Word Flashcards").performClick()
        composeRule.onNodeWithText("Story Garden").performClick()

        assertTrue(flashcards && stories)
    }

    @Test
    fun showsAllThreeSoundboardSections() {
        show()

        composeRule.onNodeWithText("🔊 Soundboard").assertIsDisplayed()
        composeRule.onNodeWithText("🔤 Letters").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("🔗 Digraphs").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("🌟 Long vowels").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tappingAKey_reportsTheSound() {
        show()

        composeRule.onNodeWithContentDescription("Sound ā. Tap to hear it.").performScrollTo().performClick()

        assertEquals("ā", tapped?.letter)
    }

    @Test
    fun saysWhenSoundIsOffInSettings() {
        show(board.copy(soundEnabled = false))

        composeRule.onNodeWithText("Sound is switched off in Settings, so the keys are quiet.").assertIsDisplayed()
    }

    @Test
    fun whenTheDailyLimitIsReached_everythingRests() {
        show(playTimeUp = true)

        composeRule.onNodeWithText("🌙 That's enough playing for today!").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Sound a. Tap to hear it.").performScrollTo().assertIsNotEnabled()
    }
}
