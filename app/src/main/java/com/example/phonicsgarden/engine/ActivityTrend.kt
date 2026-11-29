package com.example.phonicsgarden.engine

import java.time.LocalDate

/** One day of one activity, as stored. [day] is an ISO date such as 2026-11-27. */
data class ActivityRecord(
    val day: String,
    val game: String,
    val answers: Int,
    val correct: Int,
    val explored: Int,
    val playMillis: Long
) {
    companion object {
        /** The record that holds a day's total time played (it is not tied to one game). */
        const val GAME_ALL = "all"
    }
}

/** Everything the child did on one calendar day (zeros if they did not play). */
data class DaySummary(
    val date: LocalDate,
    val answers: Int,
    val correct: Int,
    val explored: Int,
    val playMillis: Long
) {
    val minutes: Int get() = (playMillis / 60_000L).toInt()
}

/** One activity added up over a stretch of days. */
data class GameSummary(val game: String, val answers: Int, val correct: Int, val explored: Int)

/** Turns the stored history into the numbers the Progress screen shows. No state, easy to test. */
object ActivityTrend {

    const val WEEK = 7
    const val MONTH = 30

    /** The last [days] days ending [today], oldest first, with zeros for days without play. */
    fun days(records: List<ActivityRecord>, today: LocalDate, days: Int): List<DaySummary> {
        val byDay = records.groupBy { it.day }
        return (days - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val rows = byDay[date.toString()].orEmpty()
            val games = rows.filter { it.game != ActivityRecord.GAME_ALL }
            DaySummary(
                date = date,
                answers = games.sumOf { it.answers },
                correct = games.sumOf { it.correct },
                explored = games.sumOf { it.explored },
                playMillis = rows.filter { it.game == ActivityRecord.GAME_ALL }.sumOf { it.playMillis }
            )
        }
    }

    /** Each activity over the whole stretch, busiest first. Activities with no activity are left out. */
    fun byGame(records: List<ActivityRecord>): List<GameSummary> =
        records.filter { it.game != ActivityRecord.GAME_ALL }
            .groupBy { it.game }
            .map { (game, rows) ->
                GameSummary(game, rows.sumOf { it.answers }, rows.sumOf { it.correct }, rows.sumOf { it.explored })
            }
            .filter { it.answers + it.explored > 0 }
            .sortedWith(compareByDescending<GameSummary> { it.answers + it.explored }.thenBy { it.game })

    /** The first day a stretch of [days] days ending [today] covers. */
    fun firstDay(today: LocalDate, days: Int): LocalDate = today.minusDays((days - 1).toLong())
}
