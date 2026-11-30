package com.example.phonicsgarden.ui.stories

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.data.local.PhonicsStory
import com.example.phonicsgarden.data.local.SeedStories
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoryGardenContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val stories = SeedStories.stories.filter { it.phase == 1 }
    private var tapped: Int? = null
    private var selected: PhonicsStory? = null
    private var stepped: Int? = null
    private var readStory = false
    private var stopped = false
    private var restarted = false
    private var toggled = false

    private fun show(
        state: StoryGardenState = StoryGardenState(stories = stories, selectedStory = stories.first(), reducedMotion = true)
    ) {
        composeRule.setContent {
            PhonicsGardenTheme {
                StoryGardenContent(
                    state = state,
                    onSelectStory = { selected = it },
                    onWordTapped = { tapped = it },
                    onSlide = {},
                    onStep = { stepped = it },
                    onRestart = { restarted = true },
                    onReadStory = { readStory = true },
                    onStop = { stopped = true },
                    onToggleSpeak = { toggled = true },
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun showsTheStoryAsOnePage_withAllItsWords() {
        show()

        composeRule.onAllNodesWithText("Pat and the Cat", substring = true)[0].assertExists()
        composeRule.onAllNodesWithContentDescription("Word Pat")[0].assertExists()
        composeRule.onAllNodesWithContentDescription("Word mat.")[0].assertExists()
    }

    @Test
    fun tappingAWord_reportsItsPositionInTheStory() {
        show()

        composeRule.onAllNodesWithContentDescription("Word sat")[0].performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, tapped)
    }

    @Test
    fun hasASlider_withStepButtons() {
        show()

        composeRule.onNodeWithContentDescription("Story slider. Slide to move along the words.").assertExists()
        composeRule.onNodeWithContentDescription("Forward one").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, stepped)
        composeRule.onNodeWithContentDescription("Back one").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(-1, stepped)
    }

    @Test
    fun readToMeBecomesStopWhileReading() {
        show()
        composeRule.onNodeWithText("🎧 Read to me").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(readStory)
    }

    @Test
    fun whileReading_showsStop() {
        show(StoryGardenState(stories = stories, selectedStory = stories.first(), readingAll = true, reducedMotion = true))

        composeRule.onNodeWithText("⏹ Stop").performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(stopped)
    }

    @Test
    fun wordsToggle_andRestart_work() {
        show()

        composeRule.onNodeWithText("🔇 Words: off").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("↺").performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(toggled && restarted)
    }

    @Test
    fun choosingAnotherStory_isReported() {
        show()

        composeRule.onNodeWithText("${stories.last().emoji} ${stories.last().title}").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(stories.last(), selected)
    }
}
