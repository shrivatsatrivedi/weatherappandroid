package com.example.weatherapp

import com.example.weatherapp.data.remote.WeatherApi
import com.example.weatherapp.data.remote.dto.CityDto
import com.example.weatherapp.data.remote.dto.CurrentWeatherDto
import com.example.weatherapp.data.remote.dto.ForecastDto
import com.example.weatherapp.data.remote.dto.ForecastEntryDto
import com.example.weatherapp.data.remote.dto.MainDto
import com.example.weatherapp.data.remote.dto.SysDto
import com.example.weatherapp.data.remote.dto.WeatherDescriptionDto
import com.example.weatherapp.data.remote.dto.WindDto
import com.example.weatherapp.data.repository.WeatherRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the repository's DTO -> domain mapping, the hourly + daily forecast
 * derivation, and error handling, using a fake [WeatherApi] so no network is
 * involved.
 */
class WeatherRepositoryTest {

    private fun main(temp: Double, min: Double = temp, max: Double = temp) =
        MainDto(temp = temp, feelsLike = temp, tempMin = min, tempMax = max, humidity = 50, pressure = 1012)

    private fun condition(icon: String = "01d", desc: String = "clear sky") =
        WeatherDescriptionDto(main = "Clear", description = desc, icon = icon)

    private fun current(
        name: String = "London",
        temp: Double = 14.6,
        desc: String = "light rain",
        country: String? = "GB",
    ) = CurrentWeatherDto(
        cityName = name,
        timestamp = 1_700_000_000,
        timezoneOffset = 3600,
        visibility = 10_000,
        weather = listOf(condition(desc = desc)),
        main = main(temp = temp),
        wind = WindDto(speed = 3.5, deg = 90, gust = 6.0),
        sys = SysDto(country = country, sunrise = 1_699_950_000, sunset = 1_699_990_000),
    )

    private fun fakeApi(
        current: CurrentWeatherDto,
        forecast: ForecastDto,
    ) = object : WeatherApi {
        override suspend fun getCurrentWeather(city: String, apiKey: String, units: String) = current
        override suspend fun getForecast(city: String, apiKey: String, units: String) = forecast
    }

    @Test
    fun `current weather is mapped with insights and rounding`() = runTest {
        val repo = WeatherRepository(
            api = fakeApi(current(), ForecastDto(emptyList(), CityDto("London", "GB"))),
            apiKey = "test-key",
        )

        val data = repo.getWeather("London").getOrThrow()
        val c = data.current

        assertEquals("London", c.cityName)
        assertEquals("GB", c.country)
        assertEquals(15, c.temperature)        // 14.6 rounds to 15
        assertEquals("Light rain", c.description) // first char capitalised
        assertEquals(1012, c.pressure)
        assertEquals(10_000, c.visibilityMeters)
        assertEquals(90, c.windDeg)
        assertEquals(6.0, c.windGust!!, 0.001)
        assertEquals(3600, data.timezoneOffsetSeconds)
    }

    @Test
    fun `forecast collapses to one entry per day excluding today with min, max and pop`() = runTest {
        // "Today" is 2024-01-01; days 02 and 03 should survive.
        val entries = listOf(
            ForecastEntryDto(1, main(temp = 5.0, min = 3.0, max = 6.0), listOf(condition()), pop = 0.1, dateText = "2024-01-01 12:00:00"),
            ForecastEntryDto(2, main(temp = 8.0, min = 2.0, max = 10.0), listOf(condition()), pop = 0.2, dateText = "2024-01-02 09:00:00"),
            ForecastEntryDto(3, main(temp = 9.0, min = 4.0, max = 12.0), listOf(condition()), pop = 0.6, dateText = "2024-01-02 12:00:00"),
            ForecastEntryDto(4, main(temp = 7.0, min = 1.0, max = 11.0), listOf(condition()), pop = 0.0, dateText = "2024-01-03 12:00:00"),
        )
        val repo = WeatherRepository(
            api = fakeApi(current(), ForecastDto(entries, CityDto("London", "GB"))),
            apiKey = "test-key",
        )

        val days = repo.getWeather("London").getOrThrow().daily

        assertEquals(2, days.size)
        val secondJan = days.first()
        assertEquals(2, secondJan.minTemp)  // min across the day's entries
        assertEquals(12, secondJan.maxTemp) // max across the day's entries
        assertEquals(60, secondJan.precipitationChance) // max pop (0.6) -> 60%
    }

    @Test
    fun `hourly forecast takes the next slots and converts pop to percent`() = runTest {
        val entries = (0 until 10).map { i ->
            ForecastEntryDto(
                timestamp = i.toLong(),
                main = main(temp = i.toDouble()),
                weather = listOf(condition()),
                pop = 0.25,
                dateText = "2024-01-01 0$i:00:00",
            )
        }
        val repo = WeatherRepository(
            api = fakeApi(current(), ForecastDto(entries, CityDto("London", "GB"))),
            apiKey = "test-key",
        )

        val hourly = repo.getWeather("London").getOrThrow().hourly

        assertEquals(8, hourly.size) // capped at 8 slots (~24h)
        assertEquals(25, hourly.first().precipitationChance)
    }

    @Test
    fun `blank api key fails fast without calling the network`() = runTest {
        val repo = WeatherRepository(
            api = fakeApi(current(), ForecastDto(emptyList(), CityDto("X", null))),
            apiKey = "  ",
        )

        val result = repo.getWeather("London")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("API key") == true)
    }
}
