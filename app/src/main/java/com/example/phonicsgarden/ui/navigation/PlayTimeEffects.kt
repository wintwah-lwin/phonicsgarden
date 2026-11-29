package com.example.phonicsgarden.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import com.example.phonicsgarden.ui.playtime.PlayLimitViewModel
import com.example.phonicsgarden.ui.playtime.PlayTimeViewModel
import kotlinx.coroutines.delay

/** True on the screens where the child is playing, so their time counts towards the daily limit. */
internal fun NavDestination?.isPlayScreen(): Boolean = this != null && (
    hasRoute<BubblePop>() || hasRoute<FeedMonster>() || hasRoute<Tracing>() ||
        hasRoute<SoundItOut>() || hasRoute<SoundMatch>() || hasRoute<Flashcards>() ||
        hasRoute<Learn>() || hasRoute<StoryGarden>()
    )

/** True where play has no natural end (Endless mode and the flashcards), so the limit must be watched. */
internal fun NavBackStackEntry?.isEndlessPlay(): Boolean {
    val entry = this ?: return false
    return when {
        entry.destination.hasRoute<BubblePop>() -> entry.toRoute<BubblePop>().endless
        entry.destination.hasRoute<FeedMonster>() -> entry.toRoute<FeedMonster>().endless
        entry.destination.hasRoute<Tracing>() -> entry.toRoute<Tracing>().endless
        entry.destination.hasRoute<SoundItOut>() -> entry.toRoute<SoundItOut>().endless
        entry.destination.hasRoute<SoundMatch>() -> entry.toRoute<SoundMatch>().endless
        entry.destination.hasRoute<Flashcards>() -> true
        else -> false
    }
}

/**
 * Counts the time games are on screen (never while the app is in the background) for the
 * grown-up's daily play limit, and ends endless play kindly when the limit is reached. Nothing
 * here is shown to the child.
 */
@Composable
fun PlayTimeEffects(current: NavBackStackEntry?, navigator: AppNavigator) {
    val playTimeViewModel: PlayTimeViewModel = hiltViewModel()
    val limitViewModel: PlayLimitViewModel = hiltViewModel()
    val limitReached by limitViewModel.limitReached.collectAsStateWithLifecycle()

    val playing = current?.destination.isPlayScreen()
    val playingNow by rememberUpdatedState(playing)
    val endless = current.isEndlessPlay()

    // Endless play has no natural end, so its time is saved every 30 seconds.
    LaunchedEffect(endless) {
        while (endless) {
            delay(PlayTimeViewModel.CHECKPOINT_MS)
            playTimeViewModel.checkpoint()
        }
    }
    LaunchedEffect(endless, limitReached) {
        if (endless && limitReached) navigator.restForToday()
    }
    LaunchedEffect(playing) { playTimeViewModel.onGameVisible(playing) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { playTimeViewModel.onGameVisible(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { playTimeViewModel.onGameVisible(playingNow) }
}
