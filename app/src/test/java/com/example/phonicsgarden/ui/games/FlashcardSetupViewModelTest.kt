package com.example.phonicsgarden.ui.games

import com.example.phonicsgarden.engine.FlashcardWords
import com.example.phonicsgarden.testutil.FakeContentRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import com.example.phonicsgarden.ui.games.flashcards.FlashcardSetupViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FlashcardSetupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun startsWithTheBuiltInWords() = runTest {
        val vm = FlashcardSetupViewModel(FakeContentRepository())

        assertEquals(FlashcardWords.all, vm.words.value)
    }

    @Test
    fun wordsFollowTheRepository_soDownloadedOnesAreCounted() = runTest {
        val content = FakeContentRepository()
        val vm = FlashcardSetupViewModel(content)
        vm.words.onEach { }.launchIn(backgroundScope) // keeps the shared flow active, like the screen does
        val extra = FlashcardWords.create("flap", listOf("f", "l", "a", "p"))

        content.wordsFlow.value = FlashcardWords.all + extra
        advanceUntilIdle()

        assertEquals(FlashcardWords.all.size + 1, vm.words.value.size)
    }
}
