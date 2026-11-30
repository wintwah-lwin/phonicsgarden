package com.example.phonicsgarden.ui.learn

import com.example.phonicsgarden.ui.theme.Orange
import com.example.phonicsgarden.ui.theme.Ink
import com.example.phonicsgarden.ui.theme.Gold
import com.example.phonicsgarden.ui.components.describedAs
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
import androidx.compose.ui.res.stringResource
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

private val VowelColor = Color(0xFFFF9B54)
private val ConsonantColor = Color(0xFF7AD0FF)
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
        Text(stringResource(R.string.learn_learn), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        if (playTimeUp) RestingCard()

        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GameTile(
                cover = R.drawable.cover_flashcards,
                title = stringResource(R.string.learn_word_flashcards),
                subtitle = stringResource(R.string.learn_tap_the_letters_hear_the_word),
                accent = Orange,
                enabled = playing,
                onClick = onFlashcards,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
            GameTile(
                cover = R.drawable.cover_story_garden,
                title = stringResource(R.string.learn_story_garden),
                subtitle = stringResource(R.string.learn_read_stories_tap_words_for_audio),
                accent = Color(0xFF66D17A),
                enabled = playing,
                onClick = onStories,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
        }

        Text(stringResource(R.string.learn_soundboard), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.learn_tap_a_letter_to_hear_its), style = MaterialTheme.typography.bodyLarge)
        if (!state.soundEnabled) {
            Text(
                stringResource(R.string.learn_sound_is_switched_off_in_settings),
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
            .describedAs(stringResource(R.string.common_sound_tap, sound.letter))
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
