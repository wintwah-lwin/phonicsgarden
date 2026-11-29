package com.example.phonicsgarden.ui.navigation

import androidx.compose.runtime.Composable
import com.example.phonicsgarden.ui.games.blend.BlendScreen
import com.example.phonicsgarden.ui.games.bubble.BubblePopScreen
import com.example.phonicsgarden.ui.games.flashcards.FlashcardSetupScreen
import com.example.phonicsgarden.ui.games.flashcards.FlashcardsScreen
import com.example.phonicsgarden.ui.games.monster.FeedMonsterScreen
import com.example.phonicsgarden.ui.games.soundmatch.SoundMatchScreen
import com.example.phonicsgarden.ui.games.tracing.TracingScreen
import com.example.phonicsgarden.ui.landing.LandingScreen
import com.example.phonicsgarden.ui.learn.LearnScreen
import com.example.phonicsgarden.ui.privacy.PrivacyScreen
import com.example.phonicsgarden.ui.roundcomplete.RoundCompleteScreen
import com.example.phonicsgarden.ui.settings.SettingsScreen
import com.example.phonicsgarden.ui.soundpicker.SoundPickerScreen
import com.example.phonicsgarden.ui.stats.StatsScreen
import com.example.phonicsgarden.ui.stories.StoryGardenScreen

/** The real screen for each route. Screens get plain callbacks from the [AppNavigator], never a NavController. */
@Composable
fun AppScreen(route: Any, nav: AppNavigator) {
    when (route) {
        is Landing -> LandingScreen(
            onBubblePop = { nav.openSoundPicker(GameKind.BUBBLE_POP) },
            onFeedMonster = { nav.openSoundPicker(GameKind.FEED_MONSTER) },
            onTracing = { nav.openSoundPicker(GameKind.TRACING) },
            onSoundItOut = { nav.openSoundPicker(GameKind.SOUND_IT_OUT) },
            onSoundMatch = { nav.openSoundPicker(GameKind.SOUND_MATCH) }
        )
        is SoundPicker -> SoundPickerScreen(
            gameTitle = when (route.game) {
                GameKind.BUBBLE_POP -> "🫧 Bubble Pop"
                GameKind.FEED_MONSTER -> "👾 Feed the Monster"
                GameKind.TRACING -> "✏️ Tracing Garden"
                GameKind.SOUND_IT_OUT -> "🔊 Sound It Out"
                GameKind.SOUND_MATCH -> "🐦 Sound Match"
            },
            // Blending uses plain letters only; digraphs and long vowels come later.
            lettersOnly = route.game == GameKind.SOUND_IT_OUT,
            onBack = { nav.back() },
            onStart = { letters, endless -> nav.startGame(route.game, letters, endless) }
        )
        is BubblePop -> BubblePopScreen(
            onExit = { nav.backToGarden() },
            onFinished = { correct, total -> nav.finishRound(GameKind.BUBBLE_POP, correct, total) }
        )
        is FeedMonster -> FeedMonsterScreen(
            onExit = { nav.backToGarden() },
            onFinished = { correct, total -> nav.finishRound(GameKind.FEED_MONSTER, correct, total) }
        )
        is Tracing -> TracingScreen(
            onExit = { nav.backToGarden() },
            onFinished = { correct, total -> nav.finishRound(GameKind.TRACING, correct, total) }
        )
        is SoundItOut -> BlendScreen(
            onExit = { nav.backToGarden() },
            onFinished = { correct, total -> nav.finishRound(GameKind.SOUND_IT_OUT, correct, total) }
        )
        is SoundMatch -> SoundMatchScreen(
            onExit = { nav.backToGarden() },
            onFinished = { correct, total -> nav.finishRound(GameKind.SOUND_MATCH, correct, total) }
        )
        is RoundComplete -> RoundCompleteScreen(
            correct = route.correct,
            total = route.total,
            onDone = { nav.backToGarden() }
        )
        is Learn -> LearnScreen(
            onFlashcards = { nav.openFlashcardSetup() },
            onStories = { nav.openStories() }
        )
        is FlashcardSetup -> FlashcardSetupScreen(
            onBack = { nav.back() },
            onStart = { levels -> nav.startFlashcards(levels) }
        )
        is Flashcards -> FlashcardsScreen(onExit = { nav.backToLearn() })
        is StoryGarden -> StoryGardenScreen(onBack = { nav.back() })
        is Stats -> StatsScreen(onLock = { nav.lockParent() })
        is Settings -> SettingsScreen(
            onLock = { nav.lockParent() },
            onOpenPrivacy = { nav.openPrivacy() }
        )
        is Privacy -> PrivacyScreen(onBack = { nav.back() })
    }
}
