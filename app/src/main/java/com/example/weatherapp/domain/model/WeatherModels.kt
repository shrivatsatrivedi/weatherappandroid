package com.example.weatherapp.domain.model

/**
 * UI-facing models. These are deliberately separate from the network DTOs so
 * that a change in the API's JSON shape only ripples through the repository's
 * mapping code — not the ViewModel or Compose UI.
 */

/** Everything the screen needs for one city, in one bundle. */
data class WeatherData(
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
    /** City's offset from UTC in seconds, used to render times in local wall-clock. */
    val timezoneOffsetSeconds: Int,
)

data class CurrentWeather(
    val cityName: String,
    val country: String,
    val timestamp: Long,
    val temperature: Int,
    val feelsLike: Int,
    val tempMin: Int,
    val tempMax: Int,
    val description: String,
    val iconCode: String,
    val humidity: Int,
    val pressure: Int,
    val windSpeed: Double,
    val windDeg: Int,
    val windGust: Double?,
    val cloudiness: Int,
    val visibilityMeters: Int,
    val sunrise: Long,
    val sunset: Long,
) {
    /** Full URL to OpenWeatherMap's icon bitmap (loaded with Coil). */
    val iconUrl: String get() = "https://openweathermap.org/img/wn/${iconCode}@4x.png"
    val visibilityKm: Double get() = visibilityMeters / 1000.0
    /** OpenWeatherMap icon codes end in 'd' (day) or 'n' (night). */
    val isDay: Boolean get() = iconCode.endsWith("d")
}

data class HourlyForecast(
    val epochSeconds: Long,
    val temperature: Int,
    val iconCode: String,
    /** Probability of precipitation as a percentage, 0–100. */
    val precipitationChance: Int,
) {
    val iconUrl: String get() = "https://openweathermap.org/img/wn/${iconCode}@2x.png"
}

data class DailyForecast(
    /** Epoch seconds for the day, used for date formatting in the UI. */
    val epochSeconds: Long,
    val minTemp: Int,
    val maxTemp: Int,
    val description: String,
    val iconCode: String,
    /** Probability of precipitation as a percentage, 0–100. */
    val precipitationChance: Int,
) {
    val iconUrl: String get() = "https://openweathermap.org/img/wn/${iconCode}@2x.png"
}
