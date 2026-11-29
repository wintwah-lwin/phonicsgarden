package com.example.phonicsgarden.data

import com.example.phonicsgarden.data.repository.ActivityRepositoryImpl
import com.example.phonicsgarden.engine.ActivityRecord
import com.example.phonicsgarden.testutil.FakeDailyActivityDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ActivityRepositoryTest {

    private var today = LocalDate.of(2026, 11, 27)
    private val dao = FakeDailyActivityDao()
    private val repository = ActivityRepositoryImpl(dao) { today }

    @Test
    fun `answers add up on today's row for that game`() = runTest {
        repository.record("bubble_pop", answers = 1, correct = 1)
        repository.record("bubble_pop", answers = 1, correct = 0)

        val row = dao.table.value.single()
        assertEquals("2026-11-27", row.day)
        assertEquals(2, row.answers)
        assertEquals(1, row.correct)
    }

    @Test
    fun `each game has its own row`() = runTest {
        repository.record("bubble_pop", answers = 1, correct = 1)
        repository.record("soundboard", explored = 1)

        assertEquals(setOf("bubble_pop", "soundboard"), dao.table.value.map { it.game }.toSet())
    }

    @Test
    fun `a new day starts a new row`() = runTest {
        repository.record("bubble_pop", answers = 1, correct = 1)
        today = today.plusDays(1)
        repository.record("bubble_pop", answers = 1, correct = 1)

        assertEquals(listOf("2026-11-27", "2026-11-28"), dao.table.value.map { it.day })
    }

    @Test
    fun `a call that adds nothing writes nothing`() = runTest {
        repository.record("bubble_pop")
        repository.recordPlayTime(0L)

        assertTrue(dao.table.value.isEmpty())
    }

    @Test
    fun `play time goes on the all row`() = runTest {
        repository.recordPlayTime(30_000L)
        repository.recordPlayTime(30_000L)

        val row = dao.table.value.single()
        assertEquals(ActivityRecord.GAME_ALL, row.game)
        assertEquals(60_000L, row.playMillis)
    }

    @Test
    fun `observeLastDays leaves out days before the range`() = runTest {
        today = LocalDate.of(2026, 11, 1)
        repository.record("bubble_pop", answers = 1)
        today = LocalDate.of(2026, 11, 27)
        repository.record("bubble_pop", answers = 1)

        val week = repository.observeLastDays(7).first()

        assertEquals(listOf("2026-11-27"), week.map { it.day })
        assertEquals(2, repository.observeLastDays(30).first().size)
    }

    @Test
    fun `deleteAll empties the history`() = runTest {
        repository.record("bubble_pop", answers = 1)

        repository.deleteAll()

        assertTrue(dao.table.value.isEmpty())
    }
}
