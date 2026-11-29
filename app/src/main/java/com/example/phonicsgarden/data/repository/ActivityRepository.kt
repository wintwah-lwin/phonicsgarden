package com.example.phonicsgarden.data.repository

import com.example.phonicsgarden.data.local.dao.DailyActivityDao
import com.example.phonicsgarden.engine.ActivityRecord
import com.example.phonicsgarden.engine.ActivityTrend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The per-day history behind the Progress screen. Every activity adds to today's row, so Sound It
 * Out, Flashcards and the Soundboard show up next to the scored letter games.
 */
interface ActivityRepository {
    /** Adds to today's row for [game]. Zeros are fine; a call that adds nothing is ignored. */
    suspend fun record(game: String, answers: Int = 0, correct: Int = 0, explored: Int = 0)

    /** Adds time played to today's total. */
    suspend fun recordPlayTime(millis: Long)

    /** Every row of the last [days] days (including today). */
    fun observeLastDays(days: Int): Flow<List<ActivityRecord>>

    suspend fun deleteAll()
}

@Singleton
class ActivityRepositoryImpl internal constructor(
    private val dao: DailyActivityDao,
    private val today: () -> LocalDate
) : ActivityRepository {

    @Inject
    constructor(dao: DailyActivityDao) : this(dao, { LocalDate.now() })

    override suspend fun record(game: String, answers: Int, correct: Int, explored: Int) {
        if (answers == 0 && correct == 0 && explored == 0) return
        dao.add(today().toString(), game, answers, correct, explored, 0L)
    }

    override suspend fun recordPlayTime(millis: Long) {
        if (millis <= 0L) return
        dao.add(today().toString(), ActivityRecord.GAME_ALL, 0, 0, 0, millis)
    }

    override fun observeLastDays(days: Int): Flow<List<ActivityRecord>> {
        val since = ActivityTrend.firstDay(today(), days).toString()
        return dao.observeSince(since).map { rows ->
            rows.map { ActivityRecord(it.day, it.game, it.answers, it.correct, it.explored, it.playMillis) }
        }
    }

    override suspend fun deleteAll() = dao.deleteAll()
}
