package com.example.phonicsgarden.ui.soundpicker

import com.example.phonicsgarden.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.engine.SoundSelection

/** Connects the picker to its ViewModel. [onStart] receives the sounds and whether play is endless. */
@Composable
fun SoundPickerScreen(
    gameTitle: String,
    onStart: (letters: String, endless: Boolean) -> Unit,
    onBack: () -> Unit,
    /** Hides the Digraphs / Long vowels chips for games that only use plain letters. */
    lettersOnly: Boolean = false,
    viewModel: SoundPickerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SoundPickerContent(
        gameTitle = gameTitle,
        state = state,
        onToggleSound = viewModel::toggle,
        onToggleGroup = viewModel::toggleGroup,
        onSelectPreset = viewModel::selectPreset,
        onSelectMode = viewModel::selectMode,
        onSetEndless = viewModel::setEndless,
        onSelectAll = viewModel::selectAll,
        onClear = viewModel::clearAll,
        onStart = { onStart(state.startArgument, state.endless) },
        onBack = onBack,
        showModes = !lettersOnly
    )
}

/** Stateless picker UI (state hoisting) so it can be UI tested without a ViewModel. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundPickerContent(
    gameTitle: String,
    state: SoundPickerState,
    onToggleSound: (com.example.phonicsgarden.data.local.entity.Grapheme) -> Unit,
    onToggleGroup: (SoundSelection.Group) -> Unit,
    onSelectPreset: (SoundPreset) -> Unit,
    onSelectMode: (SoundSelection.Mode) -> Unit,
    onSetEndless: (Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
    showModes: Boolean = true
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.sound_picker_back)) }
            Text(
                gameTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                stringResource(R.string.sound_picker_choose_the_sounds_to_practise_tap),
                style = MaterialTheme.typography.bodyLarge
            )
            // Separate modes: plain letters, digraphs (sh, ch ...) and long vowels (ā, ē ...).
            if (showModes && state.modes.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.modes.forEach { mode ->
                        FilterChip(
                            selected = state.mode == mode,
                            onClick = { onSelectMode(mode) },
                            label = { Text(mode.title, fontSize = 16.sp) }
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSelectAll) { Text(stringResource(R.string.sound_picker_select_all)) }
                TextButton(onClick = onClear) { Text(stringResource(R.string.sound_picker_clear)) }
            }

            // Quick picks: the usual teaching order, for a grown-up who wants a gentle start.
            if (state.presets.size > 1) {
                Text(
                    stringResource(R.string.sound_picker_quick_picks),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.presets.forEach { preset ->
                        OutlinedButton(onClick = { onSelectPreset(preset) }) {
                            Text(stringResource(R.string.sound_picker_set, preset.phase, preset.letters.joinToString(" ")))
                        }
                    }
                }
            }

            state.groups.forEach { group ->
                val allOn = group.sounds.all { it.letter in state.selected }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        group.group.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    PickerChip(
                        label = stringResource(R.string.sound_picker_all),
                        selected = allOn,
                        onToggle = { onToggleGroup(group.group) },
                        small = true
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    group.sounds.forEach { sound ->
                        PickerChip(
                            label = sound.letter,
                            selected = sound.letter in state.selected,
                            onToggle = { onToggleSound(sound) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // How the game runs: a normal round, or endless play until the child chooses to stop.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !state.endless,
                onClick = { onSetEndless(false) },
                label = { Text(stringResource(R.string.sound_picker_round_of_10), fontSize = 16.sp) }
            )
            FilterChip(
                selected = state.endless,
                onClick = { onSetEndless(true) },
                label = { Text(stringResource(R.string.sound_picker_endless), fontSize = 16.sp) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onStart,
                enabled = state.canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
            ) {
                Text(stringResource(R.string.sound_picker_let_s_play), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                if (state.canStart) stringResource(R.string.sound_picker_chosen, state.selected.size, state.totalCount)
                else stringResource(R.string.sound_picker_pick_one),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

/**
 * A big, tappable toggle. Selection is shown by colour, a thicker border and a tick, so it does
 * not rely on colour alone, and it is exposed to TalkBack as a checkbox.
 */
@Composable
private fun PickerChip(
    label: String,
    selected: Boolean,
    onToggle: () -> Unit,
    small: Boolean = false
) {
    val shape = RoundedCornerShape(if (small) 14.dp else 18.dp)
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .then(if (small) Modifier.defaultMinSize(minWidth = 56.dp, minHeight = 48.dp) else Modifier.size(64.dp))
            .clip(shape)
            .background(if (selected) colors.primaryContainer else colors.surfaceVariant)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) colors.primary else colors.outline,
                shape = shape
            )
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = if (small) 12.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (small && selected) "✓ $label" else label,
            fontSize = if (small) 16.sp else 30.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
        )
    }
}
