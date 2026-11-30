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

    @Test
    fun modeOf_separatesLettersDigraphsAndLongVowels() {
        assertEquals(SoundSelection.Mode.LETTERS, SoundSelection.modeOf(g("s")))
        assertEquals(SoundSelection.Mode.DIGRAPHS, SoundSelection.modeOf(g("sh")))
        assertEquals(SoundSelection.Mode.DIGRAPHS, SoundSelection.modeOf(g("oi")))
        assertEquals(SoundSelection.Mode.LONG_VOWELS, SoundSelection.modeOf(g("ā")))
    }

    @Test
    fun groupOf_namesTheNewGroups() {
        assertEquals(SoundSelection.Group.CONSONANT_DIGRAPHS, SoundSelection.groupOf(g("ch")))
        assertEquals(SoundSelection.Group.CONSONANT_DIGRAPHS, SoundSelection.groupOf(g("ng")))
        assertEquals(SoundSelection.Group.VOWEL_DIGRAPHS, SoundSelection.groupOf(g("oo")))
        assertEquals(SoundSelection.Group.LONG_VOWELS, SoundSelection.groupOf(g("ū")))
    }

    @Test
    fun everyModeHasSounds_andEverySoundBelongsToExactlyOneMode() {
        SoundSelection.Mode.entries.forEach { mode ->
            assertTrue(mode.name, all.any { SoundSelection.modeOf(it) == mode })
        }
        assertEquals(all.size, SoundSelection.Mode.entries.sumOf { m -> all.count { SoundSelection.modeOf(it) == m } })
    }

    @Test
    fun modePool_withNoChoice_isThePlainLetters() {
        val pool = SoundSelection.modePool(all, emptySet())
        assertEquals(26, pool.size)
        assertTrue(pool.all { SoundSelection.modeOf(it) == SoundSelection.Mode.LETTERS })
    }

    @Test
    fun modePool_followsTheModeOfTheChosenSounds() {
        val digraphs = SoundSelection.modePool(all, setOf("sh", "ch"))
        assertTrue(digraphs.all { SoundSelection.modeOf(it) == SoundSelection.Mode.DIGRAPHS })
        assertEquals(8, digraphs.size)

        val longVowels = SoundSelection.modePool(all, setOf("ē"))
        assertEquals(setOf("ā", "ē", "ī", "ō", "ū"), longVowels.map { it.letter }.toSet())
    }

    @Test
    fun encodeAndDecode_keepMacronLetters() {
        val encoded = SoundSelection.encode(listOf("ā", "sh", "ē"))
        assertEquals(setOf("ā", "sh", "ē"), SoundSelection.decode(encoded))
    }

    @Test
    fun roundTargets_putsLeastKnownSoundsFirstAndFillsTheRound() {
        val wanted = listOf(g("s"), g("a"), g("t"))
        val boxes = mapOf(g("s").id to 3, g("a").id to 0, g("t").id to 1)

        val round = SoundSelection.roundTargets(wanted, boxes, 7)

        assertEquals(7, round.size)
        assertEquals(listOf("a", "t", "s", "a", "t", "s", "a"), round.map { it.letter })
    }

    @Test
    fun roundTargets_ofNothing_isEmpty() {
        assertTrue(SoundSelection.roundTargets(emptyList(), emptyMap(), 10).isEmpty())
    }

    @Test
    fun avoidRepeat_movesTheRepeatedSoundToTheEnd() {
        val next = listOf(g("s"), g("a"), g("t"))
        assertEquals(listOf("a", "t", "s"), SoundSelection.avoidRepeat(g("s"), next).map { it.letter })
    }

    @Test
    fun avoidRepeat_leavesOtherRoundsAloneAndKeepsASingleSound() {
        val next = listOf(g("a"), g("t"))
        assertEquals(next, SoundSelection.avoidRepeat(g("s"), next))
        assertEquals(listOf(g("s")), SoundSelection.avoidRepeat(g("s"), listOf(g("s"))))
    }
}
