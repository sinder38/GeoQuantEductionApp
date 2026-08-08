package com.example.geolearn.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.geolearn.R
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.ui.theme.GeoLearnTheme
import com.example.geolearn.ui.theme.LocalGeoLearnColors

const val NAME_FIELD_TAG = "name_field"

@Composable
fun AccountScreen(
    modifier: Modifier = Modifier,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AccountScreenContent(
        uiState = uiState,
        onNameChange = viewModel::setDisplayName,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreenContent(
    uiState: AccountUiState,
    onNameChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.account_title)) }) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ProfileHeader(uiState, onNameChange = onNameChange) }
            item { ExplorationCard(uiState) }

            if (uiState.regions.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.account_map_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    Text(
                        text = stringResource(R.string.account_explored_map),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                item { StatusLegend() }
                items(uiState.regions, key = { it.region }) { region ->
                    RegionBlock(region)
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(
    uiState: AccountUiState,
    onNameChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft: String? by remember { mutableStateOf(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(48.dp),
            )
        }

        // A null draft means the name is being shown, not edited
        val editing = draft
        if (editing == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = uiState.displayName.ifBlank {
                        stringResource(R.string.account_explorer)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = { draft = uiState.displayName }) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.account_edit_name),
                    )
                }
            }
        } else {
            NameField(
                value = editing,
                onValueChange = { draft = it },
                onCommit = {
                    onNameChange(editing)
                    draft = null
                },
            )
        }
    }
}

@Composable
private fun NameField(
    value: String,
    onValueChange: (String) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(stringResource(R.string.account_name_label)) },
        placeholder = { Text(stringResource(R.string.account_explorer)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onCommit() }),
        trailingIcon = {
            IconButton(onClick = onCommit) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = stringResource(R.string.action_save),
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag(NAME_FIELD_TAG),
    )
}

@Composable
private fun ExplorationCard(
    uiState: AccountUiState,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.account_explored_summary,
                    uiState.masteredCount,
                    uiState.totalCountries,
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            LinearProgressIndicator(
                progress = { uiState.explorationProgress },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(
                    R.string.account_total_score,
                    uiState.overall.totalScore,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusLegend(modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExploreStatus.entries.forEach { status ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(status.color(), CircleShape),
                )
                Text(
                    text = stringResource(status.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegionBlock(
    region: ExploredRegion,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = region.region.ifBlank { stringResource(R.string.account_region_other) },
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    R.string.account_region_progress,
                    region.masteredCount,
                    region.total,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            region.entries.forEach { entry -> CountryChip(entry) }
        }
    }
}

@Composable
private fun CountryChip(
    entry: ExploredEntry,
    modifier: Modifier = Modifier,
) {
    val unseen = entry.status == ExploreStatus.UNSEEN
    val accent = entry.status.color()
    val spoken = "${entry.commonName}, ${stringResource(entry.status.labelRes)}"

    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (unseen) Color.Transparent else accent.copy(alpha = CHIP_FILL_ALPHA),
        border = BorderStroke(1.dp, accent),
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    ) {
        Text(
            text = "${entry.flagEmoji} ${entry.commonName}",
            style = MaterialTheme.typography.labelMedium,
            color = if (unseen) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun ExploreStatus.color(): Color = when (this) {
    ExploreStatus.MASTERED -> LocalGeoLearnColors.current.mastered
    ExploreStatus.SEEN -> LocalGeoLearnColors.current.seen
    ExploreStatus.UNSEEN -> MaterialTheme.colorScheme.outline
}

private val ExploreStatus.labelRes: Int
    get() = when (this) {
        ExploreStatus.MASTERED -> R.string.account_status_mastered
        ExploreStatus.SEEN -> R.string.account_status_seen
        ExploreStatus.UNSEEN -> R.string.account_status_unseen
    }

private const val CHIP_FILL_ALPHA = 0.14f

@Preview(showBackground = true)
@Composable
private fun AccountPreview() {
    GeoLearnTheme {
        AccountScreenContent(
            uiState = AccountUiState(
                displayName = "Sinder",
                overall = OverallStats(total = 24, correct = 18, bestScore = 100, totalScore = 1420),
                masteredCount = 2,
                regions = listOf(
                    ExploredRegion(
                        region = "Europe",
                        entries = listOf(
                            ExploredEntry("PT", "Portugal", "🇵🇹", ExploreStatus.MASTERED),
                            ExploredEntry("ES", "Spain", "🇪🇸", ExploreStatus.SEEN),
                            ExploredEntry("FR", "France", "🇫🇷", ExploreStatus.UNSEEN),
                        ),
                    ),
                    ExploredRegion(
                        region = "Asia",
                        entries = listOf(
                            ExploredEntry("IN", "India", "🇮🇳", ExploreStatus.MASTERED),
                            ExploredEntry("JP", "Japan", "🇯🇵", ExploreStatus.UNSEEN),
                        ),
                    ),
                ),
                isLoading = false,
            ),
        )
    }
}
