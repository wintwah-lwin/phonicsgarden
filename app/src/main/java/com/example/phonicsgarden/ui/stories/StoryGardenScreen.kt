package com.example.phonicsgarden.ui.stories

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.phonicsgarden.engine.StoryText
import com.example.phonicsgarden.ui.components.BlendSlider
import com.example.phonicsgarden.ui.components.ChunkyCard

private val Gold = Color(0xFFFFC83D)
private val ReadOrange = Color(0xFFE8731A)
private val Ink = Color(0xFF3B3355)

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
        onSlide = viewModel::onSlide,
        onStep = viewModel::onStep,
        onRestart = viewModel::restart,
        onReadStory = viewModel::readStory,
        onStop = viewModel::stopReading,
        onToggleSpeak = viewModel::toggleSpeakWhileSliding,
        onBack = {
            viewModel.stopReading()
            onBack()
        }
    )
}

/**
 * A storybook page with a blending slider underneath. Words the handle has passed turn orange,
 * and the word under the handle is lit up, so a child can see where they are and slide along at
 * their own pace while they say and blend each word.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun StoryGardenContent(
    state: StoryGardenState,
    onSelectStory: (PhonicsStory) -> Unit,
    onWordTapped: (Int) -> Unit,
    onSlide: (Float) -> Unit,
    onStep: (Int) -> Unit,
    onRestart: () -> Unit,
    onReadStory: () -> Unit,
    onStop: () -> Unit,
    onToggleSpeak: () -> Unit,
    onBack: () -> Unit
) {
    val story = state.selectedStory
    val words = remember(story.id) { StoryText.words(story.sentences) }
    val weights = remember(story.id) { words.map(StoryText::weightOf) }
    val requesters = remember(story.id) { List(words.size) { BringIntoViewRequester() } }

    // Keep the word under the handle on screen when the page is longer than the screen.
    LaunchedEffect(story.id, state.current) { requesters.getOrNull(state.current)?.bringIntoView() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

        // Story selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.stories.forEach { item ->
                FilterChip(
                    selected = story.id == item.id,
                    onClick = { onSelectStory(item) },
                    label = { Text("${item.emoji} ${item.title}") }
                )
            }
        }

        // The page: one story, one run of words, like a book.
        ChunkyCard(
            borderColor = Gold,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "${story.emoji} ${story.title}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    words.forEachIndexed { index, word ->
                        val isCurrent = index == state.current
                        val isRead = index < state.current
                        Text(
                            text = word.text,
                            fontSize = 30.sp,
                            lineHeight = 38.sp,
                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isRead) ReadOrange else Ink,
                            modifier = Modifier
                                .bringIntoViewRequester(requesters[index])
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCurrent) Gold.copy(alpha = 0.55f) else Color.Transparent)
                                .clickable { onWordTapped(index) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .semantics { contentDescription = "Word ${word.text}" }
                        )
                        // A little picture at the end of each sentence helps early readers follow along.
                        if (word.endsSentence) {
                            story.pictures.getOrNull(word.sentence)?.let { picture ->
                                Text(picture, fontSize = 30.sp, modifier = Modifier.clearAndSetSemantics { })
                            }
                        }
                    }
                }
            }
        }

        // Slide along the story while reading aloud.
        Text(
            "Slide along the words and blend each one! ➜",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        BlendSlider(
            weights = weights,
            fraction = state.fraction,
            current = state.current,
            onFractionChange = onSlide,
            onStep = onStep,
            animate = !state.reducedMotion,
            description = "Story slider. Slide to move along the words."
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.readingAll) {
                Button(onClick = onStop, modifier = Modifier.weight(1f)) { Text("⏹ Stop", fontSize = 16.sp) }
            } else {
                Button(onClick = onReadStory, modifier = Modifier.weight(1f)) { Text("🎧 Read to me", fontSize = 16.sp) }
            }
            FilterChip(
                selected = state.speakWhileSliding,
                onClick = onToggleSpeak,
                label = { Text(if (state.speakWhileSliding) "🔊 Words: on" else "🔇 Words: off", fontSize = 14.sp) }
            )
            OutlinedButton(onClick = onRestart) { Text("↺", fontSize = 18.sp) }
        }
    }
}
