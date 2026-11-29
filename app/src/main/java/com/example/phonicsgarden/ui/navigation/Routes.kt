package com.example.phonicsgarden.ui.navigation

import kotlinx.serialization.Serializable

// Type-safe Navigation Compose routes (Navigation 2.8+).
@Serializable object Landing
/** Which minigame the sound picker should start. */
@Serializable enum class GameKind { BUBBLE_POP, FEED_MONSTER, TRACING }

/** Pick which sounds to practise before a game starts. */
@Serializable data class SoundPicker(val game: GameKind)

/**
 * The games take the chosen sounds as a comma-separated string (e.g. "a,e,s").
 * The default (empty) means "all unlocked sounds".
 */
@Serializable data class BubblePop(val letters: String = "")
@Serializable data class FeedMonster(val letters: String = "")
@Serializable data class Tracing(val letters: String = "")
@Serializable object StoryGarden
@Serializable data class RoundComplete(val correct: Int, val total: Int)
@Serializable object Stats
@Serializable object Settings
@Serializable object Privacy
