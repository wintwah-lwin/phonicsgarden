package com.example.phonicsgarden.ui.playtime

import com.example.phonicsgarden.engine.PlayStopwatch
import com.example.phonicsgarden.testutil.FakePlayTimeRepository
import com.example.phonicsgarden.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Endless games save their play time regularly, so the daily limit can still be noticed. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayTimeCheckpointTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private var now = 0L
    private val repository = FakePlayTimeRepository()
    private val viewModel by lazy { PlayTimeViewModel(repository, PlayStopwatch { now }) }

    @Test
    fun checkpoint_savesTimeSoFar_andKeepsCounting() = runTest {
        viewModel.onGameVisible(true)
        now += 30_000
        viewModel.checkpoint()
        now += 12_000
        viewModel.onGameVisible(false)

        assertEquals(listOf(30_000L, 12_000L), repository.added)
    }

    @Test
    fun checkpoint_doesNothingWhenNoGameIsOpen() = runTest {
        viewModel.checkpoint()

        assertTrue(repository.added.isEmpty())
    }

    @Test
    fun checkpointsNeverCountTheSameTimeTwice() = runTest {
        viewModel.onGameVisible(true)
        now += 30_000
        viewModel.checkpoint()
        viewModel.checkpoint()
        viewModel.onGameVisible(false)

        assertEquals(30_000L, repository.added.sum())
    }
}
