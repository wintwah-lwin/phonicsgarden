package com.example.phonicsgarden.ui.games

import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.engine.SoundMatchChallenge
import com.example.phonicsgarden.engine.SoundOption
import com.example.phonicsgarden.ui.games.soundmatch.SoundMatchContent
import com.example.phonicsgarden.ui.games.soundmatch.SoundMatchState
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SoundMatchContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val challenge = SoundMatchChallenge(
        letter = "a",
        options = listOf(SoundOption("s", "sss"), SoundOption("a", "ah"), SoundOption("m", "mmm")),
        graphemeId = 1
    )
    private val playing = SoundMatchState(challenge = challenge, questionNumber = 1, total = 10)
    private var listened: String? = null
    private var checked = false

    private fun show(state: SoundMatchState) {
        composeRule.setContent {
            PhonicsGardenTheme {
                SoundMatchContent(
                    state = state,
                    animate = false,
                    onListen = { listened = it },
                    onCheck = { checked = true },
                    onExit = {}
                )
            }
        }
    }

    @Test
    fun showsTheLetter_threeBirds_andADisabledCheck() {
        show(playing)

        composeRule.onNodeWithText("a").assertExists()
        (1..3).forEach { composeRule.onNodeWithContentDescription("Bird $it. Tap to hear its sound.").assertExists() }
        composeRule.onNodeWithText("Check ✓").assertIsNotEnabled()
    }

    @Test
    fun tappingABird_reportsWhichOne() {
        show(playing)

        composeRule.onNodeWithContentDescription("Bird 2. Tap to hear its sound.").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals("a", listened)
    }

    @Test
    fun checkIsEnabledOnceABirdIsPicked_andReportsTheTap() {
        show(playing.copy(selected = "a"))

        composeRule.onNodeWithText("Check ✓").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(checked)
    }

    @Test
    fun rightAnswer_cheersAndLocksTheBirds() {
        show(playing.copy(selected = "a", feedback = Feedback.CORRECT, locked = true))

        composeRule.onNodeWithText("You got it! 🎉").assertExists()
        composeRule.onNodeWithContentDescription("Bird 1. Tap to hear its sound.").assertIsNotEnabled()
        composeRule.onNodeWithText("Check ✓").assertIsNotEnabled()
    }

    @Test
    fun wrongAnswer_isKind_andBirdsStayTappable() {
        show(playing.copy(feedback = Feedback.TRY_AGAIN, missed = setOf("s")))

        composeRule.onNodeWithText("Not that one. Listen to the others! 💛").assertExists()
        composeRule.onNodeWithContentDescription("Bird 1. Tap to hear its sound.").assertIsEnabled()
    }
}
