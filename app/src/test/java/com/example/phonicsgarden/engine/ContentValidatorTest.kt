package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentValidatorTest {

    private fun story(
        id: Int = 101,
        title: String = "Sam and the Ant",
        phase: Int = 1,
        emoji: String = "🐜",
        description: String = "Phase 1 story (s, a, t, p, i, n)",
        sentences: List<String> = listOf("Sam sat in the sun.", "An ant sat on his hat!"),
        pictures: List<String> = listOf("🧒☀️", "🐜🎩")
    ) = StoryEntry(id, title, phase, emoji, description, sentences, pictures)

    private fun card(text: String = "ship", tiles: List<String> = listOf("sh", "i", "p"), emoji: String = "🚢") =
        FlashcardEntry(text, tiles, emoji)

    // --- Stories --------------------------------------------------------------------------------

    @Test
    fun `a good story is accepted`() {
        val result = ContentValidator.validateStories(listOf(story()))

        assertEquals(1, result.accepted.size)
        assertEquals(0, result.rejected)
    }

    @Test
    fun `a story may have no pictures`() {
        val result = ContentValidator.validateStories(listOf(story(pictures = emptyList())))

        assertEquals(1, result.accepted.size)
    }

    @Test
    fun `text is trimmed as a story is accepted`() {
        val accepted = ContentValidator.validateStories(listOf(story(title = "  Sam and the Ant  "))).accepted.single()

        assertEquals("Sam and the Ant", accepted.title)
    }

    @Test
    fun `ids below the downloaded range are rejected so built-in stories can never be replaced`() {
        val result = ContentValidator.validateStories(listOf(story(id = 1), story(id = 99), story(id = 100)))

        assertEquals(listOf(100), result.accepted.map { it.id })
        assertEquals(2, result.rejected)
    }

    @Test
    fun `an id too high is rejected`() {
        assertEquals(1, ContentValidator.validateStories(listOf(story(id = 10_000))).rejected)
    }

    @Test
    fun `a repeated id keeps only the first story`() {
        val result = ContentValidator.validateStories(listOf(story(title = "First"), story(title = "Second")))

        assertEquals(listOf("First"), result.accepted.map { it.title })
        assertEquals(1, result.rejected)
    }

    @Test
    fun `phases outside the taught range are rejected`() {
        val result = ContentValidator.validateStories(listOf(story(id = 101, phase = 0), story(id = 102, phase = 7)))

        assertTrue(result.accepted.isEmpty())
    }

    @Test
    fun `sentences with digits, symbols, markup or line breaks are rejected`() {
        val bad = listOf(
            "Call 555 now",
            "Visit <b>us</b>",
            "Click http://x.y",
            "Line one\nline two",
            "Buy now \$5",
            ""
        )

        bad.forEachIndexed { i, sentence ->
            val result = ContentValidator.validateStories(listOf(story(id = 101 + i, sentences = listOf(sentence), pictures = emptyList())))
            assertTrue("'$sentence' should be rejected", result.accepted.isEmpty())
        }
    }

    @Test
    fun `a sentence that is too long is rejected`() {
        val long = "A ".repeat(ContentValidator.MAX_SENTENCE_LENGTH)

        assertTrue(ContentValidator.validateStories(listOf(story(sentences = listOf(long), pictures = emptyList()))).accepted.isEmpty())
    }

    @Test
    fun `a story with no sentences or too many is rejected`() {
        val none = story(id = 101, sentences = emptyList(), pictures = emptyList())
        val many = story(
            id = 102,
            sentences = List(ContentValidator.MAX_SENTENCES + 1) { "A cat sat." },
            pictures = emptyList()
        )

        assertTrue(ContentValidator.validateStories(listOf(none, many)).accepted.isEmpty())
    }

    @Test
    fun `pictures must match the sentences one for one`() {
        val tooFew = story(pictures = listOf("🐜"))

        assertTrue(ContentValidator.validateStories(listOf(tooFew)).accepted.isEmpty())
    }

    @Test
    fun `a picture that carries text is rejected`() {
        val sneaky = story(pictures = listOf("🧒☀️", "buy now"))

        assertTrue(ContentValidator.validateStories(listOf(sneaky)).accepted.isEmpty())
    }

    @Test
    fun `a title with symbols is rejected`() {
        assertTrue(ContentValidator.validateStories(listOf(story(title = "Win \$\$\$"))).accepted.isEmpty())
    }

    @Test
    fun `no more than the maximum number of stories are accepted`() {
        val many = (1..ContentValidator.MAX_STORIES + 5).map { story(id = 100 + it) }

        val result = ContentValidator.validateStories(many)

        assertEquals(ContentValidator.MAX_STORIES, result.accepted.size)
        assertEquals(5, result.rejected)
    }

    // --- Flashcards -----------------------------------------------------------------------------

    @Test
    fun `a good flashcard word is accepted`() {
        val result = ContentValidator.validateFlashcards(listOf(card()))

        assertEquals(listOf("ship"), result.accepted.map { it.text })
        assertEquals(0, result.rejected)
    }

    @Test
    fun `a flashcard picture is optional`() {
        assertEquals(1, ContentValidator.validateFlashcards(listOf(card(emoji = ""))).accepted.size)
    }

    @Test
    fun `tiles that do not spell the word are rejected`() {
        val result = ContentValidator.validateFlashcards(listOf(card(text = "ship", tiles = listOf("sh", "o", "p"))))

        assertTrue(result.accepted.isEmpty())
    }

    @Test
    fun `a tile the app cannot say is rejected`() {
        val result = ContentValidator.validateFlashcards(listOf(card(text = "zzx", tiles = listOf("zz", "x"))))

        assertTrue(result.accepted.isEmpty())
    }

    @Test
    fun `words with capitals or symbols are rejected, and capitals in tiles are tidied`() {
        val result = ContentValidator.validateFlashcards(
            listOf(
                card(text = "sh1p", tiles = listOf("sh", "1", "p")),
                card(text = "Ship", tiles = listOf("SH", "I", "P"))
            )
        )

        // The second is accepted once lowercased; the first can never be.
        assertEquals(listOf("ship"), result.accepted.map { it.text })
        assertEquals(1, result.rejected)
    }

    @Test
    fun `a single tile word is rejected`() {
        assertTrue(ContentValidator.validateFlashcards(listOf(card(text = "a", tiles = listOf("a")))).accepted.isEmpty())
    }

    @Test
    fun `words the app already has are not added again`() {
        val result = ContentValidator.validateFlashcards(listOf(card()), alreadyHave = setOf("ship"))

        assertTrue(result.accepted.isEmpty())
        assertEquals(1, result.rejected)
    }

    @Test
    fun `a repeated word is kept once`() {
        val result = ContentValidator.validateFlashcards(listOf(card(), card()))

        assertEquals(1, result.accepted.size)
        assertEquals(1, result.rejected)
    }

    @Test
    fun `a flashcard picture that carries text is rejected`() {
        assertTrue(ContentValidator.validateFlashcards(listOf(card(emoji = "ship"))).accepted.isEmpty())
    }

    @Test
    fun `every tile the validator allows has a sound`() {
        // If a tile were allowed but had no spoken sound, tapping it would say the letters instead.
        FlashcardWords.knownTiles.forEach { tile ->
            val spoken = FlashcardWords.create(tile, listOf(tile)).units.single().spoken
            assertTrue("no sound for '$tile'", FlashcardWords.playableSounds.contains(spoken))
        }
    }
}
