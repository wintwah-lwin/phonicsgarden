package com.example.phonicsgarden.engine

/**
 * Turns a round's score into 1 to 3 stars. A finished round always earns at least one star:
 * there is no empty result and nothing to feel bad about.
 */
object StarRating {
    const val MAX_STARS = 3

    fun stars(correct: Int, total: Int): Int {
        if (total <= 0) return 1
        val ratio = correct.coerceIn(0, total).toFloat() / total
        return when {
            ratio >= 0.8f -> 3
            ratio >= 0.5f -> 2
            else -> 1
        }
    }
}
