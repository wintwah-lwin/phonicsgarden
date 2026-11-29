package com.example.phonicsgarden.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.example.phonicsgarden.ui.components.SkyBackground
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.ui.playtime.PlayLimitViewModel
import com.example.phonicsgarden.ui.playtime.PlayTimeViewModel
import kotlinx.coroutines.delay
import com.example.phonicsgarden.ui.privacy.PrivacyScreen
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.phonicsgarden.ui.parentgate.ParentGateDialog
import com.example.phonicsgarden.ui.games.bubble.BubblePopScreen
import com.example.phonicsgarden.ui.games.blend.BlendScreen
import com.example.phonicsgarden.ui.games.flashcards.FlashcardSetupScreen
import com.example.phonicsgarden.ui.games.flashcards.FlashcardsScreen
import com.example.phonicsgarden.ui.games.monster.FeedMonsterScreen
import com.example.phonicsgarden.ui.learn.LearnScreen
import com.example.phonicsgarden.ui.games.soundmatch.SoundMatchScreen
import com.example.phonicsgarden.ui.games.tracing.TracingScreen
import com.example.phonicsgarden.ui.landing.LandingScreen
import com.example.phonicsgarden.ui.roundcomplete.RoundCompleteScreen
import com.example.phonicsgarden.ui.settings.SettingsScreen
import com.example.phonicsgarden.ui.soundpicker.SoundPickerScreen
import com.example.phonicsgarden.ui.stats.StatsScreen
import com.example.phonicsgarden.ui.stories.StoryGardenScreen

