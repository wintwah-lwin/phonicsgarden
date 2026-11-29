package com.example.phonicsgarden.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.ActivityRepository
import com.example.phonicsgarden.data.repository.ProgressRepository
import com.example.phonicsgarden.data.repository.WordRepository
import com.example.phonicsgarden.engine.ActivityTrend
import com.example.phonicsgarden.engine.DaySummary
import com.example.phonicsgarden.engine.GameSummary
import com.example.phonicsgarden.engine.MasteryScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class SoundProgress(val letter: String, val box: Int)

data class StatsState(
    val sounds: List<SoundProgress> = emptyList(),
    val totalAttempts: Int = 0,
    val correctAttempts: Int = 0,
    /** How many days the trend covers: [ActivityTrend.WEEK] or [ActivityTrend.MONTH]. */
    val rangeDays: Int = ActivityTrend.WEEK,
    /** One entry per day of the range, oldest first, with zeros on days without play. */
    val days: List<DaySummary> = emptyList(),
    /** Each activity added up over the range, busiest first. */
    val games: List<GameSummary> = emptyList(),
    /** The sounds a grown-up could help with next (least known first). */
    val practiceNext: List<String> = emptyList()
) {
    val answersInRange: Int get() = days.sumOf { it.answers }
    val exploredInRange: Int get() = days.sumOf { it.explored }
    val minutesInRange: Int get() = (days.sumOf { it.playMillis } / 60_000L).toInt()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel internal constructor(
    wordRepository: WordRepository,
    progressRepository: ProgressRepository,
    activityRepository: ActivityRepository,
    today: () -> LocalDate
) : ViewModel() {

    @Inject
    constructor(
        wordRepository: WordRepository,
        progressRepository: ProgressRepository,
        activityRepository: ActivityRepository
    ) : this(wordRepository, progressRepository, activityRepository, { LocalDate.now() })

    private val rangeDays = MutableStateFlow(ActivityTrend.WEEK)

    private val history = rangeDays.flatMapLatest { days ->
        activityRepository.observeLastDays(days).map { records ->
            Triple(days, ActivityTrend.days(records, today(), days), ActivityTrend.byGame(records))
        }
    }

    val state: StateFlow<StatsState> = combine(
        wordRepository.observeGraphemes(),
        progressRepository.observeMasteryBoxes(),
        progressRepository.observeAttemptSummary(),
        history
    ) { graphemes, boxes, summary, (days, daySummaries, games) ->
        val sounds = graphemes.map { SoundProgress(it.letter, boxes[it.id] ?: 0) }
        StatsState(
            sounds = sounds,
            totalAttempts = summary.total,
            correctAttempts = summary.correct,
            rangeDays = days,
            days = daySummaries,
            games = games,
            practiceNext = sounds
                .filter { !MasteryScheduler.isMastered(it.box) }
                .sortedBy { it.box } // stable, so sounds in the same box keep teaching order
                .take(PRACTICE_NEXT_COUNT)
                .map { it.letter }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsState())

    /** The grown-up switches between the last week and the last month. */
    fun selectRange(days: Int) {
        rangeDays.value = if (days == ActivityTrend.MONTH) ActivityTrend.MONTH else ActivityTrend.WEEK
    }

    private companion object {
        const val PRACTICE_NEXT_COUNT = 3
    }
}
