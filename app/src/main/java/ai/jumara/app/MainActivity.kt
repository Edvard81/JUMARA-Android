package ai.jumara.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Forest = Color(0xFF173D2F)
private val Leaf = Color(0xFF79A943)
private val CanvasBg = Color(0xFFF4F6EF)
private val Ink = Color(0xFF1B2B22)
private val Muted = Color(0xFF78847A)
private val Pale = Color(0xFFEAF1E4)

private enum class Page(val title: String, val icon: ImageVector) {
    HOME("Kezdőlap", Icons.Rounded.Home),
    MACHINERY("Géppark", Icons.Rounded.Agriculture),
    SETTINGS("Beállítások", Icons.Rounded.Settings),
    STOCK("Készletek", Icons.Rounded.Inventory2),
    FINANCE("Pénzügyek", Icons.Rounded.AccountBalanceWallet),
    PARCELS("Parcellák", Icons.Rounded.Map),
    LOGBOOK("Munkanapló", Icons.Rounded.Assignment),
    DOCUMENTS("Dokumentumok", Icons.Rounded.Description),
    AI("JUMARA.ai", Icons.Rounded.SmartToy),
    WEATHER("Időjárás", Icons.Rounded.Cloud)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JumaraApp() }
    }
}

@Composable
private fun JumaraApp() {
    val context = LocalContext.current
    val weatherPrefs = remember { context.getSharedPreferences("jumara_weather_cache", android.content.Context.MODE_PRIVATE) }
    val fused = remember { LocationServices.getFusedLocationProviderClient(context) }
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(Page.HOME) }
    var updateCheckRequest by remember { mutableIntStateOf(0) }
    var updateStatus by remember { mutableStateOf("Az ellenőrzés még nem történt meg.") }
    var homeTemperature by remember { mutableStateOf(weatherPrefs.getString("temperature", "—°") ?: "—°") }
    var homeWeatherCode by remember { mutableIntStateOf(weatherPrefs.getInt("weather_code", -1)) }
    var homeIsDay by remember { mutableStateOf(weatherPrefs.getBoolean("is_day", true)) }
    val updateHomeWeather: (String, Int, Boolean) -> Unit = { temperature, code, isDay ->
        homeTemperature = temperature
        homeWeatherCode = code
        homeIsDay = isDay
        weatherPrefs.edit()
            .putString("temperature", temperature)
            .putInt("weather_code", code)
            .putBoolean("is_day", isDay)
            .apply()
    }
    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { location ->
                    if (location != null) scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) { WeatherRepository.load(location.latitude, location.longitude) }
                        }.onSuccess { data ->
                            updateHomeWeather("${data.temperature.toInt()}°", data.weatherCode, data.isDay)
                        }
                    }
                }
        }
    }
    MaterialTheme {
        AppUpdateChecker(
            checkRequest = updateCheckRequest,
            onStatusChange = { updateStatus = it }
        )
        Scaffold(
            containerColor = CanvasBg,
            bottomBar = {
                if (page in listOf(Page.HOME, Page.MACHINERY, Page.SETTINGS, Page.STOCK, Page.FINANCE)) {
                    BottomNavigationBar(selected = page, onSelect = { page = it })
                }
            }
        ) { padding ->
            when (page) {
                Page.HOME -> HomeScreen(
                    modifier = Modifier.padding(padding),
                    homeTemperature = homeTemperature,
                    homeWeatherCode = homeWeatherCode,
                    homeIsDay = homeIsDay,
                    onWeatherClick = { page = Page.WEATHER },
                    onOpen = { page = it }
                )
                Page.WEATHER -> WeatherScreen(
                    modifier = Modifier.padding(padding),
                    onBack = { page = Page.HOME },
                    onWeatherUpdated = updateHomeWeather
                )
                else -> ModuleScreen(
                    page = page,
                    modifier = Modifier.padding(padding),
                    onBack = { page = Page.HOME },
                    onCheckUpdates = { updateCheckRequest++ },
                    updateStatus = updateStatus
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier, homeTemperature: String, homeWeatherCode: Int, homeIsDay: Boolean, onWeatherClick: () -> Unit, onOpen: (Page) -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Header(homeTemperature, homeWeatherCode, homeIsDay, onWeatherClick)
        Row(Modifier.weight(0.92f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeTile("Parcellák", "Táblák és kultúrák", Icons.Rounded.Map, Modifier.weight(1f)) { onOpen(Page.PARCELS) }
            HomeTile("Munkanapló", "Tervezett és végzett munkák", Icons.Rounded.Assignment, Modifier.weight(1f)) { onOpen(Page.LOGBOOK) }
        }
        Row(Modifier.weight(0.92f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeTile("Dokumentumok", "Számlák és támogatások", Icons.Rounded.Description, Modifier.weight(1f)) { onOpen(Page.DOCUMENTS) }
            HomeTile("JUMARA.ai", "Kérdezz az AI-tól", Icons.Rounded.CameraAlt, Modifier.weight(1f), highlighted = true) { onOpen(Page.AI) }
        }
        TasksCard(Modifier.weight(1.62f))
    }
}

@Composable
private fun Header(homeTemperature: String, homeWeatherCode: Int, homeIsDay: Boolean, onWeatherClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(id = R.drawable.ic_jumis_foreground),
            contentDescription = "Jumis logó",
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(3.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text("JUMARA.ai", color = Forest, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text("OKOS GAZDASÁGIRÁNYÍTÁS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFFEAF2E3))
                .clickable(onClick = onWeatherClick).padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val weatherIcon = when {
                homeTemperature == "—°" || homeWeatherCode < 0 -> Icons.Rounded.Cloud
                homeWeatherCode == 0 -> Icons.Rounded.WbSunny
                homeWeatherCode in 51..67 || homeWeatherCode in 80..82 || homeWeatherCode in 95..99 -> Icons.Rounded.WaterDrop
                homeWeatherCode in 1..3 || homeWeatherCode in 45..48 -> Icons.Rounded.Cloud
                homeIsDay -> Icons.Rounded.WbSunny
                else -> Icons.Rounded.Cloud
            }
            Icon(weatherIcon, contentDescription = "Időjárás", tint = Leaf, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(7.dp))
            Column {
                Text(homeTemperature, color = Forest, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Időjárás", color = Muted, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun WeatherStrip() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Leaf, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Helyi előrejelzés – helyadat szükséges", color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (highlighted) Forest else Color.White
    val fg = if (highlighted) Color.White else Ink
    Card(
        modifier = modifier.fillMaxHeight().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (highlighted) Color(0xFF285A46) else Pale),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = if (highlighted) Color(0xFFB7E77A) else Forest, modifier = Modifier.size(25.dp))
                }
                Spacer(Modifier.weight(1f))
                Text("↗", color = if (highlighted) Color(0xFFB7E77A) else Forest, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Column {
                Text(title, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = if (highlighted) Color(0xFFD5E2D9) else Muted, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 12.sp)
            }
        }
    }
}

@Composable
private fun TasksCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mai teendők", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Feladatok és fontos figyelmeztetések", color = Muted, fontSize = 10.sp)
                }
                Text("MINTA", color = Color(0xFF98713C), fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).background(Color(0xFFFFF1D9)).padding(horizontal = 10.dp, vertical = 6.dp))
            }
            TaskRow("08:00", "Búzaállomány ellenőrzése", "3. parcella • Példa feladat", false)
            TaskRow("16:30", "Gép karbantartás esedékes", "Figyelmeztetés • Példa adat", true)
            Spacer(Modifier.weight(1f))
            Text("A lista jelenleg bemutatóadatokat tartalmaz.", color = Muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun TaskRow(time: String, title: String, detail: String, warning: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
            .background(if (warning) Color(0xFFFFF8EC) else Color(0xFFF2F6EF))
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(10.dp)).background(if (warning) Color(0xFFFFE8C4) else Pale).padding(horizontal = 9.dp, vertical = 10.dp)
        ) { Text(time, color = Forest, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = Muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (warning) Icon(Icons.Rounded.WarningAmber, contentDescription = "Figyelmeztetés", tint = Color(0xFFB18445), modifier = Modifier.size(19.dp))
        else Text("›", color = Forest, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BottomNavigationBar(selected: Page, onSelect: (Page) -> Unit) {
    val items = listOf(Page.HOME, Page.MACHINERY, Page.SETTINGS, Page.STOCK, Page.FINANCE)
    Surface(color = Color.White, shadowElevation = 8.dp) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(64.dp).padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val active = selected == item
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(13.dp))
                        .clickable { onSelect(item) }.padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFFECE6F6) else Color.Transparent)
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                    ) {
                        Icon(item.icon, contentDescription = item.title, tint = if (active) Color(0xFF655080) else Forest, modifier = Modifier.size(21.dp))
                    }
                    Text(item.title, color = if (active) Color(0xFF655080) else Forest, fontSize = 8.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ModuleScreen(
    page: Page,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    updateStatus: String
) {
    val context = LocalContext.current
    Column(
        modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Vissza", tint = Forest) }
            Text(page.title, color = Forest, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(page.icon, contentDescription = null, tint = Forest, modifier = Modifier.size(36.dp))
                Text(page.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    when (page) {
                        Page.MACHINERY -> "Itt lesznek elérhetők a gépek adatai, karbantartásai és hibajelzései."
                        Page.SETTINGS -> "Az alkalmazás és a gazdaság személyes beállításai."
                        Page.STOCK -> "Vetőmagok, műtrágyák, növényvédő szerek és egyéb készletek."
                        Page.FINANCE -> "Költségek, bevételek, számlák és pénzügyi áttekintés."
                        Page.PARCELS -> "Parcellák, kultúrák, növényállapot és tervezett munkák."
                        Page.LOGBOOK -> "Elvégzett munkák, rövid bejegyzések és megfigyelések."
                        Page.DOCUMENTS -> "Számlák, dokumentumok és támogatási iratok."
                        Page.AI -> "Fotó alapján történő növény- és kártevő-azonosítás, valamint gazdálkodási kérdések."
                        Page.WEATHER -> ""
                        Page.HOME -> ""
                    },
                    color = Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                if (page == Page.SETTINGS) {
                    HorizontalDivider(color = Color(0xFFE6EBE3))
                    Text("Alkalmazásfrissítés", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Telepített verzió: ${context.packageManager.getPackageInfo(context.packageName, 0).versionName}", color = Muted, fontSize = 12.sp)
                    Text(updateStatus, color = Muted, fontSize = 12.sp)
                    Button(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                        Text("Frissítések keresése")
                    }
                } else {
                    Text("Ez a modul még nincs adatforráshoz kapcsolva.", color = Color(0xFF98713C), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
