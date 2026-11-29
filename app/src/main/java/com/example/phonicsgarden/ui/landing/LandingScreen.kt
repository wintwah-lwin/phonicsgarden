package com.example.phonicsgarden.ui.landing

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Connects the landing page to its ViewModel. The UI itself lives in [LandingContent]. */
@Composable
fun LandingScreen(
    onBubblePop: () -> Unit,
    onFeedMonster: () -> Unit,
    onTracing: () -> Unit,
    onStoryGarden: () -> Unit = {},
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
        onStoryGarden = onStoryGarden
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
    playTimeUp: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            Text(
                "🐝 Phonics Garden 🌱",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Let's play and grow some sounds! 🌟",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (playTimeUp) RestingCard()

        GardenCard(garden)

        val playing = !playTimeUp
        GameTile(
            emoji = "🫧",
            title = "Bubble Pop",
            subtitle = "Hear a sound and pop the letter",
            badgeColor = Color(0xFFE0F7FA),
            enabled = playing,
            onClick = onBubblePop
        )
        GameTile(
            emoji = "👾",
            title = "Feed the Monster",
            subtitle = "Feed me words that start with a sound",
            badgeColor = Color(0xFFF3E5F5),
            enabled = playing,
            onClick = onFeedMonster
        )
        GameTile(
            emoji = "✏️",
            title = "Tracing Garden",
            subtitle = "Trace a letter and watch it bloom",
            badgeColor = Color(0xFFFFF8E1),
            enabled = playing,
            onClick = onTracing
        )
        GameTile(
            emoji = "📖",
            title = "Story Garden",
            subtitle = "Read stories & tap words for audio",
            badgeColor = Color(0xFFE8F5E9),
            enabled = playing,
            onClick = onStoryGarden
        )
    }
}

/** Shown when the grown-up's daily play time is used up: kind, calm and with no pressure. */
@Composable
private fun RestingCard() {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🌙 That's enough playing for today!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Your garden will be waiting for you tomorrow. Great job today!")
        }
    }
}

@Composable
private fun GardenCard(garden: GardenState) {
    val growing = (garden.total - garden.mastered).coerceAtLeast(0)
    val progress = if (garden.total > 0) garden.mastered.toFloat() / garden.total.toFloat() else 0f

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Your Garden Progress 🌻", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${garden.mastered} / ${garden.total} grown", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.6f)
            )

            Text(
                text = if (garden.mastered == 0) "🌱".repeat(garden.total.coerceAtMost(10)) else "🌸".repeat(garden.mastered) + "🌱".repeat(growing.coerceAtMost(10)),
                fontSize = 28.sp
            )
        }
    }
}

@Composable
private fun GameTile(
    emoji: String,
    title: String,
    subtitle: String,
    badgeColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            ) {
                Text(emoji, fontSize = 36.sp)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
