package com.example.phonicsgarden.engine

import com.example.phonicsgarden.data.local.entity.Grapheme

/**
 * Pure logic for "which sounds do I want to practise?". Used by the sound picker and by all
 * three minigames, so it is easy to unit test and the games stay consistent.
 *
 * The chosen sounds travel through navigation as one comma-separated string (e.g. "a,e,s").
 * An empty string means "no choice made": the game uses every sound the grown-up has unlocked.
 */
object SoundSelection {

    /** Name of the navigation argument, read from the ViewModel's SavedStateHandle. */
    const val ARG_LETTERS = "letters"

    /** How many answer choices Bubble Pop shows. */
    const val OPTION_COUNT = 4

    enum class Group(val title: String) {
        VOWELS("Short vowels"),
        CONSONANTS("Consonants")
    }

    private val vowelLetters = setOf("a", "e", "i", "o", "u")

    fun groupOf(grapheme: Grapheme): Group =
        if (grapheme.letter in vowelLetters) Group.VOWELS else Group.CONSONANTS

    fun encode(letters: Collection<String>): String = letters.distinct().sorted().joinToString(",")

    fun decode(encoded: String?): Set<String> =
        encoded.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    /** The sounds to practise: the chosen ones, or the whole pool if nothing valid was chosen. */
    fun narrow(pool: List<Grapheme>, chosen: Set<String>): List<Grapheme> =
        if (chosen.isEmpty()) pool else pool.filter { it.letter in chosen }.ifEmpty { pool }

    /**
     * The sounds used to make wrong answers. Staying inside the chosen sounds keeps practice
     * focused (only vowels, for example); if too few were chosen to fill the options, the rest
     * are topped up from the unlocked sounds so every question still has enough choices.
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
}
