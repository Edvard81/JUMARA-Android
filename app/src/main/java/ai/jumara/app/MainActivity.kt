package ai.jumara.app

import android.os.Bundle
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF183D32)
private val Leaf = Color(0xFF477A55)
private val Cream = Color(0xFFF4F5EF)
private val Ink = Color(0xFF1C2923)
private val Muted = Color(0xFF738078)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JumaraApp() }
    }
}

data class Module(val title: String, val subtitle: String, val icon: ImageVector)

@Composable
fun JumaraApp() {
    var selected by remember { mutableStateOf("Áttekintés") }
    val modules = listOf(
        Module("Parcellák", "Földterületek és kultúrák", Icons.Rounded.Map),
        Module("Időjárás", "Helyi előrejelzések", Icons.Rounded.Cloud),
        Module("Gazdaság", "Gépek és műveletek", Icons.Rounded.Agriculture),
        Module("Pénzügyek", "Költségek és bevételek", Icons.Rounded.Euro),
        Module("Raktár", "Készletek és anyagok", Icons.Rounded.Inventory2),
        Module("Dokumentumok", "Számlák és pályázatok", Icons.Rounded.Description),
        Module("Elemzések", "Adatok és kimutatások", Icons.Rounded.Analytics),
        Module("Beállítások", "Személyre szabás", Icons.Rounded.Settings)
    )

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Forest,
            secondary = Leaf,
            background = Cream,
            surface = Color.White,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).background(Forest, RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Agriculture, contentDescription = null, tint = Color.White, modifier = Modifier.size(29.dp))
                        }
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text("JUMARA.ai", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Forest)
                            Text("A gazdaságod, egy helyen", fontSize = 12.sp, color = Muted)
                        }
                        Spacer(Modifier.weight(1f))
                        Box(modifier = Modifier.size(40.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            Text("👨‍🌾", fontSize = 20.sp)
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text("Jó napot!", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("Lássuk, mi történik a gazdaságban.", fontSize = 14.sp, color = Muted)
                        Spacer(Modifier.height(18.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Forest)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("GAZDASÁGI ÁTTEKINTÉS", color = Color(0xFFBFD5C5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Minden adatod
átláthatóan.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 27.sp)
                                    Spacer(Modifier.height(7.dp))
                                    Text("Add hozzá az első parcelládat a kezdéshez.", color = Color(0xFFD9E6DD), fontSize = 12.sp)
                                }
                                Icon(Icons.Rounded.Agriculture, contentDescription = null, tint = Color(0xFFBFD5C5), modifier = Modifier.size(62.dp))
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Gazdasági modulok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.weight(1f))
                            Text("8 modul", fontSize = 11.sp, color = Muted)
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(modules.size) { index ->
                            val module = modules[index]
                            Card(
                                modifier = Modifier.fillMaxWidth().height(112.dp).clickable { selected = module.title },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Icon(module.icon, contentDescription = null, tint = Leaf, modifier = Modifier.size(25.dp))
                                    Column {
                                        Text(module.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                                        Text(module.subtitle, fontSize = 10.sp, color = Muted, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 22.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Áttekintés", "Parcellák", "Gazdaság", "Továbbiak").forEach { item ->
                        Column(
                            modifier = Modifier.clickable { selected = item }.padding(horizontal = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(item, color = if (selected == item) Forest else Muted, fontSize = 11.sp, fontWeight = if (selected == item) FontWeight.Bold else FontWeight.Normal)
                            if (selected == item) Box(Modifier.padding(top = 4.dp).size(5.dp).background(Leaf, CircleShape))
                        }
                    }
                }
            }
        }
    }
}
