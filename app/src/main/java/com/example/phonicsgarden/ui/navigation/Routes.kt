package com.example.phonicsgarden.ui.navigation

import kotlinx.serialization.Serializable

// Type-safe Navigation Compose routes (Navigation 2.8+).

// The three nested graphs. They group screens that belong together; the bottom bar moves between them.
/** The garden: landing page, sound picker, the games and the round-complete screen. */
@Serializable object GardenGraph
/** The Learn tab: soundboard, flashcards and stories. */
@Serializable object LearnGraph
/** The grown-up area behind the parent gate: progress, settings and privacy. */
@Serializable object ParentGraph

@Serializable object Landing
/** Which minigame the sound picker should start. */
@Serializable enum class GameKind { BUBBLE_POP, FEED_MONSTER, TRACING, SOUND_IT_OUT, SOUND_MATCH }

/** Pick which sounds to practise before a game starts. */
@Serializable data class SoundPicker(val game: GameKind)

/**
 * The games take the chosen sounds as a comma-separated string (e.g. "a,e,s"); the default
 * (empty) means "all the plain letters". [endless] turns off the end of the round, so the
 * game keeps going until the child leaves.
 */
@Serializable data class BubblePop(val letters: String = "", val endless: Boolean = false)
@Serializable data class FeedMonster(val letters: String = "", val endless: Boolean = false)
@Serializable data class Tracing(val letters: String = "", val endless: Boolean = false)
/** Pick the word levels, then the endless flashcards. [levels] is a comma-separated list of FlashcardLevel names. */
@Serializable object FlashcardSetup
@Serializable data class Flashcards(val levels: String = "")
@Serializable data class SoundMatch(val letters: String = "", val endless: Boolean = false)
@Serializable data class SoundItOut(val letters: String = "", val endless: Boolean = false)
/** The Learn tab: soundboard, word flashcards and stories. */
@Serializable object Learn
@Serializable object StoryGarden
@Serializable data class RoundComplete(val correct: Int, val total: Int)
@Serializable object Stats
@Serializable object Settings
@Serializable object Privacy

/** The route that starts [game] with the chosen sounds. */
fun gameRoute(game: GameKind, letters: String, endless: Boolean): Any = when (game) {
    GameKind.BUBBLE_POP -> BubblePop(letters, endless)
    GameKind.FEED_MONSTER -> FeedMonster(letters, endless)
    GameKind.TRACING -> Tracing(letters, endless)
    GameKind.SOUND_IT_OUT -> SoundItOut(letters, endless)
    GameKind.SOUND_MATCH -> SoundMatch(letters, endless)
}
