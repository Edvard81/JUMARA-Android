package ai.jumara.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Today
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF173D2F)
private val ForestDeep = Color(0xFF102D23)
private val Leaf = Color(0xFF79A943)
private val Lime = Color(0xFFC5E58A)
private val CanvasBg = Color(0xFFF4F6EF)
private val Ink = Color(0xFF1B2B22)
private val Muted = Color(0xFF78847A)
private val Line = Color(0xFFE6EAE1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JumaraHome() }
    }
}

private data class HomeTile(val title: String, val subtitle: String, val kind: TileKind)
private enum class TileKind { PARCELS, LOG, DOCS, AI }

@Composable
private fun JumaraHome() {
    val context = LocalContext.current
    var selectedNav by remember { mutableIntStateOf(0) }
    val tiles = listOf(
        HomeTile("Parcellák", "Táblák és növényállapot", TileKind.PARCELS),
        HomeTile("Munkanapló", "Megfigyelések és elvégzett munkák", TileKind.LOG),
        HomeTile("Dokumentumok", "Számlák és iratok", TileKind.DOCS),
        HomeTile("JUMARA.ai", "Növény- és kártevőfelismerés", TileKind.AI)
    )
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Forest, secondary = Leaf, background = CanvasBg,
            surface = Color.White, onBackground = Ink, onSurface = Ink
        )
    ) {
        Scaffold(
            containerColor = CanvasBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 3.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    val nav = listOf(
                        Triple("Kezdőlap", Icons.Rounded.Home, 0),
                        Triple("Géppark", Icons.Rounded.Agriculture, 1),
                        Triple("Beállítások", Icons.Rounded.Today, 2),
                        Triple("Készletek", Icons.Rounded.Inventory2, 3),
                        Triple("Pénzügyek", Icons.Rounded.AttachMoney, 4)
                    )
                    nav.forEach { item ->
                        NavigationBarItem(
                            selected = selectedNav == item.third,
                            onClick = {
                                selectedNav = item.third
                                if (item.third != 0) Toast.makeText(
                                    context,
                                    "A(z) ${item.first} modul fejlesztése még hátravan.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            icon = { Icon(item.second, contentDescription = item.first) },
                            label = { Text(item.first, fontSize = 9.sp, maxLines = 1) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        ) { _ ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CanvasBg)
                    .padding(top = 26.dp, bottom = 4.dp)
            ) {
                val compact = maxHeight < 740.dp
                val side = if (maxWidth < 380.dp) 14.dp else 18.dp
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = side),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp)
                ) {
                    Header(modifier = Modifier.fillMaxWidth())
                    WeatherStrip(compact)
                    Text(
                        "A gazdaságod, egyetlen pillantással.",
                        color = Muted,
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp)
                    ) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            tiles.take(2).forEach { tile ->
                                HomeTileCard(tile, Modifier.weight(1f).fillMaxSize()) {
                                    val message = when (tile.kind) {
                                        TileKind.PARCELS -> "A parcella-nyilvántartás fejlesztése következik."
                                        TileKind.LOG -> "A munkanapló fejlesztése következik."
                                        TileKind.DOCS -> "A dokumentumkezelés fejlesztése következik."
                                        TileKind.AI -> "A fotós növény- és kártevőfelismerés fejlesztése következik."
                                    }
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            tiles.drop(2).forEach { tile ->
                                HomeTileCard(tile, Modifier.weight(1f).fillMaxSize()) {
                                    val message = if (tile.kind == TileKind.AI)
                                        "A fotós növény- és kártevőfelismerés fejlesztése következik."
                                    else "A dokumentumkezelés fejlesztése következik."
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        DailyPanel(compact, Modifier.weight(if (compact) 0.85f else 0.9f))
                    }
                    Text(
                        "A kezdőképernyő fejlesztői változat – a modulok fokozatosan válnak működőképessé.",
                        color = Muted,
                        fontSize = 9.sp,
                        lineHeight = 12.sp,
                        modifier = Modifier.padding(bottom = 3.dp),
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.height(54.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(43.dp).clip(RoundedCornerShape(13.dp)).background(Color.White),
            contentAlignment = Alignment.Center
        ) { JumisMark(Modifier.size(34.dp)) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("JUMARA.ai", color = Forest, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp)
            Text("OKOS GAZDASÁGIRÁNYÍTÁS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(39.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.NotificationsNone, contentDescription = "Értesítések", tint = Forest, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun JumisMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 43f
        val sy = size.height / 43f
        drawLine(Color.Black, androidx.compose.ui.geometry.Offset(9f*sx, 17f*sy), androidx.compose.ui.geometry.Offset(32f*sx, 3f*sy), strokeWidth = 3.2f*sx, cap = StrokeCap.Round)
        drawLine(Color.Black, androidx.compose.ui.geometry.Offset(15f*sx, 32f*sy), androidx.compose.ui.geometry.Offset(34f*sx, 20f*sy), strokeWidth = 3.2f*sx, cap = StrokeCap.Round)
    }
}

@Composable
private fun WeatherStrip(compact: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(horizontal = 13.dp, vertical = if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Leaf, modifier = Modifier.size(25.dp))
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text("HELYI IDŐJÁRÁS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text("Helyadat szükséges az előrejelzéshez", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("— °C", color = Forest, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeTileCard(tile: HomeTile, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val icon = when (tile.kind) {
        TileKind.PARCELS -> Icons.Rounded.Map
        TileKind.LOG -> Icons.Rounded.Today
        TileKind.DOCS -> Icons.Rounded.Description
        TileKind.AI -> Icons.Rounded.SmartToy
    }
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(Modifier.size(43.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFEDF4E6)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(25.dp))
            }
            Column {
                Text(tile.title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(tile.subtitle, color = Muted, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DailyPanel(compact: Boolean, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Forest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(if (compact) 12.dp else 15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("MAI TEENDŐK ÉS FIGYELMEZTETÉSEK", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = Lime, modifier = Modifier.size(18.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                DailyLine("Még nincs rögzített feladat", "A munkanapló és az ütemezés bekötése után jelennek meg itt a teendők.")
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x446F8A78)))
                DailyLine("Figyelmeztetések", "A parcella- és gépállapot-figyelés későbbi modul.")
            }
        }
    }
}

@Composable
private fun DailyLine(title: String, detail: String) {
    Column {
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(detail, color = Color(0xFFD5E2D9), fontSize = 9.sp, lineHeight = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
