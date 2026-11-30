# Site Conditions — Android (Kotlin + Jetpack Compose + Retrofit)

Continuation of the **Site Tracker** project from Task 3. Field crews need to know if it is safe to climb a tower
at a telecom site today. The app loads **live weather for every site** from the public
[Open-Meteo API](https://open-meteo.com/) (free, no API key) and rates each site as *Safe*, *Caution* or *Unsafe*
for outdoor / tower work.

> Mobile Programming — Task 4: working with a REST API.

## Screenshots

| Sites list (LazyColumn) | Site forecast | 7-day forecast (LazyVerticalGrid) | Error state | Refresh failed |
|---|---|---|---|---|
| ![](docs/screenshots/1-conditions-list.png) | ![](docs/screenshots/2-site-forecast.png) | ![](docs/screenshots/3-forecast-grid.png) | ![](docs/screenshots/4-error-state.png) | ![](docs/screenshots/5-refresh-failed.png) |

## Features

- **Field conditions** — all sites with current temperature, weather, wind and gusts, the work-safety rating and the
  site status. Summary in the header (`7 safe · 0 caution · 0 unsafe · updated 19:18`), filter chips by rating,
  pull-to-refresh and a refresh button.
- **Site forecast** — current conditions (feels like, humidity, precipitation, elevation) and a 7-day forecast,
  with a safety rating for every day.
- **Loading / success / error** on both screens. Errors show a clear message and a **Retry** button.
  If a refresh fails while data is already on screen, the old data stays and a snackbar explains the error.

### Work-safety rules

| Rating | When |
|---|---|
| Unsafe | wind gusts ≥ 15 m/s, or thunderstorm |
| Caution | gusts ≥ 10 m/s, temperature ≤ −20 °C or ≥ 35 °C, snow, or freezing rain |
| Safe | everything else |

For daily forecasts the rule uses the day's maximum gusts and minimum temperature.

## API

`GET https://api.open-meteo.com/v1/forecast?latitude=..&longitude=..&current=..&daily=..&forecast_days=7&wind_speed_unit=ms&timezone=auto`

The Retrofit interface is `OpenMeteoApi` (`data/remote/OpenMeteoApi.kt`). The JSON is parsed with
**kotlinx.serialization** into these data classes (`data/remote/ForecastDtos.kt`):

| Data class | JSON |
|---|---|
| `ForecastResponse` | root: `latitude`, `longitude`, `timezone`, `elevation`, `current`, `daily` |
| `CurrentWeatherDto` | `current`: `temperature_2m`, `apparent_temperature`, `relative_humidity_2m`, `precipitation`, `weather_code`, `wind_speed_10m`, `wind_gusts_10m` |
| `DailyForecastDto` | `daily`: parallel arrays `time`, `weather_code`, `temperature_2m_max/min`, `precipitation_sum`, `wind_gusts_10m_max` |
| `ApiErrorDto` | error body of HTTP 400: `{"error": true, "reason": "..."}` |

`@SerialName` maps snake_case JSON names to Kotlin names, and `ignoreUnknownKeys` skips the fields the app does not use.
DTOs are converted to UI-friendly domain models (`SiteConditions`, `CurrentWeather`, `DailyForecast`, `WeatherKind`,
`WorkSafety`) in `data/Mappers.kt`, so the UI never depends on the JSON shape.

## Architecture (MVVM)

```
Compose screen ──calls──▶ ViewModel ──suspend──▶ ConditionsRepository ──suspend──▶ Retrofit OpenMeteoApi ──HTTP──▶ Open-Meteo
      ▲                       │
      └── StateFlow<UiState> ─┘
```

```
data/remote     Retrofit API, DTOs, NetworkModule (OkHttp timeouts, logging, JSON converter)
data            Domain models, mappers, SiteRepository, ConditionsRepository, error → message mapping
ui/viewmodel    UiState, ConditionsViewModel, SiteForecastViewModel, AppViewModelProvider
ui/screens      ConditionsScreen (LazyColumn), SiteForecastScreen (LazyVerticalGrid)
ui/components   SiteConditionCard, CurrentConditionsCard, DayForecastCard, LoadingState, ErrorState, ...
```

- **No Retrofit in the UI.** Composables only see `UiState` and call ViewModel methods (`load()`, `refresh()`,
  `onSafetyFilterChange()`). ViewModels only talk to `ConditionsRepository`. Only the repository uses `OpenMeteoApi`.
- **Dependencies** are created once in `AppContainer` (`SiteTrackerApplication`) and passed to ViewModels through
  `AppViewModelProvider.Factory`.

### Coroutines

- `OpenMeteoApi.getForecast` is a `suspend` function. Retrofit runs it without blocking the caller.
- `ConditionsRepository` switches to `Dispatchers.IO` with `withContext`.
- `loadAll()` requests **all sites in parallel**: `coroutineScope { sites.map { async { fetch(it) } }.awaitAll() }`.
  If one request fails, the others are cancelled and the error goes to the ViewModel.
- ViewModels start requests in `viewModelScope`, so they are cancelled when the screen is closed. A new load cancels
  the previous one (`loadJob?.cancel()`). `CancellationException` is re-thrown and never shown as an error.

### UI states

```kotlin
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T, val isRefreshing: Boolean = false) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
```

`Throwable.toUserMessage()` (`data/ErrorMessages.kt`) turns exceptions into readable messages:

| Exception | Message |
|---|---|
| `UnknownHostException` | No internet connection… |
| `SocketTimeoutException` | The weather server is taking too long to respond… |
| `HttpException` 400 | Server rejected the request (400): *reason from the API* |
| `HttpException` 429 / 5xx | Too many requests… / The weather service is unavailable (503)… |
| `SerializationException` | Received unexpected data from the server. |

## Tests

`./gradlew testDebugUnitTest` runs 9 JVM tests:

- `WorkSafetyTest` covers the safety rules and the WMO weather-code groups.
- `ConditionsRepositoryTest` runs the real Retrofit + kotlinx.serialization stack against **OkHttp MockWebServer**.
  It covers JSON parsing into domain models, the request URL, parallel loading of every site, the HTTP 400 reason,
  HTTP 503, and an unknown site.

## Run

Android Studio (Ladybug or newer), JDK 17+, emulator or device with API 26+ and internet access.
Open the project folder, wait for Gradle sync, press **Run ▶**.
To see the error state, turn on airplane mode and start the app, or press refresh.

## Tech stack

Kotlin 2.0, Jetpack Compose (BOM 2024.10, Material 3), Navigation Compose 2.8, Lifecycle ViewModel 2.8,
Retrofit 2.11, OkHttp 4.12, kotlinx.serialization 1.7, Kotlin coroutines 1.9.
