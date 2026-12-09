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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
private val CanvasColor = Color(0xFFF4F6EF)
private val Ink = Color(0xFF1B2B22)
private val Muted = Color(0xFF78847A)
private val Line = Color(0xFFE6EAE1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JumaraHome() }
    }
}

private data class HomeAction(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color
)

@Composable
private fun JumaraHome() {
    val context = LocalContext.current
    var selectedNav by remember { mutableIntStateOf(0) }
    val actions = listOf(
        HomeAction("Parcellák", "Táblák és növényállapot", Icons.Rounded.Map, Color(0xFFE8F0DF)),
        HomeAction("Munkanapló", "Megfigyelések és munkák", Icons.Rounded.CalendarMonth, Color(0xFFEAF0E8)),
        HomeAction("Dokumentumok", "Számlák és iratok", Icons.Rounded.Description, Color(0xFFF2EDE1)),
        HomeAction("JUMARA.ai", "Kérdezz vagy küldj fotót", Icons.Rounded.SmartToy, Color(0xFFE8EFEA))
    )

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Forest,
            secondary = Leaf,
            background = CanvasColor,
            surface = Color.White,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Scaffold(
            containerColor = CanvasColor,
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 3.dp
                ) {
                    val navItems = listOf(
                        Triple("Kezdőlap", Icons.Rounded.Home, 0),
                        Triple("Géppark", Icons.Rounded.Agriculture, 1),
                        Triple("Beállítások", Icons.Rounded.Settings, 2),
                        Triple("Készletek", Icons.Rounded.Inventory2, 3),
                        Triple("Pénzügyek", Icons.Rounded.AccountBalanceWallet, 4)
                    )
                    navItems.forEach { item ->
                        NavigationBarItem(
                            selected = selectedNav == item.third,
                            onClick = {
                                selectedNav = item.third
                                if (item.third != 0) {
                                    val message = when (item.third) {
                                        1 -> "A géppark modul a következő fejlesztési lépés."
                                        2 -> "A beállítások modul a következő fejlesztési lépés."
                                        3 -> "A készletek modul a következő fejlesztési lépés."
                                        else -> "A pénzügyi modul a következő fejlesztési lépés."
                                    }
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            icon = { Icon(item.second, contentDescription = item.first) },
                            label = { Text(item.first, fontSize = 9.sp, maxLines = 1) },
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
                    .padding(horizontal = 16.dp)
            ) {
                Header()
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActionCard(actions[0], Modifier.weight(1f)) {
                                Toast.makeText(context, "A parcellák nyilvántartása a következő fejlesztési lépés.", Toast.LENGTH_SHORT).show()
                            }
                            ActionCard(actions[1], Modifier.weight(1f)) {
                                Toast.makeText(context, "A munkanapló fejlesztése a következő lépés.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActionCard(actions[2], Modifier.weight(1f)) {
                                Toast.makeText(context, "A dokumentumtár fejlesztése a következő lépés.", Toast.LENGTH_SHORT).show()
                            }
                            ActionCard(actions[3], Modifier.weight(1f)) {
                                Toast.makeText(context, "A JUMARA AI-funkció fejlesztése a következő lépés.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    DailyOverview(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .background(Color.White, RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0xFFF0F2EC)),
            contentAlignment = Alignment.Center
        ) {
            JumisMark(Modifier.size(31.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("JUMARA.ai", color = Forest, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp)
            Text("GAZDASÁGIRÁNYÍTÁS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Spacer(Modifier.weight(1f))
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(13.dp))
                .background(CanvasColor)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Leaf, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("—°", color = Forest, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Text("HELYI IDŐJÁRÁS", color = Muted, fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        }
    }
}

@Composable
private fun JumisMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.095f
        drawLine(
            color = Color(0xFF171A17),
            start = Offset(size.width * 0.20f, size.height * 0.56f),
            end = Offset(size.width * 0.69f, size.height * 0.13f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF171A17),
            start = Offset(size.width * 0.43f, size.height * 0.88f),
            end = Offset(size.width * 0.81f, size.height * 0.54f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ActionCard(action: HomeAction, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.height(112.dp),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(39.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(action.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(action.icon, contentDescription = null, tint = Forest, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp))
            }
            Column {
                Text(action.title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(action.subtitle, color = Muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DailyOverview(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Mai áttekintés", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Feladatok és fontos jelzések", color = Muted, fontSize = 10.sp)
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFF0F4E9))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("MA", color = Forest, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(13.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF5F7F2))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(35.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFE5EEDB)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Forest, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nincsenek rögzített feladatok", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("A beütemezett munkák itt jelennek meg.", color = Muted, fontSize = 9.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFF7E9))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFB77922), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Figyelmeztetések", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("A gépek és parcellák jelzései itt lesznek láthatók.", color = Muted, fontSize = 9.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A munkanaplóban rögzített megfigyelésekből feladatok készülhetnek.", color = Muted, fontSize = 9.sp, lineHeight = 13.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Leaf, modifier = Modifier.size(17.dp))
            }
        }
    }
}
