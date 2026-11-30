package com.example.phonicsgarden.ui.games.flashcards

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.example.phonicsgarden.ui.theme.Ink
import com.example.phonicsgarden.ui.theme.Gold
import com.example.phonicsgarden.ui.components.describedAs
import com.example.phonicsgarden.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.phonicsgarden.engine.FlashcardWord
import com.example.phonicsgarden.engine.SoundUnit
import com.example.phonicsgarden.ui.components.BlendSlider
import com.example.phonicsgarden.ui.components.ChunkyCard
import com.example.phonicsgarden.ui.components.RoundIconButton
import com.example.phonicsgarden.ui.components.StatPill
import com.example.phonicsgarden.ui.games.blend.BlendPictures

private val VowelColor = Color(0xFFFF9B54)
private val ConsonantColor = Color(0xFF7AD0FF)

/** Connects the flashcards to their ViewModel. The UI itself lives in [FlashcardsContent]. */
@Composable
fun FlashcardsScreen(
    onExit: () -> Unit,
    viewModel: FlashcardsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FlashcardsContent(
        state = state,
        onTapSound = viewModel::onTapSound,
        onPlayWord = viewModel::playWord,
        onNext = viewModel::next,
        onPrevious = viewModel::previous,
        onExit = onExit,
        onSlide = viewModel::onSlide,
        onSlideFinished = viewModel::onSlideFinished,
        onStep = viewModel::onStep,
        onTapFamilyWord = viewModel::onTapFamilyWord
    )
}

/** Stateless flashcard UI (state hoisting), so it can be UI tested without a ViewModel. */
@Composable
fun FlashcardsContent(
    state: FlashcardsState,
    onTapSound: (Int) -> Unit,
    onPlayWord: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExit: () -> Unit,
    onSlide: (Float) -> Unit = {},
    onSlideFinished: () -> Unit = {},
    onStep: (Int) -> Unit = {},
    onTapFamilyWord: (String) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoundIconButton(label = "✕", description = stringResource(R.string.flashcards_leave_the_flashcards), onClick = onExit)
            Spacer(Modifier.weight(1f))
            StatPill(emoji = "🃏", text = stringResource(R.string.flashcards_card_number, state.cardNumber))
        }

        Text(stringResource(R.string.flashcard_setup_word_flashcards), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        val word = state.word ?: return@Column

        // The card slides in from the side for each new word (still, if Reduce motion is on).
        if (state.reducedMotion) {
            Flashcard(word, state, onTapSound)
        } else {
            AnimatedContent(
                targetState = word,
                transitionSpec = {
                    (slideInHorizontally { it / 2 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 2 } + fadeOut())
                },
                label = "flashcard"
            ) { shown ->
                Flashcard(shown, state, onTapSound)
            }
        }

        // Slide the handle along the word: each sound plays as it is reached, then the whole word.
        Text(
            stringResource(R.string.flashcards_slide_to_blend_the_sounds),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        BlendSlider(
            weights = List(word.soundCount) { 1f },
            fraction = state.sliderFraction,
            current = state.slideIndex,
            onFractionChange = onSlide,
            onFractionChangeFinished = onSlideFinished,
            onStep = onStep,
            animate = !state.reducedMotion,
            description = stringResource(R.string.flashcards_slider_description, word.text)
        )
        Text(
            stringResource(R.string.flashcards_or_tap_a_letter_to_hear),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        Button(onClick = onPlayWord, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.flashcards_hear_the_word), fontSize = 24.sp, modifier = Modifier.padding(vertical = 6.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onPrevious, enabled = state.canGoBack, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.sound_picker_back), fontSize = 20.sp)
            }
            Button(onClick = onNext, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.flashcards_next), fontSize = 20.sp)
            }
        }

        if (state.familyStatus != FamilyStatus.HIDDEN) {
            WordFamilySection(state.familyStatus, state.familyWords, onTapFamilyWord)
        }
    }
}

/** Words that end the same way as the card, each one tappable to hear it. Only shown when a grown-up turned it on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordFamilySection(status: FamilyStatus, words: List<String>, onTap: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.flashcards_family_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        when (status) {
            FamilyStatus.LOADING -> Text(stringResource(R.string.flashcards_family_loading), style = MaterialTheme.typography.bodyMedium)
            FamilyStatus.NONE -> Text(stringResource(R.string.flashcards_family_none), style = MaterialTheme.typography.bodyMedium)
            FamilyStatus.OFFLINE -> Text(stringResource(R.string.flashcards_family_offline), style = MaterialTheme.typography.bodyMedium)
            FamilyStatus.READY -> FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                words.forEach { word ->
                    OutlinedButton(
                        onClick = { onTap(word) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .describedAs(stringResource(R.string.flashcards_family_hear, word))
                    ) {
                        Text(word, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            FamilyStatus.HIDDEN -> Unit
        }
    }
}

/** The card itself: a picture (when there is one) above the word split into tappable sound tiles. */
@Composable
private fun Flashcard(word: FlashcardWord, state: FlashcardsState, onTapSound: (Int) -> Unit) {
    val pulse by animateFloatAsState(
        targetValue = if (state.wordPlaying && !state.reducedMotion) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardPulse"
    )
    ChunkyCard(
        borderColor = Gold,
        modifier = Modifier
            .fillMaxWidth()
            .scale(pulse),
        contentPadding = 16.dp
    ) {
        val picture = BlendPictures.drawableFor(word.text)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                // The card says what the word is for TalkBack; the picture is decoration.
                .describedAs(stringResource(R.string.flashcards_card_for_word, word.text))
        ) {
            when {
                picture != null -> Image(
                    painter = painterResource(id = picture),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                word.emoji != null -> Text(word.emoji, fontSize = 96.sp)
                else -> Text("✨", fontSize = 72.sp)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            word.units.forEachIndexed { index, unit ->
                SoundTile(
                    unit = unit,
                    fontSize = tileFontSize(word.soundCount, unit),
                    active = state.activeUnit == index || state.wordPlaying || state.slideIndex == index,
                    animate = !state.reducedMotion,
                    onClick = { onTapSound(index) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Longer words get smaller tiles so every word fits on a phone. */
private fun tileFontSize(count: Int, unit: SoundUnit) = when {
    count <= 3 -> 64
    count == 4 -> 52
    count == 5 -> 42
    else -> 30
}.let { base -> if (unit.text.length >= 3) (base * 0.7f).toInt() else base }.sp

@Composable
private fun SoundTile(
    unit: SoundUnit,
    fontSize: androidx.compose.ui.unit.TextUnit,
    active: Boolean,
    animate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (active && animate) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tileScale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (active) Gold else if (unit.isVowel) VowelColor else ConsonantColor,
        border = BorderStroke(if (active) 4.dp else 2.dp, Ink),
        shadowElevation = 3.dp,
        modifier = modifier
            .aspectRatio(0.72f)
            .scale(scale)
            .describedAs(stringResource(R.string.common_sound_tap, unit.text))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = unit.text,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
