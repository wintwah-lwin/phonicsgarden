package com.example.phonicsgarden.ui.settings

import com.example.phonicsgarden.R
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.engine.PlayLimit

/** Adult/Parent preferences screen protected by Parent Gate. */
@Composable
fun SettingsScreen(
    onLock: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val downloadedWords by viewModel.downloadedWords.collectAsStateWithLifecycle()
    val downloadedContent by viewModel.downloadedContent.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val playedToday by viewModel.playedTodayMinutes.collectAsStateWithLifecycle()
    SettingsContent(
        settings = settings,
        onSoundChanged = viewModel::setSoundEnabled,
        onReducedMotionChanged = viewModel::setReducedMotion,
        onDarkModeChanged = viewModel::setDarkModeEnabled,
        onLock = onLock,
        downloadedWords = downloadedWords,
        downloadedStories = downloadedContent.stories,
        downloadedFlashcards = downloadedContent.flashcards,
        syncStatus = syncStatus,
        onCheckForWords = viewModel::checkForNewWords,
        playedTodayMinutes = playedToday,
        onDailyLimitSelected = viewModel::setDailyLimitMinutes,
        onOpenPrivacy = onOpenPrivacy,
        onWordFamiliesChanged = viewModel::setWordFamiliesEnabled
    )
}

/** Stateless settings UI (state hoisting), so it can be UI tested without a ViewModel. */
@Composable
fun SettingsContent(
    settings: AppSettings,
    onSoundChanged: (Boolean) -> Unit,
    onReducedMotionChanged: (Boolean) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit = {},
    onLock: () -> Unit,
    downloadedWords: Int = 0,
    downloadedStories: Int = 0,
    downloadedFlashcards: Int = 0,
    syncStatus: SyncStatus = SyncStatus.Idle,
    onCheckForWords: () -> Unit = {},
    playedTodayMinutes: Int = 0,
    onDailyLimitSelected: (Int) -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onWordFamiliesChanged: (Boolean) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_settings), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onLock, shape = RoundedCornerShape(20.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.stats_lock_gate))
            }
        }

        LettersInfoCard()

        AppearanceCard(
            soundEnabled = settings.soundEnabled,
            onSoundChanged = onSoundChanged,
            darkModeEnabled = settings.darkModeEnabled,
            onDarkModeChanged = onDarkModeChanged
        )

        AccessibilitySectionCard(
            reducedMotion = settings.reducedMotion,
            onReducedMotionChanged = onReducedMotionChanged
        )

        DailyLimitCard(settings.dailyLimitMinutes, playedTodayMinutes, onDailyLimitSelected)

        OnlineContentCard(
            downloadedWords, downloadedStories, downloadedFlashcards, syncStatus, onCheckForWords,
            wordFamiliesEnabled = settings.wordFamiliesEnabled,
            onWordFamiliesChanged = onWordFamiliesChanged
        )

        OutlinedButton(
            onClick = onOpenPrivacy,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_privacy_what_we_store), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LettersInfoCard() {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_letters_and_sounds), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.settings_all_26_letters_are_always_available),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun AppearanceCard(
    soundEnabled: Boolean,
    onSoundChanged: (Boolean) -> Unit,
    darkModeEnabled: Boolean,
    onDarkModeChanged: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_sound_theme), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            SettingSwitch(stringResource(R.string.settings_sound_effects_voice), soundEnabled, onSoundChanged)

            SettingSwitch(
                label = stringResource(R.string.settings_dark_mode),
                checked = darkModeEnabled,
                onChange = onDarkModeChanged,
                description = stringResource(R.string.settings_switch_between_light_and_dark_garden)
            )
        }
    }
}

/** Accessibility settings section for motion, motor, and screen-reader customization. */
@Composable
private fun AccessibilitySectionCard(
    reducedMotion: Boolean,
    onReducedMotionChanged: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_accessibility), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            SettingSwitch(
                label = stringResource(R.string.settings_reduce_motion),
                checked = reducedMotion,
                onChange = onReducedMotionChanged,
                description = stringResource(R.string.settings_bubbles_hold_still_in_a_grid)
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                stringResource(R.string.settings_accessibility_notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * A kind limit, set by the grown-up. The child never sees a timer: when the limit is reached the
 * games rest until tomorrow, and a round is never cut off halfway.
 */
@Composable
private fun DailyLimitCard(limitMinutes: Int, playedTodayMinutes: Int, onSelected: (Int) -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_daily_play_time), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.settings_limit_explainer),
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayLimit.OPTIONS_MINUTES.forEach { minutes ->
                    FilterChip(
                        selected = limitMinutes == minutes,
                        onClick = { onSelected(minutes) },
                        label = { Text(if (minutes == 0) stringResource(R.string.settings_limit_off) else stringResource(R.string.settings_limit_minutes, minutes)) }
                    )
                }
            }
            Text(stringResource(R.string.settings_played_today, playedTodayMinutes), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

/** Lets a grown-up download new words, stories and flashcards. Only public lists are fetched; nothing is uploaded. */
@Composable
private fun OnlineContentCard(
    downloadedWords: Int,
    downloadedStories: Int,
    downloadedFlashcards: Int,
    status: SyncStatus,
    onCheck: () -> Unit,
    wordFamiliesEnabled: Boolean,
    onWordFamiliesChanged: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_online_content), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.settings_extra_words, downloadedWords), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.settings_extra_stories, downloadedStories), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.settings_extra_flashcards, downloadedFlashcards), style = MaterialTheme.typography.bodyMedium)
            Text(syncStatusMessage(status), style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = onCheck,
                enabled = status != SyncStatus.Checking,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(stringResource(R.string.settings_check_for_new_content))
            }
            SettingSwitch(
                label = stringResource(R.string.settings_word_families),
                checked = wordFamiliesEnabled,
                onChange = onWordFamiliesChanged,
                description = stringResource(R.string.settings_word_families_description)
            )
        }
    }
}

@Composable
private fun syncStatusMessage(status: SyncStatus): String = when (status) {
    SyncStatus.Idle -> stringResource(R.string.sync_idle)
    SyncStatus.Checking -> stringResource(R.string.sync_checking)
    is SyncStatus.Updated -> stringResource(R.string.sync_updated, status.added)
    SyncStatus.UpToDate -> stringResource(R.string.sync_up_to_date)
    SyncStatus.Offline -> stringResource(R.string.sync_offline)
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    description: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
