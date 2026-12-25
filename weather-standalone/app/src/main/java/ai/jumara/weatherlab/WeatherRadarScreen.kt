package ai.jumara.weatherlab

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.min

private data class NativeRadarFrame(
    val time: String,
    val bitmap: Bitmap,
    val coloredPixels: Int,
    val markerX: Float,
    val markerY: Float,
    val west: Double,
    val east: Double,
    val north: Double,
    val south: Double
)

@Composable
internal fun RadarScreen(latitude: Double, longitude: Double, modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var frames by remember { mutableStateOf<List<NativeRadarFrame>>(emptyList()) }
    var selectedFrameIndex by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshToken by remember { mutableIntStateOf(0) }
    var cloudsEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(latitude, longitude, refreshToken) {
        loading = true
        errorMessage = null
        try {
            val loaded = NativeOperaRadarRepository.load(context, latitude, longitude)
            if (loaded.isEmpty()) {
                errorMessage = "Nincs megjeleníthető csapadékadat."
                frames = emptyList()
            } else {
                frames = loaded
                selectedFrameIndex = loaded.lastIndex
            }
        } catch (error: Exception) {
            errorMessage = error.message ?: "A csapadékradar most nem érhető el."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(latitude, longitude) {
        while (true) {
            delay(15 * 60 * 1000L)
            refreshToken++
        }
    }

    LaunchedEffect(playing, frames.size) {
        while (playing && frames.size > 1) {
            delay(850L)
            selectedFrameIndex = (selectedFrameIndex + 1) % frames.size
        }
    }

    val selectedFrame = frames.getOrNull(selectedFrameIndex)
    Column(
        modifier.fillMaxSize().background(Color(0xFFE8F0E9))
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            RadarMapView(
                latitude = latitude,
                longitude = longitude,
                frame = selectedFrame,
                showClouds = cloudsEnabled,
                refreshToken = refreshToken,
                modifier = Modifier.fillMaxSize()
            )

            Row(
                Modifier.align(Alignment.TopStart).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White.copy(alpha = .94f), contentColor = Color(0xFF173D2F))
                ) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Vissza az időjáráshoz") }
            }

            Row(
                Modifier.align(Alignment.TopEnd).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = { cloudsEnabled = !cloudsEnabled },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (cloudsEnabled) Color(0xFF173D2F) else Color.White.copy(alpha = .94f),
                        contentColor = if (cloudsEnabled) Color.White else Color(0xFF173D2F)
                    )
                ) { Icon(Icons.Rounded.Cloud, contentDescription = if (cloudsEnabled) "Felhőréteg be" else "Felhőréteg ki") }
                FilledIconButton(
                    onClick = { if (!loading) refreshToken++ },
                    enabled = !loading,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White.copy(alpha = .94f), contentColor = Color(0xFF173D2F))
                ) { Icon(Icons.Rounded.Refresh, contentDescription = "Radar frissítése") }
            }

            if (loading && frames.isEmpty()) {
                CircularProgressIndicator(
                    Modifier.align(Alignment.Center),
                    color = Color(0xFF287A55)
                )
            }
            if (errorMessage != null) {
                Surface(
                    Modifier.align(Alignment.Center).padding(20.dp),
                    color = Color.White.copy(alpha = .96f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage!!, color = Color(0xFFB3261E), fontSize = 12.sp)
                        TextButton(onClick = { if (!loading) refreshToken++ }) { Text("Újrapróbálás") }
                    }
                }
            }
        }

        if (frames.isNotEmpty()) {
            Surface(color = Color.White.copy(alpha = .97f), shadowElevation = 5.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Slider(
                        value = selectedFrameIndex.toFloat(),
                        onValueChange = { value ->
                            playing = false
                            selectedFrameIndex = value.toInt().coerceIn(0, frames.lastIndex)
                        },
                        valueRange = 0f..frames.lastIndex.toFloat(),
                        steps = (frames.size - 2).coerceAtLeast(0),
                        modifier = Modifier.fillMaxWidth().height(30.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF287A55),
                            activeTrackColor = Color(0xFF287A55)
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IconButton(
                            onClick = { selectedFrameIndex = (selectedFrameIndex - 1).coerceAtLeast(0); playing = false },
                            enabled = selectedFrameIndex > 0
                        ) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Előző időpont", tint = Color(0xFF173D2F)) }
                        FilledIconButton(
                            onClick = { playing = !playing },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF287A55))
                        ) {
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Szünet" else "Animáció indítása")
                        }
                        IconButton(
                            onClick = { selectedFrameIndex = (selectedFrameIndex + 1).coerceAtMost(frames.lastIndex); playing = false },
                            enabled = selectedFrameIndex < frames.lastIndex
                        ) { Icon(Icons.Rounded.ArrowForward, contentDescription = "Következő időpont", tint = Color(0xFF173D2F)) }
                    }
                }
            }
        }
    }
}

