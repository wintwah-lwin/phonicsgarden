package com.example.phonicsgarden.ui.games.blend

import com.example.phonicsgarden.ui.theme.Gold
import com.example.phonicsgarden.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.engine.BlendChallenge
import com.example.phonicsgarden.ui.components.ChunkyCard
import com.example.phonicsgarden.ui.components.GameTopBar
import com.example.phonicsgarden.ui.games.Feedback

private val Green = Color(0xFF2EA85A)
private val SoftOrange = Color(0xFFFF9F43)

/** Connects Sound It Out to its ViewModel. The UI itself lives in [BlendContent]. */
@Composable
fun BlendScreen(
    onFinished: (correct: Int, total: Int) -> Unit,
    onExit: () -> Unit = {},
    viewModel: BlendViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onFinished(state.correctCount, state.total)
    }

    BlendContent(
        state = state,
        onReplay = viewModel::playSounds,
        onPick = viewModel::onPick,
        onExit = onExit
    )
}

/** Stateless Sound It Out UI (state hoisting) so it can be UI tested without a ViewModel. */
@Composable
fun BlendContent(
    state: BlendState,
    onReplay: () -> Unit,
    onPick: (String) -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GameTopBar(
            current = state.questionNumber,
            total = state.total,
            onExit = onExit,
            endless = state.endless,
            stars = state.correctCount
        )

        Text(stringResource(R.string.blend_sound_it_out), style = MaterialTheme.typography.headlineMedium)

        val challenge = state.challenge ?: return@Column

        WordCard(challenge = challenge, activeSound = state.activeSound, reducedMotion = state.reducedMotion)

        Button(onClick = onReplay) {
            Text(stringResource(R.string.bubble_pop_hear_it_again), fontSize = 20.sp)
        }

        Text(
            text = when (state.feedback) {
                Feedback.CORRECT -> stringResource(R.string.blend_correct, challenge.sounds.joinToString("-"), challenge.word)
                Feedback.TRY_AGAIN -> stringResource(R.string.blend_try_again)
                null -> stringResource(R.string.blend_prompt)
            },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            challenge.options.forEach { word ->
                PictureChoice(
                    word = word,
                    state = when {
                        state.lastPicked != word -> ChoiceState.Plain
                        state.feedback == Feedback.CORRECT -> ChoiceState.Right
                        else -> ChoiceState.Wrong
                    },
                    enabled = !state.locked,
                    onClick = { onPick(word) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.padding(bottom = 8.dp))
    }
}

/** The word, split into its letters. The letter being sounded right now grows and lights up. */
@Composable
private fun WordCard(challenge: BlendChallenge, activeSound: Int, reducedMotion: Boolean) {
    ChunkyCard(borderColor = Gold, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            challenge.sounds.forEachIndexed { index, letter ->
                val active = index == activeSound
                val scale by animateFloatAsState(
                    targetValue = if (active && !reducedMotion) 1.3f else 1f,
                    label = "letterScale"
                )
                Text(
                    text = letter,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (active) Green else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .scale(scale)
                )
            }
        }
    }
}

private enum class ChoiceState { Plain, Right, Wrong }

@Composable
private fun PictureChoice(
    word: String,
    state: ChoiceState,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val border = when (state) {
        ChoiceState.Plain -> Gold
        ChoiceState.Right -> Green
        ChoiceState.Wrong -> SoftOrange
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (state == ChoiceState.Plain) 3.dp else 5.dp, border),
        shadowElevation = 4.dp,
        modifier = modifier
            .aspectRatio(0.9f)
            .semantics { contentDescription = word }
    ) {
        BlendPictures.drawableFor(word)?.let { picture ->
            Image(
                painter = painterResource(id = picture),
                // The card itself carries the word for TalkBack.
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            )
        }
    }
}
