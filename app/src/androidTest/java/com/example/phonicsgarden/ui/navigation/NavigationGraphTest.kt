package com.example.phonicsgarden.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests the app's real navigation graph ([appGraph]) with placeholder screens, so the back-stack
 * rules can be checked on a device without Hilt, a database or text-to-speech.
 */
@RunWith(AndroidJUnit4::class)
class NavigationGraphTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var navController: TestNavHostController
    private lateinit var navigator: AppNavigator
    private var parentLocked = false

    @Before
    fun setUp() {
        parentLocked = false
        composeRule.setContent {
            navController = TestNavHostController(LocalContext.current).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            navigator = AppNavigator(navController, onParentLocked = { parentLocked = true })
            NavHost(navController, startDestination = GardenGraph) {
                appGraph(navigator) { route, _ -> Text("screen:${route::class.simpleName}") }
            }
        }
        composeRule.waitForIdle()
    }

    private fun act(block: () -> Unit) {
        composeRule.runOnUiThread(block)
        composeRule.waitForIdle()
    }

    private val current get() = navController.currentBackStackEntry!!.destination

    private fun isOpen(game: GameKind) = when (game) {
        GameKind.BUBBLE_POP -> current.hasRoute<BubblePop>()
        GameKind.FEED_MONSTER -> current.hasRoute<FeedMonster>()
        GameKind.TRACING -> current.hasRoute<Tracing>()
        GameKind.SOUND_IT_OUT -> current.hasRoute<SoundItOut>()
        GameKind.SOUND_MATCH -> current.hasRoute<SoundMatch>()
    }

    @Test
    fun startsOnTheLandingPage_insideTheGardenGraph() {
        composeRule.onNodeWithText("screen:Landing").assertIsDisplayed()
        assertTrue(current.hasRoute<Landing>())
        assertTrue(current.hierarchy.any { it.hasRoute<GardenGraph>() })
    }

    @Test
    fun choosingAGame_opensItsSoundPicker() {
        act { navigator.openSoundPicker(GameKind.SOUND_MATCH) }

        assertTrue(current.hasRoute<SoundPicker>())
        assertEquals(GameKind.SOUND_MATCH, navController.currentBackStackEntry!!.toRoute<SoundPicker>().game)
    }

    @Test
    fun startingAGame_replacesThePicker_andPassesTheChoices() {
        act { navigator.openSoundPicker(GameKind.BUBBLE_POP) }
        act { navigator.startGame(GameKind.BUBBLE_POP, letters = "a,s", endless = true) }

        assertTrue(current.hasRoute<BubblePop>())
        val route = navController.currentBackStackEntry!!.toRoute<BubblePop>()
        assertEquals("a,s", route.letters)
        assertTrue(route.endless)
        // Back from the game goes to the garden, not to the picker.
        act { navController.popBackStack() }
        assertTrue(current.hasRoute<Landing>())
    }

    @Test
    fun everyGame_canBeStarted() {
        GameKind.entries.forEach { game ->
            act { navigator.openSoundPicker(game) }
            act { navigator.startGame(game, "", false) }

            assertTrue("$game did not open", isOpen(game))
            act { navigator.backToGarden() }
        }
    }

    @Test
    fun finishingARound_replacesTheGameWithTheResult_andDoneReturnsToTheGarden() {
        GameKind.entries.forEach { game ->
            act { navigator.openSoundPicker(game) }
            act { navigator.startGame(game, "", false) }

            act { navigator.finishRound(game, correct = 7, total = 10) }

            assertTrue(current.hasRoute<RoundComplete>())
            val result = navController.currentBackStackEntry!!.toRoute<RoundComplete>()
            assertEquals(7, result.correct)
            assertEquals(10, result.total)

            // Back from the result must not return into the finished game.
            act { navController.popBackStack() }
            assertTrue("$game: Back should reach the garden", current.hasRoute<Landing>())
        }
    }

    @Test
    fun theDailyLimit_endsEndlessPlayOnARestScreen_withNoScore() {
        act { navigator.openSoundPicker(GameKind.BUBBLE_POP) }
        act { navigator.startGame(GameKind.BUBBLE_POP, "", endless = true) }

        act { navigator.restForToday() }

        assertTrue(current.hasRoute<RoundComplete>())
        assertEquals(0, navController.currentBackStackEntry!!.toRoute<RoundComplete>().total)
        act { navController.popBackStack() }
        assertTrue(current.hasRoute<Landing>())
    }

    @Test
    fun learnTab_isItsOwnGraph_withFlashcardsInside() {
        act { navigator.switchTab(Learn) }
        assertTrue(current.hierarchy.any { it.hasRoute<LearnGraph>() })

        act { navigator.openFlashcardSetup() }
        act { navigator.startFlashcards("SHORT,FOUR") }

        assertTrue(current.hasRoute<Flashcards>())
        assertEquals("SHORT,FOUR", navController.currentBackStackEntry!!.toRoute<Flashcards>().levels)
        assertTrue(current.hierarchy.any { it.hasRoute<LearnGraph>() })
    }

    @Test
    fun leavingFlashcards_returnsToTheLearnTab_notTheSetup() {
        act { navigator.switchTab(Learn) }
        act { navigator.openFlashcardSetup() }
        act { navigator.startFlashcards("SHORT") }

        act { navigator.backToLearn() }

        assertTrue(current.hasRoute<Learn>())
    }

    @Test
    fun stories_openFromLearn_andBackReturns() {
        act { navigator.switchTab(Learn) }
        act { navigator.openStories() }
        assertTrue(current.hasRoute<StoryGarden>())

        act { navigator.back() }

        assertTrue(current.hasRoute<Learn>())
    }

    @Test
    fun progressAndSettings_liveInTheParentGraph() {
        act { navigator.switchTab(Stats) }
        assertTrue(current.hierarchy.any { it.hasRoute<ParentGraph>() })

        act { navigator.switchTab(Settings) }
        act { navigator.openPrivacy() }

        assertTrue(current.hasRoute<Privacy>())
        assertTrue(current.hierarchy.any { it.hasRoute<ParentGraph>() })
    }

    @Test
    fun lockingTheParentArea_tellsTheGate_andReturnsToTheGarden() {
        act { navigator.switchTab(Settings) }

        act { navigator.lockParent() }

        assertTrue(parentLocked)
        assertTrue(current.hasRoute<Landing>())
    }

    @Test
    fun switchingTabs_doesNotPileUpScreens() {
        act { navigator.switchTab(Learn) }
        act { navigator.switchTab(Landing) }
        act { navigator.switchTab(Learn) }
        act { navigator.switchTab(Learn) }

        act { navController.popBackStack() }

        // One Back from a tab reaches the start; it never walks through every earlier tap.
        assertTrue(current.hasRoute<Landing>())
    }
}
