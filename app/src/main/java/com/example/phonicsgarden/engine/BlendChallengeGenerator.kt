package com.example.phonicsgarden.engine

import javax.inject.Inject
import kotlin.random.Random

/** The simple three-sound words used by Sound It Out. Each one has a picture (see BlendPictures). */
object BlendWords {
    val all: List<String> = listOf(
        "cat", "hat", "bat", "dog", "log", "sun", "bus", "cup", "pig", "pin", "bed", "pen",
        "hen", "net", "jam", "box", "mop", "pot", "van", "bug", "pan", "ant", "tap"
    )

    /** Words a child can sound out using only [chosen] letters. An empty set means every letter. */
    fun decodable(chosen: Set<String>): List<String> =
        if (chosen.isEmpty()) all else all.filter { word -> word.all { it.toString() in chosen } }
}

/** One question: hear the separate sounds of [word], then pick its picture from [options]. */
data class BlendChallenge(
    val word: String,
    /** The word split into its sounds, in order ("p", "i", "n"). */
    val sounds: List<String>,
    /** The right picture plus two others, shuffled. */
    val options: List<String>
) {
    fun isCorrect(picked: String): Boolean = picked == word
}

/** Builds Sound It Out questions. The random source is injectable so tests are repeatable. */
class BlendChallengeGenerator @Inject constructor() {

    /**
     * @param word the word to sound out
     * @param pool words that may appear as wrong pictures; topped up from [BlendWords.all]
     */
    fun generate(
        word: String,
        pool: List<String> = BlendWords.all,
        random: Random = Random.Default
    ): BlendChallenge {
        val others = (pool.filter { it != word }.shuffled(random) + BlendWords.all.filter { it != word }.shuffled(random))
            .distinct()
            // Wrong pictures start with a different sound, so the answer is about the whole word.
            .let { list -> list.filter { it.first() != word.first() }.ifEmpty { list } }
            .take(2)
        return BlendChallenge(
            word = word,
            sounds = word.map { it.toString() },
            options = (others + word).shuffled(random)
        )
    }
}
