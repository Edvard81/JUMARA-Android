package ai.jumara.app

import android.content.Context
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
import io.jhdf.HdfFile
import io.jhdf.api.Group
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.locationtech.proj4j.CRSFactory
import org.locationtech.proj4j.CoordinateTransformFactory
import org.locationtech.proj4j.ProjCoordinate
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private data class NativeRadarFrame(
    val time: String,
    val bitmap: Bitmap,
    val markerX: Float,
    val markerY: Float
)

@Composable
internal fun RadarScreen(latitude: Double, longitude: Double) {
    val context = androidx.compose.ui.platform.LocalContext.current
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
        message = "OPERA radaradatok letöltése és feldolgozása…"
        try {
            val result = NativeOperaRadarRepository.load(context, latitude, longitude)
            if (result.isNotEmpty()) {
                frames = result
                selected = result.lastIndex
                lastUpdated = DateTimeFormatter.ofPattern("HH:mm:ss")
                    .withZone(ZoneId.systemDefault()).format(Instant.now())
                message = "OPERA RATE · ${result.size} valódi radar-képkocka · frissítve: $lastUpdated"
            } else {
                message = "Az OPERA most nem adott megjeleníthető radaradatot."
            }
        } catch (error: Exception) {
            message = "A radaradat feldolgozása sikertelen: ${error.message ?: "ismeretlen hiba"}"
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
            delay(700L)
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
                "A letöltött OPERA mérési rácsból helyben rajzolt csapadéktérkép.",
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
                        val center = androidx.compose.ui.geometry.Offset(
                            size.width * frame.markerX,
                            size.height * frame.markerY
                        )
                        drawCircle(Color(0xFF173D2F), radius = 8.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
                        drawCircle(Color.White, radius = 3.dp.toPx(), center = center)
                    }
                } else {
                    if (loading) CircularProgressIndicator(color = Color(0xFF173D2F))
                    else Text("A radarkép itt jelenik meg, amint érkezik érvényes adat.", color = Color(0xFF78847A), fontSize = 12.sp)
                }
                Text(
                    "OPERA · RATE mm/h",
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
                    IconButton(onClick = { playing = false; selected = frames.lastIndex.coerceAtLeast(0) }, enabled = frames.isNotEmpty()) {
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
    private const val OPERA_ID = "0-20010-0-OPERA"
    private val utc = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm'Z'").withZone(ZoneOffset.UTC)
    private val fileTime = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmm")

    suspend fun load(context: Context, latitude: Double, longitude: Double): List<NativeRadarFrame> =
        withContext(Dispatchers.IO) {
            val now = Instant.now().minusSeconds(5 * 60L)
            val start = now.minusSeconds(2 * 60 * 60L)
            val query = "datetime=${enc(utc.format(start) + "/" + utc.format(now))}" +
                "&f=CoverageJSON&standard_name=RATE&method=comp&format=ODIM"
            val metadata = requestJson("$BASE/collections/observations/locations/$OPERA_ID?$query")
            val links = metadata.optJSONArray("links") ?: throw IllegalStateException("Az OPERA nem adott fájllistát")
            val files = (0 until links.length()).mapNotNull { index ->
                links.optJSONObject(index)?.takeIf {
                    it.optString("rel") == "items" && it.optString("type") == "application/x-odim"
                }?.optString("href")?.takeIf { it.startsWith("https://") }
            }.takeLast(6)
            if (files.isEmpty()) throw IllegalStateException("Nem érkezett OPERA HDF5 fájl")
            files.map { href ->
                val file = downloadHdf5(context, href)
                try {
                    decodeFrame(file, href, latitude, longitude)
                } finally {
                    file.delete()
                }
            }
        }

    private fun requestJson(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("Accept", "application/prs.coverage+json, application/json")
            setRequestProperty("User-Agent", "JUMARA.ai Android radar")
        }
        try {
            val code = connection.responseCode
            if (code == 204) throw IllegalStateException("Az OPERA jelenleg nem adott új RATE adatot")
            if (code !in 200..299) throw IllegalStateException("OPERA API HTTP $code")
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadHdf5(context: Context, url: String): File {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 45000
            setRequestProperty("User-Agent", "JUMARA.ai Android radar")
        }
        val file = File.createTempFile("opera-rate-", ".h5", context.cacheDir)
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Radar-fájl HTTP $code")
            connection.inputStream.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            if (file.length() < 1024L) throw IllegalStateException("A letöltött OPERA fájl túl kicsi")
            return file
        } catch (error: Exception) {
            file.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun decodeFrame(file: File, href: String, latitude: Double, longitude: Double): NativeRadarFrame {
        HdfFile(file).use { hdf ->
            val dataset = hdf.getDatasetByPath("/dataset1/data1/data")
            val dimensions = dataset.dimensions
            if (dimensions.size != 2) throw IllegalStateException("Nem kétdimenziós OPERA rács")
            val height = dimensions[0]
            val width = dimensions[1]
            val raw = dataset.getDataFlat() ?: throw IllegalStateException("Az OPERA rács üres")
            val dataWhat = hdf.getByPath("/dataset1/data1/what") as? Group
                ?: throw IllegalStateException("Hiányzó ODIM mérési metaadat")
            val where = hdf.getByPath("/where") as? Group
                ?: throw IllegalStateException("Hiányzó ODIM térképi metaadat")
            val noData = attributeNumber(dataWhat, "nodata", -9999000.0)
            val undetect = attributeNumber(dataWhat, "undetect", -8888000.0)
            val gain = attributeNumber(dataWhat, "gain", 1.0)
            val offset = attributeNumber(dataWhat, "offset", 0.0)
            val xScale = attributeNumber(where, "xscale", 2000.0)
            val yScale = attributeNumber(where, "yscale", 2000.0)
            val projection = attributeString(where, "projdef")
            val upperLeftLon = attributeNumber(where, "UL_lon", Double.NaN)
            val upperLeftLat = attributeNumber(where, "UL_lat", Double.NaN)
            if (projection.isBlank() || !upperLeftLon.isFinite() || !upperLeftLat.isFinite()) {
                throw IllegalStateException("Hiányos OPERA vetületi adatok")
            }

            val crsFactory = CRSFactory()
            val geographic = crsFactory.createFromParameters("WGS84", "+proj=longlat +datum=WGS84 +no_defs")
            val projected = crsFactory.createFromParameters("OPERA", projection)
            val transform = CoordinateTransformFactory().createTransform(geographic, projected)
            fun project(lon: Double, lat: Double): ProjCoordinate =
                transform.transform(ProjCoordinate(lon, lat), ProjCoordinate())

            val upperLeft = project(upperLeftLon, upperLeftLat)
            val center = project(longitude, latitude)
            val corners = listOf(
                project(longitude - 4.0, latitude - 3.0),
                project(longitude + 4.0, latitude - 3.0),
                project(longitude + 4.0, latitude + 3.0),
                project(longitude - 4.0, latitude + 3.0)
            )
            val minX = corners.minOf { it.x }
            val maxX = corners.maxOf { it.x }
            val minY = corners.minOf { it.y }
            val maxY = corners.maxOf { it.y }

            val left = floor((minX - upperLeft.x) / xScale).toInt().coerceIn(0, width - 1)
            val right = ceil((maxX - upperLeft.x) / xScale).toInt().coerceIn(left + 1, width)
            val top = floor((upperLeft.y - maxY) / yScale).toInt().coerceIn(0, height - 1)
            val bottom = ceil((upperLeft.y - minY) / yScale).toInt().coerceIn(top + 1, height)
            val cropWidth = right - left
            val cropHeight = bottom - top
            if (cropWidth < 2 || cropHeight < 2) throw IllegalStateException("A radaradat nem fedi a kiválasztott térséget")

            val outWidth = min(cropWidth, 900)
            val outHeight = min(cropHeight, 900)
            val pixels = IntArray(outWidth * outHeight)
            for (y in 0 until outHeight) {
                val sourceY = top + (y * cropHeight / outHeight)
                for (x in 0 until outWidth) {
                    val sourceX = left + (x * cropWidth / outWidth)
                    val index = sourceY * width + sourceX
                    val value = numericValue(raw, index) * gain + offset
                    pixels[y * outWidth + x] = rainColor(value, noData, undetect)
                }
            }
            val markerX = (((center.x - upperLeft.x) / xScale - left) / cropWidth).toFloat().coerceIn(0f, 1f)
            val markerY = (((upperLeft.y - center.y) / yScale - top) / cropHeight).toFloat().coerceIn(0f, 1f)
            val bitmap = Bitmap.createBitmap(pixels, outWidth, outHeight, Bitmap.Config.ARGB_8888)
            val time = timeFromUrl(href)
            return NativeRadarFrame(time, bitmap, markerX, markerY)
        }
    }

    private fun attributeNumber(group: Group, name: String, fallback: Double): Double {
        val data = group.getAttribute(name)?.data ?: return fallback
        if (data is Number) return data.toDouble()
        if (data.javaClass.isArray && java.lang.reflect.Array.getLength(data) > 0) {
            return (java.lang.reflect.Array.get(data, 0) as? Number)?.toDouble() ?: fallback
        }
        return fallback
    }

    private fun attributeString(group: Group, name: String): String {
        val data = group.getAttribute(name)?.data ?: return ""
        return when (data) {
            is String -> data
            is ByteArray -> data.toString(Charsets.UTF_8).trimEnd('\u0000')
            else -> if (data.javaClass.isArray && java.lang.reflect.Array.getLength(data) > 0) {
                java.lang.reflect.Array.get(data, 0)?.toString().orEmpty()
            } else data.toString()
        }
    }

    private fun numericValue(data: Any, index: Int): Double = when (data) {
        is DoubleArray -> data[index]
        is FloatArray -> data[index].toDouble()
        is LongArray -> data[index].toDouble()
        is IntArray -> data[index].toDouble()
        is ShortArray -> data[index].toDouble()
        is ByteArray -> (data[index].toInt() and 0xff).toDouble()
        else -> (java.lang.reflect.Array.get(data, index) as? Number)?.toDouble() ?: Double.NaN
    }

    private fun timeFromUrl(url: String): String {
        val token = Regex("@(\\d{8}T\\d{4})@").find(url)?.groupValues?.getOrNull(1)
            ?: return "OPERA radar"
        return runCatching {
            val instant = LocalDateTime.parse(token, fileTime).toInstant(ZoneOffset.UTC)
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()).format(instant)
        }.getOrDefault(token)
    }

    private fun enc(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")

    private fun rainColor(value: Double, noData: Double, undetect: Double): Int {
        if (!value.isFinite() || value == noData || value == undetect || value <= 0.05) {
            return AndroidColor.TRANSPARENT
        }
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
