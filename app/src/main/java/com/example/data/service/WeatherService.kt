package com.example.data.service

import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.Random
import java.util.concurrent.TimeUnit

object WeatherService {
    private const val TAG = "WeatherService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Fetch weather data for a given city.
     * Tries Gemini API first (if key is valid), otherwise falls back to highly realistic procedural local generation.
     */
    suspend fun getWeatherData(cityName: String): WeatherData = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val cleanKey = apiKey.trim()
        
        if (cleanKey.isNotEmpty() && cleanKey != "MY_GEMINI_API_KEY") {
            try {
                Log.d(TAG, "Attempting to fetch weather from Gemini API for: $cityName")
                return@withContext fetchFromGemini(cityName, cleanKey)
            } catch (e: Exception) {
                Log.e(TAG, "Gemini API call failed, falling back to local procedural data. Error: ${e.message}", e)
            }
        } else {
            Log.d(TAG, "No valid Gemini API key found. Using beautiful procedural weather model.")
        }

        // Return procedural generator fallback
        return@withContext generateLocalWeatherData(cityName)
    }

    private fun fetchFromGemini(cityName: String, apiKey: String): WeatherData {
        val systemInstruction = "You are a highly precise weather broadcasting API simulator. " +
                "Given a city name and country, synthesize extremely realistic, scientifically-plausible meteorological data. " +
                "You must respond ONLY with a raw JSON object string matching the requested structure. Do not output markdown, explanations, or quotes."

        val prompt = """
            Synthesize weather data for the city: "$cityName".
            Provide hourly forecast for the next 24 hours (interval of 2 hours, i.e., 12 entries total) and daily forecast for the next 7 days (starting with tomorrow).
            
            Return a single JSON object with EXACTLY the following structure (no outer formatting comments, just pure JSON):
            {
              "current": {
                "temp": 24.5,
                "feelsLike": 25.2,
                "condition": "SUNNY",
                "conditionText": "Clear and Sunny",
                "humidity": 62,
                "windSpeed": 14.8,
                "uvIndex": 6.2,
                "visibility": 10.0,
                "pressure": 1014.2,
                "locationName": "Paris",
                "regionName": "Île-de-France",
                "countryName": "France",
                "localTime": "Sat, May 30, 10:30 AM",
                "aqi": 32,
                "aqiText": "Excellent / Low Pollution",
                "sunrise": "05:48 AM",
                "sunset": "09:35 PM",
                "alertHeader": "UV Warning",
                "alertBody": "Very high UV index expected today. Apply sun protection."
              },
              "hourly": [
                { "time": "12:00 PM", "temp": 26.1, "condition": "SUNNY", "rainChance": 10 }
              ],
              "daily": [
                { "day": "Sunday", "tempMin": 14.2, "tempMax": 26.8, "condition": "SUNNY", "conditionText": "Sunny and pleasant", "rainChance": 10 }
              ]
            }

            CRITICAL VALUE RULES:
            1. All field names must be spelled exactly as in the mock.
            2. "condition" fields (both in current, hourly, and daily) MUST strictly be one of these exact enum strings: SUNNY, CLOUDY, RAIN, THUNDERSTORM, SNOW, NIGHT, WINDY, FOGGY. Select the one matching the description.
            3. "aqi" should be an Air Quality Index number from 0 to 500 (US scale: 0-50 Good, 51-100 Moderate, 101-150 Unhealthy for sensitive groups, 151-200 Unhealthy, etc.).
            4. Make sure details (such as current precipitation risk, temperatures, sunrise/sunset, and localized alerts) are highly realistic for "$cityName" in the late May season.
        """.trimIndent()

        // Construct Gemini REST Request body
        // Endpoint: POST https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=...
        val jsonMediaType = "application/json; charset=utf-8".toMediaType()
        
        val reqBodyJson = JSONObject()
        val contentsArray = JSONArray()
        val contentObj = JSONObject()
        val partsArray = JSONArray()
        val partObj = JSONObject()
        partObj.put("text", prompt)
        partsArray.put(partObj)
        contentObj.put("parts", partsArray)
        contentsArray.put(contentObj)
        reqBodyJson.put("contents", contentsArray)

        // System Instruction
        val sysInstructionObj = JSONObject()
        val sysPartsArray = JSONArray()
        val sysPartObj = JSONObject()
        sysPartObj.put("text", systemInstruction)
        sysPartsArray.put(sysPartObj)
        sysInstructionObj.put("parts", sysPartsArray)
        reqBodyJson.put("systemInstruction", sysInstructionObj)

        // Generation Config for JSON response
        val genConfigObj = JSONObject()
        genConfigObj.put("responseMimeType", "application/json")
        genConfigObj.put("temperature", 0.5)
        reqBodyJson.put("generationConfig", genConfigObj)

        val request = Request.Builder()
            .url("${BASE_URL}v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
            .post(reqBodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string() ?: ""
                Log.e(TAG, "Gemini API error response: $errBody")
                throw IOException("Gemini API call unsuccessful: HTTP ${response.code} ${response.message}. Detail: $errBody")
            }
            val responseBody = response.body?.string() ?: throw IOException("Empty response from Gemini API")
            
            // Parse response structure
            val responseJson = JSONObject(responseBody)
            val candidates = responseJson.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                throw IOException("No candidates returned from Gemini API")
            }
            val firstCandidate = candidates.getJSONObject(0)
            val resParts = firstCandidate.optJSONObject("content")?.optJSONArray("parts")
            if (resParts == null || resParts.length() == 0) {
                throw IOException("No parts found in model response content")
            }
            val rawText = resParts.getJSONObject(0).optString("text")?.trim() ?: throw IOException("No response text")
            
            // Clean markdown wrapper if any
            var jsonString = rawText
            if (jsonString.startsWith("```json")) {
                jsonString = jsonString.substringAfter("```json")
                if (jsonString.contains("```")) {
                    jsonString = jsonString.substringBeforeLast("```")
                }
            } else if (jsonString.startsWith("```")) {
                jsonString = jsonString.substringAfter("```")
                if (jsonString.contains("```")) {
                    jsonString = jsonString.substringBeforeLast("```")
                }
            }
            jsonString = jsonString.trim()

            Log.d(TAG, "Parsed cleaning JSON response: $jsonString")
            return parseWeatherDataJson(jsonString)
        }
    }

    private fun parseWeatherDataJson(jsonString: String): WeatherData {
        val root = JSONObject(jsonString)
        val currentJson = root.getJSONObject("current")
        
        val conditionStr = currentJson.getString("condition").uppercase(Locale.ROOT)
        val condition = try {
            WeatherCondition.valueOf(conditionStr)
        } catch (e: Exception) {
            WeatherCondition.CLOUDY
        }

        val currentWeather = CurrentWeather(
            temp = currentJson.getDouble("temp"),
            feelsLike = currentJson.getDouble("feelsLike"),
            condition = condition,
            conditionText = currentJson.getString("conditionText"),
            humidity = currentJson.getInt("humidity"),
            windSpeed = currentJson.getDouble("windSpeed"),
            uvIndex = currentJson.getDouble("uvIndex"),
            visibility = currentJson.getDouble("visibility"),
            pressure = currentJson.getDouble("pressure"),
            locationName = currentJson.getString("locationName"),
            regionName = currentJson.optString("regionName", ""),
            countryName = currentJson.getString("countryName"),
            localTime = currentJson.getString("localTime"),
            aqi = currentJson.getInt("aqi"),
            aqiText = currentJson.getString("aqiText"),
            sunrise = currentJson.getString("sunrise"),
            sunset = currentJson.getString("sunset"),
            alertHeader = currentJson.optString("alertHeader", null),
            alertBody = currentJson.optString("alertBody", null)
        )

        val hourlyList = mutableListOf<HourlyForecast>()
        val hourlyArray = root.getJSONArray("hourly")
        for (i in 0 until hourlyArray.length()) {
            val cell = hourlyArray.getJSONObject(i)
            val hCondStr = cell.getString("condition").uppercase(Locale.ROOT)
            val hCond = try { WeatherCondition.valueOf(hCondStr) } catch(e:Exception) { WeatherCondition.CLOUDY }
            hourlyList.add(HourlyForecast(
                time = cell.getString("time"),
                temp = cell.getDouble("temp"),
                condition = hCond,
                rainChance = cell.getInt("rainChance")
            ))
        }

        val dailyList = mutableListOf<DailyForecast>()
        val dailyArray = root.getJSONArray("daily")
        for (i in 0 until dailyArray.length()) {
            val cell = dailyArray.getJSONObject(i)
            val dCondStr = cell.getString("condition").uppercase(Locale.ROOT)
            val dCond = try { WeatherCondition.valueOf(dCondStr) } catch(e:Exception) { WeatherCondition.CLOUDY }
            dailyList.add(DailyForecast(
                day = cell.getString("day"),
                tempMin = cell.getDouble("tempMin"),
                tempMax = cell.getDouble("tempMax"),
                condition = dCond,
                conditionText = cell.getString("conditionText"),
                rainChance = cell.getInt("rainChance")
            ))
        }

        return WeatherData(
            current = currentWeather,
            hourly = hourlyList,
            daily = dailyList
        )
    }

    /**
     * Procedural weather generation logic to provide elegant and completely functioning content.
     * Uses a seed derived from the city name to return repeatable deterministic conditions!
     */
    fun generateLocalWeatherData(cityName: String): WeatherData {
        val seedInput = cityName.lowercase(Locale.ROOT).trim()
        val seed = seedInput.hashCode().toLong()
        val random = Random(seed)

        // Categorize standard presets based on city name characters/regions
        val (condition, text, tempRange, aqiRange, isPrecipitation) = when {
            seedInput.contains("london") || seedInput.contains("seattle") || seedInput.contains("rain") -> {
                listOf(WeatherCondition.RAIN, "Light Rain Shower", 10.0..18.0, 10..35, true)
            }
            seedInput.contains("snow") || seedInput.contains("reykjavik") || seedInput.contains("moscow") || seedInput.contains("oslo") -> {
                listOf(WeatherCondition.SNOW, "Steady Light Snow", -5.0..2.0, 5..15, true)
            }
            seedInput.contains("tokyo") || seedInput.contains("paris") || seedInput.contains("new york") || seedInput.contains("cloud") -> {
                listOf(WeatherCondition.CLOUDY, "Mostly Cloudy", 15.0..22.0, 30..60, false)
            }
            seedInput.contains("mumbai") || seedInput.contains("bangkok") || seedInput.contains("storm") -> {
                listOf(WeatherCondition.THUNDERSTORM, "Heavy Thunderstorm", 26.0..32.0, 80..150, true)
            }
            seedInput.contains("chicago") || seedInput.contains("wind") -> {
                listOf(WeatherCondition.WINDY, "Windy and Cool", 8.0..15.0, 20..45, false)
            }
            seedInput.contains("cairo") || seedInput.contains("sahara") || seedInput.contains("fog") || seedInput.contains("delhi") -> {
                listOf(WeatherCondition.FOGGY, "Dense Morning Fog", 16.0..25.0, 150..280, false)
            }
            else -> {
                // Default clean sunny/clear
                listOf(WeatherCondition.SUNNY, "Pleasant and Sunny", 21.0..29.0, 25..55, false)
            }
        }

        // Current weather elements
        val range = tempRange as ClosedRange<Double>
        val currentTemp = range.start + random.nextDouble() * (range.endInclusive - range.start)
        val feelsLike = currentTemp + (if (isPrecipitation as Boolean) -1.5 else 1.0) * (0.5 + random.nextDouble() * 1.5)
        val humidity = if (isPrecipitation) 80 + random.nextInt(20) else 40 + random.nextInt(35)
        val wind = (5.0 + random.nextDouble() * 32.0).coerceIn(2.0, 45.0)
        
        val uv = if (condition == WeatherCondition.SUNNY) 6.0 + random.nextDouble() * 4.0 else 1.0 + random.nextDouble() * 3.0
        val visibility = if (condition == WeatherCondition.FOGGY) 1.5 + random.nextDouble() * 2.0 else 8.0 + random.nextDouble() * 4.0
        val pressure = 1008.0 + random.nextDouble() * 15.0
        
        val aqiValue = (aqiRange as IntRange).first + random.nextInt(aqiRange.last - aqiRange.first + 1)
        val aqiText = when {
            aqiValue <= 50 -> "Excellent (Good)"
            aqiValue <= 100 -> "Fair (Moderate)"
            aqiValue <= 150 -> "Unhealthy for Sensitive Groups"
            else -> "Poor / Unhealthy"
        }

        val capitalizedCity = cityName.trim().split(" ").joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
        val country = when {
            seedInput.contains("london") -> "United Kingdom"
            seedInput.contains("paris") -> "France"
            seedInput.contains("tokyo") -> "Japan"
            seedInput.contains("mumbai") || seedInput.contains("delhi") -> "India"
            seedInput.contains("cairo") -> "Egypt"
            seedInput.contains("reykjavik") -> "Iceland"
            seedInput.contains("moscow") -> "Russia"
            seedInput.contains("seattle") || seedInput.contains("new york") || seedInput.contains("chicago") -> "United States"
            else -> "Global Region"
        }

        val alertText = if (isPrecipitation && random.nextBoolean()) {
            "Active Weather Warning" to "Special weather statement in effect for $capitalizedCity. Expect slippery conditions and reduced visibility."
        } else if (uv > 7.5) {
            "High UV Warning" to "Extreme solar exposure. Seek shade and wear protective clothing between 11:00 AM and 3:00 PM."
        } else {
            null
        }

        val current = CurrentWeather(
            temp = Math.round(currentTemp * 10.0) / 10.0,
            feelsLike = Math.round(feelsLike * 10.0) / 10.0,
            condition = condition as WeatherCondition,
            conditionText = text as String,
            humidity = humidity,
            windSpeed = Math.round(wind * 10.0) / 10.0,
            uvIndex = Math.round(uv * 10.0) / 10.0,
            visibility = Math.round(visibility * 10.0) / 10.0,
            pressure = Math.round(pressure * 10.0) / 10.0,
            locationName = capitalizedCity,
            regionName = "Meteorological Zone " + (10 + random.nextInt(89)),
            countryName = country,
            localTime = "Sat, May 30, 10:41 AM",
            aqi = aqiValue,
            aqiText = aqiText,
            sunrise = "05:41 AM",
            sunset = "08:52 PM",
            alertHeader = alertText?.first,
            alertBody = alertText?.second
        )

        // Hourly: 24h, 2h increments
        val hourly = mutableListOf<HourlyForecast>()
        val startHour = 10
        val baseTemp = current.temp
        for (i in 0 until 12) {
            val hour = (startHour + i * 2) % 24
            val displayHour = when {
                hour == 0 -> "12:00 AM"
                hour == 12 -> "12:00 PM"
                hour > 12 -> "${hour - 12}:00 PM"
                else -> "$hour:00 AM"
            }
            // Temp wave over day
            val tempOffset = Math.sin((hour - 6) * Math.PI / 12.0) * 3.5 + random.nextDouble() * 0.5
            val entryTemp = baseTemp + tempOffset
            val hCond = if (hour in 19..23 || hour in 0..5) {
                if (current.condition == WeatherCondition.SUNNY) WeatherCondition.NIGHT else current.condition
            } else {
                current.condition
            }
            hourly.add(HourlyForecast(
                time = displayHour,
                temp = Math.round(entryTemp * 10.0) / 10.0,
                condition = hCond,
                rainChance = if (isPrecipitation) 60 + random.nextInt(40) else random.nextInt(25)
            ))
        }

        // Daily: 7 days
        val daily = mutableListOf<DailyForecast>()
        val days = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        for (i in 0 until 7) {
            val dayName = days[i]
            val dayMin = baseTemp - 4.2 - random.nextDouble() * 3.0
            val dayMax = baseTemp + 2.5 + random.nextDouble() * 4.0
            val dCond = if (random.nextInt(10) > 6) {
                // Vary weather condition slightly
                if (random.nextBoolean()) WeatherCondition.CLOUDY else WeatherCondition.SUNNY
            } else {
                current.condition
            }
            val dText = when (dCond) {
                WeatherCondition.SUNNY -> "Pleasant and Bright"
                WeatherCondition.CLOUDY -> "Scattered Cloud Cover"
                WeatherCondition.RAIN -> "Expect Intermittent Rain"
                WeatherCondition.THUNDERSTORM -> "Scattered Electrical Storms"
                WeatherCondition.SNOW -> "Chance of Snow Accumulation"
                WeatherCondition.NIGHT -> "Clear Night Skies"
                WeatherCondition.WINDY -> "Breezy and Clear"
                WeatherCondition.FOGGY -> "Mist Clearing Mid-Day"
            }
            daily.add(DailyForecast(
                day = dayName,
                tempMin = Math.round(dayMin * 10.0) / 10.0,
                tempMax = Math.round(dayMax * 10.0) / 10.0,
                condition = dCond,
                conditionText = dText,
                rainChance = if (isPrecipitation) 50 + random.nextInt(50) else random.nextInt(20)
            ))
        }

        return WeatherData(
            current = current,
            hourly = hourly,
            daily = daily
        )
    }
}
