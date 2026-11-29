package com.example.phonicsgarden.ui.landing

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.R
import com.example.phonicsgarden.ui.components.ChunkyCard
import com.example.phonicsgarden.ui.components.StatPill

/** Connects the landing page to its ViewModel. The UI itself lives in [LandingContent]. */
@Composable
fun LandingScreen(
    onBubblePop: () -> Unit,
    onFeedMonster: () -> Unit,
    onTracing: () -> Unit,
    onStoryGarden: () -> Unit = {},
    onSoundItOut: () -> Unit = {},
    onSoundMatch: () -> Unit = {},
    onFlashcards: () -> Unit = {},
    viewModel: LandingViewModel = hiltViewModel()
) {
    val garden by viewModel.garden.collectAsStateWithLifecycle()
    val playTimeUp by viewModel.playTimeUp.collectAsStateWithLifecycle()
    LandingContent(
        garden = garden,
        playTimeUp = playTimeUp,
        onBubblePop = onBubblePop,
        onFeedMonster = onFeedMonster,
        onTracing = onTracing,
        onStoryGarden = onStoryGarden,
        onSoundItOut = onSoundItOut,
        onSoundMatch = onSoundMatch,
        onFlashcards = onFlashcards
    )
}

/** Stateless landing page UI (state hoisting), so it can be previewed and UI tested easily. */
@Composable
fun LandingContent(
    garden: GardenState,
    onBubblePop: () -> Unit,
    onFeedMonster: () -> Unit,
    onTracing: () -> Unit,
    onStoryGarden: () -> Unit = {},
    playTimeUp: Boolean = false,
    onSoundItOut: () -> Unit = {},
    onSoundMatch: () -> Unit = {},
    onFlashcards: () -> Unit = {}
) {
    val playing = !playTimeUp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Header(garden)

        if (playTimeUp) RestingCard()

        GardenProgressCard(garden)

        Text("Pick a game", style = MaterialTheme.typography.titleLarge)

        // Two tiles per row on a phone, like a grid of big picture buttons.
        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GameTile(
                cover = R.drawable.cover_bubble_pop,
                title = "Bubble Pop",
                subtitle = "Hear a sound and pop the letter",
                accent = Color(0xFF4FC3F7),
                enabled = playing,
                onClick = onBubblePop,
                modifier = Modifier.weight(1f)
            )
            GameTile(
                cover = R.drawable.monster, // cover: res/drawable/monster.png
                title = "Feed the Monster",
                subtitle = "Feed me words that start with a sound",
                accent = Color(0xFFB388FF),
                enabled = playing,
                onClick = onFeedMonster,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GameTile(
                cover = R.drawable.cover_tracing,
                title = "Tracing Garden",
                subtitle = "Trace a letter and watch it bloom",
                accent = Color(0xFFFFC83D),
                enabled = playing,
                onClick = onTracing,
                modifier = Modifier.weight(1f)
            )
            GameTile(
                cover = R.drawable.cover_story_garden,
                title = "Story Garden",
                subtitle = "Read stories & tap words for audio",
                accent = Color(0xFF66D17A),
                enabled = playing,
                onClick = onStoryGarden,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GameTile(
                cover = R.drawable.cover_sound_it_out,
                title = "Sound It Out",
                subtitle = "Blend the sounds, find the picture",
                accent = Color(0xFFFF8A65),
                enabled = playing,
                onClick = onSoundItOut,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
            GameTile(
                cover = R.drawable.cover_sound_match,
                title = "Sound Match",
                subtitle = "See a letter, find its sound",
                accent = Color(0xFF42A5F5),
                enabled = playing,
                onClick = onSoundMatch,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
        }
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
            Spacer(Modifier.weight(1f)) // room for the next game
        }
    }
}

@Composable
private fun Header(garden: GardenState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Text("🐝", fontSize = 32.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Phonics Garden",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Let's play and grow some sounds! 🌟",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatPill(emoji = "🌸", text = "${garden.mastered}")
    }
}

/** Shown when the grown-up's daily play time is used up: kind, calm and with no pressure. */
@Composable
private fun RestingCard() {
    ChunkyCard(
        borderColor = MaterialTheme.colorScheme.secondary,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 20.dp
    ) {
        Text(
            "🌙 That's enough playing for today!",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            "Your garden will be waiting for you tomorrow. Great job today!",
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun GardenProgressCard(garden: GardenState) {
    val growing = (garden.total - garden.mastered).coerceAtLeast(0)
    val progress = if (garden.total > 0) garden.mastered.toFloat() / garden.total.toFloat() else 0f

    ChunkyCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
        contentPadding = 18.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Your Garden 🌻", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "${garden.mastered} of ${garden.total} sounds grown",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .padding(vertical = 10.dp)
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer
        )
        Text(
            text = if (garden.mastered == 0) {
                "🌱".repeat(garden.total.coerceIn(0, 10))
            } else {
                "🌸".repeat(garden.mastered) + "🌱".repeat(growing.coerceAtMost(10))
            },
            fontSize = 24.sp
        )
    }
}

/** A big square picture button: a coloured picture area on top, the game name underneath. */
@Composable
private fun GameTile(
    @DrawableRes cover: Int,
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fitCover: Boolean = false
) {
    ChunkyCard(
        onClick = onClick,
        enabled = enabled,
        borderColor = accent,
        modifier = modifier.fillMaxHeight(),
        contentPadding = 10.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(accent.copy(alpha = 0.22f))
        ) {
            // Decorative: the tile's title already says what it is.
            Image(
                painter = painterResource(id = cover),
                contentDescription = null,
                // Square covers fill the tile; the monster and the book are shown whole.
                contentScale = if (fitCover) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (fitCover) 8.dp else 0.dp)
                    .clearAndSetSemantics { }
            )
        }
        Text(
            title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            subtitle,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2
        )
    }
}
