package com.example.phonicsgarden.ui.games.flashcards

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.phonicsgarden.engine.FlashcardLevel
import com.example.phonicsgarden.engine.FlashcardWords

private val Orange = Color(0xFFFF8C42)
private val DarkOrange = Color(0xFFD9480F)
private val Ink = Color(0xFF3B3355)

/** Choose which words to see before the flashcards start. [onStart] gets the chosen levels. */
@Composable
fun FlashcardSetupScreen(
    onStart: (levels: String) -> Unit,
    onBack: () -> Unit
) {
    // Remembered across rotation as the level names.
    var chosenNames by rememberSaveable { mutableStateOf(listOf(FlashcardLevel.SHORT.name)) }
    val chosen = chosenNames.mapNotNull { name -> FlashcardLevel.entries.firstOrNull { it.name == name } }.toSet()

    FlashcardSetupContent(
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
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text("🃏 Word Flashcards", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Cards come one after another, with no end. Tap a letter to hear its sound, or play the whole word.",
            style = MaterialTheme.typography.bodyLarge
        )

        Text(
            "Number of sounds",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DarkOrange
        )
        Text("Pick one or more.", style = MaterialTheme.typography.bodyMedium)

        FlashcardLevel.entries.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { level ->
                    LevelChip(
                        level = level,
                        wordCount = FlashcardWords.forLevels(setOf(level)).size,
                        selected = level in selected,
                        onClick = { onToggle(level) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val total = FlashcardWords.forLevels(selected).size
        Text("$total words to play with", style = MaterialTheme.typography.titleMedium)

        Button(onClick = onStart, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text("Let's play!", fontSize = 24.sp, modifier = Modifier.padding(vertical = 6.dp))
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) Orange else Orange.copy(alpha = 0.3f),
        border = BorderStroke(if (selected) 3.dp else 0.dp, DarkOrange),
        shadowElevation = if (selected) 6.dp else 2.dp,
        modifier = modifier.semantics {
            role = Role.Checkbox
            this.selected = selected
            contentDescription = "${level.title} sounds, $wordCount words"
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
                text = "$wordCount words",
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) Ink else Ink.copy(alpha = 0.6f)
            )
        }
    }
}
