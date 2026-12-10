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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF173D2F)
private val Leaf = Color(0xFF79A943)
private val CanvasBg = Color(0xFFF4F6EF)
private val Ink = Color(0xFF1B2B22)
private val Muted = Color(0xFF78847A)
private val Pale = Color(0xFFEAF1E4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JumaraHome() }
    }
}

@Composable
private fun JumaraHome() {
    val context = LocalContext.current
    MaterialTheme {
        Scaffold(containerColor = CanvasBg) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Header()
                WeatherCard()
                Text("GAZDASÁGOD ÁTTEKINTÉSE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Card(
                    modifier = Modifier.fillMaxWidth().weight(1.18f).clickable {
                        Toast.makeText(context, "A parcellanyilvántartás következő fejlesztési modul.", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Forest)
                ) {
                    Column(Modifier.fillMaxSize().padding(17.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Map, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("PARCELLÁK", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Táblák, növényállapot és teendők", color = Color(0xFFD5E2D9), fontSize = 11.sp)
                            }
                            Text("›", color = Color.White, fontSize = 30.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ParcelMini("01", "Parcella", Modifier.weight(1f))
                            ParcelMini("02", "Parcella", Modifier.weight(1f))
                            ParcelMini("03", "Parcella", Modifier.weight(1f))
                        }
                        Text("Érintsd meg a parcellát a részletekért", color = Color(0xFFD5E2D9), fontSize = 11.sp)
                    }
                }
                Row(Modifier.weight(0.88f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionCard("Munkanapló", "Rövid bejegyzések\nés megfigyelések", Icons.Rounded.Today, Modifier.weight(1f)) {
                        Toast.makeText(context, "A munkanapló modul fejlesztése következik.", Toast.LENGTH_SHORT).show()
                    }
                    ActionCard("JUMARA AI", "Növény- és kártevő-\nfelismerés fotóról", Icons.Rounded.CameraAlt, Modifier.weight(1f)) {
                        Toast.makeText(context, "A fotóalapú felismerés bekötése következik.", Toast.LENGTH_SHORT).show()
                    }
                }
                Text("GYORS ELÉRÉS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickItem("Géppark", Icons.Rounded.Agriculture, Modifier.weight(1f)) { Toast.makeText(context, "Géppark – fejlesztés alatt.", Toast.LENGTH_SHORT).show() }
                    QuickItem("Készlet", Icons.Rounded.Inventory2, Modifier.weight(1f)) { Toast.makeText(context, "Készletek – fejlesztés alatt.", Toast.LENGTH_SHORT).show() }
                    QuickItem("Pénzügy", Icons.Rounded.AccountBalanceWallet, Modifier.weight(1f)) { Toast.makeText(context, "Pénzügyek – fejlesztés alatt.", Toast.LENGTH_SHORT).show() }
                    QuickItem("Iratok", Icons.Rounded.Description, Modifier.weight(1f)) { Toast.makeText(context, "Dokumentumok – fejlesztés alatt.", Toast.LENGTH_SHORT).show() }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
        ImageLogo()
        Spacer(Modifier.width(10.dp))
        Column {
            Text("JUMARA.ai", color = Forest, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text("OKOS GAZDASÁGIRÁNYÍTÁS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.NotificationsNone, contentDescription = "Értesítések", tint = Forest, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun ImageLogo() {
    Surface(shape = RoundedCornerShape(13.dp), color = Color.White, modifier = Modifier.size(48.dp)) {
        androidx.compose.foundation.Image(
            painter = painterResource(id = R.drawable.ic_jumis_foreground),
            contentDescription = "Jumis embléma",
            modifier = Modifier.padding(3.dp)
        )
    }
}

@Composable
private fun WeatherCard() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Color.White).padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Leaf, modifier = Modifier.size(27.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("HELYI IDŐJÁRÁS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text("Helyadat után pontos előrejelzés", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("— °C", color = Forest, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ParcelMini(number: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.12f)).padding(10.dp)) {
        Text(number, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Color(0xFFD5E2D9), fontSize = 9.sp)
    }
}

@Composable
private fun ActionCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.fillMaxSize().clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Pale), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(24.dp))
            }
            Column {
                Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Muted, fontSize = 10.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun QuickItem(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(21.dp))
        Text(title, color = Ink, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
