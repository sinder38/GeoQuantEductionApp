package com.example.geolearn.data.repository

import com.example.geolearn.core.di.IoDispatcher
import com.example.geolearn.core.result.AppError
import com.example.geolearn.core.result.AppResult
import com.example.geolearn.core.result.getOrNull
import com.example.geolearn.core.time.TimeProvider
import com.example.geolearn.data.local.dao.DailyChallengeDao
import com.example.geolearn.data.local.dao.GuessDao
import com.example.geolearn.data.local.entity.DailyChallengeEntity
import com.example.geolearn.data.local.entity.GuessEntity
import com.example.geolearn.data.local.preferences.UserPreferencesDataSource
import com.example.geolearn.domain.game.DailyCountryPicker
import com.example.geolearn.domain.game.Round
import com.example.geolearn.domain.game.RoundOutcome
import com.example.geolearn.domain.game.buildClues
import com.example.geolearn.domain.model.Country
import com.example.geolearn.domain.model.GameMode
import com.example.geolearn.domain.repository.CountryRepository
import com.example.geolearn.domain.repository.GameRepository
import com.example.geolearn.domain.repository.WeatherRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class GameRepositoryImpl @Inject constructor(
    private val countryRepository: CountryRepository,
    private val weatherRepository: WeatherRepository,
    private val dailyChallengeDao: DailyChallengeDao,
    private val guessDao: GuessDao,
    private val preferences: UserPreferencesDataSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val timeProvider: TimeProvider,
) : GameRepository {

    override suspend fun dailyRound(): AppResult<Round> = withContext(ioDispatcher) {
        val today = timeProvider.todayEpochDay()

        dailyChallengeDao.findForDay(today)?.let { return@withContext resume(it) }

        val candidates = playableCountries()
        if (candidates.isEmpty()) return@withContext AppResult.Failure(AppError.NoCachedData)

        val target = DailyCountryPicker.pickForDay(
            candidates = candidates,
            epochDay = today,
            recentlyUsed = dailyChallengeDao.recentTargets(RECENT_DAYS_AVOIDED).toSet(),
        ) ?: return@withContext AppResult.Failure(AppError.NoCachedData)

        val inserted = dailyChallengeDao.insertIfAbsent(
            DailyChallengeEntity(epochDay = today, targetAlpha2 = target.alpha2),
        )
        if (inserted == INSERT_IGNORED) {
            val committed = dailyChallengeDao.findForDay(today)
                ?: return@withContext AppResult.Failure(AppError.NoCachedData)
            return@withContext resume(committed)
        }

        AppResult.Success(buildRound(GameMode.DAILY, today, target))
    }

    override suspend fun practiceRound(exclude: Set<String>): AppResult<Round> =
        withContext(ioDispatcher) {
            val candidates = playableCountries()
            if (candidates.isEmpty()) return@withContext AppResult.Failure(AppError.NoCachedData)

            val target = DailyCountryPicker.pick(
                candidates = candidates,
                random = Random(timeProvider.nowMillis()),
                exclude = exclude,
            ) ?: return@withContext AppResult.Failure(AppError.NoCachedData)

            AppResult.Success(
                buildRound(GameMode.PRACTICE, timeProvider.todayEpochDay(), target),
            )
        }

    override suspend fun saveProgress(round: Round) {
        if (round.mode != GameMode.DAILY) return
        withContext(ioDispatcher) { dailyChallengeDao.update(round.toChallengeEntity()) }
    }

    override suspend fun recordResult(round: Round) = withContext(ioDispatcher) {
        if (!round.isOver) return@withContext

        // A daily challenge already marked complete has been recorded once
        if (round.mode == GameMode.DAILY &&
            dailyChallengeDao.findForDay(round.epochDay)?.completed == true
        ) {
            return@withContext
        }

        guessDao.insert(
            GuessEntity(
                targetAlpha2 = round.target.alpha2,
                guessedAlpha2 = if (round.isSolved) {
                    round.target.alpha2
                } else {
                    // Null reads as "gave up"
                    round.wrongGuesses.lastOrNull()
                },
                correct = round.isSolved,
                region = round.target.region,
                mode = round.mode,
                cluesRevealed = round.cluesRevealed,
                score = round.outcome.score,
                playedAt = timeProvider.nowMillis(),
            ),
        )

        if (round.mode == GameMode.DAILY) {
            dailyChallengeDao.update(round.toChallengeEntity())
        }
    }

    /** Rebuilds a round that Room already knows about, clues and live weather included */
    private suspend fun resume(stored: DailyChallengeEntity): AppResult<Round> {
        val target = countryRepository.getCountry(stored.targetAlpha2)
            ?: return AppResult.Failure(AppError.NoCachedData)

        return AppResult.Success(
            buildRound(
                mode = GameMode.DAILY,
                epochDay = stored.epochDay,
                target = target,
                cluesRevealed = stored.cluesRevealed,
                attempts = stored.attempts,
                wrongGuesses = stored.wrongGuesses,
                outcome = when {
                    !stored.completed -> RoundOutcome.InProgress
                    stored.solved -> RoundOutcome.Solved(stored.score)
                    else -> RoundOutcome.Revealed(stored.score)
                },
            ),
        )
    }

    private suspend fun buildRound(
        mode: GameMode,
        epochDay: Long,
        target: Country,
        cluesRevealed: Int = 1,
        attempts: Int = 0,
        wrongGuesses: List<String> = emptyList(),
        outcome: RoundOutcome = RoundOutcome.InProgress,
    ): Round {
        val weather = target.primaryCapital?.let { capital ->
            weatherRepository.currentWeather(capital.latitude, capital.longitude).getOrNull()
        }

        val neighbours = countryRepository.getCountriesByAlpha3(target.borders)
            .map { it.commonName }
            .sorted()

        return Round(
            mode = mode,
            epochDay = epochDay,
            target = target,
            clues = buildClues(target, weather, neighbours),
            cluesRevealed = cluesRevealed,
            attempts = attempts,
            wrongGuesses = wrongGuesses,
            outcome = outcome,
        )
    }

    private suspend fun playableCountries(): List<Country> =
        countryRepository.playableCountries(preferences.difficultyOnce().unMembersOnly)

    private fun Round.toChallengeEntity(): DailyChallengeEntity = DailyChallengeEntity(
        epochDay = epochDay,
        targetAlpha2 = target.alpha2,
        cluesRevealed = cluesRevealed,
        attempts = attempts,
        wrongGuesses = wrongGuesses,
        completed = isOver,
        solved = isSolved,
        score = outcome.score,
    )

    private companion object {
        /** How far back to look before repeating a daily country */
        const val RECENT_DAYS_AVOIDED = 60

        /** What Room's IGNORE conflict strategy returns when the row was already there */
        const val INSERT_IGNORED = -1L
    }
}
