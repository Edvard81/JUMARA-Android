package ai.jumara.weatherlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(232, 240, 233)
        window.navigationBarColor = android.graphics.Color.rgb(232, 240, 233)
        window.decorView.systemUiVisibility = 0
        setContent { WeatherLabScreen() }
    }
}

@Composable
private fun WeatherLabScreen() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFE8F0E9)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text("JUMARA", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF173D2F))
                    Text("Önálló időjárásmodul", fontSize = 18.sp, color = Color(0xFF287A55))
                    Text(
                        "Fejlesztői alapverzió – a radar-adatkapcsolat és a térkép külön tesztelhető környezetben készül.",
                        color = Color(0xFF526158),
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