private data class TopLevelItem(
    val label: String,
    val route: Any,
    val icon: ImageVector?,
    val selected: Boolean,
    /** Shown instead of [icon] when there is no suitable built-in icon. */
    val emoji: String? = null
)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    var isParentUnlocked by remember { mutableStateOf(false) }
    var pendingRoute by remember { mutableStateOf<Any?>(null) }

    // Count the time games are on screen (never while the app is in the background), for the
    // grown-up's daily play limit. Nothing about this is shown to the child.
    val playTimeViewModel: PlayTimeViewModel = hiltViewModel()
    val isGameScreen = destination?.hasRoute<BubblePop>() == true ||
        destination?.hasRoute<FeedMonster>() == true ||
        destination?.hasRoute<Tracing>() == true ||
        destination?.hasRoute<SoundItOut>() == true ||
        destination?.hasRoute<SoundMatch>() == true ||
        destination?.hasRoute<Flashcards>() == true ||
        destination?.hasRoute<Learn>() == true ||
        destination?.hasRoute<StoryGarden>() == true
    val gameShowing by rememberUpdatedState(isGameScreen)

    // Endless play has no natural end, so it must respect the grown-up's daily limit: the time
    // played is saved every 30 seconds, and when the limit is reached the game ends kindly.
    val limitViewModel: PlayLimitViewModel = hiltViewModel()
    val limitReached by limitViewModel.limitReached.collectAsStateWithLifecycle()
    val inEndlessGame = backStackEntry?.let { entry ->
        when {
            entry.destination.hasRoute<BubblePop>() -> entry.toRoute<BubblePop>().endless
            entry.destination.hasRoute<FeedMonster>() -> entry.toRoute<FeedMonster>().endless
            entry.destination.hasRoute<Tracing>() -> entry.toRoute<Tracing>().endless
            entry.destination.hasRoute<SoundItOut>() -> entry.toRoute<SoundItOut>().endless
            entry.destination.hasRoute<SoundMatch>() -> entry.toRoute<SoundMatch>().endless
            // The flashcards never end, so they follow the daily limit like Endless play.
            entry.destination.hasRoute<Flashcards>() -> true
            else -> false
        }
    } ?: false
    LaunchedEffect(inEndlessGame) {
        while (inEndlessGame) {
            delay(PlayTimeViewModel.CHECKPOINT_MS)
            playTimeViewModel.checkpoint()
        }
    }
    LaunchedEffect(inEndlessGame, limitReached) {
        if (inEndlessGame && limitReached) {
            // Score 0 of 0 means "no score to show": the screen just says it is time to rest.
            navController.navigate(RoundComplete(0, 0)) { popUpTo<Landing> { inclusive = false } }
        }
    }
    LaunchedEffect(isGameScreen) { playTimeViewModel.onGameVisible(isGameScreen) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { playTimeViewModel.onGameVisible(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { playTimeViewModel.onGameVisible(gameShowing) }

    val items = listOf(
        TopLevelItem("Garden", Landing, Icons.Default.Home, destination?.hasRoute<Landing>() == true),
        TopLevelItem("Learn", Learn, null, destination?.hasRoute<Learn>() == true, emoji = "📚"),
        TopLevelItem("Progress", Stats, Icons.Default.Star, destination?.hasRoute<Stats>() == true),
        TopLevelItem("Settings", Settings, Icons.Default.Settings, destination?.hasRoute<Settings>() == true)
    )
    // Re-lock the parent gate as soon as the adult leaves Progress/Settings, so a child who
    // picks the device up cannot walk straight back in.
    val onProtectedScreen = destination?.hasRoute<Stats>() == true ||
        destination?.hasRoute<Settings>() == true ||
        destination?.hasRoute<Privacy>() == true
    LaunchedEffect(onProtectedScreen) {
        if (!onProtectedScreen) isParentUnlocked = false
    }

    // Bottom bar only on top-level screens; games use the full screen.
    val showBottomBar = items.any { it.selected }

    fun navigateToRoute(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    pendingRoute?.let { targetRoute ->
        ParentGateDialog(
            onSuccess = {
                pendingRoute = null
                isParentUnlocked = true
                navigateToRoute(targetRoute)
            },
            onDismiss = {
                pendingRoute = null
            }
        )
    }

    // One sky-and-clouds background behind every screen; the Scaffold itself is see-through.
    SkyBackground {
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                    items.forEach { item ->
                        NavigationBarItem(
                            selected = item.selected,
                            onClick = {
                                val isProtected = item.route is Stats || item.route is Settings
                                if (isProtected && !isParentUnlocked) {
                                    pendingRoute = item.route
                                } else {
                                    navigateToRoute(item.route)
                                }
                            },
                            icon = {
                                if (item.icon != null) Icon(item.icon, contentDescription = null)
                                else Text(item.emoji.orEmpty(), fontSize = 22.sp)
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Landing,
            modifier = Modifier.padding(padding)
        ) {
            composable<Landing> {
                LandingScreen(
                    onBubblePop = { navController.navigate(SoundPicker(GameKind.BUBBLE_POP)) },
                    onFeedMonster = { navController.navigate(SoundPicker(GameKind.FEED_MONSTER)) },
                    onTracing = { navController.navigate(SoundPicker(GameKind.TRACING)) },
                    onSoundItOut = { navController.navigate(SoundPicker(GameKind.SOUND_IT_OUT)) },
                    onSoundMatch = { navController.navigate(SoundPicker(GameKind.SOUND_MATCH)) }
                )
            }
            composable<SoundPicker> { entry ->
                val game = entry.toRoute<SoundPicker>().game
                SoundPickerScreen(
                    gameTitle = when (game) {
                        GameKind.BUBBLE_POP -> "🫧 Bubble Pop"
                        GameKind.FEED_MONSTER -> "👾 Feed the Monster"
                        GameKind.TRACING -> "✏️ Tracing Garden"
                        GameKind.SOUND_IT_OUT -> "🔊 Sound It Out"
                        GameKind.SOUND_MATCH -> "🐦 Sound Match"
                    },
                    // Blending uses plain letters only; digraphs and long vowels come later.
                    lettersOnly = game == GameKind.SOUND_IT_OUT,
                    onBack = { navController.popBackStack() },
                    onStart = { letters, endless ->
                        val target: Any = when (game) {
                            GameKind.BUBBLE_POP -> BubblePop(letters, endless)
                            GameKind.FEED_MONSTER -> FeedMonster(letters, endless)
                            GameKind.TRACING -> Tracing(letters, endless)
                            GameKind.SOUND_IT_OUT -> SoundItOut(letters, endless)
                            GameKind.SOUND_MATCH -> SoundMatch(letters, endless)
                        }
                        // The picker is replaced by the game, so Back from a game returns to the garden.
                        navController.navigate(target) { popUpTo<SoundPicker> { inclusive = true } }
                    }
                )
            }
            composable<StoryGarden> {
                StoryGardenScreen(onBack = { navController.popBackStack() })
            }
            composable<BubblePop> {
                BubblePopScreen(
                    onExit = { navController.popBackStack<Landing>(inclusive = false) },
                    onFinished = { correct, total ->
                        navController.navigate(RoundComplete(correct, total)) {
                            popUpTo<BubblePop> { inclusive = true }
                        }
                    }
                )
            }
            composable<FeedMonster> {
                FeedMonsterScreen(
                    onExit = { navController.popBackStack<Landing>(inclusive = false) },
                    onFinished = { correct, total ->
                        navController.navigate(RoundComplete(correct, total)) {
                            popUpTo<FeedMonster> { inclusive = true }
                        }
                    }
                )
            }
            composable<Tracing> {
                TracingScreen(
                    onExit = { navController.popBackStack<Landing>(inclusive = false) },
                    onFinished = { correct, total ->
                        navController.navigate(RoundComplete(correct, total)) {
                            popUpTo<Tracing> { inclusive = true }
                        }
                    }
                )
            }
            composable<Learn> {
                LearnScreen(
                    onFlashcards = { navController.navigate(FlashcardSetup) },
                    onStories = { navController.navigate(StoryGarden) }
                )
            }
            composable<FlashcardSetup> {
                FlashcardSetupScreen(
                    onBack = { navController.popBackStack() },
                    onStart = { levels ->
                        navController.navigate(Flashcards(levels)) { popUpTo<FlashcardSetup> { inclusive = true } }
                    }
                )
            }
            composable<Flashcards> {
                FlashcardsScreen(onExit = { navController.popBackStack<Learn>(inclusive = false) })
            }
            composable<SoundMatch> {
                SoundMatchScreen(
                    onExit = { navController.popBackStack<Landing>(inclusive = false) },
                    onFinished = { correct, total ->
                        navController.navigate(RoundComplete(correct, total)) {
                            popUpTo<SoundMatch> { inclusive = true }
                        }
                    }
                )
            }
            composable<SoundItOut> {
                BlendScreen(
                    onExit = { navController.popBackStack<Landing>(inclusive = false) },
                    onFinished = { correct, total ->
                        navController.navigate(RoundComplete(correct, total)) {
                            popUpTo<SoundItOut> { inclusive = true }
                        }
                    }
                )
            }
            composable<RoundComplete> { entry ->
                val args = entry.toRoute<RoundComplete>()
                RoundCompleteScreen(
                    correct = args.correct,
                    total = args.total,
                    onDone = { navController.popBackStack<Landing>(inclusive = false) }
                )
            }
            composable<Stats> {
                StatsScreen(onLock = {
                    isParentUnlocked = false
                    navController.popBackStack<Landing>(inclusive = false)
                })
            }
            composable<Settings> {
                SettingsScreen(
                    onLock = {
                        isParentUnlocked = false
                        navController.popBackStack<Landing>(inclusive = false)
                    },
                    onOpenPrivacy = { navController.navigate(Privacy) }
                )
            }
            composable<Privacy> {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }
        }
    }
    }
}
