package com.example.phonicsgarden.engine

/**
 * Timing for "read along" highlighting. The text-to-speech engine does not tell us when each
 * word is spoken, so the highlight moves on a steady estimate: longer words and words that end a
 * phrase stay lit a little longer. Tune the constants if the highlight runs ahead of or behind
 * the voice. Pure Kotlin, so it is unit tested.
 */
object ReadAlong {
    const val BASE_MS = 420L
    const val PER_LETTER_MS = 70L
    const val PHRASE_PAUSE_MS = 280L

    private val phraseEnd = setOf('.', ',', '!', '?')

    fun wordDurationMillis(word: String): Long {
        val letters = word.count { it.isLetter() }
        val pause = if (word.lastOrNull() in phraseEnd) PHRASE_PAUSE_MS else 0L
        return BASE_MS + PER_LETTER_MS * letters + pause
    }

    /** One duration per space-separated word of [sentence]. */
    fun durations(sentence: String): List<Long> = words(sentence).map(::wordDurationMillis)

    fun words(sentence: String): List<String> = sentence.split(" ").filter { it.isNotBlank() }
}
