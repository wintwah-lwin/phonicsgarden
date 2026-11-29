package com.example.phonicsgarden.ui.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.data.local.PhonicsStory
import com.example.phonicsgarden.engine.ReadAlong

@Composable
fun StoryGardenScreen(
    onBack: () -> Unit = {},
    viewModel: StoryGardenViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StoryGardenContent(
        state = state,
        onSelectStory = viewModel::selectStory,
        onWordTapped = viewModel::onWordTapped,
        onReadSentence = viewModel::readSentence,
        onReadStory = viewModel::readStory,
        onStop = viewModel::stopReading,
        onBack = {
            viewModel.stopReading()
            onBack()
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryGardenContent(
    state: StoryGardenState,
    onSelectStory: (PhonicsStory) -> Unit,
    onWordTapped: (WordPosition, String) -> Unit,
    onReadSentence: (Int) -> Unit,
    onReadStory: () -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Story Garden 📖", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(20.dp)) {
                Text("Back")
            }
        }

        Text(
            "Tap any word to hear it, or let me read to you! 🎧",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Story selector (only stories the grown-up has unlocked)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.stories.forEach { story ->
                FilterChip(
                    selected = state.selectedStory.id == story.id,
                    onClick = { onSelectStory(story) },
                    label = { Text("${story.emoji} ${story.title}") }
                )
            }
        }
        if (state.lockedCount > 0) {
            Text(
                "More stories appear when a grown-up unlocks more sounds in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val story = state.selectedStory
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text(story.emoji, fontSize = 32.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(story.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(story.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // One big button reads the whole story; it turns into Stop while reading.
                if (state.isReading) {
                    OutlinedButton(
                        onClick = onStop,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Text("⏹ Stop", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onReadStory,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Text("▶ Read me the story", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                story.sentences.forEachIndexed { sentenceIndex, sentence ->
                    val beingRead = state.readingSentence == sentenceIndex
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (beingRead) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            story.pictures.getOrNull(sentenceIndex)?.let { picture ->
                                // Decorative: it helps sighted pre-readers, and TalkBack skips it.
                                Text(
                                    picture,
                                    fontSize = 40.sp,
                                    modifier = Modifier.clearAndSetSemantics { }
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ReadAlong.words(sentence).forEachIndexed { wordIndex, rawWord ->
                                    val position = WordPosition(sentenceIndex, wordIndex)
                                    val isHighlighted = state.highlight == position
                                    val chipBg = if (isHighlighted) Color(0xFFFFF176) else MaterialTheme.colorScheme.surface
                                    val textColor = if (isHighlighted) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSurface

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(chipBg)
                                            .clickable { onWordTapped(position, rawWord) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .semantics { contentDescription = "Word $rawWord" }
                                    ) {
                                        Text(
                                            text = rawWord,
                                            fontSize = 24.sp,
                                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { onReadSentence(sentenceIndex) },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("🔊 Listen", fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
