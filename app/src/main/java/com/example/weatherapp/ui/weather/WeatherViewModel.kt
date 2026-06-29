package com.example.weatherapp.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.data.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Owns the screen's state and survives configuration changes (rotation). The UI
 * observes [uiState] and simply renders whatever state it's in; all the
 * orchestration — calling the repository, flipping to Loading, handling the
 * Result — lives here, not in the composables.
 */
class WeatherViewModel(
    private val repository: WeatherRepository = WeatherRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    fun search(rawCity: String) {
        val city = rawCity.trim()
        if (city.isEmpty()) {
            _uiState.value = WeatherUiState.Error("Please enter a city name.")
            return
        }

        _uiState.value = WeatherUiState.Loading
        viewModelScope.launch {
            val result = repository.getWeather(city)
            _uiState.value = result.fold(
                onSuccess = { WeatherUiState.Success(it) },
                onFailure = { WeatherUiState.Error(it.message ?: "Unknown error.") },
            )
        }
    }
}
