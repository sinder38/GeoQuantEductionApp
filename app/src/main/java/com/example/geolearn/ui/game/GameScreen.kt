package com.example.geolearn.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.geolearn.R
import com.example.geolearn.core.result.AppError
import com.example.geolearn.ui.AtlasState
import com.example.geolearn.ui.AtlasSyncViewModel
import com.example.geolearn.ui.components.ErrorState
import com.example.geolearn.ui.components.LoadingState
import com.example.geolearn.ui.theme.GeoLearnTheme

/** daily mystery country */
@Composable
fun GameScreen(
    modifier: Modifier = Modifier,
    atlasViewModel: AtlasSyncViewModel = hiltViewModel(),
) {
    val atlasState by atlasViewModel.state.collectAsStateWithLifecycle()

    GameScreenContent(
        atlasState = atlasState,
        onRetry = { atlasViewModel.sync(force = true) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreenContent(
    atlasState: AtlasState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.game_title)) }) },
    ) { innerPadding ->
        when (atlasState) {
            AtlasState.Idle,
            AtlasState.Syncing,
            -> LoadingState(
                message = stringResource(R.string.game_preparing_atlas),
                modifier = Modifier.padding(innerPadding),
            )

            is AtlasState.Failed -> ErrorState(
                error = atlasState.error,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding),
            )

            is AtlasState.Ready -> DailyChallengeCard(
                countryCount = atlasState.countryCount,
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(16.dp),
            )
        }
    }
}

@Composable
private fun DailyChallengeCard(
    countryCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.game_daily_heading),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.game_daily_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = { },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(stringResource(R.string.game_action_play_daily))
                }
            }
        }

        OutlinedButton(
            onClick = { },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.game_action_practice))
        }

        Text(
            text = stringResource(R.string.game_atlas_ready, countryCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Ready", showBackground = true)
@Composable
private fun GameScreenReadyPreview() {
    GeoLearnTheme {
        GameScreenContent(atlasState = AtlasState.Ready(245), onRetry = {})
    }
}

@Preview(name = "Syncing", showBackground = true)
@Composable
private fun GameScreenSyncingPreview() {
    GeoLearnTheme {
        GameScreenContent(atlasState = AtlasState.Syncing, onRetry = {})
    }
}

@Preview(name = "Missing key", showBackground = true)
@Composable
private fun GameScreenMissingKeyPreview() {
    GeoLearnTheme {
        GameScreenContent(
            atlasState = AtlasState.Failed(AppError.MissingApiKey),
            onRetry = {},
        )
    }
}
