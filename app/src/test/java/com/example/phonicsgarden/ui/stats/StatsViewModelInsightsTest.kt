package com.example.phonicsgarden.ui.stats

import com.example.phonicsgarden.engine.ActivityRecord
import com.example.phonicsgarden.engine.ActivityTrend
import com.example.phonicsgarden.engine.MasteryScheduler
import com.example.phonicsgarden.testutil.FakeActivityRepository
import com.example.phonicsgarden.testutil.FakeProgressRepository
import com.example.phonicsgarden.testutil.FakeWordRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelInsightsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val progressRepo = FakeProgressRepository()
    private val activityRepo = FakeActivityRepository()
    private val today = LocalDate.of(2026, 11, 27)

    private fun TestScope.startViewModel(): StatsViewModel {
        val viewModel = StatsViewModel(FakeWordRepository(), progressRepo, activityRepo) { today }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    @Test
    fun practiceNext_listsTheThreeLeastKnownSoundsInTeachingOrder() = runTest {
        progressRepo.setMasteryBox(graphemeId = 1L, box = MasteryScheduler.MAX_BOX) // s: mastered
        progressRepo.setMasteryBox(graphemeId = 2L, box = 3)                        // a: getting there

        val state = startViewModel().state.value

        // s is mastered and a is further along than the untouched sounds, so t, p, i come first.
        assertEquals(listOf("t", "p", "i"), state.practiceNext)
    }

    @Test
    fun practiceNext_isEmptyWhenEverythingIsMastered() = runTest {
        FakeWordRepository().graphemesList.forEach {
            progressRepo.setMasteryBox(it.id, MasteryScheduler.MAX_BOX)
        }

        assertTrue(startViewModel().state.value.practiceNext.isEmpty())
    }

    @Test
    fun startsOnTheLastSevenDays_withEveryDayPresent() = runTest {
        val state = startViewModel().state.value

        assertEquals(ActivityTrend.WEEK, state.rangeDays)
        assertEquals(7, state.days.size)
        assertEquals(today, state.days.last().date)
    }

    @Test
    fun history_showsAnswersAndSoundsHeardFromEveryActivity() = runTest {
        activityRepo.setRecords(
            listOf(
                ActivityRecord("2026-11-27", "bubble_pop", answers = 10, correct = 7, explored = 0, playMillis = 0),
                ActivityRecord("2026-11-27", "soundboard", answers = 0, correct = 0, explored = 12, playMillis = 0),
                ActivityRecord("2026-11-27", ActivityRecord.GAME_ALL, 0, 0, 0, playMillis = 4 * 60_000L)
            )
        )

        val state = startViewModel().state.value

        assertEquals(10, state.answersInRange)
        assertEquals(12, state.exploredInRange)
        assertEquals(4, state.minutesInRange)
        assertEquals(listOf("soundboard", "bubble_pop"), state.games.map { it.game })
    }

    @Test
    fun selectingAMonth_changesTheRange() = runTest {
        val viewModel = startViewModel()

        viewModel.selectRange(ActivityTrend.MONTH)

        assertEquals(ActivityTrend.MONTH, viewModel.state.value.rangeDays)
        assertEquals(30, viewModel.state.value.days.size)
    }

    @Test
    fun selectingAnythingElse_fallsBackToAWeek() = runTest {
        val viewModel = startViewModel()
        viewModel.selectRange(ActivityTrend.MONTH)

        viewModel.selectRange(99)

        assertEquals(ActivityTrend.WEEK, viewModel.state.value.rangeDays)
    }
}
