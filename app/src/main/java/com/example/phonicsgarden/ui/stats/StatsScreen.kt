package com.example.phonicsgarden.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.engine.ActivityTrend
import com.example.phonicsgarden.engine.DaySummary
import com.example.phonicsgarden.engine.GameSummary
import com.example.phonicsgarden.engine.MasteryScheduler
import java.time.format.TextStyle as DayTextStyle
import java.util.Locale

/** Adult/Parent statistics screen protected by Parent Gate. */
@Composable
fun StatsScreen(
    onLock: () -> Unit = {},
    viewModel: StatsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StatsContent(state = state, onLock = onLock, onRangeSelected = viewModel::selectRange)
}

/** Stateless statistics UI (state hoisting), so it can be UI tested without a ViewModel. */
@Composable
fun StatsContent(state: StatsState, onLock: () -> Unit, onRangeSelected: (Int) -> Unit = {}) {
    val accuracy = if (state.totalAttempts == 0) 0 else state.correctAttempts * 100 / state.totalAttempts

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Progress 🔒", style = MaterialTheme.typography.headlineMedium)
                OutlinedButton(onClick = onLock) {
                    Icon(Icons.Default.Lock, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Lock Gate")
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${state.totalAttempts} answers so far, $accuracy% correct")
                Text("Data stays on this device only.", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Over time", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    RangeChip("7 days", state.rangeDays == ActivityTrend.WEEK) { onRangeSelected(ActivityTrend.WEEK) }
                    RangeChip("30 days", state.rangeDays == ActivityTrend.MONTH) { onRangeSelected(ActivityTrend.MONTH) }
                }
                ActivityChart(state.days)
                Text(rangeSummary(state), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.games.isNotEmpty()) {
            item { Text("By activity", style = MaterialTheme.typography.titleMedium) }
            items(state.games) { game -> GameRow(game) }
        }
        if (state.practiceNext.isNotEmpty()) {
            item {
                Text(
                    "Practise next: ${state.practiceNext.joinToString(", ")}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        item { Text("All sounds", style = MaterialTheme.typography.titleMedium) }
        items(state.sounds) { sound ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(sound.letter, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.width(40.dp))
                LinearProgressIndicator(
                    progress = { sound.box.toFloat() / MasteryScheduler.MAX_BOX },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Text(if (MasteryScheduler.isMastered(sound.box)) "Grown 🌸" else "Growing 🌱")
            }
        }
    }
}

@Composable
private fun RangeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

/** "12 answers, 8 sounds and words heard, 15 min played in the last 7 days". Never a target. */
internal fun rangeSummary(state: StatsState): String {
    val parts = buildList {
        add("${state.answersInRange} answers")
        add("${state.exploredInRange} sounds and words heard")
        add("${state.minutesInRange} min played")
    }
    return parts.joinToString(", ") + " in the last ${state.rangeDays} days"
}

@Composable
private fun GameRow(game: GameSummary) {
    val parts = buildList {
        if (game.answers > 0) add("${game.answers} answers, ${game.correct * 100 / game.answers}% correct")
        if (game.explored > 0) add("${game.explored} sounds and words heard")
    }
    Column(Modifier.fillMaxWidth()) {
        Text(gameLabel(game.game), style = MaterialTheme.typography.titleSmall)
        Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
    }
}

/** The name a grown-up knows each activity by. Unknown names (from a later version) show as stored. */
internal fun gameLabel(game: String): String = when (game) {
    "bubble_pop" -> "Bubble Pop"
    "feed_monster" -> "Feed the Monster"
    "tracing" -> "Tracing"
    "sound_match" -> "Sound Match"
    "sound_it_out" -> "Sound It Out"
    "flashcards" -> "Flashcards"
    "soundboard" -> "Soundboard"
    else -> game
}

/**
 * Bar chart of answers and sounds heard per day. No streaks or targets, just a calm picture of
 * practice. A week labels every day; a month labels every fifth so the labels stay readable.
 */
@Composable
fun ActivityChart(days: List<DaySummary>, modifier: Modifier = Modifier) {
    val activity = days.map { it.answers + it.explored }
    val maxActivity = (activity.maxOrNull() ?: 0).coerceAtLeast(1)
    val weekly = days.size <= ActivityTrend.WEEK
    val summary = days.joinToString(", ") {
        "${it.date.dayOfWeek.getDisplayName(DayTextStyle.FULL, Locale.getDefault())} ${it.date.dayOfMonth}: " +
            "${it.answers + it.explored}"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .clearAndSetSemantics {
                contentDescription = "Answers and sounds heard in the last ${days.size} days. $summary"
            },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEachIndexed { index, day ->
            val total = activity[index]
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    if (weekly && total > 0) total.toString() else "",
                    style = MaterialTheme.typography.labelSmall
                )
                Box(
                    Modifier
                        .fillMaxWidth(if (weekly) 0.5f else 0.7f)
                        .height((80f * total / maxActivity).coerceAtLeast(4f).dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                )
                Text(
                    when {
                        weekly -> day.date.dayOfWeek.getDisplayName(DayTextStyle.NARROW, Locale.getDefault())
                        (days.size - 1 - index) % 5 == 0 -> day.date.dayOfMonth.toString()
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }
    }
}
