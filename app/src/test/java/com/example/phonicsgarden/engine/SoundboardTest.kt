package com.example.phonicsgarden.engine

import com.example.phonicsgarden.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundboardTest {

    private val sections = Soundboard.sections(SeedData.graphemes)

    @Test
    fun hasLettersDigraphsAndLongVowels_inThatOrder() {
        assertEquals(listOf("🔤 Letters", "🔗 Digraphs", "🌟 Long vowels"), sections.map { it.title })
    }

    @Test
    fun lettersAreAllTwentySixInAlphabeticalOrder() {
        assertEquals(('a'..'z').map { it.toString() }, sections[0].sounds.map { it.letter })
    }

    @Test
    fun digraphsAndLongVowelsAreAllThere() {
        assertEquals(listOf("sh", "ch", "th", "wh", "ng", "oi", "oo", "ou"), sections[1].sounds.map { it.letter })
        assertEquals(listOf("ā", "ē", "ī", "ō", "ū"), sections[2].sounds.map { it.letter })
    }

    @Test
    fun everySoundAppearsExactlyOnce() {
        val shown = sections.flatMap { it.sounds }
        assertEquals(SeedData.graphemes.size, shown.size)
        assertEquals(shown.size, shown.map { it.letter }.toSet().size)
    }

    @Test
    fun emptySectionsAreLeftOut() {
        val onlyLetters = Soundboard.sections(SeedData.graphemes.filter { it.letter.length == 1 && it.letter[0] in 'a'..'z' })
        assertEquals(1, onlyLetters.size)
        assertTrue(onlyLetters.first().hint == null)
    }
}
