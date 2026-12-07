package com.example.weatherapp


import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.URL

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val button = findViewById<Button>(R.id.btnWeather)
        val output = findViewById<EditText>(R.id.txtWeather)

        button.setOnClickListener {
            output.setText("Loading...")

            // Network calls must run off the main thread
            Thread {
                val result = try {
                    // 1) Find roughly where the user is (based on IP address)
                    val loc = JSONObject(URL("https://ipwho.is/").readText())
                    val city = loc.getString("city")
                    val lat = loc.getDouble("latitude")
                    val lon = loc.getDouble("longitude")

                    // 2) Get the current weather for that spot (free, no API key)
                    val url = "https://api.open-meteo.com/v1/forecast" +
                            "?latitude=$lat&longitude=$lon&current_weather=true"
                    val weather = JSONObject(URL(url).readText())
                        .getJSONObject("current_weather")

                    val temp = weather.getDouble("temperature")
                    val wind = weather.getDouble("windspeed")
                    "$city\nTemperature: $temp °C\nWind: $wind km/h"
                } catch (e: Exception) {
                    "Error: ${e.message}"
                }

                // Back to the main thread to update the UI
                runOnUiThread { output.setText(result) }
            }.start()
        }
    }
}
