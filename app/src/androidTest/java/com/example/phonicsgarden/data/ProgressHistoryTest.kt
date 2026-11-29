package com.example.phonicsgarden.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.data.local.AppDatabase
import com.example.phonicsgarden.data.repository.ActivityRepositoryImpl
import com.example.phonicsgarden.data.repository.ProgressRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Answering a question updates the answer log, the sound's level and the day's history together. */
@RunWith(AndroidJUnit4::class)
class ProgressHistoryTest {

    private val today = LocalDate.of(2026, 11, 27)
    private lateinit var db: AppDatabase
    private lateinit var activity: ActivityRepositoryImpl
    private lateinit var progress: ProgressRepositoryImpl

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        activity = ActivityRepositoryImpl(db.dailyActivityDao()) { today }
        progress = ProgressRepositoryImpl(db, db.attemptDao(), db.masteryDao(), activity)
    }

    @After
    fun close() = db.close()

    @Test
    fun recordAttempt_addsToTheDaysHistory() = runBlocking {
        progress.recordAttempt(graphemeId = 1, game = "bubble_pop", correct = true)
        progress.recordAttempt(graphemeId = 2, game = "bubble_pop", correct = false)

        val row = activity.observeLastDays(7).first().single()

        assertEquals(2, row.answers)
        assertEquals(1, row.correct)
        assertEquals(2, progress.observeAttemptSummary().first().total)
    }

    @Test
    fun unscoredPlay_andTime_sitNextToScoredAnswers() = runBlocking {
        progress.recordAttempt(1, "bubble_pop", true)
        activity.record("soundboard", explored = 5)
        activity.recordPlayTime(120_000L)

        val rows = activity.observeLastDays(7).first()

        assertEquals(setOf("bubble_pop", "soundboard", "all"), rows.map { it.game }.toSet())
        assertEquals(1, progress.observeAttemptSummary().first().total) // exploring is not an answer
    }

    @Test
    fun deleteAllProgress_clearsTheHistoryToo() = runBlocking {
        progress.recordAttempt(1, "bubble_pop", true)
        activity.record("soundboard", explored = 5)

        progress.deleteAllProgress()

        assertTrue(activity.observeLastDays(30).first().isEmpty())
        assertEquals(0, progress.observeAttemptSummary().first().total)
        assertTrue(progress.masteryBoxes().isEmpty())
    }
}
