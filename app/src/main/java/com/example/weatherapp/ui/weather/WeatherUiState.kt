package com.example.weatherapp.ui.weather

import com.example.weatherapp.domain.model.WeatherData

/**
 * The exhaustive set of states the weather screen can be in. Modelling this as
 * a sealed interface means the UI must handle every case — the classic
 * loading / success / error trio that interviewers love to ask about.
 */
sealed interface WeatherUiState {

    /** Nothing searched yet — show a friendly prompt. */
    data object Idle : WeatherUiState

    /** A request is in flight — show a spinner. */
    data object Loading : WeatherUiState

    /** Data arrived — render it. */
    data class Success(val data: WeatherData) : WeatherUiState

    /** Something failed — show [message] and let the user retry. */
    data class Error(val message: String) : WeatherUiState
}
