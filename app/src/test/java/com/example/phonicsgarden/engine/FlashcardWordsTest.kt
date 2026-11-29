package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashcardWordsTest {

    private val words = FlashcardWords.all

    @Test
    fun theTilesSpellTheWord() {
        words.forEach { word ->
            assertEquals(word.text, word.units.joinToString("") { it.text })
        }
    }

    @Test
    fun everyTileHasASoundThePlayerCanSay() {
        words.forEach { word ->
            word.units.forEach { unit ->
                assertTrue("${word.text}: '${unit.spoken}' has no sound clip", unit.spoken in FlashcardWords.playableSounds)
            }
        }
    }

    @Test
    fun noWordIsListedTwice() {
        assertEquals(words.size, words.map { it.text }.toSet().size)
    }

    @Test
    fun everyWordHasAtLeastTwoSounds() {
        assertTrue(words.all { it.soundCount >= 2 })
    }

    @Test
    fun everyLevelHasPlentyOfWords_andEveryWordBelongsToOneLevel() {
        FlashcardLevel.entries.forEach { level ->
            assertTrue("${level.title} has too few words", words.count { level.accepts(it) } >= 10)
        }
        words.forEach { word -> assertEquals(word.text, 1, FlashcardLevel.entries.count { it.accepts(word) }) }
    }

    @Test
    fun levelsMatchTheSoundCount() {
        assertTrue(FlashcardLevel.SHORT.accepts(words.first { it.text == "cat" }))
        assertTrue(FlashcardLevel.SHORT.accepts(words.first { it.text == "ship" })) // sh-i-p is 3 sounds
        assertTrue(FlashcardLevel.FOUR.accepts(words.first { it.text == "lamp" }))
        assertTrue(FlashcardLevel.FIVE.accepts(words.first { it.text == "stamp" }))
        assertTrue(FlashcardLevel.LONG.accepts(words.first { it.text == "pumpkin" }))
    }

    @Test
    fun forLevels_filters_andNoChoiceMeansEverything() {
        val four = FlashcardWords.forLevels(setOf(FlashcardLevel.FOUR))
        assertTrue(four.isNotEmpty() && four.all { it.soundCount == 4 })
        assertEquals(words, FlashcardWords.forLevels(emptySet()))
        val both = FlashcardWords.forLevels(setOf(FlashcardLevel.FOUR, FlashcardLevel.FIVE))
        assertEquals(setOf(4, 5), both.map { it.soundCount }.toSet())
    }

    @Test
    fun encodeAndDecode_roundTrip() {
        val levels = setOf(FlashcardLevel.LONG, FlashcardLevel.SHORT)
        assertEquals("SHORT,LONG", FlashcardWords.encode(levels))
        assertEquals(levels, FlashcardWords.decode(FlashcardWords.encode(levels)))
        assertTrue(FlashcardWords.decode(null).isEmpty())
        assertTrue(FlashcardWords.decode("nonsense").isEmpty())
    }

    @Test
    fun vowelTilesAreRecognised() {
        val ship = words.first { it.text == "ship" }.units
        assertEquals(listOf(false, true, false), ship.map { it.isVowel })
        assertTrue(words.first { it.text == "rain" }.units.first { it.text == "ai" }.isVowel)
        assertFalse(SoundUnit("sh").isVowel)
    }
}
