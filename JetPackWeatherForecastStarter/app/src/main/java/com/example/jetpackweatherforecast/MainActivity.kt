package com.example.jetpackweatherforecast

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WeatherForecastApp()
        }
    }
}

sealed interface ForecastUiState {
    data object Idle : ForecastUiState
    data object Searching : ForecastUiState
    data class SearchResults(val results: List<CityResult>) : ForecastUiState
    data object SearchFailed : ForecastUiState
    data class LoadingForecast(val city: CityResult) : ForecastUiState
    data class ForecastLoaded(val city: CityResult, val daily: DailyForecast) : ForecastUiState
    data class ForecastFailed(val city: CityResult, val message: String) : ForecastUiState
}

@Composable
fun WeatherForecastApp() {
    val scope = rememberCoroutineScope()
    var uiState by remember { mutableStateOf<ForecastUiState>(ForecastUiState.Idle) }

    ForecastScreen(
        uiState = uiState,
        onSearch = { query ->
            uiState = ForecastUiState.Searching
            scope.launch {
                uiState = try {
                    val results = searchCities(query)
                    if (results.isEmpty()) ForecastUiState.SearchFailed
                    else ForecastUiState.SearchResults(results)
                } catch (_: Exception) {
                    ForecastUiState.SearchFailed
                }
            }
        },
        onCitySelected = { city ->
            uiState = ForecastUiState.LoadingForecast(city)
            scope.launch {
                uiState = try {
                    ForecastUiState.ForecastLoaded(
                        city = city,
                        daily = fetchDailyForecast(city.latitude, city.longitude)
                    )
                } catch (e: Exception) {
                    ForecastUiState.ForecastFailed(city, e.message ?: "Unknown error")
                }
            }
        }
    )
}

@Composable
fun ForecastScreen(
    uiState: ForecastUiState,
    onSearch: (String) -> Unit,
    onCitySelected: (CityResult) -> Unit
) {
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("City") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onSearch(query.trim()) },
                enabled = query.isNotBlank() && uiState !is ForecastUiState.Searching
            ) {
                Text("Search")
            }
        }

        when (uiState) {
            is ForecastUiState.Idle -> Unit

            is ForecastUiState.Searching -> {
                CircularProgressIndicator(modifier = Modifier.padding(top = 12.dp))
            }

            is ForecastUiState.SearchFailed -> {
                Text("No matching cities found.")
            }

            is ForecastUiState.SearchResults -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.results) { city ->
                        CityResultRow(
                            city = city,
                            onClick = { onCitySelected(city) }
                        )
                    }
                }
            }

            is ForecastUiState.LoadingForecast -> {
                Text("Loading forecast for ${uiState.city.name}...")
                CircularProgressIndicator()
            }

            is ForecastUiState.ForecastFailed -> {
                Text("Could not load forecast for ${uiState.city.name}: ${uiState.message}")
            }

            is ForecastUiState.ForecastLoaded -> {
                val header = listOf(uiState.city.name, uiState.city.country)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                Text(
                    text = header,
                    fontSize = 26.sp
                )
                ForecastChart(
                    temperatureMax = uiState.daily.temperatureMax,
                    temperatureMin = uiState.daily.temperatureMin
                )
                Text(
                    text = "Red: daily high   Blue: daily low",
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun CityResultRow(city: CityResult, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Text(text = city.name, fontSize = 18.sp)
        val subtitle = listOf(city.admin2, city.admin1, city.country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        if (subtitle.isNotBlank()) {
            Text(text = subtitle, fontSize = 14.sp)
        }
    }
}

@Composable
fun ForecastChart(
    temperatureMax: List<Double>,
    temperatureMin: List<Double>,
    modifier: Modifier = Modifier
) {
    val maxColor = Color(0xFFD32F2F)
    val minColor = Color(0xFF1976D2)
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Color.DarkGray, fontSize = 12.sp)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        if (temperatureMax.isEmpty() || temperatureMin.isEmpty()) return@Canvas

        val verticalPadding = 16.dp.toPx()
        val plotHeight = size.height - verticalPadding * 2

        // Top and bottom light gray reference lines
        drawLine(
            color = Color.LightGray,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 2f
        )
        drawLine(
            color = Color.LightGray,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 2f
        )

        val allValues = temperatureMax + temperatureMin
        val dataMin = allValues.min()
        val dataMax = allValues.max()
        val range = (dataMax - dataMin).let { if (it == 0.0) 1.0 else it }

        fun yFor(temperature: Double): Float {
            val fraction = (temperature - dataMin) / range
            return (verticalPadding + plotHeight * (1f - fraction)).toFloat()
        }

        fun xFor(index: Int, count: Int): Float =
            if (count <= 1) size.width / 2f else size.width * (index.toFloat() / (count - 1))

        fun drawSeries(values: List<Double>, color: Color) {
            val points = values.mapIndexed { idx, temp ->
                Offset(xFor(idx, values.size), yFor(temp))
            }

            for (i in 0 until points.size - 1) {
                drawLine(
                    color = color,
                    start = points[i],
                    end = points[i + 1],
                    strokeWidth = 5f
                )
            }

            points.forEachIndexed { idx, point ->
                drawCircle(color = color, radius = 7f, center = point)

                val label = "${values[idx]}°"
                val measured = textMeasurer.measure(text = label, style = labelStyle)
                val labelX = (point.x - measured.size.width / 2f)
                    .coerceIn(0f, size.width - measured.size.width)
                val labelY = (point.y - measured.size.height / 2f)
                    .coerceIn(0f, size.height - measured.size.height)

                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(labelX, labelY)
                )
            }
        }

        drawSeries(temperatureMax, maxColor)
        drawSeries(temperatureMin, minColor)
    }
}