package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordFamilyTest {

    private fun w(text: String, perMillion: Double? = 10.0) = DictionaryWord(text, perMillion)

    @Test
    fun rime_isTheWordFromItsFirstVowel() {
        assertEquals("at", WordFamily.rime("cat"))
        assertEquals("ip", WordFamily.rime("ship"))
        assertEquals("oon", WordFamily.rime("moon"))
        assertEquals("ee", WordFamily.rime("tree"))
        assertEquals("at", WordFamily.rime("at"))
    }

    @Test
    fun rime_treatsTheUInQuAsPartOfTheFirstSound() {
        assertEquals("it", WordFamily.rime("quit"))
    }

    @Test
    fun rime_ofAWordWithoutAVowel_isNull() {
        assertNull(WordFamily.rime("shh"))
    }

    @Test
    fun pattern_matchesEveryWordEndingWithTheRime() {
        assertEquals("*at", WordFamily.pattern("at"))
    }

    @Test
    fun choose_keepsCommonShortWordsThatEndTheSameWay_mostCommonFirst() {
        val chosen = WordFamily.choose(
            source = "cat",
            rime = "at",
            candidates = listOf(w("mat", 10.0), w("hat", 20.0), w("bat", 30.0), w("that", 50.0))
        )

        assertEquals(listOf("that", "bat", "hat", "mat"), chosen)
    }

    @Test
    fun choose_leavesOutTheSourceWord_theBareRime_andDuplicates() {
        val chosen = WordFamily.choose(
            source = "cat",
            rime = "at",
            candidates = listOf(w("cat"), w("at"), w("bat"), w("Bat"), w("bat"))
        )

        assertEquals(listOf("bat"), chosen)
    }

    @Test
    fun choose_leavesOutRareWordsAndWordsOfUnknownFrequency() {
        val chosen = WordFamily.choose(
            source = "cat",
            rime = "at",
            candidates = listOf(w("gat", 0.3), w("zat", null), w("rat", 4.0))
        )

        assertEquals(listOf("rat"), chosen)
    }

    @Test
    fun choose_leavesOutWordsThatAreTooLongOrNotPlainLetters() {
        val chosen = WordFamily.choose(
            source = "cat",
            rime = "at",
            candidates = listOf(w("combatant"), w("b-at"), w("bat!"), w("b4at"), w("flat"))
        )

        assertEquals(listOf("flat"), chosen)
    }

    @Test
    fun choose_leavesOutWordsWithTooManySounds() {
        // "combat" is six letters but six sounds (c o m b a t), more than a card can take.
        val chosen = WordFamily.choose("cat", "at", listOf(w("combat"), w("bat")))

        assertEquals(listOf("bat"), chosen)
    }

    @Test
    fun choose_neverShowsBlockedWords_whateverTheirFrequency() {
        val chosen = WordFamily.choose(
            source = "bit",
            rime = "it",
            candidates = listOf(w("shit", 500.0), w("tit", 400.0), w("sit", 100.0), w("hit", 90.0))
        )

        assertEquals(listOf("sit", "hit"), chosen)
    }

    @Test
    fun choose_showsAtMostSixWords() {
        val many = listOf("bat", "hat", "mat", "rat", "sat", "vat", "pat", "fat", "flat", "that")
            .mapIndexed { i, text -> w(text, 100.0 - i) }

        assertEquals(WordFamily.MAX_SHOWN, WordFamily.choose("cat", "at", many).size)
    }

    @Test
    fun splitIntoTiles_usesTheLongestKnownTileFirst() {
        assertEquals(listOf("sh", "i", "p"), WordFamily.splitIntoTiles("ship"))
        assertEquals(listOf("n", "igh", "t"), WordFamily.splitIntoTiles("night"))
        assertEquals(listOf("b", "e", "ll"), WordFamily.splitIntoTiles("bell"))
    }

    @Test
    fun splitIntoTiles_ofNothing_isEmpty() {
        assertTrue(WordFamily.splitIntoTiles("")!!.isEmpty())
    }
}
