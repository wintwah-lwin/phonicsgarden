package com.example.phonicsgarden.ui.navigation

import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination

/**
 * Every move between screens, in one place with names that say what is happening. Screens call
 * these instead of building routes, and the back-stack rules (what gets replaced, where Back
 * goes) live here, so they can be tested without any screens.
 */
class AppNavigator(
    private val navController: NavHostController,
    /** Called when a grown-up locks the parent area, so the gate asks again next time. */
    private val onParentLocked: () -> Unit = {}
) {

    // --- Bottom bar -----------------------------------------------------------------------------

    /** Switches tab. Each tab keeps its own back stack, and tapping the current tab does nothing new. */
    fun switchTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // --- Games ----------------------------------------------------------------------------------

    fun openSoundPicker(game: GameKind) = navController.navigate(SoundPicker(game))

    /** The picker is replaced by the game, so Back from a game returns to the garden. */
    fun startGame(game: GameKind, letters: String, endless: Boolean) {
        navController.navigate(gameRoute(game, letters, endless)) {
            popUpTo<SoundPicker> { inclusive = true }
        }
    }

    /** The game is replaced by the round-complete screen, so Back never returns into a finished game. */
    fun finishRound(game: GameKind, correct: Int, total: Int) {
        navController.navigate(RoundComplete(correct, total)) {
            when (game) {
                GameKind.BUBBLE_POP -> popUpTo<BubblePop> { inclusive = true }
                GameKind.FEED_MONSTER -> popUpTo<FeedMonster> { inclusive = true }
                GameKind.TRACING -> popUpTo<Tracing> { inclusive = true }
                GameKind.SOUND_IT_OUT -> popUpTo<SoundItOut> { inclusive = true }
                GameKind.SOUND_MATCH -> popUpTo<SoundMatch> { inclusive = true }
            }
        }
    }

    /** The daily limit was reached during endless play: a calm "time to rest" screen. */
    fun restForToday() {
        navController.navigate(RoundComplete(0, 0)) { popUpTo<Landing> { inclusive = false } }
    }

    fun backToGarden() = navController.popBackStack<Landing>(inclusive = false)

    // --- Learn ----------------------------------------------------------------------------------

    fun openFlashcardSetup() = navController.navigate(FlashcardSetup)

    fun startFlashcards(levels: String) {
        navController.navigate(Flashcards(levels)) { popUpTo<FlashcardSetup> { inclusive = true } }
    }

    fun openStories() = navController.navigate(StoryGarden)

    fun backToLearn() = navController.popBackStack<Learn>(inclusive = false)

    // --- Grown-up area --------------------------------------------------------------------------

    fun openPrivacy() = navController.navigate(Privacy)

    /** Locks the parent area and goes back to the garden. */
    fun lockParent() {
        onParentLocked()
        backToGarden()
    }

    fun back() = navController.popBackStack()
}
