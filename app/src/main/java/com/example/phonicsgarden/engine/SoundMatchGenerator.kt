package com.example.phonicsgarden.engine

import com.example.phonicsgarden.data.local.entity.Grapheme
import javax.inject.Inject
import kotlin.random.Random

/** One singing bird: [key] is the letter it sings the sound of (never shown), [sound] is what it says. */
data class SoundOption(val key: String, val sound: String)

/** A letter on screen and three sounds to choose from. Exactly one of them belongs to the letter. */
data class SoundMatchChallenge(
    val letter: String,
    val options: List<SoundOption>,
    val graphemeId: Long
) {
    fun isCorrect(key: String): Boolean = key == letter
}

/** Builds Sound Match questions: the opposite of Bubble Pop (a letter is shown, sounds are chosen). */
class SoundMatchGenerator @Inject constructor() {

    fun generate(
        target: Grapheme,
        pool: List<Grapheme>,
        optionCount: Int = OPTION_COUNT,
        random: Random = Random.Default
    ): SoundMatchChallenge {
        val distractors = pool
            // c and k both say "kuh": two birds with the same sound would make the answer unfair.
            .filter { it.letter != target.letter && it.spokenSound != target.spokenSound }
            .distinctBy { it.spokenSound }
            .shuffled(random)
            .take(optionCount - 1)
        val options = (distractors + target).shuffled(random).map { SoundOption(it.letter, it.spokenSound) }
        return SoundMatchChallenge(letter = target.letter, options = options, graphemeId = target.id)
    }

    companion object {
        const val OPTION_COUNT = 3
    }
}
