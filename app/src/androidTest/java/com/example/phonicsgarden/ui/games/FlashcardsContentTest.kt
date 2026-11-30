package com.example.phonicsgarden.ui.games

import com.example.phonicsgarden.ui.games.flashcards.FamilyStatus
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.ui.games.flashcards.FlashcardsContent
import com.example.phonicsgarden.ui.games.flashcards.FlashcardsState
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlashcardsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ship = FlashcardWords.all.first { it.text == "ship" }
    private val showing = FlashcardsState(word = ship, cardNumber = 3, canGoBack = true, reducedMotion = true)

    private var tapped = -1
    private var played = false
    private var wentNext = false
    private var wentBack = false
    private var exited = false
    private var stepped = 0
    private var tappedFamily = ""

    private fun show(state: FlashcardsState) {
        composeRule.setContent {
            PhonicsGardenTheme {
                FlashcardsContent(
                    state = state,
                    onTapSound = { tapped = it },
                    onPlayWord = { played = true },
                    onNext = { wentNext = true },
                    onPrevious = { wentBack = true },
                    onExit = { exited = true },
                    onStep = { stepped = it },
                    onTapFamilyWord = { tappedFamily = it }
                )
            }
        }
    }

    @Test
    fun showsOneTilePerSound_andTheCardNumber() {
        show(showing)

        composeRule.onNodeWithText("sh").assertIsDisplayed()
        composeRule.onNodeWithText("i").assertIsDisplayed()
        composeRule.onNodeWithText("p").assertIsDisplayed()
        composeRule.onNodeWithText("Card 3").assertIsDisplayed()
    }

    @Test
    fun tappingATile_reportsItsPosition() {
        show(showing)

        composeRule.onNodeWithContentDescription("Sound sh. Tap to hear it.").performClick()
        assertEquals(0, tapped)

        composeRule.onNodeWithContentDescription("Sound p. Tap to hear it.").performClick()
        assertEquals(2, tapped)
    }

    @Test
    fun playNextBackAndExit_allWork() {
        show(showing)

        composeRule.onNodeWithText("▶ Hear the word").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Next ›").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("‹ Back").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithContentDescription("Leave the flashcards").performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(played && wentNext && wentBack && exited)
    }

    @Test
    fun backIsDisabledOnTheFirstCard() {
        show(showing.copy(cardNumber = 1, canGoBack = false))

        composeRule.onNodeWithText("‹ Back").assertIsNotEnabled()
    }

    @Test
    fun hasABlendingSlider_withStepButtons() {
        show(showing)

        composeRule.onNodeWithContentDescription("Blending slider for the word ship. Slide to say each sound.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Forward one").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, stepped)
    }

    @Test
    fun familyStrip_isHiddenUnlessTurnedOn() {
        show(showing)

        composeRule.onNodeWithText("Words in this family").assertDoesNotExist()
    }

    @Test
    fun familyStrip_showsTheWords_andTappingOneReportsIt() {
        show(showing.copy(familyStatus = FamilyStatus.READY, familyWords = listOf("hip", "lip")))

        composeRule.onNodeWithText("Words in this family").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("hip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Hear the word lip").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("lip", tappedFamily)
    }

    @Test
    fun familyStrip_saysWhenTheServiceCannotBeReached() {
        show(showing.copy(familyStatus = FamilyStatus.OFFLINE))

        composeRule.onNodeWithText("Couldn’t reach the word service. The card still works.").performScrollTo().assertIsDisplayed()
    }
}
