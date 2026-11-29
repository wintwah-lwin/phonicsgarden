package com.example.phonicsgarden.ui.games

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.engine.FlashcardLevel
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.ui.games.flashcards.FlashcardSetupContent
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlashcardSetupContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var toggled: FlashcardLevel? = null
    private var started = false
    private var wentBack = false

    private fun show(selected: Set<FlashcardLevel>) {
        composeRule.setContent {
            PhonicsGardenTheme {
                FlashcardSetupContent(
                    selected = selected,
                    onToggle = { toggled = it },
                    onStart = { started = true },
                    onBack = { wentBack = true }
                )
            }
        }
    }

    @Test
    fun offersTheFourLevels() {
        show(setOf(FlashcardLevel.SHORT))

        composeRule.onNodeWithText("Number of sounds").assertIsDisplayed()
        listOf("2-3", "4", "5", "6+").forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun tappingALevel_reportsIt() {
        show(setOf(FlashcardLevel.SHORT))
        val count = FlashcardWords.forLevels(setOf(FlashcardLevel.FIVE)).size

        composeRule.onNodeWithContentDescription("5 sounds, $count words").performClick()

        assertEquals(FlashcardLevel.FIVE, toggled)
    }

    @Test
    fun showsHowManyWordsAreChosen() {
        val levels = setOf(FlashcardLevel.FOUR, FlashcardLevel.FIVE)
        show(levels)

        composeRule.onNodeWithText("${FlashcardWords.forLevels(levels).size} words to play with").assertIsDisplayed()
    }

    @Test
    fun startAndBackWork() {
        show(setOf(FlashcardLevel.SHORT))

        composeRule.onNodeWithText("Let's play!").performClick()
        composeRule.onNodeWithText("‹ Back").performClick()

        assertTrue(started && wentBack)
    }

    @Test
    fun startIsDisabledWithNoLevel() {
        show(emptySet())

        composeRule.onNodeWithText("Let's play!").assertIsNotEnabled()
    }
}
