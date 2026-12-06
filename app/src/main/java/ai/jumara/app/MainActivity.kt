package ai.jumara.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF173D2F)
private val ForestDeep = Color(0xFF102D23)
private val Leaf = Color(0xFF79A943)
private val Lime = Color(0xFFC5E58A)
private val Canvas = Color(0xFFF4F6EF)
private val Ink = Color(0xFF1B2B22)
private val Muted = Color(0xFF78847A)
private val Line = Color(0xFFE6EAE1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JumaraHome() }
    }
}

private data class HomeModule(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val tag: String = "HAMAROSAN"
)

@Composable
private fun JumaraHome() {
    val context = LocalContext.current
    var selectedNav by remember { mutableIntStateOf(0) }
    val modules = listOf(
        HomeModule("Parcellák", "Táblák, határok, kultúrák", Icons.Rounded.Map),
        HomeModule("Növénytermesztés", "Vetésterv és szezonok", Icons.Rounded.Spa),
        HomeModule("Munkanapló", "Elvégzett és tervezett munkák", Icons.Rounded.CalendarMonth),
        HomeModule("Gépek", "Erőgépek és munkagépek", Icons.Rounded.Agriculture),
        HomeModule("Időjárás", "Helyi előrejelzés táblánként", Icons.Rounded.Cloud),
        HomeModule("Készletek", "Raktár és inputanyagok", Icons.Rounded.Inventory2),
        HomeModule("Pénzügyek", "Költségek és bevételek", Icons.Rounded.AttachMoney),
        HomeModule("Dokumentumok", "Számlák és támogatások", Icons.Rounded.Description)
    )

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Forest,
            secondary = Leaf,
            background = Canvas,
            surface = Color.White,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
                    val navItems = listOf(
                        Triple("Kezdőlap", Icons.Rounded.Spa, 0),
                        Triple("Táblák", Icons.Rounded.Map, 1),
                        Triple("Napló", Icons.Rounded.CalendarMonth, 2),
                        Triple("Menü", Icons.Rounded.MoreHoriz, 3)
                    )
                    navItems.forEach { item ->
                        NavigationBarItem(
                            selected = selectedNav == item.third,
                            onClick = {
                                selectedNav = item.third
                                if (item.third != 0) {
                                    Toast.makeText(context, "Ez a rész a következő fejlesztési lépésben készül el.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            icon = { Icon(item.second, contentDescription = item.first) },
                            label = { Text(item.first, fontSize = 10.sp) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
            ) {
                Header()
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(12.dp))
                    Text("Jó napot!", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("A gazdaságod áttekintése egy helyen.", fontSize = 14.sp, color = Muted)
                    Spacer(Modifier.height(18.dp))
                    HeroCard(
                        onClick = {
                            Toast.makeText(context, "A gazdaság és a parcellák beállítása hamarosan érkezik.", Toast.LENGTH_SHORT).show()
                        }
                    )
                    Spacer(Modifier.height(22.dp))
                    SectionHeading("Gazdaságod állapota", "INDULÓ ÁTTEKINTÉS")
                    Spacer(Modifier.height(11.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Parcellák", "—", "Még nincs adat", Icons.Rounded.Map, Modifier.weight(1f))
                        StatCard("Terület", "— ha", "Még nincs adat", Icons.Rounded.Spa, Modifier.weight(1f))
                        StatCard("Feladatok", "—", "Még nincs adat", Icons.Rounded.CalendarMonth, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(23.dp))
                    SectionHeading("Gazdasági modulok", "8 MODUL")
                    Spacer(Modifier.height(11.dp))
                    modules.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { module ->
                                ModuleCard(
                                    module = module,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        Toast.makeText(context, "${module.title}: a funkció fejlesztése a következő szakaszban indul.", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(11.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    AssistantCard(
                        onClick = {
                            Toast.makeText(context, "A JUMARA AI-asszisztens későbbi fejlesztési modul.", Toast.LENGTH_SHORT).show()
                        }
                    )
                    Spacer(Modifier.height(22.dp))
                    Text(
                        "A JUMARA folyamatosan bővül. Az adataid és a gazdaságod saját nyilvántartása a következő fejlesztési lépésekben kerülnek be.",
                        color = Muted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(bottom = 18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(43.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Forest),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Spa, contentDescription = null, tint = Lime, modifier = Modifier.size(27.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column {
            Text("JUMARA.ai", color = Forest, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp)
            Text("OKOS GAZDASÁGIRÁNYÍTÁS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Canvas),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.NotificationsNone, contentDescription = "Értesítések", tint = Forest, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun HeroCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = Forest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Lime))
                    Spacer(Modifier.width(7.dp))
                    Text("JUMARA GAZDASÁGI KÖZPONT", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(13.dp))
                Text("Minden, ami a\ngazdaságodhoz kell.", color = Color.White, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Területek, munkák, gépek és pénzügyek – egyetlen alkalmazásban.", color = Color(0xFFD5E2D9), fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(17.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Lime)
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gazdaság beállítása", color = ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = ForestDeep, modifier = Modifier.size(16.dp))
                }
            }
            Icon(
                Icons.Rounded.Spa,
                contentDescription = null,
                tint = Color(0x224F8B61),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 12.dp)
                    .size(108.dp)
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, overline: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(overline, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    note: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(111.dp),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Icon(icon, contentDescription = null, tint = Leaf, modifier = Modifier.size(19.dp))
            Spacer(Modifier.height(7.dp))
            Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Forest)
            Text(title, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1)
            Text(note, fontSize = 8.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ModuleCard(module: HomeModule, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.height(123.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFEDF4E6)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(module.icon, contentDescription = null, tint = Forest, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFF1F3EE)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Text(module.tag, color = Muted, fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(module.title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(module.description, color = Muted, fontSize = 9.sp, lineHeight = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AssistantCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE9F0E2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Forest), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = Lime, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("JUMARA AI", color = Forest, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Text("A gazdaságod adataira épülő intelligens segítség.", color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
            }
            Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Forest, modifier = Modifier.size(19.dp))
        }
    }
}
