package com.whustafree.mnumaster

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Clima opcional: solo se consulta si el usuario configura una ciudad.
 *  No se envía ningún dato de las apps instaladas ni del dispositivo. */
internal object WeatherRepository {
    suspend fun load(city: String): WeatherDetails? = withContext(Dispatchers.IO) {
        val name = city.trim()
        if (name.isEmpty()) return@withContext null
        runCatching {
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(name, "UTF-8")}&count=1"
            val place = JSONObject(get(geoUrl)).optJSONArray("results")?.optJSONObject(0) ?: return@withContext null
            val lat = place.getDouble("latitude")
            val lon = place.getDouble("longitude")
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m&daily=sunrise,sunset&current_units=temperature_2m&timezone=auto"
            val json = JSONObject(get(url))
            val current = json.optJSONObject("current") ?: return@withContext null
            val daily = json.optJSONObject("daily")
            WeatherDetails(
                temperature = "${current.optDouble("temperature_2m").toInt()}°C",
                humidity = "${current.optDouble("relative_humidity_2m").toInt()}%",
                uv = "-",
                sunrise = daily?.optJSONArray("sunrise")?.optString(0)?.substringAfter("T").orEmpty(),
                sunset = daily?.optJSONArray("sunset")?.optString(0)?.substringAfter("T").orEmpty(),
            )
        }.getOrNull()
    }

    suspend fun temperatureFor(city: String): String? = load(city)?.temperature

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
