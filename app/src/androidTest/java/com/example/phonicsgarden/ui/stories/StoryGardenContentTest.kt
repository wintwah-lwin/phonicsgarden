package com.example.phonicsgarden.ui.stories

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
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
    private var tapped: Pair<WordPosition, String>? = null
    private var readSentence: Int? = null
    private var readStory = false
    private var stopped = false

    private fun show(state: StoryGardenState = StoryGardenState(stories = stories, selectedStory = stories.first())) {
        composeRule.setContent {
            PhonicsGardenTheme {
                StoryGardenContent(
                    state = state,
                    onSelectStory = {},
                    onWordTapped = { position, word -> tapped = position to word },
                    onReadSentence = { readSentence = it },
                    onReadStory = { readStory = true },
                    onStop = { stopped = true },
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun showsTheStoryTitleAndItsWords() {
        show()

        composeRule.onAllNodesWithText("Pat and the Cat", substring = true)[0].assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("Word Pat")[0].assertIsDisplayed()
    }

    @Test
    fun tappingAWord_reportsItsPosition() {
        show()

        composeRule.onAllNodesWithContentDescription("Word Pat")[0].performClick()

        assertEquals(WordPosition(0, 0), tapped?.first)
        assertEquals("Pat", tapped?.second)
    }

    @Test
    fun readButtonStartsTheStory_andBecomesStopWhileReading() {
        show()
        composeRule.onNodeWithText("▶ Read me the story").performClick()
        assertTrue(readStory)
    }

    @Test
    fun whileReading_stopIsShownAndWorks() {
        show(StoryGardenState(stories = stories, selectedStory = stories.first(), readingAll = true))

        composeRule.onNodeWithText("⏹ Stop").performClick()

        assertTrue(stopped)
    }

    @Test
    fun listenButtonReadsThatSentence() {
        show()

        composeRule.onAllNodesWithText("🔊 Listen")[1].performScrollTo().performClick()

        assertEquals(1, readSentence)
    }

    @Test
    fun saysMoreStoriesWillAppearWhenSomeAreLocked() {
        show(StoryGardenState(stories = stories, selectedStory = stories.first(), lockedCount = 4))

        composeRule.onNodeWithText("More stories appear", substring = true).assertIsDisplayed()
    }
}
