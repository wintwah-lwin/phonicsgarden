package com.example.phonicsgarden.engine

/** A word from the online dictionary, with how often it turns up (times per million words) if known. */
data class DictionaryWord(val text: String, val perMillion: Double?)

/**
 * Word families: words that end the same way as the card on screen ("cat" gives bat, hat, mat).
 *
 * The online dictionary knows every English word, so nothing it returns is shown until it passes
 * these checks: plain lowercase letters, short, common enough for a child to have met, made only of
 * sounds the app can play, and not on a blocklist. No filter can promise that an open dictionary is
 * safe for children, which is why the feature is also off until a grown-up turns it on.
 */
object WordFamily {
    const val MAX_SHOWN = 6
    const val MAX_LENGTH = 6
    const val MAX_SOUNDS = 5

    /** Words rarer than this (per million words of English) are skipped. */
    const val MIN_PER_MILLION = 2.0

    private const val VOWELS = "aeiou"

    /** The word from its first vowel on: "cat" gives "at", "ship" gives "ip", "moon" gives "oon". */
    fun rime(word: String): String? {
        val w = word.lowercase()
        val start = w.indices.firstOrNull { i ->
            w[i] in VOWELS && !(w[i] == 'u' && i > 0 && w[i - 1] == 'q') // the u in "qu" is part of the first sound
        } ?: return null
        return w.substring(start)
    }

    /** The dictionary pattern for every word that ends with [rime]. */
    fun pattern(rime: String): String = "*$rime"

    /**
     * The family of [source] from the dictionary's [candidates]: most common first, at most
     * [MAX_SHOWN], each one a different word that really ends with [rime] and adds a starting sound.
     */
    fun choose(source: String, rime: String, candidates: List<DictionaryWord>): List<String> {
        val from = source.lowercase()
        return candidates
            .map { it.copy(text = it.text.trim().lowercase()) }
            .filter { isSuitable(from, rime, it) }
            .distinctBy { it.text }
            .sortedByDescending { it.perMillion ?: 0.0 }
            .map { it.text }
            .filter { (splitIntoTiles(it)?.size ?: Int.MAX_VALUE) <= MAX_SOUNDS }
            .take(MAX_SHOWN)
    }

    private fun isSuitable(source: String, rime: String, word: DictionaryWord): Boolean {
        val text = word.text
        return text.length in (rime.length + 1)..MAX_LENGTH &&
            text.all { it in 'a'..'z' } &&
            text.endsWith(rime) &&
            text != source &&
            text !in BLOCKED &&
            (word.perMillion ?: 0.0) >= MIN_PER_MILLION
    }

    /** "ship" becomes sh, i, p: the longest known tile first. Null if the word cannot be spelled with the tiles. */
    fun splitIntoTiles(word: String): List<String>? {
        val tiles = mutableListOf<String>()
        var i = 0
        while (i < word.length) {
            val tile = (3 downTo 1)
                .filter { i + it <= word.length }
                .map { word.substring(i, i + it) }
                .firstOrNull { it in FlashcardWords.knownTiles }
                ?: return null
            tiles += tile
            i += tile.length
        }
        return tiles
    }

    /**
     * Words a young child should not be shown, even though they are real English. A short list
     * of the obvious ones; it is a safety net on top of the frequency and length checks, not a promise.
     */
    private val BLOCKED = setOf(
        "ass", "bitch", "boob", "boobs", "butt", "crap", "cunt", "damn", "dick", "fag", "fuck", "hell",
        "hoe", "piss", "porn", "prick", "sex", "sexy", "shit", "slut", "tit", "tits", "turd", "wank", "whore",
        "bomb", "dead", "die", "drug", "drugs", "gun", "guns", "hate", "kill", "nude", "rape", "slap", "stab", "suck"
    )
}
