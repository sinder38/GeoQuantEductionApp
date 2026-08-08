package com.example.geolearn.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.geolearn.BuildConfig
import com.example.geolearn.R
import com.example.geolearn.domain.model.Difficulty
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.model.ThemeMode
import com.example.geolearn.domain.model.UserPreferences
import com.example.geolearn.ui.components.userMessage
import com.example.geolearn.ui.theme.GeoLearnTheme
import java.text.DateFormat
import java.util.Date

/** Everything the settings screen can change, bundled so previews can pass nothing */
data class SettingsActions(
    val onRefreshCountries: () -> Unit = {},
    val onDifficultyChange: (Difficulty) -> Unit = {},
    val onMeasurementChange: (MeasurementSystem) -> Unit = {},
    val onThemeChange: (ThemeMode) -> Unit = {},
    val onDynamicColorChange: (Boolean) -> Unit = {},
    val onResetProgress: () -> Unit = {},
)

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreenContent(
        uiState = uiState,
        actions = SettingsActions(
            onRefreshCountries = viewModel::refreshCountries,
            onDifficultyChange = viewModel::setDifficulty,
            onMeasurementChange = viewModel::setMeasurementSystem,
            onThemeChange = viewModel::setThemeMode,
            onDynamicColorChange = viewModel::setDynamicColor,
            onResetProgress = viewModel::resetProgress,
        ),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    actions: SettingsActions = SettingsActions(),
    modifier: Modifier = Modifier,
) {
    var confirmingReset by remember { mutableStateOf(false) }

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
            SettingsSection(title = stringResource(R.string.settings_section_gameplay)) {
                SettingLabel(
                    title = stringResource(R.string.settings_difficulty),
                    description = stringResource(R.string.settings_difficulty_description),
                )
                ChoiceRow(
                    options = Difficulty.entries,
                    selected = uiState.preferences.difficulty,
                    onSelect = actions.onDifficultyChange,
                ) { stringResource(it.labelRes) }

                SettingLabel(
                    title = stringResource(R.string.settings_units),
                    description = stringResource(R.string.settings_units_description),
                )
                ChoiceRow(
                    options = MeasurementSystem.entries,
                    selected = uiState.preferences.measurementSystem,
                    onSelect = actions.onMeasurementChange,
                ) { stringResource(it.labelRes) }
            }

            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                SettingLabel(title = stringResource(R.string.settings_theme))
                ChoiceRow(
                    options = ThemeMode.entries,
                    selected = uiState.preferences.themeMode,
                    onSelect = actions.onThemeChange,
                ) { stringResource(it.labelRes) }

                // Wallpaper colours are a platform feature that only exists from Android 12
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingLabel(
                            title = stringResource(R.string.settings_dynamic_color),
                            description = stringResource(
                                R.string.settings_dynamic_color_description,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = uiState.preferences.dynamicColor,
                            onCheckedChange = actions.onDynamicColorChange,
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_data)) {
                Button(
                    onClick = actions.onRefreshCountries,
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

                HorizontalDivider()

                // No title above this one: the button already names the action
                Text(
                    text = stringResource(R.string.settings_reset_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { confirmingReset = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (uiState.progressWasReset) {
                    Text(
                        text = stringResource(R.string.settings_reset_done),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.settings_countries_cached,
                        uiState.countryCount,
                    ),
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

    if (confirmingReset) {
        ResetConfirmDialog(
            onConfirm = {
                confirmingReset = false
                actions.onResetProgress()
            },
            onDismiss = { confirmingReset = false },
        )
    }
}

@Composable
private fun ResetConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
        text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.settings_reset_confirm_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (T) -> String,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(label(option))
            }
        }
    }
}

@Composable
private fun SettingLabel(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun syncSubtitle(uiState: SettingsUiState): String = when (val status = uiState.syncStatus) {
    SyncStatus.Idle -> if (uiState.preferences.lastCountrySyncAt == 0L) {
        stringResource(R.string.settings_sync_never)
    } else {
        stringResource(
            R.string.settings_sync_last,
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(uiState.preferences.lastCountrySyncAt)),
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

private val Difficulty.labelRes: Int
    get() = when (this) {
        Difficulty.STANDARD -> R.string.settings_difficulty_standard
        Difficulty.EXPERT -> R.string.settings_difficulty_expert
    }

private val MeasurementSystem.labelRes: Int
    get() = when (this) {
        MeasurementSystem.METRIC -> R.string.settings_units_metric
        MeasurementSystem.IMPERIAL -> R.string.settings_units_imperial
    }

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    GeoLearnTheme {
        SettingsScreenContent(
            uiState = SettingsUiState(
                preferences = UserPreferences(lastCountrySyncAt = 1_770_000_000_000L),
                countryCount = 245,
            ),
        )
    }
}
