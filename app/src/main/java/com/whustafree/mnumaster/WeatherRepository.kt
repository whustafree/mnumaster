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
    suspend fun temperatureFor(city: String): String? = withContext(Dispatchers.IO) {
        val name = city.trim()
        if (name.isEmpty()) return@withContext null
        runCatching {
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(name, "UTF-8")}&count=1"
            val geo = JSONObject(get(geoUrl))
            val place = geo.optJSONArray("results")?.optJSONObject(0) ?: return@withContext null
            val lat = place.getDouble("latitude")
            val lon = place.getDouble("longitude")
            val weather = JSONObject(get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m"))
            val temp = weather.optJSONObject("current")?.optDouble("temperature_2m") ?: return@withContext null
            "${temp.toInt()}°C"
        }.getOrNull()
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
