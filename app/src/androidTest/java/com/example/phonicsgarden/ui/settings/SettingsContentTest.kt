package com.example.phonicsgarden.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var soundValue: Boolean? = null
    private var motionValue: Boolean? = null
    private var locked = false
    private var checkRequested = false
    private var limitChosen: Int? = null
    private var privacyOpened = false

    private fun showSettings(
        settings: AppSettings = AppSettings(),
        downloadedWords: Int = 0,
        syncStatus: SyncStatus = SyncStatus.Idle,
        playedTodayMinutes: Int = 0
    ) {
        composeRule.setContent {
            PhonicsGardenTheme {
                SettingsContent(
                    settings = settings,
                    onSoundChanged = { soundValue = it },
                    onReducedMotionChanged = { motionValue = it },
                    onLock = { locked = true },
                    downloadedWords = downloadedWords,
                    syncStatus = syncStatus,
                    onCheckForWords = { checkRequested = true },
                    playedTodayMinutes = playedTodayMinutes,
                    onDailyLimitSelected = { limitChosen = it },
                    onOpenPrivacy = { privacyOpened = true }
                )
            }
        }
    }

    @Test
    fun explainsThatAllLettersAreAlwaysAvailable() {
        showSettings()
        composeRule.onNodeWithText("All 26 letters are always available", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun soundSwitch_reportsTheNewValue() {
        showSettings(AppSettings(soundEnabled = true))
        composeRule.onAllNodes(isToggleable())[0].performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(false, soundValue)
    }

    @Test
    fun reduceMotionSwitch_reportsTheNewValue() {
        showSettings(AppSettings(reducedMotion = false))
        // Switches in order: sound, dark mode, reduce motion, word families.
        composeRule.onAllNodes(isToggleable())[2].performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(true, motionValue)
    }

    @Test
    fun checkButton_asksForNewWords() {
        showSettings()
        composeRule.onNodeWithText("Check for new content").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(checkRequested)
    }

    @Test
    fun showsDownloadedWordCountAndResult() {
        showSettings(downloadedWords = 12, syncStatus = SyncStatus.Updated(3))
        composeRule.onNodeWithText("12 extra words downloaded").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Added 3 new words, stories or flashcards!").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun offlineMessageIsFriendly() {
        showSettings(syncStatus = SyncStatus.Offline)
        composeRule.onNodeWithText("Couldn't reach the online content. What the app already has still works.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun choosingADailyLimit_reportsIt() {
        showSettings()
        composeRule.onNodeWithText("10 min").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(10, limitChosen)
    }

    @Test
    fun dailyLimitOffCanBeChosenAgain() {
        showSettings(AppSettings(dailyLimitMinutes = 15))
        composeRule.onNodeWithText("Off").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(0, limitChosen)
    }

    @Test
    fun showsHowLongHasBeenPlayedToday() {
        showSettings(playedTodayMinutes = 7)
        composeRule.onNodeWithText("Played today: 7 min").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun whatWeStoreButton_opensThePrivacyScreen() {
        showSettings()
        composeRule.onNodeWithText("What we store").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(privacyOpened)
    }

    @Test
    fun lockButton_locksTheGate() {
        showSettings()
        composeRule.onNodeWithText("Lock Gate").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(locked)
    }
}
