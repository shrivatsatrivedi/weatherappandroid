package com.example.weatherapp.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Maps the JSON from OpenWeatherMap's "current weather" endpoint
 * (https://api.openweathermap.org/data/2.5/weather).
 *
 * Only the fields the app actually uses are declared — Gson simply ignores
 * the rest of the (large) response. New fields default to sensible values so
 * a partial response never crashes deserialization.
 */
data class CurrentWeatherDto(
    @SerializedName("name") val cityName: String,
    @SerializedName("dt") val timestamp: Long,
    @SerializedName("timezone") val timezoneOffset: Int = 0,
    @SerializedName("visibility") val visibility: Int = 0,
    @SerializedName("weather") val weather: List<WeatherDescriptionDto>,
    @SerializedName("main") val main: MainDto,
    @SerializedName("wind") val wind: WindDto,
    @SerializedName("clouds") val clouds: CloudsDto = CloudsDto(),
    @SerializedName("sys") val sys: SysDto,
)

data class WeatherDescriptionDto(
    @SerializedName("main") val main: String,
    @SerializedName("description") val description: String,
    @SerializedName("icon") val icon: String,
)

data class MainDto(
    @SerializedName("temp") val temp: Double,
    @SerializedName("feels_like") val feelsLike: Double,
    @SerializedName("temp_min") val tempMin: Double,
    @SerializedName("temp_max") val tempMax: Double,
    @SerializedName("humidity") val humidity: Int,
    @SerializedName("pressure") val pressure: Int,
)

data class WindDto(
    @SerializedName("speed") val speed: Double,
    @SerializedName("deg") val deg: Int = 0,
    @SerializedName("gust") val gust: Double? = null,
)

data class CloudsDto(
    @SerializedName("all") val all: Int = 0,
)

data class SysDto(
    @SerializedName("country") val country: String?,
    @SerializedName("sunrise") val sunrise: Long = 0,
    @SerializedName("sunset") val sunset: Long = 0,
)
