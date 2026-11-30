package com.example.phonicsgarden.ui.soundpicker

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SoundPickerContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val phaseOne = SeedData.graphemes.filter { it.phase == 1 }
    private val groups = SoundSelection.Group.entries.map { g ->
        SoundGroup(g, phaseOne.filter { SoundSelection.groupOf(it) == g })
    }

    private var toggled = mutableListOf<String>()
    private var groupToggled: SoundSelection.Group? = null
    private var started = false
    private var wentBack = false

    private var modeChosen: SoundSelection.Mode? = null
    private var endlessChosen: Boolean? = null

    private fun show(
        selected: Set<String> = phaseOne.map { it.letter }.toSet(),
        modes: List<SoundSelection.Mode> = listOf(SoundSelection.Mode.LETTERS),
        endless: Boolean = false,
        showModes: Boolean = true
    ) {
        composeRule.setContent {
            PhonicsGardenTheme {
                SoundPickerContent(
                    gameTitle = "Bubble Pop",
                    state = SoundPickerState(
                        groups = groups, selected = selected, loaded = true,
                        modes = modes, endless = endless
                    ),
                    onToggleSound = { toggled += it.letter },
                    onToggleGroup = { groupToggled = it },
                    onSelectPreset = {},
                    onSelectMode = { modeChosen = it },
                    onSetEndless = { endlessChosen = it },
                    onSelectAll = {},
                    onClear = {},
                    onStart = { started = true },
                    onBack = { wentBack = true },
                    showModes = showModes
                )
            }
        }
    }

    @Test
    fun showsGroupsSoundsAndCount() {
        show()

        composeRule.onNodeWithText("Bubble Pop").assertExists()
        composeRule.onNodeWithText("Short vowels").assertExists()
        composeRule.onNodeWithText("Consonants").assertExists()
        composeRule.onNodeWithText("s").assertExists()
        composeRule.onNodeWithText("6 of 6 sounds chosen").assertExists()
    }

    @Test
    fun tappingASound_reportsIt() {
        show()

        composeRule.onNodeWithText("s").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf("s"), toggled)
    }

    @Test
    fun tappingAllOnAGroup_reportsThatGroup() {
        show(selected = emptySet())

        composeRule.onAllNodesWithText("All")[0].performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(groupToggled != null)
    }

    @Test
    fun startIsDisabledUntilAtLeastOneSoundIsPicked() {
        show(selected = emptySet())

        composeRule.onNodeWithText("Pick at least one sound").assertExists()
        composeRule.onNodeWithText("Let's play!").assertIsNotEnabled()
    }

    @Test
    fun startAndBackButtonsWork() {
        show()

        composeRule.onNodeWithText("Let's play!").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("‹ Back").performSemanticsAction(SemanticsActions.OnClick)

        assertTrue(started)
        assertTrue(wentBack)
    }

    @Test
    fun modeChips_appearWhenThereIsMoreThanOneMode_andReportTheTap() {
        show(modes = SoundSelection.Mode.entries.toList())

        composeRule.onNodeWithText("Letters").assertExists()
        composeRule.onAllNodesWithText("Long vowels")[0].assertExists()
        composeRule.onNodeWithText("Digraphs").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(SoundSelection.Mode.DIGRAPHS, modeChosen)
    }

    @Test
    fun endlessChip_switchesBetweenARoundAndEndlessPlay() {
        show()

        composeRule.onNodeWithText("Round of 10").assertExists()
        composeRule.onNodeWithText("Endless ♾️").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(true, endlessChosen)
    }

    @Test
    fun modeChips_canBeHiddenForGamesThatOnlyUseLetters() {
        show(modes = SoundSelection.Mode.entries.toList(), showModes = false)

        composeRule.onAllNodesWithText("Digraphs").assertCountEquals(0)
    }
}
