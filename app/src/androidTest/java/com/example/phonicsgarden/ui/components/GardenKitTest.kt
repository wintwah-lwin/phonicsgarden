package com.example.phonicsgarden.ui.components

import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GardenKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun gameTopBar_showsProgress_andTheCloseButtonLeaves() {
        var left = false
        composeRule.setContent {
            PhonicsGardenTheme { GameTopBar(current = 2, total = 6, onExit = { left = true }) }
        }

        composeRule.onNodeWithText("2 of 6").assertExists()
        composeRule.onNodeWithContentDescription("Question 2 of 6").assertExists()
        composeRule.onNodeWithContentDescription("Leave the game").performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(left)
    }

    @Test
    fun starRow_describesHowManyStarsAreFilled() {
        composeRule.setContent { PhonicsGardenTheme { StarRow(filled = 2) } }

        composeRule.onNodeWithContentDescription("2 of 3 stars").assertExists()
    }

    @Test
    fun statPill_showsItsText() {
        composeRule.setContent { PhonicsGardenTheme { StatPill(emoji = "🌸", text = "7") } }

        composeRule.onNodeWithText("7").assertExists()
    }
}
