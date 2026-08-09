package com.example.geolearn.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.geolearn.R
import com.example.geolearn.core.result.AppError
import com.example.geolearn.domain.game.Clue
import com.example.geolearn.domain.game.Hemisphere
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.game.RoundOutcome
import com.example.geolearn.domain.game.Scoring
import com.example.geolearn.domain.model.Capital
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.Currency
import com.example.geolearn.domain.model.CurrentWeather
import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.domain.model.WeatherCondition
import com.example.geolearn.ui.AtlasState
import com.example.geolearn.ui.AtlasSyncViewModel
import com.example.geolearn.ui.components.ErrorState
import com.example.geolearn.ui.components.LoadingState
import com.example.geolearn.ui.theme.GeoLearnTheme

/** Everything the screen can ask of the ViewModel, bundled so previews can pass nothing */
data class GameActions(
    val onRetryAtlas: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onSuggestionSelected: (Country) -> Unit = {},
    val onSubmitGuess: () -> Unit = {},
    val onRevealClue: () -> Unit = {},
    val onGiveUp: () -> Unit = {},
    val onPlayDaily: () -> Unit = {},
    val onPlayPractice: () -> Unit = {},
)

/** The daily mystery country */
@Composable
fun GameScreen(
    modifier: Modifier = Modifier,
    atlasViewModel: AtlasSyncViewModel = hiltViewModel(),
    gameViewModel: GameViewModel = hiltViewModel(),
) {
    val atlasState by atlasViewModel.state.collectAsStateWithLifecycle()
    val uiState by gameViewModel.state.collectAsStateWithLifecycle()

    GameScreenContent(
        atlasState = atlasState,
        uiState = uiState,
        actions = GameActions(
            onRetryAtlas = { atlasViewModel.sync(force = true) },
            onQueryChange = gameViewModel::onQueryChange,
            onSuggestionSelected = gameViewModel::onSuggestionSelected,
            onSubmitGuess = gameViewModel::submitGuess,
            onRevealClue = gameViewModel::revealNextClue,
            onGiveUp = gameViewModel::giveUp,
            onPlayDaily = gameViewModel::startDaily,
            onPlayPractice = gameViewModel::startPractice,
        ),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreenContent(
    atlasState: AtlasState,
    uiState: GameUiState,
    actions: GameActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.game_title)) }) },
    ) { innerPadding ->
        val bodyModifier = Modifier.padding(innerPadding)
        val round = uiState.round

        when {
            // A broken atlas outranks anything the game itself has to say: without countries
            // there is no round to report on.
            atlasState is AtlasState.Failed -> ErrorState(
                error = atlasState.error,
                onRetry = actions.onRetryAtlas,
                modifier = bodyModifier,
            )

            uiState.status is GameStatus.Failed -> ErrorState(
                error = uiState.status.error,
                onRetry = actions.onPlayDaily,
                modifier = bodyModifier,
            )

            round == null -> LoadingState(
                message = if (atlasState is AtlasState.Ready) {
                    stringResource(R.string.game_dealing_clues)
                } else {
                    stringResource(R.string.game_preparing_atlas)
                },
                modifier = bodyModifier,
            )

            else -> RoundBody(round, uiState, actions, bodyModifier)
        }
    }
}

@Composable
private fun RoundBody(
    round: Round,
    uiState: GameUiState,
    actions: GameActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") { RoundHeader(round) }

        items(round.displayedClues, key = { it.kind }) { clue ->
            ClueCard(clue, units = uiState.units)
        }

        if (round.isOver) {
            item(key = "result") { ResultCard(round, actions) }
        } else {
            item(key = "reveal") {
                if (round.hasHiddenClues) {
                    OutlinedButton(
                        onClick = actions.onRevealClue,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                R.string.game_action_reveal_clue,
                                Scoring.CLUE_PENALTY,
                            ),
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.game_no_more_clues),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "guess") {
                GuessInput(
                    query = uiState.query,
                    suggestions = uiState.suggestions,
                    notice = uiState.notice,
                    canGuess = uiState.canGuess,
                    onQueryChange = actions.onQueryChange,
                    onSuggestionSelected = actions.onSuggestionSelected,
                    onSubmit = actions.onSubmitGuess,
                )
            }

            if (uiState.ruledOut.isNotEmpty()) {
                item(key = "ruled_out") {
                    Text(
                        text = stringResource(R.string.game_ruled_out) + ": " +
                            uiState.ruledOut.joinToString { it.commonName },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            item(key = "give_up") {
                TextButton(onClick = actions.onGiveUp, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.game_action_give_up))
                }
            }
        }
    }
}

