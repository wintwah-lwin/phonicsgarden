package com.example.phonicsgarden.ui.roundcomplete

import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoundCompleteScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTheScoreAndABreakSuggestion() {
        composeRule.setContent {
            PhonicsGardenTheme {
                RoundCompleteContent(correct = 4, total = 6, limitReached = false, onDone = {})
            }
        }

        composeRule.onNodeWithText("You got 4 of 6 on the first try.").assertExists()
        composeRule.onNodeWithText("Time for a little break, or play again soon.").assertExists()
    }

    @Test
    fun whenTheDailyLimitIsReached_saysAllDoneForToday() {
        composeRule.setContent {
            PhonicsGardenTheme {
                RoundCompleteContent(correct = 6, total = 6, limitReached = true, onDone = {})
            }
        }

        composeRule.onNodeWithText("That's all the playing for today. Your garden will be here tomorrow!")
            .assertExists()
    }

    @Test
    fun showsStarsForTheScore_andAlwaysAtLeastOne() {
        composeRule.setContent {
            PhonicsGardenTheme {
                RoundCompleteContent(correct = 6, total = 6, limitReached = false, onDone = {})
            }
        }
        composeRule.onNodeWithContentDescription("3 of 3 stars").assertExists()
    }

    @Test
    fun aRoughRoundStillEarnsOneStar() {
        composeRule.setContent {
            PhonicsGardenTheme {
                RoundCompleteContent(correct = 0, total = 6, limitReached = false, onDone = {})
            }
        }
        composeRule.onNodeWithContentDescription("1 of 3 stars").assertExists()
    }

    @Test
    fun backButton_returnsToTheGarden() {
        var done = false
        composeRule.setContent {
            PhonicsGardenTheme {
                RoundCompleteContent(correct = 6, total = 6, limitReached = false, onDone = { done = true })
            }
        }

        composeRule.onNodeWithText("Back to the garden").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(done)
    }

    @Test
    fun withNoScore_showsNoScoreText() {
        composeRule.setContent {
            PhonicsGardenTheme {
                RoundCompleteContent(correct = 0, total = 0, limitReached = true, onDone = {})
            }
        }

        composeRule.onNodeWithText("That's all the playing for today. Your garden will be here tomorrow!")
            .assertExists()
        composeRule.onAllNodesWithText("You got", substring = true).assertCountEquals(0)
    }
}
