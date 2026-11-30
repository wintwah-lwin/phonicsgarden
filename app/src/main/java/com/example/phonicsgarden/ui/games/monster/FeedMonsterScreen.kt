package com.example.phonicsgarden.ui.games.monster

import com.example.phonicsgarden.ui.theme.Gold
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.phonicsgarden.R
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.ui.components.GameTopBar
import com.example.phonicsgarden.ui.games.Feedback
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun FeedMonsterScreen(
    onFinished: (correct: Int, total: Int) -> Unit,
    onExit: () -> Unit = {},
    viewModel: FeedMonsterViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var monsterBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(state.finished) {
        if (state.finished) onFinished(state.correctCount, state.total)
    }

    // Monster "chomps" (grows briefly) when fed. Skipped if the parent chose reduced motion.
    val monsterScale by animateFloatAsState(
        targetValue = if (state.feedback == Feedback.CORRECT && !state.reducedMotion) 1.25f else 1f,
        label = "monsterScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GameTopBar(
            current = state.questionNumber,
            total = state.total,
            onExit = onExit,
            endless = state.endless,
            stars = state.correctCount
        )

        Text(stringResource(R.string.feed_monster_feed_the_monster), style = MaterialTheme.typography.headlineMedium)

        if (state.noContent) {
            Text(stringResource(R.string.feed_monster_no_words_to_play_with_yet), textAlign = TextAlign.Center)
            return@Column
        }

        OutlinedButton(onClick = viewModel::replayPrompt) {
            Text(stringResource(R.string.bubble_pop_hear_it_again), fontSize = 20.sp)
        }

        val monsterDescription = stringResource(R.string.feed_monster_a_hungry_monster)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(180.dp)
                .onGloballyPositioned { monsterBounds = it.boundsInRoot() }
                .graphicsLayer { scaleX = monsterScale; scaleY = monsterScale }
                .clearAndSetSemantics { contentDescription = monsterDescription }
        ) {
            Image(
                painter = painterResource(id = R.drawable.monster),
                contentDescription = stringResource(R.string.feed_monster_a_hungry_monster),
                modifier = Modifier.fillMaxSize()
            )
        }

        Text(
            text = when (state.feedback) {
                Feedback.CORRECT -> stringResource(R.string.monster_correct)
                Feedback.TRY_AGAIN -> stringResource(R.string.monster_try_again)
                null -> stringResource(R.string.monster_prompt)
            },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.weight(1f))

        state.challenge?.let { challenge ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                challenge.options.forEach { word ->
                    // key() resets each card's drag position when the next question arrives.
                    key(state.questionNumber, word) {
                        PictureCard(
                            word = word,
                            emoji = challenge.pictures[word] ?: "❓",
                            enabled = !state.locked,
                            monsterBounds = monsterBounds,
                            onFed = { viewModel.onFed(word) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * A picture card that can be dragged onto the monster OR simply tapped (so children with
 * limited fine motor control, and TalkBack users, can still play).
 */
@Composable
private fun PictureCard(
    word: String,
    emoji: String,
    enabled: Boolean,
    monsterBounds: Rect?,
    onFed: () -> Unit
) {
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    var cardBounds by remember { mutableStateOf(Rect.Zero) }
    var dragging by remember { mutableStateOf(false) }

    val latestMonsterBounds by rememberUpdatedState(monsterBounds)
    val latestOnFed by rememberUpdatedState(onFed)

    fun release() {
        dragging = false
        val droppedOnMonster = latestMonsterBounds?.contains(cardBounds.center) == true
        if (droppedOnMonster) latestOnFed()
        scope.launch { offset.animateTo(Offset.Zero) } // always glide back to its spot
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(3.dp, Gold),
        tonalElevation = 0.dp,
        shadowElevation = if (dragging) 12.dp else 4.dp,
        modifier = Modifier
            .size(width = 100.dp, height = 120.dp)
            .offset { IntOffset(offset.value.x.roundToInt(), offset.value.y.roundToInt()) }
            .onGloballyPositioned { cardBounds = it.boundsInRoot() }
            .zIndex(if (dragging) 1f else 0f)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offset.snapTo(offset.value + dragAmount) }
                    },
                    onDragEnd = { release() },
                    onDragCancel = { release() }
                )
            }
            .clickable(enabled = enabled, onClickLabel = stringResource(R.string.monster_feed_word, word)) { latestOnFed() }
            .semantics(mergeDescendants = true) { contentDescription = word }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(emoji, fontSize = 48.sp)
            Text(word, style = MaterialTheme.typography.titleMedium)
        }
    }
}
