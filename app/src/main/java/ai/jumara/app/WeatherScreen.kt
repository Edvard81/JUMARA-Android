package ai.jumara.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val MeteoGreen = Color(0xFF173D2F)
private val MeteoMuted = Color(0xFF78847A)
private val MeteoPale = Color(0xFFEAF1E4)

private enum class MeteoTab(val label: String) {
    OVERVIEW("Áttekintés"), RADAR("Radar"), HOURLY("Óránként"), DAILY("16 nap"), AGRI("Agrár")
}

@SuppressLint("MissingPermission")
@Composable
fun WeatherScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onWeatherUpdated: (String, Int, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fused = remember { LocationServices.getFusedLocationProviderClient(context) }
    var snapshot by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var selectedTab by remember { mutableStateOf(MeteoTab.OVERVIEW) }
    var selectedName by remember { mutableStateOf("Aktuális tartózkodási hely") }
    var latitude by remember { mutableDoubleStateOf(0.0) }
    var longitude by remember { mutableDoubleStateOf(0.0) }
    var hasCoordinates by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("A helyi időjárás betöltéséhez helyhozzáférés szükséges.") }
    var savedPlaces by remember { mutableStateOf(WeatherRepository.loadPlaces(context)) }
    var showAddPlace by remember { mutableStateOf(false) }
    var placeName by remember { mutableStateOf("") }
    var placeLat by remember { mutableStateOf("") }
    var placeLon by remember { mutableStateOf("") }

    val loadAt: (Double, Double, String) -> Unit = { lat, lon, name ->
        latitude = lat
        longitude = lon
        hasCoordinates = true
        selectedName = name
        loading = true
        status = "Időjárási adatok frissítése…"
        scope.launch {
            try {
                val result = WeatherRepository.load(lat, lon)
                snapshot = result
                status = "Frissítve: ${result.time.replace('T', ' ')}"
                onWeatherUpdated("${result.temperature.toInt()}°", result.weatherCode, result.isDay)
            } catch (e: Exception) {
                status = "Az időjárási adatok most nem érhetők el. Ellenőrizd az internetkapcsolatot."
            } finally {
                loading = false
            }
        }
    }

    fun requestGps() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            status = "A helyhozzáférés engedélyezése szükséges."
            return
        }
        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    loadAt(location.latitude, location.longitude, "Aktuális tartózkodási hely")
                } else {
                    fused.lastLocation.addOnSuccessListener { last ->
                        if (last != null) loadAt(last.latitude, last.longitude, "Aktuális tartózkodási hely")
                        else status = "A GPS-helyzet még nem áll rendelkezésre. Próbáld újra a frissítést."
                    }.addOnFailureListener { status = "Nem sikerült lekérni a GPS-helyzetet." }
                }
            }
            .addOnFailureListener { status = "Nem sikerült lekérni a GPS-helyzetet." }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            requestGps()
        } else {
            status = "A helyhozzáférés nélkül a GPS-alapú időjárás nem használható. Választhatsz mentett parcellát is."
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) requestGps()
        else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(Color(0xFFF4F6EF)).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Vissza", tint = MeteoGreen) }
            Column(Modifier.weight(1f)) {
                Text("METEOROLÓGIAI ÁLLOMÁS", color = MeteoGreen, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text("JUMARA METEO", color = MeteoMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            IconButton(onClick = { if (hasCoordinates) loadAt(latitude, longitude, selectedName) else requestGps() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Frissítés", tint = MeteoGreen)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, tint = MeteoGreen, contentDescription = null)
                    Text("Időjárás helyszíne", color = MeteoGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { showAddPlace = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Parcella hozzáadása", tint = MeteoGreen)
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    FilterChip(
                        selected = selectedName == "Aktuális tartózkodási hely",
                        onClick = { requestGps() },
                        label = { Text("Jelenlegi hely") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    savedPlaces.forEach { place ->
                        FilterChip(
                            selected = selectedName == place.name,
                            onClick = { loadAt(place.latitude, place.longitude, place.name) },
                            label = { Text(place.name) }
                        )
                    }
                }
                Text(status, color = MeteoMuted, fontSize = 10.sp)
            }
        }

        if (loading && snapshot == null) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MeteoGreen, strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Időjárási adatok betöltése…", color = MeteoMuted, fontSize = 12.sp)
                }
            }
        }

        snapshot?.let { data ->
            WeatherHero(data)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MeteoTab.values().forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label, fontSize = 11.sp) }
                    )
                }
            }
            when (selectedTab) {
                MeteoTab.OVERVIEW -> OverviewContent(data)
                MeteoTab.RADAR -> RadarContent(data.latitude, data.longitude)
                MeteoTab.HOURLY -> HourlyContent(data)
                MeteoTab.DAILY -> DailyContent(data)
                MeteoTab.AGRI -> AgricultureContent(data)
            }
        }

        if (snapshot == null && !loading) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("A meteorológiai állomás használatra kész", color = MeteoGreen, fontWeight = FontWeight.Bold)
                    Text("Engedélyezd a helymeghatározást, vagy válassz egy mentett parcella-koordinátát.", color = MeteoMuted, fontSize = 12.sp)
                    Button(onClick = { requestGps() }, colors = ButtonDefaults.buttonColors(containerColor = MeteoGreen)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("GPS-helyzet lekérése")
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val uriHandler = LocalUriHandler.current
            Text(
                "Időjárási adatok: Open-Meteo.com",
                color = MeteoGreen,
                fontSize = 9.sp,
                modifier = Modifier.clickable { uriHandler.openUri("https://open-meteo.com/") }
            )
            Text(" · A modelladat nem helyszíni szenzormérés.", color = MeteoMuted, fontSize = 9.sp)
        }
    }

    if (showAddPlace) {
        AlertDialog(
            onDismissRequest = { showAddPlace = false },
            title = { Text("Parcella helyének mentése") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add meg a parcella nevét és koordinátáit. Később a Parcellák modul is ezt a helylistát használhatja.", fontSize = 12.sp, color = MeteoMuted)
                    OutlinedTextField(value = placeName, onValueChange = { placeName = it }, label = { Text("Parcella neve") }, singleLine = true)
                    OutlinedTextField(value = placeLat, onValueChange = { placeLat = it }, label = { Text("Szélesség (latitude)") }, singleLine = true)
                    OutlinedTextField(value = placeLon, onValueChange = { placeLon = it }, label = { Text("Hosszúság (longitude)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val lat = placeLat.replace(',', '.').toDoubleOrNull()
                    val lon = placeLon.replace(',', '.').toDoubleOrNull()
                    if (placeName.isNotBlank() && lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                        val place = SavedWeatherPlace(placeName.trim(), lat, lon)
                        WeatherRepository.savePlace(context, place)
                        savedPlaces = WeatherRepository.loadPlaces(context)
                        showAddPlace = false
                        placeName = ""; placeLat = ""; placeLon = ""
                        loadAt(lat, lon, place.name)
                    }
                }) { Text("Mentés") }
            },
            dismissButton = { TextButton(onClick = { showAddPlace = false }) { Text("Mégse") } }
        )
    }
}

