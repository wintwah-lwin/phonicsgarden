package com.example.phonicsgarden.engine

import com.example.phonicsgarden.data.local.entity.Grapheme

/**
 * Pure logic for "which sounds do I want to practise?". Used by the sound picker and by all
 * three minigames, so it is easy to unit test and the games stay consistent.
 *
 * The chosen sounds travel through navigation as one comma-separated string (e.g. "a,e,s").
 * An empty string means "no choice made": the game uses every plain letter sound.
 */
object SoundSelection {

    /** Names of the navigation arguments, read from a ViewModel's SavedStateHandle. */
    const val ARG_LETTERS = "letters"
    const val ARG_ENDLESS = "endless"

    /** How many answer choices Bubble Pop shows. */
    const val OPTION_COUNT = 4

    /** The kinds of sound a child can practise. Each is its own mode in the sound picker. */
    enum class Mode(val title: String) {
        LETTERS("Letters"),
        DIGRAPHS("Digraphs"),
        LONG_VOWELS("Long vowels")
    }

    enum class Group(val title: String) {
        VOWELS("Short vowels"),
        CONSONANTS("Consonants"),
        CONSONANT_DIGRAPHS("Consonant digraphs"),
        VOWEL_DIGRAPHS("Vowel digraphs"),
        LONG_VOWELS("Long vowels")
    }

    private val vowelLetters = setOf("a", "e", "i", "o", "u")
    private val consonantDigraphs = setOf("sh", "ch", "th", "wh", "ng")
    private val vowelDigraphs = setOf("oi", "oo", "ou")

    /** Long vowels are written with a macron, as in many phonics schemes: ā ē ī ō ū. */
    val longVowels = setOf("ā", "ē", "ī", "ō", "ū")

    fun modeOf(grapheme: Grapheme): Mode = when {
        grapheme.letter in longVowels -> Mode.LONG_VOWELS
        grapheme.letter.length > 1 -> Mode.DIGRAPHS
        else -> Mode.LETTERS
    }

    fun groupOf(grapheme: Grapheme): Group = when (grapheme.letter) {
        in longVowels -> Group.LONG_VOWELS
        in consonantDigraphs -> Group.CONSONANT_DIGRAPHS
        in vowelDigraphs -> Group.VOWEL_DIGRAPHS
        in vowelLetters -> Group.VOWELS
        else -> Group.CONSONANTS
    }

    fun encode(letters: Collection<String>): String = letters.distinct().sorted().joinToString(",")

    fun decode(encoded: String?): Set<String> =
        encoded.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    /**
     * The sounds that belong together with the chosen ones: all the plain letters when nothing
     * was chosen, otherwise every sound of the same mode as the first chosen sound. This keeps
     * a digraph game made of digraphs only, and so on.
     */
    fun modePool(all: List<Grapheme>, chosen: Set<String>): List<Grapheme> {
        val mode = if (chosen.isEmpty()) {
            Mode.LETTERS
        } else {
            all.firstOrNull { it.letter in chosen }?.let(::modeOf) ?: Mode.LETTERS
        }
        return all.filter { modeOf(it) == mode }
    }

    /** The sounds to practise: the chosen ones, or the whole pool if nothing valid was chosen. */
    fun narrow(pool: List<Grapheme>, chosen: Set<String>): List<Grapheme> =
        if (chosen.isEmpty()) pool else pool.filter { it.letter in chosen }.ifEmpty { pool }

    /**
     * The sounds used to make wrong answers. Staying inside the chosen sounds keeps practice
     * focused (only vowels, for example); if too few were chosen to fill the options, the rest
     * are topped up from the same mode so every question still has enough choices.
     */
    fun optionPool(
        chosen: List<Grapheme>,
        unlocked: List<Grapheme>,
        optionCount: Int = OPTION_COUNT
    ): List<Grapheme> {
        if (chosen.size >= optionCount) return chosen
        val extra = unlocked.filter { u -> chosen.none { it.letter == u.letter } }
            .shuffled()
            .take(optionCount - chosen.size)
        return chosen + extra
    }

    /** Repeats [items] in order until there are [length] of them (so one chosen sound still plays a full round). */
    fun <T> fillRound(items: List<T>, length: Int): List<T> =
        if (items.isEmpty()) emptyList() else List(length) { items[it % items.size] }

    /**
     * One round of targets: the sounds the child knows least come first (the shuffle is kept
     * within a mastery box because the sort is stable), repeated to fill [length].
     */
    fun roundTargets(wanted: List<Grapheme>, boxes: Map<Long, Int>, length: Int): List<Grapheme> =
        fillRound(wanted.shuffled().sortedBy { boxes[it.id] ?: 0 }, length)

    /** In endless play a fresh round never opens with the sound that just ended the last one. */
    fun avoidRepeat(last: Grapheme, next: List<Grapheme>): List<Grapheme> =
        if (next.size > 1 && next.first().id == last.id) next.drop(1) + next.first() else next
}
