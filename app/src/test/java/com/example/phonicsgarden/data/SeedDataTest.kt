package com.example.phonicsgarden.data

import com.example.phonicsgarden.data.local.SeedData
import com.example.phonicsgarden.data.local.WordPictures
import com.example.phonicsgarden.data.local.entity.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {

    @Test
    fun `every bundled word has a picture`() {
        SeedData.words.forEach {
            assertEquals(it.text, WordPictures.emojiFor(it.text), it.emoji)
        }
    }

    @Test
    fun `every word starts with a taught letter and carries that letter's phase`() {
        SeedData.words.forEach { word ->
            val grapheme = SeedData.graphemes.firstOrNull { it.letter == word.firstLetter }
            assertNotNull("No grapheme for ${word.text}", grapheme)
            assertEquals(grapheme!!.phase, word.phase)
            assertEquals(WordPictures.leadingSound(word.text), word.firstLetter)
        }
    }

    @Test
    fun `bundled words are marked as bundled`() {
        SeedData.words.forEach { assertEquals(Word.SOURCE_BUNDLED, it.source) }
    }

    @Test
    fun `all 26 letters are available from the start`() {
        val letters = SeedData.graphemes.filter { it.letter.length == 1 && it.letter[0] in 'a'..'z' }
        assertEquals(('a'..'z').map { it.toString() }, letters.map { it.letter }.sorted())
    }

    @Test
    fun `digraphs and long vowels are included as their own sounds`() {
        val letters = SeedData.graphemes.map { it.letter }
        listOf("sh", "ch", "th", "wh", "ng", "oi", "oo", "ou", "ā", "ē", "ī", "ō", "ū").forEach {
            assertTrue("Missing $it", it in letters)
        }
        assertEquals(letters.size, letters.toSet().size)
    }

    @Test
    fun `words that start with a digraph or long vowel are filed under that sound`() {
        fun first(text: String) = SeedData.words.first { it.text == text }.firstLetter
        assertEquals("ch", first("chair"))
        assertEquals("sh", first("ship"))
        assertEquals("ā", first("angel"))
        assertEquals("ī", first("ice"))
        assertEquals("c", first("cat"))
    }

    @Test
    fun `grapheme ids are unique`() {
        val ids = SeedData.graphemes.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `every taught letter has at least one word to play with`() {
        SeedData.graphemes.filter { it.letter !in SeedData.lettersWithoutPictureWords }.forEach { g ->
            assertTrue("No word for ${g.letter}", SeedData.words.any { it.firstLetter == g.letter })
        }
    }
}
