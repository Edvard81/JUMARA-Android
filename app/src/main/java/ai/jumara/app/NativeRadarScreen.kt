package ai.jumara.app

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.min

private data class NativeRadarFrame(
    val time: String,
    val bitmap: Bitmap
)

@Composable
internal fun RadarScreen(latitude: Double, longitude: Double) {
    var frames by remember(latitude, longitude) { mutableStateOf<List<NativeRadarFrame>>(emptyList()) }
    var selected by remember(latitude, longitude) { mutableIntStateOf(0) }
    var loading by remember(latitude, longitude) { mutableStateOf(false) }
    var playing by remember(latitude, longitude) { mutableStateOf(false) }
    var message by remember(latitude, longitude) { mutableStateOf("Kapcsolódás az OPERA radarszolgáltatáshoz…") }
    var lastUpdated by remember(latitude, longitude) { mutableStateOf("") }
    var refreshRequest by remember(latitude, longitude) { mutableIntStateOf(0) }

    suspend fun refreshRadar() {
        if (loading) return
        loading = true
        message = "Friss radaradatok lekérése…"
        try {
            val result = NativeOperaRadarRepository.load(latitude, longitude)
            if (result.isNotEmpty()) {
                frames = result
                selected = result.lastIndex
                lastUpdated = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneOffset.systemDefault()).format(Instant.now())
                message = "OPERA radar · ${result.size} képkocka · frissítve: $lastUpdated"
            } else {
                message = "Az OPERA most nem adott vissza megjeleníthető radaradatot."
            }
        } catch (error: Exception) {
            message = "Az OPERA radaradat most nem érhető el: ${error.message ?: "ismeretlen hiba"}"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(latitude, longitude, refreshRequest) {
        refreshRadar()
        while (true) {
            delay(5 * 60 * 1000L)
            refreshRadar()
        }
    }
    LaunchedEffect(playing, frames.size) {
        while (playing && frames.size > 1) {
            delay(650L)
            selected = (selected + 1) % frames.size
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Saját radar-megjelenítő · EUMETNET OPERA", color = Color(0xFF173D2F), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                "Közvetlen radarmérési adatokból rajzolt térkép. Nem külső időjárási weboldal.",
                color = Color(0xFF78847A), fontSize = 11.sp
            )

            Box(
                modifier = Modifier.fillMaxWidth().height(330.dp)
                    .background(Color(0xFFEAF2F4), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                val frame = frames.getOrNull(selected)
                if (frame != null) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawImage(
                            image = frame.bitmap.asImageBitmap(),
                            dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())
                        )
                        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color(0xFF173D2F), radius = 7.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
                        drawCircle(Color.White, radius = 2.5.dp.toPx(), center = center)
                        for (fraction in listOf(0.25f, 0.5f, 0.75f)) {
                            drawLine(Color(0x55708080), androidx.compose.ui.geometry.Offset(size.width * fraction, 0f),
                                androidx.compose.ui.geometry.Offset(size.width * fraction, size.height), 1.dp.toPx())
                            drawLine(Color(0x55708080), androidx.compose.ui.geometry.Offset(0f, size.height * fraction),
                                androidx.compose.ui.geometry.Offset(size.width, size.height * fraction), 1.dp.toPx())
                        }
                    }
                } else {
                    if (loading) CircularProgressIndicator(color = Color(0xFF173D2F))
                    else Text("A radarkép itt jelenik meg, amint érkezik érvényes adat.", color = Color(0xFF78847A), fontSize = 12.sp)
                }
                Text(
                    "OPERA · RATE",
                    modifier = Modifier.align(Alignment.TopStart).padding(9.dp)
                        .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 4.dp),
                    color = Color(0xFF173D2F), fontSize = 9.sp, fontWeight = FontWeight.Bold
                )
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(frames.getOrNull(selected)?.time ?: "Nincs képkocka", color = Color(0xFF173D2F), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { playing = !playing }, enabled = frames.size > 1) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (playing) "Szünet" else "Lejátszás")
                    }
                    IconButton(onClick = { playing = false; selected = frames.lastIndex.coerceAtLeast(0); }, enabled = frames.isNotEmpty()) {
                        Text("Most", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { playing = false; refreshRequest++ }, enabled = !loading) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Frissítés")
                    }
                }
            }
            if (frames.isNotEmpty()) {
                Slider(
                    value = selected.toFloat().coerceIn(0f, frames.lastIndex.toFloat().coerceAtLeast(0f)),
                    onValueChange = { playing = false; selected = it.toInt().coerceIn(0, frames.lastIndex) },
                    valueRange = 0f..frames.lastIndex.toFloat().coerceAtLeast(0f),
                    enabled = frames.size > 1
                )
                Text("${selected + 1} / ${frames.size} képkocka", color = Color(0xFF78847A), fontSize = 10.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (loading) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                Text(message, modifier = Modifier.weight(1f).padding(start = 7.dp), color = Color(0xFF78847A), fontSize = 10.sp)
            }
            Text(
                "Adatforrás: EUMETNET OPERA / MeteoGate · CC BY 4.0. A radar megfigyelés, nem előrejelzés.",
                color = Color(0xFF78847A), fontSize = 9.sp
            )
        }
    }
}

private object NativeOperaRadarRepository {
    private const val BASE = "https://api.meteogate.eu/eu-eumetnet-weather-radar"
    private val utc = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm'Z'").withZone(ZoneOffset.UTC)

