package com.example.phonicsgarden.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.phonicsgarden.data.local.AppDatabase
import com.example.phonicsgarden.data.local.dao.DailyActivityDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The history queries against a real (in-memory) Room database. */
@RunWith(AndroidJUnit4::class)
class DailyActivityDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: DailyActivityDao

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        dao = db.dailyActivityDao()
    }

    @After
    fun close() = db.close()

    @Test
    fun add_createsTheRow_thenKeepsAddingToIt() = runBlocking {
        dao.add("2026-11-27", "bubble_pop", answers = 1, correct = 1, explored = 0, playMillis = 0)
        dao.add("2026-11-27", "bubble_pop", answers = 1, correct = 0, explored = 0, playMillis = 0)
        dao.add("2026-11-27", "bubble_pop", answers = 2, correct = 2, explored = 3, playMillis = 500)

        val row = dao.observeSince("2026-11-01").first().single()

        assertEquals(4, row.answers)
        assertEquals(3, row.correct)
        assertEquals(3, row.explored)
        assertEquals(500L, row.playMillis)
    }

    @Test
    fun differentGamesAndDays_getTheirOwnRows() = runBlocking {
        dao.add("2026-11-27", "bubble_pop", 1, 1, 0, 0)
        dao.add("2026-11-27", "soundboard", 0, 0, 1, 0)
        dao.add("2026-11-28", "bubble_pop", 1, 0, 0, 0)

        val rows = dao.observeSince("2026-11-01").first()

        assertEquals(
            listOf("2026-11-27 bubble_pop", "2026-11-27 soundboard", "2026-11-28 bubble_pop"),
            rows.map { "${it.day} ${it.game}" }
        )
    }

    @Test
    fun observeSince_leavesOutEarlierDays_andIncludesTheFirstDay() = runBlocking {
        dao.add("2026-10-31", "bubble_pop", 1, 1, 0, 0)
        dao.add("2026-11-01", "bubble_pop", 1, 1, 0, 0)
        dao.add("2026-11-02", "bubble_pop", 1, 1, 0, 0)

        val rows = dao.observeSince("2026-11-01").first()

        assertEquals(listOf("2026-11-01", "2026-11-02"), rows.map { it.day })
    }

    @Test
    fun deleteAll_emptiesTheTable() = runBlocking {
        dao.add("2026-11-27", "bubble_pop", 1, 1, 0, 0)

        dao.deleteAll()

        assertTrue(dao.observeSince("2000-01-01").first().isEmpty())
    }
}
