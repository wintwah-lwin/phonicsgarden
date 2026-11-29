package com.example.phonicsgarden.ui.games.monster

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.ProgressRepository
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.data.repository.WordRepository
import com.example.phonicsgarden.engine.FeedChallenge
import com.example.phonicsgarden.engine.SoundSelection
import com.example.phonicsgarden.engine.WordChallengeGenerator
import com.example.phonicsgarden.ui.games.Feedback
import com.example.phonicsgarden.util.SoundEffect
import com.example.phonicsgarden.util.SoundEffects
import com.example.phonicsgarden.util.Speaker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedMonsterState(
    val challenge: FeedChallenge? = null,
    val questionNumber: Int = 0,
    val total: Int = 0,
    val correctCount: Int = 0,
    val feedback: Feedback? = null,
    val locked: Boolean = false,
    val finished: Boolean = false,
    val noContent: Boolean = false,
    val reducedMotion: Boolean = false,
    /** Endless play: no end to the round. [total] stays 0 and the game goes on until the child leaves. */
    val endless: Boolean = false
)

@HiltViewModel
class FeedMonsterViewModel @Inject constructor(
    private val wordRepository: WordRepository,
    private val progressRepository: ProgressRepository,
    private val settingsRepository: SettingsRepository,
    private val generator: WordChallengeGenerator,
    private val speaker: Speaker,
    private val effects: SoundEffects,
    savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    /** Sounds picked on the sound picker screen; empty means all the plain letters. */
    private val chosen = SoundSelection.decode(savedStateHandle.get<String>(SoundSelection.ARG_LETTERS))
    private val endless = savedStateHandle.get<Boolean>(SoundSelection.ARG_ENDLESS) == true

    private val _state = MutableStateFlow(FeedMonsterState())
    val state: StateFlow<FeedMonsterState> = _state.asStateFlow()

    private var modeGraphemes: List<com.example.phonicsgarden.data.local.entity.Grapheme> = emptyList()
    private var wanted: List<com.example.phonicsgarden.data.local.entity.Grapheme> = emptyList()
    private var allWords: List<com.example.phonicsgarden.data.local.entity.Word> = emptyList()
    private var challenges: List<FeedChallenge> = emptyList()
    private var index = 0
    private var questionsShown = 0
    private var soundEnabled = true
    private var answeredFirstTry = true

    init {
        viewModelScope.launch { startRound() }
    }

    private suspend fun startRound() {
        wordRepository.seedIfEmpty()
        val settings = settingsRepository.settings.first()
        soundEnabled = settings.soundEnabled
        _state.update { it.copy(reducedMotion = settings.reducedMotion, endless = endless) }

        // One mode at a time: plain letters, digraphs or long vowels.
        modeGraphemes = SoundSelection.modePool(wordRepository.allGraphemes(), chosen)
        wanted = SoundSelection.narrow(modeGraphemes, chosen)
        allWords = wordRepository.allWords()

        challenges = buildChallenges()

        if (challenges.isEmpty()) {
            _state.update { it.copy(noContent = true) }
        } else {
            showChallenge()
        }
    }

    /**
     * Least-known sounds first, one challenge per distinct sound (c and k share "kuh"). If there
     * are fewer sounds than questions, sounds come round again with new words and pictures.
     */
    private suspend fun buildChallenges(): List<FeedChallenge> {
        val boxes = progressRepository.masteryBoxes()
        // With three or more sounds chosen, the wrong pictures also come from the chosen sounds.
        val focusedWords = if (chosen.size >= 3) allWords.filter { it.firstLetter in chosen } else allWords

        fun make(sound: com.example.phonicsgarden.data.local.entity.Grapheme): FeedChallenge? =
            generator.generate(sound, modeGraphemes, focusedWords)
                ?: generator.generate(sound, modeGraphemes, allWords)

        val firsts = wanted.shuffled()
            .sortedBy { boxes[it.id] ?: 0 }
            .mapNotNull { sound -> make(sound)?.let { sound to it } }
            .distinctBy { it.second.prompt }
        if (firsts.isEmpty()) return emptyList()
        return List(ROUND_LENGTH) { i ->
            if (i < firsts.size) firsts[i].second
            else make(firsts[i % firsts.size].first) ?: firsts[i % firsts.size].second
        }
    }

    private fun showChallenge() {
        val challenge = challenges[index]
        answeredFirstTry = true
        questionsShown++
        _state.update {
            it.copy(
                challenge = challenge,
                questionNumber = questionsShown,
                total = if (endless) 0 else challenges.size,
                feedback = null,
                locked = false
            )
        }
        speak(challenge.prompt)
    }

    fun replayPrompt() {
        _state.value.challenge?.let { speak(it.prompt) }
    }

    fun onFed(word: String) {
        val current = _state.value
        val challenge = current.challenge ?: return
        if (current.locked) return

        val correct = challenge.isCorrect(word)
        viewModelScope.launch {
            progressRepository.recordAttempt(challenge.graphemeId, GAME_NAME, correct)

            if (correct) {
                playEffect(SoundEffect.CHOMP)
                _state.update {
                    it.copy(
                        feedback = Feedback.CORRECT,
                        locked = true,
                        correctCount = it.correctCount + if (answeredFirstTry) 1 else 0
                    )
                }
                speak(word) // the monster says the word it just ate
                delay(FEEDBACK_DELAY_MS)
                index++
                when {
                    index < challenges.size -> showChallenge()
                    endless -> {
                        // Endless play: a fresh round of pictures, never ending.
                        val fresh = buildChallenges()
                        if (fresh.isNotEmpty()) challenges = fresh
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
                _state.update { it.copy(feedback = Feedback.TRY_AGAIN) }
                speak(challenge.prompt)
            }
        }
    }

    private fun speak(text: String) {
        if (soundEnabled) speaker.speak(text)
    }

    private fun playEffect(effect: SoundEffect) {
        if (soundEnabled) effects.play(effect)
    }

    companion object {
        const val GAME_NAME = "feed_monster"
        const val ROUND_LENGTH = 10
        private const val FEEDBACK_DELAY_MS = 1200L
    }
}
