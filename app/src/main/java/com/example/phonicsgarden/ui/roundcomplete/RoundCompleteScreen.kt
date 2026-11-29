package com.example.phonicsgarden.ui.roundcomplete

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.R
import com.example.phonicsgarden.engine.StarRating
import com.example.phonicsgarden.ui.components.ChunkyCard
import com.example.phonicsgarden.ui.components.StarRow

/** Connects the screen to its ViewModel. The UI itself lives in [RoundCompleteContent]. */
@Composable
fun RoundCompleteScreen(
    correct: Int,
    total: Int,
    onDone: () -> Unit,
    viewModel: RoundCompleteViewModel = hiltViewModel()
) {
    val limitReached by viewModel.limitReached.collectAsStateWithLifecycle()
    RoundCompleteContent(correct, total, limitReached, onDone)
}

/**
 * Natural stopping point: celebrate gently and suggest a break (no pressure to continue).
 * Every finished round earns at least one star. When the grown-up's daily limit is reached,
 * the message becomes a calm "all done for today".
 */
@Composable
fun RoundCompleteContent(correct: Int, total: Int, limitReached: Boolean, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // The ribbon sits half over the top of the card.
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF4FC3F7),
            shadowElevation = 4.dp,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = if (limitReached) "Time for Rest! 🌙" else "Great Job!",
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }

        ChunkyCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            borderColor = MaterialTheme.colorScheme.outline,
            contentPadding = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // total == 0 means there is no score to show (endless play reached the daily limit).
                if (total > 0) StarRow(filled = StarRating.stars(correct, total), starSize = 72.dp)

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                    if (limitReached) {
                        Text("🌙", fontSize = 80.sp)
                    } else {
                        // Decorative cheerful friend.
                        Image(
                            painter = painterResource(id = R.drawable.monster),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clearAndSetSemantics { }
                        )
                    }
                }

                if (total > 0) {
                    Text(
                        "You got $correct of $total on the first try.",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = if (limitReached) {
                        "That's all the playing for today. Your garden will be here tomorrow!"
                    } else {
                        "Time for a little break, or play again soon."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🌱", fontSize = 20.sp)
                        Text("Back to the garden", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
