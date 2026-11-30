package com.example.phonicsgarden.ui.components

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BlendSliderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val changes = mutableListOf<Float>()
    private var finished = 0
    private var step = 0

    private fun show(fraction: Float = 0f, current: Int = 0, withSteps: Boolean = true) {
        composeRule.setContent {
            PhonicsGardenTheme {
                BlendSlider(
                    weights = listOf(1f, 1f, 1f),
                    fraction = fraction,
                    current = current,
                    onFractionChange = { changes += it },
                    onFractionChangeFinished = { finished++ },
                    onStep = if (withSteps) ({ step = it }) else null,
                    animate = false,
                    description = "Test slider"
                )
            }
        }
    }

    @Test
    fun dragging_reportsFractionsFromLeftToRight_andLetGo() {
        show()

        composeRule.onNodeWithContentDescription("Test slider").performTouchInput { swipeRight() }

        assertTrue(changes.isNotEmpty())
        assertTrue("moved right", changes.last() > changes.first())
        assertTrue(changes.all { it in 0f..1f })
        assertEquals(1, finished)
    }

    @Test
    fun tappingTheTrack_jumpsThere() {
        show()

        composeRule.onNodeWithContentDescription("Test slider").performTouchInput { click(centerRight) }

        assertTrue(changes.last() > 0.8f)
    }

    @Test
    fun screenReaders_canSetTheValue() {
        show()

        composeRule.onNodeWithContentDescription("Test slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }

        assertEquals(0.5f, changes.last(), 0f)
    }

    @Test
    fun exposesItsPositionToAccessibility() {
        show(fraction = 0.25f)

        composeRule.onNodeWithContentDescription("Test slider")
            .assertIsDisplayed()
        val info = composeRule.onNodeWithContentDescription("Test slider")
            .fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(ProgressBarRangeInfo(0.25f, 0f..1f), info)
    }

    @Test
    fun stepButtons_reportBackAndForward() {
        show()

        composeRule.onNodeWithContentDescription("Forward one").performClick()
        assertEquals(1, step)
        composeRule.onNodeWithContentDescription("Back one").performClick()
        assertEquals(-1, step)
    }

    @Test
    fun stepButtons_canBeLeftOut() {
        show(withSteps = false)

        composeRule.onNodeWithContentDescription("Test slider").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithContentDescriptionCount("Forward one"))
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithContentDescriptionCount(text: String) =
        onAllNodesWithContentDescription(text).fetchSemanticsNodes().size
}
