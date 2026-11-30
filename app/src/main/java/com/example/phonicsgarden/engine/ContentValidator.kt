package com.example.phonicsgarden.engine

/** One story from a downloaded content pack, before it has been checked. */
data class StoryEntry(
    val id: Int,
    val title: String,
    val phase: Int,
    val emoji: String,
    val description: String,
    val sentences: List<String>,
    val pictures: List<String>
)

/** One flashcard word from a downloaded content pack, before it has been checked. */
data class FlashcardEntry(val text: String, val tiles: List<String>, val emoji: String)

data class StoryValidation(val accepted: List<StoryEntry>, val rejected: Int)
data class FlashcardValidation(val accepted: List<FlashcardEntry>, val rejected: Int)

/**
 * Checks downloaded stories and flashcard words before they are stored, like [WordPackValidator]
 * does for words. Anything that is not simple reading text a child can safely be shown, or a word
 * the app cannot sound out tile by tile, is rejected, so a bad or tampered file cannot put
 * unexpected content in front of a child. Entries are tidied (trimmed) as they are accepted.
 */
object ContentValidator {

    // Stories
    /** Downloaded stories use ids from here up, so they can never replace a story built into the app. */
    const val MIN_STORY_ID = 100
    const val MAX_STORY_ID = 9_999
    const val MAX_STORIES = 30
    const val MAX_TITLE_LENGTH = 40
    const val MAX_DESCRIPTION_LENGTH = 60
    const val MAX_SENTENCES = 10
    const val MAX_SENTENCE_LENGTH = 80
    const val MIN_PHASE = 1
    const val MAX_PHASE = 6

    // Flashcards
    const val MAX_FLASHCARDS = 200
    const val MIN_TILES = 2
    const val MAX_TILES = 8

    /** Letters, spaces and ordinary sentence punctuation; no digits, symbols, markup or line breaks. */
    private val readable = Regex("^[A-Za-z][A-Za-z ,.'!?-]*$")

    /** Descriptions may also carry a phase number and brackets, like "Phase 1 story (s, a, t)". */
    private val describing = Regex("^[A-Za-z0-9][A-Za-z0-9 ,.'!?()-]*$")

    fun validateStories(entries: List<StoryEntry>): StoryValidation {
        val seenIds = mutableSetOf<Int>()
        val accepted = mutableListOf<StoryEntry>()
        var rejected = 0

        for (entry in entries) {
            val story = tidy(entry)
            if (isValidStory(story) && accepted.size < MAX_STORIES && seenIds.add(story.id)) {
                accepted += story
            } else {
                rejected++
            }
        }
        return StoryValidation(accepted, rejected)
    }

    private fun tidy(entry: StoryEntry) = entry.copy(
        title = entry.title.trim(),
        emoji = entry.emoji.trim(),
        description = entry.description.trim(),
        sentences = entry.sentences.map { it.trim() },
        pictures = entry.pictures.map { it.trim() }
    )

    private fun isValidStory(s: StoryEntry): Boolean =
        s.id in MIN_STORY_ID..MAX_STORY_ID &&
            s.phase in MIN_PHASE..MAX_PHASE &&
            isReadable(s.title, MAX_TITLE_LENGTH) &&
            (s.description.isEmpty() ||
                (s.description.length <= MAX_DESCRIPTION_LENGTH && describing.matches(s.description))) &&
            WordPackValidator.isPictureOnly(s.emoji) &&
            s.sentences.size in 1..MAX_SENTENCES &&
            s.sentences.all { isReadable(it, MAX_SENTENCE_LENGTH) } &&
            // Pictures are optional, but when there are some, each sentence has exactly one.
            (s.pictures.isEmpty() ||
                (s.pictures.size == s.sentences.size && s.pictures.all { WordPackValidator.isPictureOnly(it) }))

    private fun isReadable(text: String, maxLength: Int): Boolean =
        text.length in 1..maxLength && readable.matches(text)

    /**
     * @param alreadyHave texts the app already has (bundled cards), so a download never duplicates them.
     */
    fun validateFlashcards(entries: List<FlashcardEntry>, alreadyHave: Set<String> = emptySet()): FlashcardValidation {
        val seen = alreadyHave.toMutableSet()
        val accepted = mutableListOf<FlashcardEntry>()
        var rejected = 0

        for (entry in entries) {
            val text = entry.text.trim().lowercase()
            val tiles = entry.tiles.map { it.trim().lowercase() }
            val emoji = entry.emoji.trim()
            val valid = text.length in WordPackValidator.MIN_WORD_LENGTH..WordPackValidator.MAX_WORD_LENGTH &&
                text.all { it in 'a'..'z' } &&
                tiles.size in MIN_TILES..MAX_TILES &&
                tiles.all { it in FlashcardWords.knownTiles } &&
                // The tiles must spell the word exactly, or tapping them would say the wrong thing.
                tiles.joinToString("") == text &&
                (emoji.isEmpty() || WordPackValidator.isPictureOnly(emoji)) &&
                accepted.size < MAX_FLASHCARDS

            if (valid && seen.add(text)) {
                accepted += FlashcardEntry(text, tiles, emoji)
            } else {
                rejected++
            }
        }
        return FlashcardValidation(accepted, rejected)
    }
}