@Composable
private fun WeatherHero(data: WeatherSnapshot) {
    Card(colors = CardDefaults.cardColors(containerColor = MeteoGreen), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(weatherDescription(data.weatherCode), color = Color(0xFFDCE9DF), fontSize = 13.sp)
                    Text("Aktuális időjárás", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                WeatherSymbol(data.weatherCode, data.isDay, Modifier.size(54.dp))
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${data.temperature.toInt()}°", color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.padding(bottom = 8.dp)) {
                    Text("Hőérzet ${data.feelsLike.toInt()}°", color = Color(0xFFE0E9E1), fontSize = 12.sp)
                    Text("Következő órában ${data.hourly.firstOrNull()?.precipitationProbability ?: 0}% csapadék", color = Color(0xFFE0E9E1), fontSize = 11.sp)
                }
            }
            HorizontalDivider(color = Color(0xFF527465))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                WeatherMetric(Icons.Rounded.WaterDrop, "${data.humidity}%", "Páratartalom")
                WeatherMetric(Icons.Rounded.Air, "${data.windKmh.toInt()} km/h", "Szél")
                WeatherMetric(Icons.Rounded.Thermostat, "${data.pressure.toInt()} hPa", "Légnyomás")
            }
        }
    }
}

@Composable
private fun WeatherMetric(icon: ImageVector, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = Color(0xFFB7D49E), modifier = Modifier.size(19.dp))
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color(0xFFD1DED4), fontSize = 9.sp)
    }
}

