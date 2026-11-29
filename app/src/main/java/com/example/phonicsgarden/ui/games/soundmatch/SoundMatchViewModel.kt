package com.example.phonicsgarden.ui.games.soundmatch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.local.entity.Grapheme
import com.example.phonicsgarden.data.repository.ProgressRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.data.repository.WordRepository
import com.example.phonicsgarden.engine.SoundMatchChallenge
import com.example.phonicsgarden.engine.SoundMatchGenerator
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.ui.games.Feedback
import com.example.phonicsgarden.util.SoundEffect
import com.example.phonicsgarden.util.SoundEffects
import com.example.phonicsgarden.util.Speaker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SoundMatchState(
    val challenge: SoundMatchChallenge? = null,
    val questionNumber: Int = 0,
    val total: Int = 0,
    val correctCount: Int = 0,
    /** The bird the child has picked (its key), waiting for Check. */
    val selected: String? = null,
    /** The bird that is singing right now. */
    val singing: String? = null,
    /** Birds that were wrong this question; they fade a little so the choice gets easier. */
    val missed: Set<String> = emptySet(),
    val feedback: Feedback? = null,
    val locked: Boolean = false,
    val finished: Boolean = false,
    val reducedMotion: Boolean = false,
    /** Endless play: no end to the round. [total] stays 0 and the game goes on until the child leaves. */
    val endless: Boolean = false
) {
    val canCheck: Boolean get() = selected != null && !locked
}

/**
 * Sound Match: a letter is shown and three birds each sing a sound. The child taps the birds to
 * hear them, picks one, and presses Check.
 */
@HiltViewModel
class SoundMatchViewModel @Inject constructor(
    private val wordRepository: WordRepository,
    private val progressRepository: ProgressRepository,
    private val settingsRepository: SettingsRepository,
    private val generator: SoundMatchGenerator,
    private val speaker: Speaker,
    private val effects: SoundEffects,
    savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val chosen = SoundSelection.decode(savedStateHandle.get<String>(SoundSelection.ARG_LETTERS))
    private val endless = savedStateHandle.get<Boolean>(SoundSelection.ARG_ENDLESS) == true

    private val _state = MutableStateFlow(SoundMatchState())
    val state: StateFlow<SoundMatchState> = _state.asStateFlow()

    private var wanted: List<Grapheme> = emptyList()
    private var pool: List<Grapheme> = emptyList()
    private var targets: List<Grapheme> = emptyList()
    private var index = 0
    private var questionsShown = 0
    private var soundEnabled = true
    private var answeredFirstTry = true
    private var singingJob: Job? = null

    init {
        viewModelScope.launch { startRound() }
    }

    private suspend fun startRound() {
        wordRepository.seedIfEmpty()
        val settings = settingsRepository.settings.first()
        soundEnabled = settings.soundEnabled
        _state.update { it.copy(reducedMotion = settings.reducedMotion, endless = endless) }

        val sameMode = SoundSelection.modePool(wordRepository.allGraphemes(), chosen)
        wanted = SoundSelection.narrow(sameMode, chosen)
        // One more than needed, because c and k share a sound and can never sit side by side.
        pool = SoundSelection.optionPool(wanted, sameMode, SoundMatchGenerator.OPTION_COUNT + 1)

        targets = buildTargets()
        if (targets.isEmpty()) return
        showChallenge()
    }

    /** Sounds the child knows least come first. */
    private suspend fun buildTargets(): List<Grapheme> {
        val boxes = progressRepository.masteryBoxes()
        val ordered = wanted.shuffled().sortedBy { boxes[it.id] ?: 0 }
        return SoundSelection.fillRound(ordered, ROUND_LENGTH)
    }

    private fun showChallenge() {
        val challenge = generator.generate(targets[index], pool)
        answeredFirstTry = true
        questionsShown++
        singingJob?.cancel()
        _state.update {
            it.copy(
                challenge = challenge,
                questionNumber = questionsShown,
                total = if (endless) 0 else targets.size,
                selected = null,
                singing = null,
                missed = emptySet(),
                feedback = null,
                locked = false
            )
        }
    }

    /** Tapping a bird makes it sing its sound and picks it. It can be tapped as often as wanted. */
    fun onListen(key: String) {
        val current = _state.value
        val option = current.challenge?.options?.firstOrNull { it.key == key } ?: return
        if (current.locked) return

        _state.update { it.copy(selected = key, singing = key, feedback = null) }
        if (soundEnabled) speaker.speak(option.sound)
        singingJob?.cancel()
        singingJob = viewModelScope.launch {
            delay(SING_MS)
            _state.update { if (it.singing == key) it.copy(singing = null) else it }
        }
    }

    fun onCheck() {
        val current = _state.value
        val challenge = current.challenge ?: return
        val picked = current.selected ?: return
        if (current.locked) return

        val correct = challenge.isCorrect(picked)
        viewModelScope.launch {
            progressRepository.recordAttempt(challenge.graphemeId, GAME_NAME, correct)

            if (correct) {
                playEffect(SoundEffect.SPARKLE)
                playEffect(SoundEffect.CHIME)
                _state.update {
                    it.copy(
                        feedback = Feedback.CORRECT,
                        locked = true,
                        correctCount = it.correctCount + if (answeredFirstTry) 1 else 0
                    )
                }
                delay(FEEDBACK_DELAY_MS)
                index++
                when {
                    index < targets.size -> showChallenge()
                    endless -> {
                        val last = targets.last()
                        targets = buildTargets().let { next ->
                            if (next.size > 1 && next.first().id == last.id) next.drop(1) + next.first() else next
                        }
                        index = 0
                        showChallenge()
                    }
                    else -> {
                        playEffect(SoundEffect.FANFARE)
                        _state.update { it.copy(finished = true) }
                    }
                }
            } else {
                answeredFirstTry = false
                playEffect(SoundEffect.SOFT)
                _state.update {
                    it.copy(feedback = Feedback.TRY_AGAIN, missed = it.missed + picked, selected = null)
                }
            }
        }
    }

    private fun playEffect(effect: SoundEffect) {
        if (soundEnabled) effects.play(effect)
    }

    companion object {
        const val GAME_NAME = "sound_match"
        const val ROUND_LENGTH = 10
        private const val SING_MS = 1000L
        private const val FEEDBACK_DELAY_MS = 1500L
    }
}
