package com.example.phonicsgarden.ui.games.flashcards

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.engine.FlashcardWord
import com.example.phonicsgarden.engine.FlashcardWords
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

const val ARG_LEVELS = "levels"

data class FlashcardsState(
    val word: FlashcardWord? = null,
    /** 1 for the first card, counting up for as long as the child keeps going. */
    val cardNumber: Int = 0,
    val canGoBack: Boolean = false,
    /** The sound tile that is playing right now, or -1. */
    val activeUnit: Int = -1,
    /** True while the whole word is being said. */
    val wordPlaying: Boolean = false,
    val reducedMotion: Boolean = false
)

/**
 * Word flashcards: random words from the chosen levels, one after another with no end. Tapping a
 * tile says that sound, the play button says the whole word. Nothing is scored, so there is
 * nothing to get wrong.
 */
@HiltViewModel
class FlashcardsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val speaker: Speaker,
    savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val pool: List<FlashcardWord> =
        FlashcardWords.forLevels(FlashcardWords.decode(savedStateHandle.get<String>(ARG_LEVELS)))

    private val _state = MutableStateFlow(FlashcardsState())
    val state: StateFlow<FlashcardsState> = _state.asStateFlow()

    private val queue = ArrayDeque<FlashcardWord>()
    private val history = mutableListOf<FlashcardWord>()
    private var position = -1
    /** Cards that dropped out of the history, so the card counter keeps counting up. */
    private var scrolledOut = 0
    private var soundEnabled = true
    private var tileJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            soundEnabled = settings.soundEnabled
            _state.update { it.copy(reducedMotion = settings.reducedMotion) }
            next()
        }
    }

    /** A random word that was not the one just shown; the whole pool comes round before any repeat. */
    private fun drawWord(): FlashcardWord {
        if (queue.isEmpty()) {
            val fresh = pool.shuffled().toMutableList()
            val last = history.lastOrNull()
            if (fresh.size > 1 && fresh.first() == last) fresh.add(fresh.removeAt(0))
            queue.addAll(fresh)
        }
        return queue.removeFirst()
    }

    fun next() {
        position++
        if (position >= history.size) {
            history.add(drawWord())
            if (history.size > MAX_HISTORY) {
                history.removeAt(0)
                position--
                scrolledOut++
            }
        }
        showCurrent()
    }

    fun previous() {
        if (position <= 0) return
        position--
        showCurrent()
    }

    private fun showCurrent() {
        tileJob?.cancel()
        _state.update {
            it.copy(
                word = history[position],
                cardNumber = scrolledOut + position + 1,
                canGoBack = position > 0,
                activeUnit = -1,
                wordPlaying = false
            )
        }
    }

    /** Says the sound on one tile. */
    fun onTapSound(index: Int) {
        val unit = _state.value.word?.units?.getOrNull(index) ?: return
        if (soundEnabled) speaker.speak(unit.spoken)
        tileJob?.cancel()
        _state.update { it.copy(activeUnit = index, wordPlaying = false) }
        tileJob = viewModelScope.launch {
            delay(TILE_MS)
            _state.update { if (it.activeUnit == index) it.copy(activeUnit = -1) else it }
        }
    }

    /** Says the whole word. */
    fun playWord() {
        val word = _state.value.word ?: return
        if (soundEnabled) speaker.speak(word.text)
        tileJob?.cancel()
        _state.update { it.copy(activeUnit = -1, wordPlaying = true) }
        tileJob = viewModelScope.launch {
            delay(WORD_MS)
            _state.update { it.copy(wordPlaying = false) }
        }
    }

    override fun onCleared() {
        speaker.stop()
        super.onCleared()
    }

    companion object {
        private const val TILE_MS = 700L
        private const val WORD_MS = 1200L
        private const val MAX_HISTORY = 50
    }
}
