package com.example.phonicsgarden.ui.games

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.engine.BlendChallenge
import com.example.phonicsgarden.ui.games.blend.BlendContent
import com.example.phonicsgarden.ui.games.blend.BlendState
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BlendContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val challenge = BlendChallenge("pin", listOf("p", "i", "n"), listOf("cat", "pin", "sun"))
    private var picked: String? = null
    private var replayed = false
    private var exited = false

    private fun show(state: BlendState) {
        composeRule.setContent {
            PhonicsGardenTheme {
                BlendContent(
                    state = state,
                    onReplay = { replayed = true },
                    onPick = { picked = it },
                    onExit = { exited = true }
                )
            }
        }
    }

    private val playing = BlendState(challenge = challenge, questionNumber = 1, total = 10)

    @Test
    fun showsTheSeparateSounds_andThreePictures() {
        show(playing)

        composeRule.onNodeWithText("p").assertIsDisplayed()
        composeRule.onNodeWithText("i").assertIsDisplayed()
        composeRule.onNodeWithText("n").assertIsDisplayed()
        composeRule.onNodeWithText("Which picture is it?").assertIsDisplayed()
        listOf("cat", "pin", "sun").forEach { composeRule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    @Test
    fun tappingAPicture_reportsTheWord() {
        show(playing)

        composeRule.onNodeWithContentDescription("sun").performClick()

        assertEquals("sun", picked)
    }

    @Test
    fun replayButton_asksToHearTheSoundsAgain() {
        show(playing)

        composeRule.onNodeWithText("🔊 Hear it again").performClick()

        assertTrue(replayed)
    }

    @Test
    fun afterARightAnswer_celebratesAndLocksThePictures() {
        show(playing.copy(feedback = Feedback.CORRECT, locked = true, lastPicked = "pin"))

        composeRule.onNodeWithText("Yes! p-i-n says pin! 🎉").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("cat").assertIsNotEnabled()
    }

    @Test
    fun afterAWrongAnswer_isKind() {
        show(playing.copy(feedback = Feedback.TRY_AGAIN, lastPicked = "cat"))

        composeRule.onNodeWithText("Hmm, listen again. You can do it! 💛").assertIsDisplayed()
    }

    @Test
    fun endlessPlay_showsTheEndlessCounterInsteadOfProgress() {
        show(playing.copy(endless = true, total = 0, correctCount = 3))

        composeRule.onNodeWithText("Endless").assertIsDisplayed()
        composeRule.onNodeWithText("3").assertIsDisplayed()
    }
}
