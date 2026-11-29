package com.example.phonicsgarden.ui.games.blend

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.ActivityRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.engine.BlendChallenge
import com.example.phonicsgarden.engine.BlendChallengeGenerator
import com.example.phonicsgarden.engine.BlendWords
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

data class BlendState(
    val challenge: BlendChallenge? = null,
    val questionNumber: Int = 0,
    val total: Int = 0,
    val correctCount: Int = 0,
    val feedback: Feedback? = null,
    val locked: Boolean = false,
    val finished: Boolean = false,
    val reducedMotion: Boolean = false,
    /** Which letter is being sounded right now (index into the word), or -1 when none. */
    val activeSound: Int = -1,
    /** The picture the child tapped last, so a wrong one can be marked gently. */
    val lastPicked: String? = null,
    /** Endless play: no end to the round. [total] stays 0 until the child leaves. */
    val endless: Boolean = false
)

/**
 * Sound It Out: the child hears the sounds of a word one by one (p ... i ... n) and picks the
 * matching picture. This is a different skill from knowing single letter sounds, so it does not
 * change the letter-mastery boxes.
 */
@HiltViewModel
class BlendViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val generator: BlendChallengeGenerator,
    private val speaker: Speaker,
    private val effects: SoundEffects,
    private val activityRepository: ActivityRepository,
    savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val chosen = SoundSelection.decode(savedStateHandle.get<String>(SoundSelection.ARG_LETTERS))
    private val endless = savedStateHandle.get<Boolean>(SoundSelection.ARG_ENDLESS) == true

    private val _state = MutableStateFlow(BlendState(endless = endless))
    val state: StateFlow<BlendState> = _state.asStateFlow()

    private var pool: List<String> = BlendWords.all
    private val queue = ArrayDeque<String>()
    private var lastWord: String? = null
    private var questionsShown = 0
    private var soundEnabled = true
    private var answeredFirstTry = true
    private var soundsJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            soundEnabled = settings.soundEnabled
            _state.update { it.copy(reducedMotion = settings.reducedMotion) }
            // Words the child can sound out with the chosen letters; too few means use them all.
            pool = BlendWords.decodable(chosen).let { if (it.size >= MIN_WORDS) it else BlendWords.all }
            showChallenge()
        }
    }

    private fun nextWord(): String {
        if (queue.isEmpty()) {
            val fresh = pool.shuffled().toMutableList()
            // Never the same word twice in a row, even when a new shuffle begins.
            if (fresh.size > 1 && fresh.first() == lastWord) fresh.add(fresh.removeAt(0))
            queue.addAll(fresh)
        }
        return queue.removeFirst().also { lastWord = it }
    }

    private fun showChallenge() {
        val challenge = generator.generate(nextWord(), pool)
        answeredFirstTry = true
        questionsShown++
        _state.update {
            it.copy(
                challenge = challenge,
                questionNumber = questionsShown,
                total = if (endless) 0 else ROUND_LENGTH,
                feedback = null,
                locked = false,
                lastPicked = null,
                activeSound = -1
            )
        }
        playSounds()
    }

    /** Says each sound of the word with a pause between, lighting up the matching letter. */
    fun playSounds() {
        val challenge = _state.value.challenge ?: return
        soundsJob?.cancel()
        soundsJob = viewModelScope.launch {
            challenge.sounds.forEachIndexed { index, sound ->
                _state.update { it.copy(activeSound = index) }
                if (soundEnabled) speaker.speak(sound)
                delay(SOUND_GAP_MS)
            }
            _state.update { it.copy(activeSound = -1) }
        }
    }

    fun onPick(word: String) {
        val current = _state.value
        val challenge = current.challenge ?: return
        if (current.locked) return

        val right = challenge.isCorrect(word)
        // Counted in the day's history only; the letter-mastery boxes are not touched.
        viewModelScope.launch {
            activityRepository.record(GAME_NAME, answers = 1, correct = if (right) 1 else 0)
        }
        if (right) {
            soundsJob?.cancel()
            playEffect(SoundEffect.CHOMP)
            _state.update {
                it.copy(
                    feedback = Feedback.CORRECT,
                    locked = true,
                    lastPicked = word,
                    activeSound = -1,
                    correctCount = it.correctCount + if (answeredFirstTry) 1 else 0
                )
            }
            if (soundEnabled) speaker.speak(challenge.word) // the whole word, now blended
            viewModelScope.launch {
                delay(FEEDBACK_DELAY_MS)
                if (endless || questionsShown < ROUND_LENGTH) {
                    showChallenge()
                } else {
                    playEffect(SoundEffect.FANFARE)
                    _state.update { it.copy(finished = true) }
                }
            }
        } else {
            answeredFirstTry = false
            playEffect(SoundEffect.SOFT)
            _state.update { it.copy(feedback = Feedback.TRY_AGAIN, lastPicked = word) }
            playSounds() // hear it once more, no pressure
        }
    }

    override fun onCleared() {
        speaker.stop()
        super.onCleared()
    }

    private fun playEffect(effect: SoundEffect) {
        if (soundEnabled) effects.play(effect)
    }

    companion object {
        const val GAME_NAME = "sound_it_out"
        const val ROUND_LENGTH = 10
        const val MIN_WORDS = 3
        const val SOUND_GAP_MS = 850L
        private const val FEEDBACK_DELAY_MS = 1500L
    }
}
