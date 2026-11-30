package com.example.phonicsgarden.ui.landing

import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LandingContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var bubbleClicked = false
    private var monsterClicked = false
    private var tracingClicked = false

    private fun showLanding(
        garden: GardenState = GardenState(mastered = 2, total = 6),
        playTimeUp: Boolean = false
    ) {
        composeRule.setContent {
            PhonicsGardenTheme {
                LandingContent(
                    garden = garden,
                    onBubblePop = { bubbleClicked = true },
                    onFeedMonster = { monsterClicked = true },
                    onTracing = { tracingClicked = true },
                    playTimeUp = playTimeUp
                )
            }
        }
    }

    @Test
    fun showsAllThreeGames() {
        showLanding()
        listOf("Bubble Pop", "Feed the Monster", "Tracing Garden").forEach { title ->
            composeRule.onNodeWithText(title).performScrollTo().assertExists()
        }
    }

    @Test
    fun gardenCardShowsProgress() {
        showLanding(GardenState(mastered = 2, total = 6))
        composeRule.onNodeWithText("2 of 6 sounds grown").assertExists()
    }

    @Test
    fun whenPlayTimeIsUp_showsAKindMessageAndRestsTheGames() {
        showLanding(playTimeUp = true)

        composeRule.onNodeWithText("🌙 That's enough playing for today!").assertExists()
        composeRule.onNodeWithText("Bubble Pop").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Feed the Monster").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Tracing Garden").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun whenThereIsPlayTimeLeft_gamesAreOpen() {
        showLanding(playTimeUp = false)

        composeRule.onNodeWithText("Bubble Pop").performScrollTo().assertIsEnabled()
    }

    @Test
    fun tappingEachTileOpensThatGame() {
        showLanding()

        composeRule.onNodeWithText("Bubble Pop").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Feed the Monster").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Tracing Garden").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(bubbleClicked)
        assertTrue(monsterClicked)
        assertTrue(tracingClicked)
    }
}