@Composable
private fun WeatherSymbol(code: Int, isDay: Boolean, modifier: Modifier = Modifier) {
    val icon = when {
        code == 0 -> Icons.Rounded.WbSunny
        code in 1..3 -> Icons.Rounded.Cloud
        code in 45..48 -> Icons.Rounded.Cloud
        code in 51..67 || code in 80..82 -> Icons.Rounded.WaterDrop
        code >= 95 -> Icons.Rounded.Cloud
        else -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.Cloud
    }
    Icon(icon, contentDescription = weatherDescription(code), tint = Color(0xFFFFD66B), modifier = modifier)
}

private fun weatherDescription(code: Int): String = when (code) {
    0 -> "Derült ég"
    1 -> "Többnyire derült"
    2 -> "Változóan felhős"
    3 -> "Borult"
    45, 48 -> "Köd"
    51, 53, 55 -> "Szitálás"
    56, 57 -> "Ónos szitálás"
    61, 63, 65 -> "Eső"
    66, 67 -> "Ónos eső"
    71, 73, 75, 77 -> "Havazás"
    80, 81, 82 -> "Zápor"
    85, 86 -> "Hózápor"
    95, 96, 99 -> "Zivatar"
    else -> "Változó idő"
}

@Composable
private fun OverviewContent(data: WeatherSnapshot) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionCard("Következő órák") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                data.hourly.take(12).forEach { hour ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(hour.time.takeLast(5), color = MeteoMuted, fontSize = 10.sp)
                        Text("${hour.temperature.toInt()}°", color = MeteoGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("☂ ${hour.precipitationProbability}%", color = Color(0xFF4A87A8), fontSize = 9.sp)
                        Text("${hour.windKmh.toInt()} km/h", color = MeteoMuted, fontSize = 9.sp)
                    }
                }
            }
        }
        SectionCard("Csapadék és szél") {
            InfoLine("Aktuális csapadék", "${String.format(Locale.getDefault(), "%.1f", data.precipitationMm)} mm")
            InfoLine("Széllökések", "${data.gustKmh.toInt()} km/h")
            InfoLine("Szélirány", "${data.windDirection}°")
            InfoLine("Hőérzet", "${data.feelsLike.toInt()} °C")
        }
    }
}

@Composable
private fun RadarContent(latitude: Double, longitude: Double) {
    SectionCard("Csapadékradar – aktuális radarkép") {
        Text("A térképen a legfrissebb elérhető radar-kép látható. Ez nem jövőbeli csapadék-előrejelzés.", color = MeteoMuted, fontSize = 10.sp)
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(330.dp),
            factory = { context ->
                WebView(context).apply {
                    webViewClient = WebViewClient()
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    setBackgroundColor(android.graphics.Color.WHITE)
                    val html = """
                        <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1.0">
                        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
                        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                        <style>html,body,#map{height:100%;margin:0;padding:0}</style></head><body><div id="map"></div>
                        <script>
                        const map=L.map('map').setView([$latitude,$longitude],8);
                        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:18,attribution:'© OpenStreetMap'}).addTo(map);
                        L.marker([$latitude,$longitude]).addTo(map).bindPopup('Kiválasztott hely').openPopup();
                        fetch('https://api.rainviewer.com/public/weather-maps.json').then(r=>r.json()).then(d=>{
                          const f=d.radar&&d.radar.past&&d.radar.past.length?d.radar.past[d.radar.past.length-1]:null;
                          if(f){L.tileLayer(d.host+f.path+'/256/{z}/{x}/{y}/2/1_1.png',{opacity:0.65,maxNativeZoom:7,attribution:'Radar: <a href="https://www.rainviewer.com/">RainViewer</a>'}).addTo(map);}
                        }).catch(()=>{});
                        </script></body></html>
                    """.trimIndent()
                    loadDataWithBaseURL("https://jumara.local/", html, "text/html", "UTF-8", null)
                }
            }
        )
        Text("A radarkép elérhetősége és frissítési gyakorisága a szolgáltatótól függ.", color = MeteoMuted, fontSize = 9.sp)
    }
}

