package com.example.phonicsgarden.ui.games.flashcards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonicsgarden.data.repository.ContentRepository
import com.example.phonicsgarden.engine.FlashcardWord
import com.example.phonicsgarden.engine.FlashcardWords
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Supplies the word list for the setup page, so the counts on each level include downloaded words. */
@HiltViewModel
class FlashcardSetupViewModel @Inject constructor(
    contentRepository: ContentRepository
) : ViewModel() {

    val words: StateFlow<List<FlashcardWord>> = contentRepository.observeFlashcardWords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FlashcardWords.all)
}
