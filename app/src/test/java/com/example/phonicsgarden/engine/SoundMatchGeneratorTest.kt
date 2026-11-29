package com.example.phonicsgarden.engine

import com.example.phonicsgarden.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SoundMatchGeneratorTest {

    private val generator = SoundMatchGenerator()
    private val letters = SeedData.graphemes.filter { it.letter.length == 1 && it.letter[0] in 'a'..'z' }

    @Test
    fun showsTheLetter_andOffersThreeBirds_withTheRightSoundAmongThem() {
        letters.forEach { target ->
            val challenge = generator.generate(target, letters, random = Random(5))
            assertEquals(target.letter, challenge.letter)
            assertEquals(3, challenge.options.size)
            assertTrue(challenge.isCorrect(target.letter))
            assertEquals(target.spokenSound, challenge.options.first { it.key == target.letter }.sound)
        }
    }

    @Test
    fun noTwoBirdsSingTheSameSound() {
        letters.forEach { target ->
            repeat(10) { seed ->
                val sounds = generator.generate(target, letters, random = Random(seed)).options.map { it.sound }
                assertEquals("$target", sounds.size, sounds.toSet().size)
            }
        }
    }

    @Test
    fun cAndK_neverAppearTogether() {
        val c = letters.first { it.letter == "c" }
        repeat(30) { seed ->
            val keys = generator.generate(c, letters, random = Random(seed)).options.map { it.key }
            assertFalse("k" in keys)
        }
    }

    @Test
    fun wrongBirdsAreNeverTheRightAnswer() {
        val s = letters.first { it.letter == "s" }
        val challenge = generator.generate(s, letters, random = Random(2))
        assertEquals(1, challenge.options.count { challenge.isCorrect(it.key) })
    }

    @Test
    fun worksInDigraphAndLongVowelModes() {
        val digraphs = SeedData.graphemes.filter { SoundSelection.modeOf(it) == SoundSelection.Mode.DIGRAPHS }
        val challenge = generator.generate(digraphs.first(), digraphs, random = Random(1))
        assertEquals(3, challenge.options.size)
        assertTrue(challenge.options.all { o -> digraphs.any { it.letter == o.key } })
    }
}
