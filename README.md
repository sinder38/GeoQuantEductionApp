# GeoLearn

A geography and culture trainer for Android. Each day GeoLearn picks one "mystery country" and
reveals it clue by clue — starting with its live current weather — and the player tries to name
it in as few clues and guesses as possible. A practice mode offers unlimited rounds against the
same clue engine, and progress (accuracy, streaks, and an explored world map) is tracked locally.

# Preview

![guessed](assets/guessed.png)
![profile](assets/profile.png)
![settings](assets/settings.png)
## Core features

| Feature | Where it lives |
|---|---|
| Daily mystery country, seeded per calendar day | `domain/game/DailyCountryPicker.kt` |
| Live weather as a clue (not static trivia) | `domain/repository/WeatherRepository.kt`, `ui/game/ClueCard.kt` |
| Seven-clue guessing round with scoring | `domain/game/Round.kt`, `domain/game/Scoring.kt` |
| Accent/typo-tolerant name matching | `domain/game/CountryIndex.kt` |
| Statistics: accuracy, best score, streaks | `ui/statistics/`, `data/repository/StatsRepositoryImpl.kt` |
| Explored world map (per-region mastery) | `ui/account/ExploredMap.kt` |
| Local profile (name, no backend/Firebase) | `ui/account/AccountViewModel.kt` |
| Settings: difficulty, units, theme, data reset | `ui/settings/` |

## Architecture

MVVM with a repository layer and constructor-injected dependencies (Hilt), following standard
package-by-layer separation:

```
domain/    Pure Kotlin: models, repository interfaces, and game rules (Round, Scoring,
           CountryIndex, DailyCountryPicker). No Android or Room imports — this layer is
           unit-tested without Robolectric.
data/      Repository implementations, Retrofit APIs, Room entities/DAOs, DataStore
           preferences. Maps network/database types to domain models.
ui/        One package per screen (game, statistics, account, settings) plus shared
           composables. Each screen is `Screen` (stateful, wires a ViewModel) +
           `ScreenContent` (stateless, drives from a UiState — this is what's under test).
core/      Cross-cutting: DI modules, AppResult/AppError, TimeProvider.
```

Navigation is four top-level destinations under a single `NavigationSuiteScaffold`
(`ui/GeoLearnApp.kt`), using type-safe `@Serializable` routes rather than string paths.

### Why a "domain" layer at all

The game rules (`Round`, `Scoring`, `CountryIndex`, `DailyCountryPicker`) never touch Android,
Room, or Retrofit. That's deliberate: they're plain functions and immutable data classes, so
`RoundTest`, `ScoringTest`, `CountryIndexTest` and friends run as fast JVM unit tests with no
Robolectric or emulator required — the rules of the game are the part most worth testing quickly
and often.

### The daily challenge

`DailyCountryPicker` seeds `kotlin.random.Random` with the epoch day, so everyone gets the same
country on the same calendar day without a server. The first device to draw it commits an
`INSERT OR IGNORE` row to Room; if two draws race, the loser re-reads and resumes the winner's
country rather than getting a second answer. See `GameRepositoryImpl.dailyRound()`.

### Clue list is fixed-length

A round's clue list is always 7 entries, in a fixed order, even when data is missing (a failed
weather lookup yields `Clue.Weather(null)` rather than a shorter list). `Round.cluesRevealed` is
an index into that list, so this is what makes a round resumable after the process dies — the
index stays valid no matter what the network did.

## Tech stack

- **UI:** Jetpack Compose, Material 3, Navigation Compose (type-safe routes)
- **DI:** Hilt
- **Persistence:** Room (country cache, play history, daily challenge) + DataStore (preferences)
- **Networking:** Retrofit + OkHttp + kotlinx.serialization
- **Async:** Kotlin coroutines / Flow
- **APIs:** [REST Countries v5](https://restcountries.com) (facts, flags, borders — needs a free
  API key) and [Open-Meteo](https://open-meteo.com) (live weather — no key required)
- **Testing:** JUnit4, Robolectric, Turbine, MockWebServer, Compose UI testing

## Building

The REST Countries key is read at build time from `local.properties`:

```properties
restcountries.apiKey=your-key-here
```

(or from the `RESTCOUNTRIES_API_KEY` environment variable — see the top of `app/build.gradle.kts`).
Open-Meteo needs no key. Then the usual:

```
./gradlew assembleDebug
```

## Testing

```
./gradlew testDebugUnitTest        # JVM: domain logic, repositories (Robolectric+Room), ViewModels, Compose screens
./gradlew connectedDebugAndroidTest # instrumented: full Hilt graph against the live APIs, navigation, data layer
```
