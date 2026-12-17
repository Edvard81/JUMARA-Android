package ai.jumara.weatherlab

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val updateAvailable = mutableStateOf<WeatherUpdate?>(null)
    private val updateError = mutableStateOf<String?>(null)
    private var downloadId: Long = -1L
    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != downloadId) return
            val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            manager.query(DownloadManager.Query().setFilterById(downloadId)).use { cursor ->
                if (cursor.moveToFirst() && cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL) {
                    val apkUri = manager.getUriForDownloadedFile(downloadId) ?: return
                    startActivity(Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(apkUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    })
                } else updateError.value = "A letöltés nem sikerült. Ellenőrizd az internetkapcsolatot, majd próbáld újra."
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ContextCompat.registerReceiver(this, downloadReceiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), ContextCompat.RECEIVER_NOT_EXPORTED)
        window.decorView.systemUiVisibility = (android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        setContent {
            RadarScreen(latitude = 45.80, longitude = 20.13, onBack = { finish() })
            updateAvailable.value?.let { item ->
                AlertDialog(onDismissRequest = { updateAvailable.value = null },
                    title = { Text("Új Weather Lab-verzió érhető el") },
                    text = { Text("Elérhető a ${item.label} verzió. Szeretnéd most letölteni és telepíteni?") },
                    confirmButton = { TextButton(onClick = { updateAvailable.value = null; downloadUpdate(item) }) { Text("Letöltés és telepítés") } },
                    dismissButton = { TextButton(onClick = { updateAvailable.value = null }) { Text("Később") } })
            }
            updateError.value?.let { message ->
                AlertDialog(onDismissRequest = { updateError.value = null }, title = { Text("Frissítés") }, text = { Text(message) },
                    confirmButton = { TextButton(onClick = { updateError.value = null }) { Text("Rendben") } })
            }
        }
        checkForUpdates()
    }

    private fun checkForUpdates() {
        Thread {
            try {
                val latest = WeatherUpdateChecker.latest() ?: return@Thread
                if (latest.buildNumber > BuildConfig.WEATHER_BUILD_NUMBER) runOnUiThread { updateAvailable.value = latest }
            } catch (_: Exception) { /* Offline: app remains usable; retry next launch. */ }
        }.start()
    }

    private fun downloadUpdate(item: WeatherUpdate) {
        try {
            val request = DownloadManager.Request(Uri.parse(item.apkUrl))
                .setTitle("JUMARA Weather Lab ${item.label}")
                .setDescription("Frissítés letöltése")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "JUMARA-Weather-Lab-${item.buildNumber}.apk")
            downloadId = (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        } catch (_: Exception) { updateError.value = "A letöltést nem sikerült elindítani." }
    }

    override fun onDestroy() {
        try { unregisterReceiver(downloadReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }
}
