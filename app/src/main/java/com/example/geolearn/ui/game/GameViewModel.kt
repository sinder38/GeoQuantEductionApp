package com.example.geolearn.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.domain.game.CountryIndex
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.MeasurementSystem
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.GameRepository
import com.example.geolearn.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface GameStatus {
    data object Idle : GameStatus
    data object Loading : GameStatus
    data object Playing : GameStatus
    data class Failed(val error: AppError) : GameStatus
}

/** Why a guess wasn't accepted, no penalty */
enum class GuessNotice {
    /** does not name a country */
    NO_MATCH,

    /** Already tried */
    ALREADY_GUESSED,
}

data class GameUiState(
    val status: GameStatus = GameStatus.Idle,
    val round: Round? = null,
    val query: String = "",
    val suggestions: List<Country> = emptyList(),
    val selection: Country? = null,
    val notice: GuessNotice? = null,
    /** The wrong guesses so far */
    val ruledOut: List<Country> = emptyList(),
    val units: MeasurementSystem = MeasurementSystem.METRIC,
) {
    val canGuess: Boolean
        get() = round?.isOver == false && (selection != null || query.isNotBlank())
}

@HiltViewModel
class GameViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    countryRepository: CountryRepository,
    preferences: PreferencesRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private var index = CountryIndex(emptyList())

    private val seenThisSession = mutableSetOf<String>()

    private var dailyStarted = false

    init {
        viewModelScope.launch {
            countryRepository.observeCountries().collect { countries ->
                index = CountryIndex(countries)
                if (countries.isNotEmpty() && !dailyStarted) {
                    dailyStarted = true
                    startDaily()
                }
            }
        }
        viewModelScope.launch {
            preferences.preferences.collect { stored ->
                _state.update { it.copy(units = stored.measurementSystem) }
            }
        }
    }

    fun startDaily() = load { gameRepository.dailyRound() }

    fun startPractice() = load { gameRepository.practiceRound(seenThisSession) }

    fun onQueryChange(query: String) {
        _state.update {
            it.copy(
                query = query,
                suggestions = index.suggestions(query),
                selection = null,
                notice = null,
            )
        }
    }

    fun onSuggestionSelected(country: Country) {
        _state.update {
            it.copy(
                query = country.commonName,
                suggestions = emptyList(),
                selection = country,
                notice = null,
            )
        }
    }

    fun submitGuess() {
        val current = _state.value
        val round = current.round ?: return
        if (round.isOver) return

        val guess = current.selection ?: index.resolve(current.query)
        if (guess == null) {
            _state.update { it.copy(notice = GuessNotice.NO_MATCH) }
            return
        }
        if (guess.alpha2 in round.wrongGuesses) {
            _state.update { it.copy(notice = GuessNotice.ALREADY_GUESSED) }
            return
        }

        advance(round.withGuess(guess))
    }

    fun revealNextClue() {
        val round = _state.value.round ?: return
        advance(round.revealNextClue())
    }

    fun giveUp() {
        val round = _state.value.round ?: return
        advance(round.givenUp())
    }

    fun dismissNotice() {
        _state.update { it.copy(notice = null) }
    }

    /** Applies a move*/
    private fun advance(round: Round) {
        if (round == _state.value.round) return

        _state.update { it.withRound(round) }

        viewModelScope.launch {
            if (round.isOver) {
                gameRepository.recordResult(round)
            } else {
                gameRepository.saveProgress(round)
            }
        }
    }

    private fun load(block: suspend () -> AppResult<Round>) {
        if (_state.value.status == GameStatus.Loading) return

        viewModelScope.launch {
            // A fresh state, but the unit choice is not part of the round
            _state.update { GameUiState(status = GameStatus.Loading, units = it.units) }

            _state.update { current ->
                when (val result = block()) {
                    is AppResult.Success -> {
                        seenThisSession += result.data.target.alpha2
                        current.withRound(result.data).copy(status = GameStatus.Playing)
                    }

                    is AppResult.Failure ->
                        current.copy(status = GameStatus.Failed(result.error), round = null)
                }
            }
        }
    }

    /** Installs a round and resets everything that belonged to the previous move */
    private fun GameUiState.withRound(round: Round) = copy(
        round = round,
        query = "",
        suggestions = emptyList(),
        selection = null,
        notice = null,
        ruledOut = round.wrongGuesses.mapNotNull(index::byAlpha2),
    )
}
