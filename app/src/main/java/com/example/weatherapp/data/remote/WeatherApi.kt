package com.example.weatherapp.data.remote

import com.example.weatherapp.data.remote.dto.CurrentWeatherDto
import com.example.weatherapp.data.remote.dto.ForecastDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit description of the two OpenWeatherMap endpoints we use.
 *
 * `units=metric` makes the API return Celsius and m/s; change to `imperial`
 * for Fahrenheit. The `suspend` keyword lets Retrofit run the call on a
 * background dispatcher and resume on the caller's coroutine.
 */
interface WeatherApi {

    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
    ): CurrentWeatherDto

    @GET("data/2.5/forecast")
    suspend fun getForecast(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
    ): ForecastDto

    companion object {
        const val BASE_URL = "https://api.openweathermap.org/"
    }
}
