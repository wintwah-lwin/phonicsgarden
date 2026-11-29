package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SliderTrackTest {

    @Test
    fun equalSegments_shareTheTrackEvenly() {
        val track = SliderTrack(listOf(1f, 1f, 1f))

        assertEquals(0, track.indexAt(0f))
        assertEquals(0, track.indexAt(0.32f))
        assertEquals(1, track.indexAt(0.34f))
        assertEquals(1, track.indexAt(0.5f))
        assertEquals(2, track.indexAt(0.67f))
        assertEquals(2, track.indexAt(1f))
    }

    @Test
    fun widerSegments_getMoreOfTheTrack() {
        val track = SliderTrack(listOf(3f, 1f)) // 75% / 25%

        assertEquals(0, track.indexAt(0.7f))
        assertEquals(1, track.indexAt(0.8f))
    }

    @Test
    fun valuesOutsideTheTrack_areClamped() {
        val track = SliderTrack(listOf(1f, 1f))

        assertEquals(0, track.indexAt(-3f))
        assertEquals(1, track.indexAt(7f))
    }

    @Test
    fun centerOf_isInsideItsOwnSegment() {
        val track = SliderTrack(listOf(2f, 5f, 3f, 1f))

        (0 until track.size).forEach { assertEquals(it, track.indexAt(track.centerOf(it))) }
        assertTrue(track.centerOf(0) < track.centerOf(1) && track.centerOf(1) < track.centerOf(2))
    }

    @Test
    fun anEmptyTrack_hasNoSegments() {
        val track = SliderTrack(emptyList())

        assertEquals(-1, track.indexAt(0.5f))
        assertEquals(0f, track.centerOf(0), 0f)
    }

    @Test
    fun storyWords_runThroughEverySentence_andKnowWhereSentencesEnd() {
        val words = StoryText.words(listOf("Pat sat on a mat.", "A cat sat!"))

        assertEquals(listOf("Pat", "sat", "on", "a", "mat.", "A", "cat", "sat!"), words.map { it.text })
        assertEquals(listOf(4, 7), words.withIndex().filter { it.value.endsSentence }.map { it.index })
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 1, 1), words.map { it.sentence })
    }

    @Test
    fun spokenWords_haveNoPunctuation() {
        val words = StoryText.words(listOf("Tap, tap, tap!"))

        assertEquals(listOf("Tap", "tap", "tap"), words.map { it.spoken })
    }

    @Test
    fun longerWords_getMoreRoomThanShortOnes() {
        val words = StoryText.words(listOf("A frog sat."))
        val weights = words.map(StoryText::weightOf)

        assertTrue(weights[1] > weights[0]) // "frog" is wider than "A"
        assertTrue(weights.all { it >= 2f })
    }
}
