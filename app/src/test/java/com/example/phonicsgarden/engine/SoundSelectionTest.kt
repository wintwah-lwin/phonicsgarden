package com.example.phonicsgarden.engine

import com.example.phonicsgarden.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundSelectionTest {

    private val all = SeedData.graphemes
    private fun g(letter: String) = all.first { it.letter == letter }

    @Test
    fun encodeThenDecode_roundTrips() {
        val encoded = SoundSelection.encode(listOf("s", "a", "t", "a"))
        assertEquals("a,s,t", encoded)
        assertEquals(setOf("a", "s", "t"), SoundSelection.decode(encoded))
    }

    @Test
    fun decode_ofNullOrBlank_isEmpty() {
        assertTrue(SoundSelection.decode(null).isEmpty())
        assertTrue(SoundSelection.decode("").isEmpty())
        assertTrue(SoundSelection.decode(" , ,").isEmpty())
    }

    @Test
    fun groupOf_separatesVowelsFromConsonants() {
        assertEquals(SoundSelection.Group.VOWELS, SoundSelection.groupOf(g("a")))
        assertEquals(SoundSelection.Group.VOWELS, SoundSelection.groupOf(g("u")))
        assertEquals(SoundSelection.Group.CONSONANTS, SoundSelection.groupOf(g("s")))
    }

    @Test
    fun narrow_keepsOnlyChosenSounds() {
        val result = SoundSelection.narrow(all, setOf("s", "a"))
        assertEquals(setOf("s", "a"), result.map { it.letter }.toSet())
    }

    @Test
    fun narrow_withNoChoiceOrUnknownLetters_returnsWholePool() {
        assertEquals(all, SoundSelection.narrow(all, emptySet()))
        assertEquals(all, SoundSelection.narrow(all, setOf("zzz")))
    }

    @Test
    fun optionPool_staysInsideChosenWhenThereAreEnough() {
        val chosen = listOf(g("a"), g("e"), g("i"), g("o"), g("u"))
        assertEquals(chosen, SoundSelection.optionPool(chosen, all))
    }

    @Test
    fun optionPool_topsUpWhenTooFewChosen() {
        val chosen = listOf(g("a"))
        val pool = SoundSelection.optionPool(chosen, all, optionCount = 4)
        assertEquals(4, pool.size)
        assertEquals("a", pool.first().letter)
        assertEquals(4, pool.map { it.letter }.distinct().size)
    }

    @Test
    fun fillRound_repeatsInOrderToReachLength() {
        assertEquals(listOf(1, 2, 1, 2, 1), SoundSelection.fillRound(listOf(1, 2), 5))
        assertEquals(listOf(1, 2, 3), SoundSelection.fillRound(listOf(1, 2, 3, 4), 3))
        assertEquals(emptyList<Int>(), SoundSelection.fillRound(emptyList<Int>(), 5))
    }
}
