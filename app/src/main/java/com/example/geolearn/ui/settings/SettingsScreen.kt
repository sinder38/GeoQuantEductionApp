package com.example.geolearn.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.geolearn.BuildConfig
import com.example.geolearn.R
import com.example.geolearn.ui.components.userMessage
import com.example.geolearn.ui.theme.GeoLearnTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreenContent(
        uiState = uiState,
        onRefreshCountries = viewModel::refreshCountries,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onRefreshCountries: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSection(title = stringResource(R.string.settings_section_data)) {
                Button(
                    onClick = onRefreshCountries,
                    enabled = uiState.syncStatus !is SyncStatus.Running,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (uiState.syncStatus is SyncStatus.Running) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_sync_now),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                Text(
                    text = syncSubtitle(uiState),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.syncStatus is SyncStatus.Failed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.settings_data_sources),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun syncSubtitle(uiState: SettingsUiState): String = when (val status = uiState.syncStatus) {
    SyncStatus.Idle -> if (uiState.lastSyncedAtMillis == 0L) {
        stringResource(R.string.settings_sync_never)
    } else {
        stringResource(
            R.string.settings_sync_last,
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(uiState.lastSyncedAtMillis)),
        )
    }

    SyncStatus.Running -> stringResource(R.string.settings_syncing)
    is SyncStatus.Succeeded -> stringResource(R.string.settings_sync_done, status.countryCount)
    is SyncStatus.Failed -> status.error.userMessage()
}

@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider()
            content()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    GeoLearnTheme {
        SettingsScreenContent(
            uiState = SettingsUiState(
                lastSyncedAtMillis = 1_770_000_000_000L,
                syncStatus = SyncStatus.Idle,
            ),
            onRefreshCountries = {},
        )
    }
}
