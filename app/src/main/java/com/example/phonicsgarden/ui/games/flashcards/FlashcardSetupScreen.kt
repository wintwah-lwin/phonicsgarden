package com.example.phonicsgarden.ui.games.flashcards

import com.example.phonicsgarden.ui.theme.Ink
import com.example.phonicsgarden.ui.theme.Orange
import com.example.phonicsgarden.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.phonicsgarden.engine.FlashcardLevel
import com.example.phonicsgarden.engine.FlashcardWord
import com.example.phonicsgarden.engine.FlashcardWords

private val DarkOrange = Color(0xFFD9480F)

/** Choose which words to see before the flashcards start. [onStart] gets the chosen levels. */
@Composable
fun FlashcardSetupScreen(
    onStart: (levels: String) -> Unit,
    onBack: () -> Unit,
    viewModel: FlashcardSetupViewModel = hiltViewModel()
) {
    val words by viewModel.words.collectAsStateWithLifecycle()
    // Remembered across rotation as the level names.
    var chosenNames by rememberSaveable { mutableStateOf(listOf(FlashcardLevel.SHORT.name)) }
    val chosen = chosenNames.mapNotNull { name -> FlashcardLevel.entries.firstOrNull { it.name == name } }.toSet()

    FlashcardSetupContent(
        words = words,
        selected = chosen,
        onToggle = { level ->
            val next = if (level in chosen) chosen - level else chosen + level
            // At least one level must stay chosen.
            if (next.isNotEmpty()) chosenNames = next.map { it.name }
        },
        onStart = { onStart(FlashcardWords.encode(chosen)) },
        onBack = onBack
    )
}

/** Stateless setup UI (state hoisting), so it can be UI tested without any state holder. */
@Composable
fun FlashcardSetupContent(
    selected: Set<FlashcardLevel>,
    onToggle: (FlashcardLevel) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
    /** Every word on offer, built-in and downloaded; used for the counts. */
    words: List<FlashcardWord> = FlashcardWords.all
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.sound_picker_back)) }
        Text(stringResource(R.string.flashcard_setup_word_flashcards), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.flashcard_setup_cards_come_one_after_another_with),
            style = MaterialTheme.typography.bodyLarge
        )

        Text(
            stringResource(R.string.flashcard_setup_number_of_sounds),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DarkOrange
        )
        Text(stringResource(R.string.flashcard_setup_pick_one_or_more), style = MaterialTheme.typography.bodyMedium)

        FlashcardLevel.entries.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { level ->
                    LevelChip(
                        level = level,
                        wordCount = FlashcardWords.forLevels(setOf(level), words).size,
                        selected = level in selected,
                        onClick = { onToggle(level) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val total = FlashcardWords.forLevels(selected, words).size
        Text(stringResource(R.string.flashcard_setup_total_words, total), style = MaterialTheme.typography.titleMedium)

        Button(onClick = onStart, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.sound_picker_let_s_play), fontSize = 24.sp, modifier = Modifier.padding(vertical = 6.dp))
        }
    }
}

@Composable
private fun LevelChip(
    level: FlashcardLevel,
    wordCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipDescription = stringResource(R.string.flashcard_setup_level_description, level.title, wordCount)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) Orange else Orange.copy(alpha = 0.3f),
        border = BorderStroke(if (selected) 3.dp else 0.dp, DarkOrange),
        shadowElevation = if (selected) 6.dp else 2.dp,
        modifier = modifier.semantics {
            role = Role.Checkbox
            this.selected = selected
            contentDescription = chipDescription
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = level.title,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Ink else Ink.copy(alpha = 0.6f)
            )
            Text(
                text = stringResource(R.string.flashcard_setup_word_count, wordCount),
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) Ink else Ink.copy(alpha = 0.6f)
            )
        }
    }
}