@Composable
private fun HourlyContent(data: WeatherSnapshot) {
    SectionCard("Óránkénti előrejelzés – következő 24 óra") {
        data.hourly.forEach { hour ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(hour.time.takeLast(5), color = MeteoMuted, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                Text("${hour.temperature.toInt()}°", color = MeteoGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(42.dp))
                Column(Modifier.weight(1f)) {
                    LinearProgressIndicator(
                        progress = { hour.precipitationProbability / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = Color(0xFF5C9CC1),
                        trackColor = Color(0xFFE6EEF1)
                    )
                    Text("${hour.precipitationProbability}% · ${String.format(Locale.getDefault(), "%.1f", hour.precipitationMm)} mm", color = MeteoMuted, fontSize = 9.sp)
                }
                Text("${hour.windKmh.toInt()} km/h", color = MeteoMuted, fontSize = 10.sp, modifier = Modifier.width(58.dp))
            }
            HorizontalDivider(color = Color(0xFFE9EEE7))
        }
    }
}

@Composable
private fun DailyContent(data: WeatherSnapshot) {
    SectionCard("16 napos előrejelzés") {
        data.daily.forEach { day ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(day.date.takeLast(5), color = MeteoMuted, fontSize = 10.sp, modifier = Modifier.width(48.dp))
                WeatherSymbol(day.weatherCode, true, Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("${day.minTemperature.toInt()}° / ${day.maxTemperature.toInt()}°", color = MeteoGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(82.dp))
                Column(Modifier.weight(1f)) {
                    Text("${day.precipitationProbability}% · ${String.format(Locale.getDefault(), "%.1f", day.precipitationMm)} mm", color = Color(0xFF4A87A8), fontSize = 10.sp)
                    Text(weatherDescription(day.weatherCode), color = MeteoMuted, fontSize = 9.sp)
                }
                Text("${day.maxWindKmh.toInt()} km/h", color = MeteoMuted, fontSize = 9.sp)
            }
            HorizontalDivider(color = Color(0xFFE9EEE7))
        }
        Text("A 7–16. nap előrejelzése bizonytalanabb; a modelladatok naponta változhatnak.", color = MeteoMuted, fontSize = 9.sp)
    }
}

@Composable
private fun AgricultureContent(data: WeatherSnapshot) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionCard("Mezőgazdasági meteorológia") {
            InfoLine("ET₀ napi referencia-párolgás", data.et0?.let { "${String.format(Locale.getDefault(), "%.2f", it)} mm/nap" } ?: "Nincs adat")
            InfoLine("Talajhőmérséklet (0 cm)", data.soilTemperature?.let { "${String.format(Locale.getDefault(), "%.1f", it)} °C" } ?: "Nincs adat")
            InfoLine("Talajnedvesség (0–1 cm)", data.soilMoisture?.let { String.format(Locale.getDefault(), "%.3f m³/m³", it) } ?: "Nincs adat")
            InfoLine("Szélsebesség", "${data.windKmh.toInt()} km/h")
            InfoLine("Széllökés", "${data.gustKmh.toInt()} km/h")
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1E4)), shape = RoundedCornerShape(16.dp)) {
            Text(
                "A talaj- és párolgási értékek modellbecslések, nem a parcellán elhelyezett szenzor mérései. Permetezés előtt mindig ellenőrizd a készítmény címkéjét és a tényleges helyi körülményeket.",
                modifier = Modifier.padding(14.dp), color = MeteoGreen, fontSize = 11.sp, lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = MeteoGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MeteoMuted, fontSize = 11.sp)
        Text(value, color = MeteoGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
