package com.example.phonicsgarden.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ActivityTrendTest {

    private val today = LocalDate.of(2026, 11, 27)

    private fun record(day: String, game: String, answers: Int = 0, correct: Int = 0, explored: Int = 0, millis: Long = 0) =
        ActivityRecord(day, game, answers, correct, explored, millis)

    @Test
    fun `a week ends today, oldest first`() {
        val days = ActivityTrend.days(emptyList(), today, ActivityTrend.WEEK)

        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 11, 21), days.first().date)
        assertEquals(today, days.last().date)
    }

    @Test
    fun `a month has thirty days and crosses the month boundary`() {
        val days = ActivityTrend.days(emptyList(), today, ActivityTrend.MONTH)

        assertEquals(30, days.size)
        assertEquals(LocalDate.of(2026, 10, 29), days.first().date)
    }

    @Test
    fun `days without play are zeros`() {
        val days = ActivityTrend.days(emptyList(), today, ActivityTrend.WEEK)

        assertTrue(days.all { it.answers == 0 && it.correct == 0 && it.explored == 0 && it.playMillis == 0L })
    }

    @Test
    fun `games on the same day are added together`() {
        val records = listOf(
            record("2026-11-27", "bubble_pop", answers = 10, correct = 8),
            record("2026-11-27", "sound_it_out", answers = 4, correct = 4),
            record("2026-11-27", "soundboard", explored = 6)
        )

        val day = ActivityTrend.days(records, today, ActivityTrend.WEEK).last()

        assertEquals(14, day.answers)
        assertEquals(12, day.correct)
        assertEquals(6, day.explored)
    }

    @Test
    fun `time played comes from the all row and is not counted as answers`() {
        val records = listOf(
            record("2026-11-26", "bubble_pop", answers = 3, correct = 3),
            record("2026-11-26", ActivityRecord.GAME_ALL, millis = 5 * 60_000L)
        )

        val day = ActivityTrend.days(records, today, ActivityTrend.WEEK)[5]

        assertEquals(3, day.answers)
        assertEquals(5, day.minutes)
    }

    @Test
    fun `rows outside the range are ignored`() {
        val records = listOf(record("2026-10-01", "bubble_pop", answers = 99))

        val days = ActivityTrend.days(records, today, ActivityTrend.WEEK)

        assertEquals(0, days.sumOf { it.answers })
    }

    @Test
    fun `byGame adds each activity over the range, busiest first`() {
        val records = listOf(
            record("2026-11-25", "bubble_pop", answers = 5, correct = 4),
            record("2026-11-27", "bubble_pop", answers = 5, correct = 5),
            record("2026-11-27", "soundboard", explored = 30),
            record("2026-11-27", "tracing", answers = 2, correct = 2),
            record("2026-11-27", ActivityRecord.GAME_ALL, millis = 60_000L)
        )

        val games = ActivityTrend.byGame(records)

        assertEquals(listOf("soundboard", "bubble_pop", "tracing"), games.map { it.game })
        assertEquals(GameSummary("bubble_pop", answers = 10, correct = 9, explored = 0), games[1])
    }

    @Test
    fun `byGame leaves out activities with nothing in them`() {
        val games = ActivityTrend.byGame(listOf(record("2026-11-27", "tracing")))

        assertTrue(games.isEmpty())
    }

    @Test
    fun `firstDay is the start of the range`() {
        assertEquals(LocalDate.of(2026, 11, 21), ActivityTrend.firstDay(today, 7))
    }
}
