package com.example.geolearn.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.geolearn.R
import com.example.geolearn.data.local.projection.OverallStats
import com.example.geolearn.data.local.projection.RegionAccuracy
import com.example.geolearn.ui.components.EmptyState
import com.example.geolearn.ui.theme.GeoLearnTheme
import kotlin.math.roundToInt

@Composable
fun StatisticsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatisticsScreenContent(uiState = uiState, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreenContent(
    uiState: StatisticsUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.statistics_title)) }) },
    ) { innerPadding ->
        if (!uiState.hasPlayed) {
            EmptyState(
                icon = Icons.Outlined.Insights,
                message = stringResource(R.string.statistics_empty),
                modifier = Modifier.padding(innerPadding),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HeadlineStats(
                    overall = uiState.overall,
                    masteredCount = uiState.masteredCount,
                )
            }

            if (uiState.byRegion.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.statistics_by_region),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(uiState.byRegion, key = { it.region }) { region ->
                    RegionAccuracyRow(region)
                }
            }
        }
    }
}

@Composable
private fun HeadlineStats(
    overall: OverallStats,
    masteredCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = stringResource(R.string.statistics_rounds_played),
                value = overall.total.toString(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.statistics_accuracy),
                value = "${(overall.accuracy * 100).roundToInt()}%",
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = stringResource(R.string.statistics_countries_mastered),
                value = masteredCount.toString(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.statistics_best_score),
                value = overall.bestScore.toString(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RegionAccuracyRow(
    region: RegionAccuracy,
    modifier: Modifier = Modifier,
) {
    val percent = (region.accuracy * 100).roundToInt()
    // Read as one sentence rather than as four disconnected fragments
    val spoken = "${region.region}: $percent percent, ${region.total} rounds"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = region.region, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
        }
        LinearProgressIndicator(
            progress = { region.accuracy },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.statistics_region_rounds, region.total),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "With history", showBackground = true)
@Composable
private fun StatisticsPreview() {
    GeoLearnTheme {
        StatisticsScreenContent(
            uiState = StatisticsUiState(
                overall = OverallStats(total = 24, correct = 18, bestScore = 100, totalScore = 1420),
                byRegion = listOf(
                    RegionAccuracy("Europe", total = 10, correct = 9),
                    RegionAccuracy("Africa", total = 8, correct = 5),
                    RegionAccuracy("Asia", total = 6, correct = 4),
                ),
                masteredCount = 15,
                isLoading = false,
            ),
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun StatisticsEmptyPreview() {
    GeoLearnTheme {
        StatisticsScreenContent(uiState = StatisticsUiState(isLoading = false))
    }
}
