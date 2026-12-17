package ai.jumara.weatherlab

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

internal data class WeatherUpdate(val buildNumber: Int, val label: String, val apkUrl: String)

internal object WeatherUpdateChecker {
    private const val API = "https://api.github.com/repos/Edvard81/JUMARA-Android/releases?per_page=50"
    fun latest(): WeatherUpdate? {
        val connection = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "JUMARA-Weather-Lab-Android")
        }
        val releases = try { connection.inputStream.bufferedReader().use { JSONArray(it.readText()) } }
        finally { connection.disconnect() }
        var newest: WeatherUpdate? = null
        for (i in 0 until releases.length()) {
            val release = releases.getJSONObject(i)
            val tag = release.optString("tag_name")
            if (!tag.startsWith("weather-lab-build-")) continue
            val number = tag.removePrefix("weather-lab-build-").toIntOrNull() ?: continue
            val assets = release.optJSONArray("assets") ?: continue
            for (j in 0 until assets.length()) {
                val asset = assets.getJSONObject(j)
                if (asset.optString("name") == "app-debug.apk") {
                    if (newest == null || number > newest.buildNumber) {
                        newest = WeatherUpdate(number, "build #$number", asset.optString("browser_download_url"))
                    }
                    break
                }
            }
        }
        return newest
    }
}
