package com.example.weatherapp.data.repository

import com.example.weatherapp.BuildConfig
import com.example.weatherapp.data.remote.NetworkModule
import com.example.weatherapp.data.remote.WeatherApi
import com.example.weatherapp.data.remote.dto.CurrentWeatherDto
import com.example.weatherapp.data.remote.dto.ForecastDto
import com.example.weatherapp.domain.model.CurrentWeather
import com.example.weatherapp.domain.model.DailyForecast
import com.example.weatherapp.domain.model.HourlyForecast
import com.example.weatherapp.domain.model.WeatherData
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async
import retrofit2.HttpException
import java.io.IOException
import kotlin.math.roundToInt

/**
 * The single source of truth for weather data. It hides Retrofit, the API key,
 * JSON shapes, and error translation from the rest of the app — the ViewModel
 * only ever sees clean [WeatherData] or a friendly error message.
 */
class WeatherRepository(
    private val api: WeatherApi = NetworkModule.weatherApi,
    private val apiKey: String = BuildConfig.OPENWEATHER_API_KEY,
) {

    /**
     * Fetches current conditions and the 5-day forecast for [city] in parallel.
     * Returns a [Result] so the caller can branch on success/failure without
     * try/catch; failures carry a message that is safe to show to the user.
     */
    suspend fun getWeather(city: String): Result<WeatherData> {
        if (apiKey.isBlank()) {
            return Result.failure(
                WeatherException(
                    "No API key configured. Add OPENWEATHER_API_KEY to local.properties."
                )
            )
        }

        return try {
            coroutineScope {
                val currentDeferred = async {
                    api.getCurrentWeather(city = city.trim(), apiKey = apiKey)
                }
                val forecastDeferred = async {
                    api.getForecast(city = city.trim(), apiKey = apiKey)
                }
                val current = currentDeferred.await()
                val forecast = forecastDeferred.await()

                Result.success(
                    WeatherData(
                        current = current.toCurrentWeather(),
                        hourly = forecast.toHourlyForecasts(),
                        daily = forecast.toDailyForecasts(),
                        timezoneOffsetSeconds = current.timezoneOffset,
                    )
                )
            }
        } catch (e: HttpException) {
            Result.failure(WeatherException(e.toUserMessage(), e))
        } catch (e: IOException) {
            Result.failure(
                WeatherException("Network error. Check your connection and try again.", e)
            )
        } catch (e: Exception) {
            Result.failure(WeatherException("Something went wrong. Please try again.", e))
        }
    }

    private fun HttpException.toUserMessage(): String = when (code()) {
        401 -> "Invalid API key. Double-check OPENWEATHER_API_KEY."
        404 -> "City not found. Check the spelling and try again."
        429 -> "Too many requests. Please wait a moment and retry."
        else -> "Server error (${code()}). Please try again later."
    }

    // ---- DTO -> domain mapping ------------------------------------------------

    private fun CurrentWeatherDto.toCurrentWeather(): CurrentWeather {
        val condition = weather.firstOrNull()
        return CurrentWeather(
            cityName = cityName,
            country = sys.country.orEmpty(),
            timestamp = timestamp,
            temperature = main.temp.roundToInt(),
            feelsLike = main.feelsLike.roundToInt(),
            tempMin = main.tempMin.roundToInt(),
            tempMax = main.tempMax.roundToInt(),
            description = condition?.description.orEmpty().replaceFirstChar { it.uppercase() },
            iconCode = condition?.icon.orEmpty(),
            humidity = main.humidity,
            pressure = main.pressure,
            windSpeed = wind.speed,
            windDeg = wind.deg,
            windGust = wind.gust,
            cloudiness = clouds.all,
            visibilityMeters = visibility,
            sunrise = sys.sunrise,
            sunset = sys.sunset,
        )
    }

    /** The next 8 three-hourly slots — roughly the next 24 hours. */
    private fun ForecastDto.toHourlyForecasts(): List<HourlyForecast> =
        entries.take(8).map { entry ->
            HourlyForecast(
                epochSeconds = entry.timestamp,
                temperature = entry.main.temp.roundToInt(),
                iconCode = entry.weather.firstOrNull()?.icon.orEmpty(),
                precipitationChance = (entry.pop * 100).roundToInt(),
            )
        }

    /**
     * Collapses the ~40 three-hourly entries into one summary per day:
     * min/max across the day, the highest rain chance, and the weather
     * condition from the entry closest to local noon (a sensible
     * "representative" snapshot). Today is dropped so the list shows
     * upcoming days.
     */
    private fun ForecastDto.toDailyForecasts(): List<DailyForecast> {
        val todayDate = entries.firstOrNull()?.dateText?.substringBefore(" ")

        return entries
            .groupBy { it.dateText.substringBefore(" ") } // group by "yyyy-MM-dd"
            .filterKeys { it != todayDate }
            .toSortedMap()
            .values
            .take(5)
            .map { dayEntries ->
                val representative = dayEntries.minByOrNull { entry ->
                    val hour = entry.dateText.substringAfter(" ").substringBefore(":").toIntOrNull() ?: 0
                    kotlin.math.abs(hour - 12)
                } ?: dayEntries.first()

                val condition = representative.weather.firstOrNull()
                DailyForecast(
                    epochSeconds = representative.timestamp,
                    minTemp = dayEntries.minOf { it.main.tempMin }.roundToInt(),
                    maxTemp = dayEntries.maxOf { it.main.tempMax }.roundToInt(),
                    description = condition?.description.orEmpty()
                        .replaceFirstChar { it.uppercase() },
                    iconCode = condition?.icon.orEmpty(),
                    precipitationChance = (dayEntries.maxOf { it.pop } * 100).roundToInt(),
                )
            }
    }
}

/** Error type whose message is always safe to display to the user. */
class WeatherException(
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