private data class OSMTile(val z:Int,val x:Int,val y:Int,val drawX:Int) { val key get()="$z/$x/$y" }
private object OSMTileCache {
    private val memory=ConcurrentHashMap<String,Bitmap>()
    suspend fun load(context:Context,tile:OSMTile):Bitmap?=withContext(Dispatchers.IO) {
        memory[tile.key]?.let{return@withContext it}
        val dir=File(context.cacheDir,"jumara-osm-tiles").apply{mkdirs()}
        val file=File(dir,tile.key.replace('/','_')+".png")
        try {
            val bitmap=if(file.isFile&&file.length()>0) BitmapFactory.decodeFile(file.absolutePath) else {
                val c=(URL("https://tile.openstreetmap.org/${tile.z}/${tile.x}/${tile.y}.png").openConnection() as HttpURLConnection).apply {
                    connectTimeout=10000;readTimeout=15000;setRequestProperty("User-Agent","JUMARA.ai/0.2.0 Android radar")
                }
                try {
                    if(c.responseCode !in 200..299)return@withContext null
                    val b=c.inputStream.use{BitmapFactory.decodeStream(it)}
                    if(b!=null)file.outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
                    b
                } finally { c.disconnect() }
            }
            if(bitmap!=null)memory[tile.key]=bitmap
            bitmap
        } catch(_:Exception){null}
    }
}
private data class MercatorPoint(val x:Double,val y:Double)
private fun mercatorPoint(lat:Double,lon:Double,z:Int):MercatorPoint {
    val world=256.0*(1 shl z);val r=lat.coerceIn(-85.0511,85.0511)*PI/180.0
    return MercatorPoint((lon+180.0)/360.0*world,(1.0-ln(kotlin.math.tan(r)+1.0/kotlin.math.cos(r))/PI)/2.0*world)
}
private fun mercatorLatitude(y:Double,z:Int):Double {
    val n=PI-2.0*PI*y/(256.0*(1 shl z));return (atan(sinh(n))*180.0/PI).coerceIn(-85.0511,85.0511)
}
@Composable private fun LegendChip(color:Color,label:String) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
        Box(Modifier.size(7.dp).background(color,RoundedCornerShape(2.dp)));Text(label,color=Color(0xFF526158),fontSize=8.sp)
    }
}
@Composable private fun RadarMapView(latitude:Double,longitude:Double,frame:NativeRadarFrame?,showClouds:Boolean,refreshToken:Int,modifier:Modifier=Modifier) {
    val context=androidx.compose.ui.platform.LocalContext.current
    // Vojvodina is the default radar viewport; users can pan and zoom freely.
    var zoom by remember { mutableIntStateOf(9) }
    var visualScale by remember { mutableFloatStateOf(1f) }
    var centerLat by remember(latitude, longitude) { mutableDoubleStateOf(latitude) }
    var centerLon by remember(latitude, longitude) { mutableDoubleStateOf(longitude) }
    var canvasSize by remember{mutableStateOf(IntSize.Zero)}
    var tiles by remember{mutableStateOf<Map<String,Bitmap>>(emptyMap())}
    var cloudBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cloudLoading by remember { mutableStateOf(false) }
    val specs=remember(zoom,centerLat,centerLon,canvasSize) {
        if(canvasSize.width<=0||canvasSize.height<=0) emptyList() else {
            val c=mercatorPoint(centerLat,centerLon,zoom);val left=c.x-canvasSize.width/2.0;val top=c.y-canvasSize.height/2.0
            val x0=floor(left/256.0).toInt();val x1=floor((left+canvasSize.width)/256.0).toInt()
            val y0=floor(top/256.0).toInt();val y1=floor((top+canvasSize.height)/256.0).toInt();val count=1 shl zoom
            buildList { for(rx in x0..x1) for(ty in y0..y1) if(ty in 0 until count) add(OSMTile(zoom,((rx%count)+count)%count,ty,rx)) }
        }
    }
    LaunchedEffect(specs) {
        if(specs.isNotEmpty()) tiles=specs.mapNotNull{t->OSMTileCache.load(context,t)?.let{t.key to it}}.toMap()
    }
    LaunchedEffect(zoom, centerLat, centerLon, canvasSize, showClouds, refreshToken) {
        if (!showClouds || canvasSize.width <= 0 || canvasSize.height <= 0) {
            cloudBitmap = null
        } else {
            delay(450L)
            cloudLoading = true
            cloudBitmap = withContext(Dispatchers.IO) {
                SatelliteCloudRepository.load(centerLat, centerLon, zoom, canvasSize.width, canvasSize.height)
            }
            cloudLoading = false
        }
    }
    Box(modifier.background(Color(0xFFE8F0E9)).pointerInput(Unit) {
        detectTransformGestures { _, pan, gestureScale, _ ->
            val p = mercatorPoint(centerLat, centerLon, zoom)
            val world = 256.0 * (1 shl zoom)
            val panX = pan.x / visualScale
            val panY = pan.y / visualScale
            val nx = p.x - panX
            val ny = (p.y - panY).coerceIn(0.0, world)
            centerLon = (nx / world * 360.0 - 180.0).coerceIn(-180.0, 180.0)
            centerLat = mercatorLatitude(ny, zoom)

            // Keep the pinch continuous between integer tile zoom levels.
            // A full 2x visual scale advances one tile level without a jump;
            // a 0.5x scale moves one level out.
            var nextScale = visualScale * gestureScale
            if (nextScale >= 2f && zoom < 11) {
                zoom += 1
                nextScale /= 2f
            } else if (nextScale <= 0.5f && zoom > 5) {
                zoom -= 1
                nextScale *= 2f
            }
            visualScale = nextScale.coerceIn(0.5f, 2f)
        }
    }) {
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            scaleX = visualScale
            scaleY = visualScale
        }.onSizeChanged{canvasSize=it}) {
            val c=mercatorPoint(centerLat,centerLon,zoom);val ox=c.x-size.width/2.0;val oy=c.y-size.height/2.0
            drawRect(Color(0xFFE8F0E9))
            specs.forEach{t->tiles[t.key]?.let{bmp->drawImage(bmp.asImageBitmap(),dstOffset=IntOffset((t.drawX*256.0-ox).toInt(),(t.y*256.0-oy).toInt()),dstSize=IntSize(256,256))}}
            cloudBitmap?.let { cloud ->
                drawImage(cloud.asImageBitmap(), dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt()), alpha = 0.48f)
            }
            if(frame!=null) {
                val l=mercatorPoint(centerLat,frame.west,zoom).x-ox;val r=mercatorPoint(centerLat,frame.east,zoom).x-ox
                val top=mercatorPoint(frame.north,centerLon,zoom).y-oy;val bottom=mercatorPoint(frame.south,centerLon,zoom).y-oy
                val w=(r-l).toInt().coerceAtLeast(1);val h=(bottom-top).toInt().coerceAtLeast(1)
                drawImage(frame.bitmap.asImageBitmap(),dstOffset=IntOffset(l.toInt(),top.toInt()),dstSize=IntSize(w,h))
                val marker=androidx.compose.ui.geometry.Offset((l+w*frame.markerX).toFloat(),(top+h*frame.markerY).toFloat())
                drawCircle(Color(0xFF173D2F),9.dp.toPx(),marker,style=Stroke(width=2.dp.toPx()));drawCircle(Color.White,3.dp.toPx(),marker)
            }
        }
        // Keep map zoom controls on the left, below Back. The cloud/refresh
        // actions stay on the upper-right, so the two control groups never overlap.
        Column(
            Modifier.align(Alignment.TopStart)
                .padding(top = 64.dp, start = 8.dp)
                .width(44.dp)
                .background(Color.White.copy(alpha = .94f), RoundedCornerShape(9.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextButton(
                onClick = { zoom = (zoom + 1).coerceAtMost(11); visualScale = 1f },
                modifier = Modifier.size(width = 44.dp, height = 42.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("+", fontSize = 20.sp, color = Color(0xFF173D2F)) }
            Divider(color = Color(0xFFE1E8E2))
            TextButton(
                onClick = { zoom = (zoom - 1).coerceAtLeast(5); visualScale = 1f },
                modifier = Modifier.size(width = 44.dp, height = 42.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("−", fontSize = 20.sp, color = Color(0xFF173D2F)) }
        }
        if (cloudLoading) {
            CircularProgressIndicator(Modifier.align(Alignment.BottomEnd).padding(10.dp).size(20.dp), strokeWidth = 2.dp, color = Color(0xFF287A55))
        }
        Text(
            "Contains modified EUMETSAT Meteosat data 2026 · © OpenStreetMap contributors",
            Modifier.align(Alignment.BottomStart).padding(5.dp)
                .background(Color.White.copy(alpha = .88f), RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 3.dp),
            color = Color(0xFF40534A),
            fontSize = 7.sp
        )
    }
}


private object SatelliteCloudRepository {
    private const val WMS = "https://view.eumetsat.int/geoserver/ows"

    suspend fun load(centerLat: Double, centerLon: Double, zoom: Int, width: Int, height: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val center = mercatorPoint(centerLat, centerLon, zoom)
            val left = center.x - width / 2.0
            val right = center.x + width / 2.0
            val top = center.y - height / 2.0
            val bottom = center.y + height / 2.0
            val world = 256.0 * (1 shl zoom)
            val west = (left / world * 360.0 - 180.0).coerceIn(-79.0, 79.0)
            val east = (right / world * 360.0 - 180.0).coerceIn(-79.0, 79.0)
            val north = mercatorLatitude(top.coerceIn(0.0, world), zoom).coerceIn(-67.5, 67.5)
            val south = mercatorLatitude(bottom.coerceIn(0.0, world), zoom).coerceIn(-67.5, 67.5)
            if (east <= west || north <= south) return@withContext null
            val scale = min(1.0, 1200.0 / max(width, height).toDouble())
            val outWidth = (width * scale).toInt().coerceAtLeast(1)
            val outHeight = (height * scale).toInt().coerceAtLeast(1)
            val bbox = "$west,$south,$east,$north"
            // Use actual Meteosat imagery, not the coarse green cloud-class mask.
            // Natural-colour RGB shows cloud texture by day; IR10.8 works at night.
            val layer = if (LocalTime.now().hour in 7..17) {
                "msg_fes%3Argb_natural"
            } else {
                "msg_fes%3Air108"
            }
            val request = "$WMS?service=WMS&request=GetMap&version=1.1.1" +
                "&layers=$layer&styles=&srs=EPSG%3A4326" +
                "&bbox=$bbox&width=$outWidth&height=$outHeight" +
                "&format=image%2Fpng&transparent=true"
            try {
                val connection = (URL(request).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 20000
                    setRequestProperty("User-Agent", "JUMARA.ai Android weather map")
                    setRequestProperty("Accept", "image/png")
                }
                try {
                    if (connection.responseCode !in 200..299) return@withContext null
                    val source = connection.inputStream.use { BitmapFactory.decodeStream(it) }
                        ?: return@withContext null

                    // The WMS image is in geographic (lon/lat) coordinates, while
                    // the map canvas is Web Mercator. Reproject each output row so
                    // cloud pixels line up with the OSM basemap instead of being
                    // vertically stretched at Vojvodina's latitude.
                    val renderScale = min(1.0, 1400.0 / max(width, height).toDouble())
                    val renderWidth = (width * renderScale).toInt().coerceAtLeast(1)
                    val renderHeight = (height * renderScale).toInt().coerceAtLeast(1)
                    val sourcePixels = IntArray(source.width * source.height)
                    source.getPixels(sourcePixels, 0, source.width, 0, 0, source.width, source.height)
                    val outputPixels = IntArray(renderWidth * renderHeight)
                    for (y in 0 until renderHeight) {
                        val mercatorY = top + (y + 0.5) / renderHeight * (bottom - top)
                        val latitude = mercatorLatitude(mercatorY.coerceIn(0.0, world), zoom)
                        val sourceY = (((north - latitude) / (north - south)) * source.height)
                            .toInt().coerceIn(0, source.height - 1)
                        for (x in 0 until renderWidth) {
                            val sourceX = (x.toDouble() / renderWidth * source.width)
                                .toInt().coerceIn(0, source.width - 1)
                            outputPixels[y * renderWidth + x] = sourcePixels[sourceY * source.width + sourceX]
                        }
                    }
                    Bitmap.createBitmap(outputPixels, renderWidth, renderHeight, Bitmap.Config.ARGB_8888)
                } finally {
                    connection.disconnect()
                }
            } catch (_: Exception) {
                null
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
            val links = metadata.optJSONArray("links")
                ?: throw IllegalStateException("Az OPERA válaszából hiányzik a links lista. Válaszmezők: ${metadata.keys().asSequence().toList().joinToString()}")
            // ORD permits both rel="item" and rel="items". Older app builds
            // accepted only the plural form, which silently discarded valid
            // HDF5 links returned by providers using the singular form.
            val files = (0 until links.length()).mapNotNull { index ->
                val link = links.optJSONObject(index) ?: return@mapNotNull null
                val rel = link.optString("rel").lowercase()
                val href = link.optString("href")
                val mime = link.optString("type").substringBefore(';').lowercase()
                val isDataItem = rel == "item" || rel == "items"
                val isOdimPayload = mime.contains("odim") || mime.contains("hdf5") ||
                    href.substringBefore('?').lowercase().let { it.endsWith(".h5") || it.endsWith(".hdf5") }
                href.takeIf { isDataItem && isOdimPayload && it.startsWith("https://") }
            }.distinct().sortedBy { href ->
                Regex("@(\\d{8}T\\d{4})@").find(href)?.groupValues?.get(1).orEmpty()
            }.takeLast(12)
            if (files.isEmpty()) {
                val linkSummary = (0 until links.length()).mapNotNull { i ->
                    links.optJSONObject(i)?.let { "rel=${it.optString("rel")}, type=${it.optString("type")}, href=${it.optString("href").take(100)}" }
                }.take(8).joinToString("; ")
                throw IllegalStateException("Az OPERA nem adott felismerhető HDF5 radar-fájlt. Linkek: ${linkSummary.ifBlank { "nincs adatlink" }}")
            }
            val decodedFrames = mutableListOf<NativeRadarFrame>()
            var failedFrames = 0
            var firstFrameError: String? = null
            files.forEach { href ->
                var file: File? = null
                try {
                    file = downloadHdf5(context, href)
                    decodedFrames += decodeFrame(file, href, latitude, longitude)
                } catch (error: Exception) {
                    // One damaged timestamp must not discard the other frames,
                    // but retain the first reason for a useful on-device diagnosis.
                    failedFrames++
                    if (firstFrameError == null) firstFrameError = error.message ?: error.javaClass.simpleName
                } finally {
                    file?.delete()
                }
            }
            if (decodedFrames.isEmpty()) {
                throw IllegalStateException("Az OPERA ${files.size} fájllinket adott, de egyik képkocka sem dolgozható fel ($failedFrames hiba). Első hiba: ${firstFrameError ?: "ismeretlen"}")
            }
            decodedFrames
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
            val dataWhat = hdf.getByPath("/dataset1/data1/what") as? Group
                ?: throw IllegalStateException("Hiányzó ODIM mérési metaadat")
            val where = hdf.getByPath("/where") as? Group
                ?: throw IllegalStateException("Hiányzó ODIM térképi metaadat")
            val quantity = attributeString(dataWhat, "quantity")
            if (!quantity.equals("RATE", ignoreCase = true)) {
                throw IllegalStateException("Nem csapadékintenzitás-adat érkezett (ODIM quantity: ${quantity.ifBlank { "ismeretlen" }}).")
            }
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
            // Regional crop with a modest safety margin around all of Vojvodina.
            // Keep this bounded: the pan-European OPERA matrix cannot be decoded whole on Android.
            val regionWest = 18.75
            val regionEast = 21.70
            val regionSouth = 44.75
            val regionNorth = 46.25
            val corners = listOf(
                project(regionWest, regionSouth),
                project(regionEast, regionSouth),
                project(regionEast, regionNorth),
                project(regionWest, regionNorth)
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

            // Read only the local crop, in bounded row blocks. Never allocate the full
            // pan-European OPERA matrix: it can exceed Android's per-app heap limit.
            val outWidth = min(cropWidth, 700)
            val outHeight = min(cropHeight, 700)
            val pixels = IntArray(outWidth * outHeight)
            val rowsPerBlock = 128
            var loadedBlockStart = -1
            var loadedBlock: Any? = null
            for (y in 0 until outHeight) {
                val sourceY = top + (y * cropHeight / outHeight)
                val blockStart = top + ((sourceY - top) / rowsPerBlock) * rowsPerBlock
                if (blockStart != loadedBlockStart) {
                    val blockRows = min(rowsPerBlock, bottom - blockStart)
                    loadedBlock = dataset.getData(
                        longArrayOf(blockStart.toLong(), left.toLong()),
                        intArrayOf(blockRows, cropWidth)
                    ) ?: throw IllegalStateException("Az OPERA helyi radaradata üres")
                    loadedBlockStart = blockStart
                }
                val localRow = java.lang.reflect.Array.get(loadedBlock, sourceY - loadedBlockStart)
                for (x in 0 until outWidth) {
                    val sourceX = left + (x * cropWidth / outWidth)
                    val rawValue = numericValue(localRow, sourceX - left)
                    pixels[y * outWidth + x] = rainRateColor(rawValue, gain, offset, noData, undetect)
                }
            }
            val markerX = (((center.x - upperLeft.x) / xScale - left) / cropWidth).toFloat().coerceIn(0f, 1f)
            val markerY = (((upperLeft.y - center.y) / yScale - top) / cropHeight).toFloat().coerceIn(0f, 1f)
            val inverse = CoordinateTransformFactory().createTransform(projected, geographic)
            val projectedCorners = listOf(
                ProjCoordinate(upperLeft.x + left * xScale, upperLeft.y - top * yScale),
                ProjCoordinate(upperLeft.x + right * xScale, upperLeft.y - top * yScale),
                ProjCoordinate(upperLeft.x + right * xScale, upperLeft.y - bottom * yScale),
                ProjCoordinate(upperLeft.x + left * xScale, upperLeft.y - bottom * yScale)
            )
            val geoCorners = projectedCorners.map { inverse.transform(it, ProjCoordinate()) }
            val west = geoCorners.minOf { it.x }; val east = geoCorners.maxOf { it.x }
            val south = geoCorners.minOf { it.y }; val north = geoCorners.maxOf { it.y }
            // A fully transparent radar frame is valid: it means no measurable
            // precipitation in this region at this timestamp, not a decode failure.
            // Keeping dry frames is essential so the timeline and animation remain usable.
            val coloredPixels = pixels.count { AndroidColor.alpha(it) > 0 }
            val bitmap = Bitmap.createBitmap(pixels, outWidth, outHeight, Bitmap.Config.ARGB_8888)
            val time = timeFromUrl(href)
            return NativeRadarFrame(time, bitmap, coloredPixels, markerX, markerY, west, east, north, south)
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

    private fun rainRateColor(rawValue: Double, gain: Double, offset: Double, noData: Double, undetect: Double): Int {
        // ODIM nodata/undetect markers belong to the raw raster domain.
        // Compare them before applying gain/offset.
        if (!rawValue.isFinite() || rawValue == noData || rawValue == undetect) return AndroidColor.TRANSPARENT
        val mmPerHour = rawValue * gain + offset
        if (!mmPerHour.isFinite() || mmPerHour < 0.1) return AndroidColor.TRANSPARENT
        return when {
            mmPerHour < 0.5 -> AndroidColor.argb(155, 100, 190, 255)
            mmPerHour < 1.0 -> AndroidColor.argb(175, 55, 190, 120)
            mmPerHour < 2.0 -> AndroidColor.argb(190, 245, 220, 65)
            mmPerHour < 5.0 -> AndroidColor.argb(205, 245, 145, 45)
            mmPerHour < 10.0 -> AndroidColor.argb(220, 225, 65, 55)
            else -> AndroidColor.argb(230, 155, 65, 190)
        }
    }
}
