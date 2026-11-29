package com.example.phonicsgarden.ui.learn

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.R
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.ui.landing.GameTile
import com.example.phonicsgarden.ui.landing.RestingCard
import com.example.phonicsgarden.ui.playtime.PlayLimitViewModel

private val Gold = Color(0xFFFFC83D)
private val VowelColor = Color(0xFFFF9B54)
private val ConsonantColor = Color(0xFF7AD0FF)
private val Ink = Color(0xFF3B3355)
private const val KEYS_PER_ROW = 4

/** The Learn tab: a soundboard, word flashcards and stories. None of these are games. */
@Composable
fun LearnScreen(
    onFlashcards: () -> Unit,
    onStories: () -> Unit,
    viewModel: SoundboardViewModel = hiltViewModel(),
    limitViewModel: PlayLimitViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val limitReached by limitViewModel.limitReached.collectAsStateWithLifecycle()
    LearnContent(
        state = state,
        playTimeUp = limitReached,
        onTapSound = viewModel::onTap,
        onFlashcards = onFlashcards,
        onStories = onStories
    )
}

/** Stateless Learn tab UI (state hoisting), so it can be UI tested without a ViewModel. */
@Composable
fun LearnContent(
    state: SoundboardState,
    playTimeUp: Boolean,
    onTapSound: (Grapheme) -> Unit,
    onFlashcards: () -> Unit,
    onStories: () -> Unit
) {
    val playing = !playTimeUp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("📚 Learn", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        if (playTimeUp) RestingCard()

        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GameTile(
                cover = R.drawable.cover_flashcards,
                title = "Word Flashcards",
                subtitle = "Tap the letters, hear the word",
                accent = Color(0xFFFF8C42),
                enabled = playing,
                onClick = onFlashcards,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
            GameTile(
                cover = R.drawable.cover_story_garden,
                title = "Story Garden",
                subtitle = "Read stories & tap words for audio",
                accent = Color(0xFF66D17A),
                enabled = playing,
                onClick = onStories,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
        }

        Text("🔊 Soundboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Tap a letter to hear its sound.", style = MaterialTheme.typography.bodyLarge)
        if (!state.soundEnabled) {
            Text(
                "Sound is switched off in Settings, so the keys are quiet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        state.sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                section.hint?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                section.sounds.chunked(KEYS_PER_ROW).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { sound ->
                            SoundKey(
                                sound = sound,
                                active = state.active == sound.letter,
                                animate = !state.reducedMotion,
                                enabled = playing,
                                onClick = { onTapSound(sound) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        // Keep the last row's keys the same size as the others.
                        repeat(KEYS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** One soundboard key. Vowels are orange and consonants blue, like the flashcard tiles. */
@Composable
private fun SoundKey(
    sound: Grapheme,
    active: Boolean,
    animate: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (active && animate) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "keyScale"
    )
    val vowel = sound.letter.any { it in "aeiouāēīōū" }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        color = if (active) Gold else if (vowel) VowelColor else ConsonantColor,
        border = BorderStroke(if (active) 4.dp else 2.dp, Ink),
        shadowElevation = 3.dp,
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .semantics { contentDescription = "Sound ${sound.letter}. Tap to hear it." }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = sound.letter,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