    suspend fun load(latitude: Double, longitude: Double): List<NativeRadarFrame> = withContext(Dispatchers.IO) {
        val now = Instant.now().minusSeconds(5 * 60L)
        val start = now.minusSeconds(2 * 60 * 60L)
        // OPERA composites use the documented composite location endpoint.
        val query = "datetime=${enc(utc.format(start) + "/" + utc.format(now))}" +
            "&f=CoverageJSON&standard_name=RATE&method=comp&format=ODIM"
        val connection = (URL("$BASE/collections/observations/locations/0-20010-0-OPERA?$query").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 25000
            setRequestProperty("Accept", "application/prs.coverage+json, application/json")
            setRequestProperty("User-Agent", "JUMARA.ai Android radar")
        }
        try {
            val code = connection.responseCode
            if (code == 204) throw IllegalStateException("Az OPERA nem adott adatot erre az időszakra (HTTP 204)")
            if (code !in 200..299) {
                val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }?.take(240)
                throw IllegalStateException("HTTP $code${detail?.let { ": $it" } ?: ""}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            if (body.isBlank()) throw IllegalStateException("Üres radarválasz (HTTP $code)")
            parseCoverage(JSONObject(body))
        } finally {
            connection.disconnect()
        }
    }

    private fun polygon(lat: Double, lon: Double): String {
        val west = max(-179.0, lon - 4.0)
        val east = min(179.0, lon + 4.0)
        val south = max(-85.0, lat - 3.0)
        val north = min(85.0, lat + 3.0)
        return "POLYGON(($west $south,$east $south,$east $north,$west $north,$west $south))"
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun parseCoverage(root: JSONObject): List<NativeRadarFrame> {
        val coverages = root.optJSONArray("coverages")
        val items = if (coverages != null && coverages.length() > 0) {
            (0 until coverages.length()).mapNotNull { coverages.optJSONObject(it) }
        } else listOf(root)
        return items.flatMap { parseSingleCoverage(it) }
    }

    private fun parseSingleCoverage(coverage: JSONObject): List<NativeRadarFrame> {
        val domain = coverage.optJSONObject("domain") ?: throw IllegalStateException("Hiányzó CoverageJSON domain")
        val axes = domain.optJSONObject("axes") ?: throw IllegalStateException("Hiányzó koordinátatengelyek")
        val x = axisValues(axes, "x")
        val y = axisValues(axes, "y")
        val times = axisValues(axes, "t").ifEmpty { listOf("Időpont nem közölt") }
        if (x.size < 2 || y.size < 2) throw IllegalStateException("A radar rács túl kicsi")
        val ranges = coverage.optJSONObject("ranges") ?: throw IllegalStateException("Hiányzó radarértékek")
        val rangeKey = ranges.keys().asSequence().firstOrNull() ?: throw IllegalStateException("Üres radartartomány")
        val range = ranges.getJSONObject(rangeKey)
        val values = flatten(range.optJSONArray("values") ?: throw IllegalStateException("Hiányzó radarmérési tömb"))
        val axisNames = range.optJSONArray("axisNames")?.let { array -> (0 until array.length()).map { array.optString(it) } }
            ?: listOf("t", "y", "x")
        val shape = range.optJSONArray("shape")?.let { array -> (0 until array.length()).map { array.optInt(it) } }
            ?: listOf(times.size, y.size, x.size)
        val xIndex = axisNames.indexOf("x").takeIf { it >= 0 } ?: axisNames.lastIndex
        val yIndex = axisNames.indexOf("y").takeIf { it >= 0 } ?: (axisNames.size - 2).coerceAtLeast(0)
        val tIndex = axisNames.indexOf("t")
        val nx = shape.getOrNull(xIndex) ?: x.size
        val ny = shape.getOrNull(yIndex) ?: y.size
        val nt = if (tIndex >= 0) shape.getOrNull(tIndex) ?: times.size else 1
        if (nx < 2 || ny < 2 || values.size < nx * ny) throw IllegalStateException("Hiányos radarrács")
        return (0 until min(nt, times.size)).map { ti ->
            val pixels = IntArray(nx * ny)
            for (yi in 0 until ny) for (xi in 0 until nx) {
                val indices = IntArray(axisNames.size)
                if (tIndex >= 0) indices[tIndex] = ti
                indices[yIndex] = yi
                indices[xIndex] = xi
                var flatIndex = 0
                for (i in indices.indices) flatIndex = flatIndex * (shape.getOrNull(i) ?: 1) + indices[i]
                pixels[yi * nx + xi] = rainColor(values.getOrNull(flatIndex) ?: Double.NaN)
            }
            val bitmap = Bitmap.createBitmap(nx, ny, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, nx, 0, 0, nx, ny)
            NativeRadarFrame(times.getOrNull(ti) ?: "Radaradat", bitmap)
        }
    }

    private fun axisValues(axes: JSONObject, name: String): List<String> {
        val axis = axes.optJSONObject(name) ?: return emptyList()
        val values = axis.optJSONArray("values") ?: return emptyList()
        return (0 until values.length()).map { values.opt(it)?.toString().orEmpty() }
    }

    private fun flatten(array: JSONArray): List<Double> {
        val result = mutableListOf<Double>()
        fun visit(value: Any?) {
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) visit(value.opt(i))
                is Number -> result += value.toDouble()
                is String -> result += value.toDoubleOrNull() ?: Double.NaN
                else -> result += Double.NaN
            }
        }
        visit(array)
        return result
    }

    private fun rainColor(value: Double): Int {
        if (!value.isFinite() || value <= 0.05) return AndroidColor.TRANSPARENT
        return when {
            value < 0.5 -> AndroidColor.argb(150, 100, 190, 255)
            value < 2.0 -> AndroidColor.argb(175, 55, 190, 120)
            value < 5.0 -> AndroidColor.argb(190, 245, 220, 65)
            value < 10.0 -> AndroidColor.argb(205, 245, 145, 45)
            value < 20.0 -> AndroidColor.argb(220, 225, 65, 55)
            else -> AndroidColor.argb(230, 155, 65, 190)
        }
    }
}
