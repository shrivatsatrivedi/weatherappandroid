package com.example.weatherapp.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Maps the JSON from OpenWeatherMap's "5 day / 3 hour forecast" endpoint
 * (https://api.openweathermap.org/data/2.5/forecast).
 *
 * The free tier returns ~40 entries at 3-hour intervals; the repository turns
 * those into an hourly strip (next 24h) and one summary per calendar day.
 */
data class ForecastDto(
    @SerializedName("list") val entries: List<ForecastEntryDto>,
    @SerializedName("city") val city: CityDto,
)

data class ForecastEntryDto(
    @SerializedName("dt") val timestamp: Long,
    @SerializedName("main") val main: MainDto,
    @SerializedName("weather") val weather: List<WeatherDescriptionDto>,
    @SerializedName("wind") val wind: WindDto = WindDto(0.0),
    /** Probability of precipitation, 0.0–1.0. */
    @SerializedName("pop") val pop: Double = 0.0,
    @SerializedName("dt_txt") val dateText: String,
)

data class CityDto(
    @SerializedName("name") val name: String,
    @SerializedName("country") val country: String?,
    @SerializedName("timezone") val timezone: Int = 0,
)
