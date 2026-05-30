package com.example.data.model

enum class WeatherCondition {
    SUNNY,
    CLOUDY,
    RAIN,
    THUNDERSTORM,
    SNOW,
    NIGHT,
    WINDY,
    FOGGY
}

data class CurrentWeather(
    val temp: Double,
    val feelsLike: Double,
    val condition: WeatherCondition,
    val conditionText: String,
    val humidity: Int,
    val windSpeed: Double, // km/h
    val uvIndex: Double,
    val visibility: Double, // km
    val pressure: Double, // hPa
    val locationName: String,
    val regionName: String,
    val countryName: String,
    val localTime: String,
    val aqi: Int, // Air Quality Index (1-5 or US AQI 0-500)
    val aqiText: String,
    val sunrise: String,
    val sunset: String,
    val alertHeader: String? = null,
    val alertBody: String? = null
)

data class HourlyForecast(
    val time: String, // "09:00", "10:00", etc.
    val temp: Double,
    val condition: WeatherCondition,
    val rainChance: Int // percentage
)

data class DailyForecast(
    val day: String, // "Monday", "Tuesday", etc.
    val tempMin: Double,
    val tempMax: Double,
    val condition: WeatherCondition,
    val conditionText: String,
    val rainChance: Int
)

data class WeatherData(
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>
)