@Composable
private fun RoundHeader(round: Round) {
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
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(
                    if (round.mode == GameMode.DAILY) {
                        R.string.game_daily_heading
                    } else {
                        R.string.game_practice_heading
                    },
                ),
                style = MaterialTheme.typography.headlineSmall,
            )

            if (!round.isOver) {
                Text(
                    text = stringResource(R.string.game_worth_now, round.scoreOnNextGuess),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        R.string.game_clue_progress,
                        round.displayedClues.size,
                        round.clues.size,
                    ) + " · " + pluralStringResource(
                        R.plurals.game_guesses_left,
                        round.attemptsRemaining,
                        round.attemptsRemaining,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ResultCard(round: Round, actions: GameActions) {
    val solved = round.isSolved

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (solved) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
            contentColor = if (solved) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onErrorContainer
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(
                    when {
                        solved -> R.string.game_result_solved
                        round.attemptsRemaining == 0 -> R.string.game_result_out_of_guesses
                        else -> R.string.game_result_gave_up
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = round.target.flagPngUrl,
                    contentDescription = stringResource(
                        R.string.cd_flag_of,
                        round.target.commonName,
                    ),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(40.dp),
                )
                Text(
                    text = round.target.commonName,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            Text(text = round.target.officialName, style = MaterialTheme.typography.bodySmall)

            Text(
                text = stringResource(R.string.game_result_score, round.outcome.score),
                style = MaterialTheme.typography.titleMedium,
            )

            if (solved) {
                Text(
                    text = pluralStringResource(
                        R.plurals.game_clues_used,
                        round.cluesRevealed,
                        round.cluesRevealed,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (round.mode == GameMode.DAILY) {
                Text(
                    text = stringResource(R.string.game_result_daily_done),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = actions.onPlayPractice) {
                    Text(
                        stringResource(
                            if (round.mode == GameMode.PRACTICE) {
                                R.string.game_action_play_another
                            } else {
                                R.string.game_action_practice
                            },
                        ),
                    )
                }
                if (round.mode == GameMode.PRACTICE) {
                    OutlinedButton(onClick = actions.onPlayDaily) {
                        Text(stringResource(R.string.game_action_play_daily))
                    }
                }
            }
        }
    }
}

// --- Previews -------------------------------------------------------------------------------

private val previewCountry = Country(
    alpha2 = "PT",
    alpha3 = "PRT",
    commonName = "Portugal",
    officialName = "Portuguese Republic",
    alternateNames = listOf("Portuguesa"),
    capitals = listOf(Capital("Lisbon", 38.72, -9.13)),
    flagPngUrl = "",
    flagEmoji = "🇵🇹",
    region = "Europe",
    subregion = "Southern Europe",
    continent = "Europe",
    areaKm2 = 92_090.0,
    population = 10_305_564,
    landlocked = false,
    borders = listOf("ESP"),
    latitude = 39.5,
    longitude = -8.0,
    currencies = listOf(Currency("EUR", "Euro", "€")),
    languages = listOf("Portuguese"),
    timezones = listOf("UTC+00:00"),
    isUnMember = true,
    isIndependent = true,
)

private val previewWeather = CurrentWeather(
    temperatureC = 27.4,
    apparentTemperatureC = 29.1,
    humidityPercent = 48,
    precipitationMm = 0.0,
    windSpeedKmh = 14.2,
    condition = WeatherCondition.MAINLY_CLEAR,
    isDay = true,
    observedAtLocal = "2026-08-07T15:00",
    timezone = "Europe/Lisbon",
    dailyMinC = 18.0,
    dailyMaxC = 30.0,
)

private fun previewRound(
    cluesRevealed: Int = 1,
    attempts: Int = 0,
    outcome: RoundOutcome = RoundOutcome.InProgress,
) = Round(
    mode = GameMode.DAILY,
    epochDay = 20_673,
    target = previewCountry,
    clues = listOf(
        Clue.Weather(previewWeather),
        Clue.Geography("Europe", "Southern Europe", "Europe", Hemisphere.NORTHERN),
        Clue.Size(10_305_564, 92_090.0),
        Clue.Culture(listOf(Currency("EUR", "Euro", "€")), listOf("Portuguese")),
        Clue.Neighbours(listOf("Spain"), landlocked = false),
        Clue.CapitalCity("Lisbon"),
        Clue.Flag("🇵🇹", ""),
    ),
    cluesRevealed = cluesRevealed,
    attempts = attempts,
    outcome = outcome,
)

@Preview(name = "First clue", showBackground = true, heightDp = 900)
@Composable
private fun GameScreenFirstCluePreview() {
    GeoLearnTheme {
        GameScreenContent(
            atlasState = AtlasState.Ready(245),
            uiState = GameUiState(status = GameStatus.Playing, round = previewRound()),
            actions = GameActions(),
        )
    }
}

@Preview(name = "Solved", showBackground = true, heightDp = 900)
@Composable
private fun GameScreenSolvedPreview() {
    GeoLearnTheme {
        GameScreenContent(
            atlasState = AtlasState.Ready(245),
            uiState = GameUiState(
                status = GameStatus.Playing,
                round = previewRound(
                    cluesRevealed = 3,
                    attempts = 1,
                    outcome = RoundOutcome.Solved(74),
                ),
            ),
            actions = GameActions(),
        )
    }
}

@Preview(name = "Downloading", showBackground = true)
@Composable
private fun GameScreenSyncingPreview() {
    GeoLearnTheme {
        GameScreenContent(
            atlasState = AtlasState.Syncing,
            uiState = GameUiState(),
            actions = GameActions(),
        )
    }
}

@Preview(name = "Missing key", showBackground = true)
@Composable
private fun GameScreenMissingKeyPreview() {
    GeoLearnTheme {
        GameScreenContent(
            atlasState = AtlasState.Failed(AppError.MissingApiKey),
            uiState = GameUiState(),
            actions = GameActions(),
        )
    }
}
