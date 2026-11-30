package com.example.phonicsgarden.ui.landing

import com.example.phonicsgarden.ui.theme.Gold
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.res.stringResource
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
    onSoundItOut: () -> Unit = {},
    onSoundMatch: () -> Unit = {},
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
        onSoundItOut = onSoundItOut,
        onSoundMatch = onSoundMatch
    )
}

/** Stateless landing page UI (state hoisting), so it can be previewed and UI tested easily. */
@Composable
fun LandingContent(
    garden: GardenState,
    onBubblePop: () -> Unit,
    onFeedMonster: () -> Unit,
    onTracing: () -> Unit,
    playTimeUp: Boolean = false,
    onSoundItOut: () -> Unit = {},
    onSoundMatch: () -> Unit = {}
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

        Text(stringResource(R.string.landing_pick_a_game), style = MaterialTheme.typography.titleLarge)

        // Two tiles per row on a phone, like a grid of big picture buttons.
        // Flashcards, stories and the soundboard live on the Learn tab: they are not games.
        GameRow {
            GameTile(
                cover = R.drawable.cover_bubble_pop,
                title = stringResource(R.string.landing_bubble_pop),
                subtitle = stringResource(R.string.landing_hear_a_sound_and_pop_the),
                accent = Color(0xFF4FC3F7),
                enabled = playing,
                onClick = onBubblePop,
                modifier = Modifier.weight(1f)
            )
            GameTile(
                cover = R.drawable.monster, // cover: res/drawable/monster.png
                title = stringResource(R.string.landing_feed_the_monster),
                subtitle = stringResource(R.string.landing_feed_me_words_that_start_with),
                accent = Color(0xFFB388FF),
                enabled = playing,
                onClick = onFeedMonster,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
        }
        GameRow {
            GameTile(
                cover = R.drawable.cover_tracing,
                title = stringResource(R.string.landing_tracing_garden),
                subtitle = stringResource(R.string.landing_trace_a_letter_and_watch_it),
                accent = Gold,
                enabled = playing,
                onClick = onTracing,
                modifier = Modifier.weight(1f)
            )
            GameTile(
                cover = R.drawable.cover_sound_it_out,
                title = stringResource(R.string.landing_sound_it_out),
                subtitle = stringResource(R.string.landing_blend_the_sounds_find_the_picture),
                accent = Color(0xFFFF8A65),
                enabled = playing,
                onClick = onSoundItOut,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
        }
        GameRow {
            GameTile(
                cover = R.drawable.cover_sound_match,
                title = stringResource(R.string.landing_sound_match),
                subtitle = stringResource(R.string.landing_see_a_letter_find_its_sound),
                accent = Color(0xFF42A5F5),
                enabled = playing,
                onClick = onSoundMatch,
                modifier = Modifier.weight(1f),
                fitCover = true
            )
            Spacer(Modifier.weight(1f)) // room for the next game
        }
    }
}

/** One row of equally tall game tiles. */
@Composable
private fun GameRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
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
                stringResource(R.string.landing_phonics_garden),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                stringResource(R.string.landing_let_s_play_and_grow_some),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatPill(emoji = "🌸", text = "${garden.mastered}")
    }
}

/** Shown when the grown-up's daily play time is used up: kind, calm and with no pressure. */
@Composable
internal fun RestingCard() {
    ChunkyCard(
        borderColor = MaterialTheme.colorScheme.secondary,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 20.dp
    ) {
        Text(
            stringResource(R.string.landing_that_s_enough_playing_for_today),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            stringResource(R.string.landing_your_garden_will_be_waiting_for),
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
            Text(stringResource(R.string.landing_your_garden), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.landing_sounds_grown, garden.mastered, garden.total),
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
internal fun GameTile(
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
