package com.example.phonicsgarden.ui.privacy

import com.example.phonicsgarden.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Adult screen reached from Settings (so it sits behind the Parent Gate). */
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    viewModel: PrivacyViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PrivacyContent(state = state, onDeleteConfirmed = viewModel::deleteAllProgress, onBack = onBack)
}

/** Stateless UI (state hoisting). Explains plainly what is kept, what leaves, and what is never done. */
@Composable
fun PrivacyContent(
    state: PrivacyState,
    onDeleteConfirmed: () -> Unit,
    onBack: () -> Unit
) {
    var confirmingDelete by remember { mutableStateOf(false) }
    var deleted by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.story_garden_back))
            }
        }
        Text(stringResource(R.string.privacy_what_we_store), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.privacy_phonics_garden_is_built_to_keep))

        InfoCard(
            title = stringResource(R.string.privacy_on_this_device_only),
            lines = listOf(
                stringResource(R.string.privacy_answers, state.answersStored),
                stringResource(R.string.privacy_sounds, state.soundsPractised),
                stringResource(R.string.privacy_settings),
                stringResource(R.string.privacy_words, state.downloadedWords),
                stringResource(R.string.privacy_minutes, state.playedTodayMinutes)
            )
        )

        InfoCard(
            title = stringResource(R.string.privacy_what_leaves_this_device),
            lines = listOf(
                stringResource(R.string.privacy_github),
                stringResource(R.string.privacy_datamuse),
                stringResource(R.string.privacy_voice)
            )
        )

        InfoCard(
            title = stringResource(R.string.privacy_what_we_never_do),
            lines = listOf(
                stringResource(R.string.privacy_never_accounts),
                stringResource(R.string.privacy_never_ads),
                stringResource(R.string.privacy_never_tracking),
                stringResource(R.string.privacy_never_sensors),
                stringResource(R.string.privacy_never_backups)
            )
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.privacy_you_are_in_control), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.privacy_you_can_erase_everything_the_app))
                Button(
                    onClick = { confirmingDelete = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.privacy_delete_all_progress))
                }
                if (deleted) Text(stringResource(R.string.privacy_progress_deleted), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.privacy_delete_all_progress_2)) },
            text = {
                Text(
                    stringResource(R.string.privacy_delete_explainer)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    deleted = true
                    onDeleteConfirmed()
                }) { Text(stringResource(R.string.privacy_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.parent_gate_cancel)) }
            }
        )
    }
}

@Composable
private fun InfoCard(title: String, lines: List<String>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
