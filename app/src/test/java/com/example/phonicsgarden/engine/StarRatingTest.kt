package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class StarRatingTest {

    @Test
    fun aPerfectOrNearPerfectRound_earnsThreeStars() {
        assertEquals(3, StarRating.stars(6, 6))
        assertEquals(3, StarRating.stars(5, 6)) // 83%
        assertEquals(3, StarRating.stars(4, 5)) // exactly 80%
    }

    @Test
    fun aMiddlingRound_earnsTwoStars() {
        assertEquals(2, StarRating.stars(4, 6)) // 67%
        assertEquals(2, StarRating.stars(2, 4)) // exactly 50%
    }

    @Test
    fun everyFinishedRound_earnsAtLeastOneStar() {
        assertEquals(1, StarRating.stars(0, 6))
        assertEquals(1, StarRating.stars(1, 6))
        assertEquals(1, StarRating.stars(0, 0)) // no questions: still no empty result
    }

    @Test
    fun outOfRangeScores_areClamped() {
        assertEquals(3, StarRating.stars(99, 6))
        assertEquals(1, StarRating.stars(-5, 6))
    }
}
