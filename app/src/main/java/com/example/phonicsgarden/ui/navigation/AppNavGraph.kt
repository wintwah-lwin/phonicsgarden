package com.example.phonicsgarden.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute

/**
 * What to show for a route. The app fills this with the real screens ([AppScreen]); the navigation
 * tests fill it with plain placeholders, so the real graph can be tested without Hilt or a database.
 */
typealias ScreenContent = @Composable (route: Any, navigator: AppNavigator) -> Unit

private inline fun <reified T : Any> NavGraphBuilder.screen(
    navigator: AppNavigator,
    noinline content: ScreenContent
) {
    composable<T> { entry -> content(entry.toRoute<T>(), navigator) }
}

/**
 * The app's navigation, in three nested graphs:
 * - [GardenGraph] starts at [Landing] and holds the sound picker, every game and the round-complete screen
 * - [LearnGraph] starts at [Learn] and holds flashcard setup, flashcards and stories
 * - [ParentGraph] starts at [Stats] and holds settings and privacy
 */
fun NavGraphBuilder.appGraph(navigator: AppNavigator, content: ScreenContent) {
    navigation<GardenGraph>(startDestination = Landing) {
        screen<Landing>(navigator, content)
        screen<SoundPicker>(navigator, content)
        screen<BubblePop>(navigator, content)
        screen<FeedMonster>(navigator, content)
        screen<Tracing>(navigator, content)
        screen<SoundItOut>(navigator, content)
        screen<SoundMatch>(navigator, content)
        screen<RoundComplete>(navigator, content)
    }
    navigation<LearnGraph>(startDestination = Learn) {
        screen<Learn>(navigator, content)
        screen<FlashcardSetup>(navigator, content)
        screen<Flashcards>(navigator, content)
        screen<StoryGarden>(navigator, content)
    }
    navigation<ParentGraph>(startDestination = Stats) {
        screen<Stats>(navigator, content)
        screen<Settings>(navigator, content)
        screen<Privacy>(navigator, content)
    }
}
