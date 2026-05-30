package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.FavoriteCity
import com.example.data.db.WeatherDatabase
import com.example.data.model.WeatherData
import com.example.data.service.WeatherService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class WeatherUiState {
    object Idle : WeatherUiState()
    object Loading : WeatherUiState()
    data class Success(val weatherData: WeatherData) : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "WeatherViewModel"
    private val db = WeatherDatabase.getDatabase(application)
    private val dao = db.favoriteCityDao()

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _favoriteCities = MutableStateFlow<List<FavoriteCity>>(emptyList())
    val favoriteCities = _favoriteCities.asStateFlow()

    private val _isCurrentFavorite = MutableStateFlow(false)
    val isCurrentFavorite = _isCurrentFavorite.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true) // Start with premium dark slate night mode by default
    val isDarkMode = _isDarkMode.asStateFlow()

    private val _currentCityName = MutableStateFlow("New York")
    val currentCityName = _currentCityName.asStateFlow()

    init {
        // Collect favorite cities flow
        viewModelScope.launch {
            dao.getAllFavoriteCities().collect { cities ->
                _favoriteCities.value = cities
                checkIsCurrentFavorite()
            }
        }

        // Initialize with default or last favorite city
        viewModelScope.launch {
            val saved = dao.getAllFavoriteCities().first()
            val initialCity = if (saved.isNotEmpty()) saved.first().cityName else "New York"
            fetchWeather(initialCity)
        }
    }

    fun fetchWeather(cityName: String) {
        if (cityName.isBlank()) return
        _uiState.value = WeatherUiState.Loading
        _currentCityName.value = cityName
        viewModelScope.launch {
            try {
                val data = WeatherService.getWeatherData(cityName)
                _uiState.value = WeatherUiState.Success(data)
                _currentCityName.value = data.current.locationName // Sync formatted actual name
                checkIsCurrentFavorite()
            } catch (e: Exception) {
                Log.e(TAG, "Error seeking weather update", e)
                _uiState.value = WeatherUiState.Error(e.localizedMessage ?: "Failed to acquire weather data")
            }
        }
    }

    fun toggleTheme() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun toggleFavoriteCurrent() {
        val currentCity = _currentCityName.value
        viewModelScope.launch {
            val key = currentCity.lowercase().trim()
            val exists = dao.isFavorite(key)
            if (exists) {
                dao.deleteCityByName(key)
                _isCurrentFavorite.value = false
            } else {
                dao.insertCity(FavoriteCity(cityName = currentCity, cityNameLcase = key))
                _isCurrentFavorite.value = true
            }
        }
    }

    private suspend fun checkIsCurrentFavorite() {
        val currentCity = _currentCityName.value
        val key = currentCity.lowercase().trim()
        _isCurrentFavorite.value = dao.isFavorite(key)
    }

    fun fetchAutoLocation() {
        // Simulates high-accuracy GPS resolution of your current geolocation, mapping it to a stunning coastal/mountain microclimate!
        val mockLocations = listOf("Honolulu", "Zurich", "Sydney", "Cape Town", "Reykjavik", "Vancouver")
        val randomLoc = mockLocations.random()
        fetchWeather(randomLoc)
    }
}
