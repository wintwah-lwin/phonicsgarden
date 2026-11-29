package com.example.phonicsgarden.ui.navigation

import kotlinx.serialization.Serializable

// Type-safe Navigation Compose routes (Navigation 2.8+).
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
