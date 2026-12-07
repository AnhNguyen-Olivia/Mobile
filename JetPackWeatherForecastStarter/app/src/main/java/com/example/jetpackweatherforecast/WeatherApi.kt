package com.example.jetpackweatherforecast

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val GEOCODING_BASE_URL = "https://geocoding-api.open-meteo.com/v1/search"
private const val FORECAST_BASE_URL = "https://api.open-meteo.com/v1/forecast"
private const val DAILY_FORECAST_DAYS = 7

@Serializable
data class CityResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String = "",
    val admin1: String = "",
    val admin2: String = ""
)

@Serializable
data class GeocodingResponse(
    val results: List<CityResult>? = null
)

@Serializable
data class DailyForecast(
    val time: List<String>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double>,
    @SerialName("temperature_2m_min") val temperatureMin: List<Double>
)

@Serializable
data class DailyForecastResponse(
    val daily: DailyForecast
)

private val json = Json { ignoreUnknownKeys = true }

private suspend fun httpGet(urlString: String): String = withContext(Dispatchers.IO) {
    val connection = URL(urlString).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000

        val responseCode = connection.responseCode
        check(responseCode == HttpURLConnection.HTTP_OK) {
            "Open-Meteo returned HTTP $responseCode"
        }

        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

suspend fun searchCities(query: String): List<CityResult> {
    val encodedQuery = URLEncoder.encode(query, "UTF-8")
    val url = "$GEOCODING_BASE_URL?name=$encodedQuery&count=10&language=en&format=json"
    val body = httpGet(url)
    return json.decodeFromString<GeocodingResponse>(body).results ?: emptyList()
}

suspend fun fetchDailyForecast(latitude: Double, longitude: Double): DailyForecast {
    val url = "$FORECAST_BASE_URL" +
            "?latitude=$latitude&longitude=$longitude" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=$DAILY_FORECAST_DAYS"
    val body = httpGet(url)
    return json.decodeFromString<DailyForecastResponse>(body).daily
}