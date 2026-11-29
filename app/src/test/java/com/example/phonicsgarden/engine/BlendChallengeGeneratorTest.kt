package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BlendChallengeGeneratorTest {

    private val generator = BlendChallengeGenerator()

    @Test
    fun splitsTheWordIntoItsSounds() {
        assertEquals(listOf("p", "i", "n"), generator.generate("pin", random = Random(1)).sounds)
    }

    @Test
    fun offersThreeDifferentPictures_includingTheRightOne() {
        repeat(50) { seed ->
            val challenge = generator.generate("cat", random = Random(seed))
            assertEquals(3, challenge.options.size)
            assertEquals(3, challenge.options.toSet().size)
            assertTrue("cat" in challenge.options)
            assertTrue(challenge.isCorrect("cat"))
        }
    }

    @Test
    fun wrongPicturesStartWithADifferentSound() {
        BlendWords.all.forEach { word ->
            val challenge = generator.generate(word, random = Random(7))
            challenge.options.filter { it != word }.forEach {
                assertTrue("$it starts like $word", it.first() != word.first())
            }
        }
    }

    @Test
    fun aSmallPoolIsToppedUpFromAllTheWords() {
        val challenge = generator.generate("pin", pool = listOf("pin"), random = Random(3))
        assertEquals(3, challenge.options.size)
    }

    @Test
    fun decodable_usesOnlyTheChosenLetters() {
        val words = BlendWords.decodable(setOf("s", "a", "t", "p", "i", "n"))
        assertTrue(words.size >= 3)
        words.forEach { word -> assertTrue(word.all { it.toString() in "satpin" }) }
        assertTrue("pin" in words)
    }

    @Test
    fun decodable_withNoChoice_isEveryWord() {
        assertEquals(BlendWords.all, BlendWords.decodable(emptySet()))
    }

    @Test
    fun everyWordHasThreeLetters_andNoDuplicates() {
        assertTrue(BlendWords.all.all { it.length == 3 })
        assertEquals(BlendWords.all.size, BlendWords.all.toSet().size)
    }
}
