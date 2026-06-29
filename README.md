# WeatherApp

Enter a city, get its current weather plus a 5-day forecast from the live
[OpenWeatherMap](https://openweathermap.org/) API. Built with Kotlin and Jetpack
Compose to practice real networking, JSON parsing, and UI state handling.

## Features

- Search any city by name
- Current conditions: temperature, "feels like", description, humidity, wind
- 5-day forecast (min/max per day) collapsed from the 3-hourly API feed
- Explicit **loading / success / error** UI states with a retry button
- Weather icons loaded from the network with Coil

## Setup

1. Get a free API key at <https://home.openweathermap.org/api_keys>.
2. Add it to `local.properties` (already git-ignored — your key never gets
   committed):

   ```properties
   OPENWEATHER_API_KEY=your_key_here
   ```

3. Build and run from Android Studio, or:

   ```bash
   ./gradlew installDebug
   ```

> A brand-new OpenWeatherMap key can take a few hours to activate. Until then
> the API returns `401`, which the app surfaces as "Invalid API key".

## Architecture

The app follows the **repository pattern** with a one-way data flow:

```
WeatherScreen (Compose)
      │  observes StateFlow<WeatherUiState>
WeatherViewModel
      │  calls suspend fun, gets Result<WeatherData>
WeatherRepository
      │  maps DTOs -> domain models, translates errors
WeatherApi (Retrofit)  ──►  OpenWeatherMap
```

| Layer | Files | Responsibility |
|-------|-------|----------------|
| UI | `ui/weather/WeatherScreen.kt`, `WeatherUiState.kt` | Render state; no business logic |
| State | `ui/weather/WeatherViewModel.kt` | Hold state, survive rotation, call the repo |
| Data | `data/repository/WeatherRepository.kt` | Single source of truth; DTO→domain mapping, error handling |
| Network | `data/remote/WeatherApi.kt`, `NetworkModule.kt`, `dto/` | Retrofit interface, client, JSON models |
| Domain | `domain/model/WeatherModels.kt` | Clean models the UI consumes |

Key decisions:

- **DTOs are separate from domain models** so an API JSON change only touches the
  repository's mapping code.
- **Errors become friendly messages** in the repository (`401` → "Invalid API
  key", `404` → "City not found", `IOException` → "Network error").
- **`WeatherUiState`** is a sealed interface, so the UI is forced to handle every
  case.
- **Parallel requests**: current weather and forecast are fetched concurrently
  with `async`.

## Tech stack

Kotlin · Jetpack Compose · Retrofit · Gson · OkHttp · Coroutines ·
ViewModel + StateFlow · Coil

## Tests

```bash
./gradlew testDebugUnitTest
```

`WeatherRepositoryTest` injects a fake `WeatherApi` (no network) to verify the
DTO→domain mapping, the daily forecast aggregation, and the fail-fast on a
missing API key.
