package com.example.phonicsgarden.ui.games.soundmatch

import com.example.phonicsgarden.ui.theme.Gold
import com.example.phonicsgarden.ui.components.describedAs
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.R
import com.example.phonicsgarden.engine.SoundOption
import com.example.phonicsgarden.ui.components.ChunkyCard
import com.example.phonicsgarden.ui.components.GameTopBar
import com.example.phonicsgarden.ui.games.Feedback
import kotlin.math.cos
import kotlin.math.sin

private val Green = Color(0xFF2EA85A)
private val Branch = Color(0xFF9C6B3E)
private val BirdDrawables = listOf(R.drawable.bird_blue, R.drawable.bird_yellow, R.drawable.bird_pink)

/** Connects Sound Match to its ViewModel. The UI itself lives in [SoundMatchContent]. */
@Composable
fun SoundMatchScreen(
    onFinished: (correct: Int, total: Int) -> Unit,
    onExit: () -> Unit = {},
    viewModel: SoundMatchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val screenReaderOn = remember {
        (context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager)
            ?.isTouchExplorationEnabled == true
    }

    LaunchedEffect(state.finished) {
        if (state.finished) onFinished(state.correctCount, state.total)
    }

    SoundMatchContent(
        state = state,
        animate = !state.reducedMotion && !screenReaderOn,
        onListen = viewModel::onListen,
        onCheck = viewModel::onCheck,
        onExit = onExit
    )
}

/** Stateless Sound Match UI (state hoisting), so it can be UI tested without a ViewModel. */
@Composable
fun SoundMatchContent(
    state: SoundMatchState,
    animate: Boolean,
    onListen: (String) -> Unit,
    onCheck: () -> Unit,
    onExit: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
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

            Text(stringResource(R.string.sound_match_sound_match), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

            val challenge = state.challenge ?: return@Column

            ChunkyCard(borderColor = Gold) {
                Text(
                    text = challenge.letter,
                    fontSize = 96.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .padding(horizontal = 36.dp)
                        .describedAs(stringResource(R.string.soundmatch_the_letter, challenge.letter))
                )
            }

            Text(
                text = when (state.feedback) {
                    Feedback.CORRECT -> stringResource(R.string.soundmatch_correct)
                    Feedback.TRY_AGAIN -> stringResource(R.string.soundmatch_try_again)
                    null -> stringResource(R.string.soundmatch_prompt)
                },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )

            // The three singing birds, sitting on a branch.
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    challenge.options.forEachIndexed { index, option ->
                        Bird(
                            option = option,
                            index = index,
                            drawable = BirdDrawables[index % BirdDrawables.size],
                            selected = state.selected == option.key,
                            singing = state.singing == option.key,
                            missed = option.key in state.missed,
                            right = state.feedback == Feedback.CORRECT && challenge.isCorrect(option.key),
                            enabled = !state.locked,
                            animate = animate,
                            onClick = { onListen(option.key) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Branch)
                )
            }

            Button(
                onClick = onCheck,
                enabled = state.canCheck,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(stringResource(R.string.sound_match_check), fontSize = 24.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
        }

        if (animate) CelebrationBurst(active = state.feedback == Feedback.CORRECT, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
private fun Bird(
    option: SoundOption,
    index: Int,
    @DrawableRes drawable: Int,
    selected: Boolean,
    singing: Boolean,
    missed: Boolean,
    right: Boolean,
    enabled: Boolean,
    animate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Bounce when picked or right, a little wiggle when singing, and a shake after a miss.
    val scale by animateFloatAsState(
        targetValue = when {
            !animate -> 1f
            right -> 1.25f
            selected -> 1.1f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "birdScale"
    )
    val shake = remember { Animatable(0f) }
    LaunchedEffect(missed) {
        if (missed && animate) {
            for (angle in listOf(-9f, 9f, -6f, 6f, 0f)) shake.animateTo(angle, tween(70))
        }
    }
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(singing) {
        if (singing && animate) {
            repeat(3) {
                wiggle.animateTo(-6f, tween(90))
                wiggle.animateTo(6f, tween(90))
            }
            wiggle.animateTo(0f, tween(90))
        } else {
            wiggle.snapTo(0f)
        }
    }

    val birdDescription = stringResource(R.string.soundmatch_bird, index + 1)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        // Music notes float above the bird while it sings.
        Text(
            text = if (singing) "🎵" else " ",
            fontSize = 28.sp,
            modifier = Modifier.height(36.dp)
        )
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(24.dp),
            color = if (selected) Gold.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                if (selected || right) 5.dp else 3.dp,
                when {
                    right -> Green
                    selected -> Gold
                    else -> Gold.copy(alpha = 0.5f)
                }
            ),
            shadowElevation = 4.dp,
            modifier = Modifier
                .aspectRatio(0.85f)
                .scale(scale)
                .rotate(shake.value + wiggle.value)
                .alpha(if (missed) 0.5f else 1f)
                .semantics {
                    contentDescription = birdDescription
                    this.selected = selected
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = drawable),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
                Text("🔊", fontSize = 22.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
            }
        }
    }
}

/** A ring of stars that bursts outward and fades when the answer is right. */
@Composable
private fun CelebrationBurst(active: Boolean, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        progress.snapTo(0f)
        if (active) progress.animateTo(1f, tween(1100))
    }
    val p = progress.value
    if (p <= 0f || p >= 1f) return
    val emojis = listOf("⭐", "✨", "🎉", "⭐", "✨", "🎈", "⭐", "✨", "🎉", "⭐", "✨", "🎈")
    Box(modifier = modifier) {
        emojis.forEachIndexed { i, emoji ->
            val angle = i * 2 * Math.PI / emojis.size
            val distance = 50f + 150f * p
            Text(
                text = emoji,
                fontSize = 30.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = (cos(angle) * distance).dp, y = (sin(angle) * distance).dp)
                    .alpha(1f - p)
            )
        }
    }
}
