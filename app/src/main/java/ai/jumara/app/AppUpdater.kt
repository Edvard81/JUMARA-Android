package ai.jumara.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private data class AvailableUpdate(
    val versionName: String,
    val apkUrl: String,
    val notes: String
)

@Composable
internal fun AppUpdateChecker(checkRequest: Int, onStatusChange: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val preferences = remember { context.getSharedPreferences("jumara_app_updates", android.content.Context.MODE_PRIVATE) }
    var update by remember { mutableStateOf<AvailableUpdate?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(true) }
    var downloading by remember { mutableStateOf(false) }
    var openingSettings by remember { mutableStateOf(false) }

    fun launchInstaller(file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            message = "A telepítő megnyitása nem sikerült: ${it.localizedMessage ?: "ismeretlen hiba"}"
        }
    }

    fun requestInstallPermissionOrInstall(file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            openingSettings = true
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } else {
            launchInstaller(file)
        }
    }

    DisposableEffect(lifecycleOwner, downloadedApk, openingSettings) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && openingSettings) {
                openingSettings = false
                downloadedApk?.takeIf { it.exists() }?.let { file ->
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
                        launchInstaller(file)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(checkRequest) {
        checking = true
        if (checkRequest > 0) onStatusChange("Frissítések keresése folyamatban…")
        val result = runCatching {
            withContext(Dispatchers.IO) {
                val connection = (URL("https://api.github.com/repos/Edvard81/JUMARA-Android/releases/latest").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 10000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "JUMARA-Android-Updater")
                }
                try {
                    if (connection.responseCode !in 200..299) {
                        throw IllegalStateException("GitHub válasz: HTTP ${connection.responseCode}")
                    }
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val assets = json.optJSONArray("assets") ?: throw IllegalStateException("A kiadás nem tartalmaz letölthető APK-t.")
                    var apkUrl: String? = null
                    for (index in 0 until assets.length()) {
                        val asset = assets.getJSONObject(index)
                        if (asset.optString("name") == "app-release.apk") {
                            apkUrl = asset.optString("browser_download_url").takeIf { it.startsWith("https://") }
                            break
                        }
                    }
                    val versionName = json.optString("tag_name", "").removePrefix("v")
                    val installedVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
                    fun versionParts(value: String): List<Int> =
                        value.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
                    val latestParts = versionParts(versionName)
                    val installedParts = versionParts(installedVersion)
                    val isNewer = (0 until maxOf(latestParts.size, installedParts.size)).firstNotNullOfOrNull { index ->
                        val latestPart = latestParts.getOrElse(index) { 0 }
                        val installedPart = installedParts.getOrElse(index) { 0 }
                        if (latestPart != installedPart) latestPart > installedPart else null
                    } ?: false
                    if (isNewer && apkUrl != null) {
                        AvailableUpdate(versionName, apkUrl, json.optString("body", "").take(1200))
                    } else null
                } finally {
                    connection.disconnect()
                }
            }
        }
        result.onSuccess { found ->
            val dismissed = preferences.getString("dismissed_version", null)
            if (found != null) {
                onStatusChange("Új verzió érhető el: ${found.versionName}")
                if (checkRequest > 0 || dismissed != found.versionName) update = found
            } else {
                onStatusChange("A JUMARA naprakész.")
            }
        }.onFailure { error ->
            onStatusChange("A frissítésellenőrzés nem sikerült: ${error.localizedMessage ?: "hálózati vagy GitHub-hiba"}")
        }
        checking = false
    }

    val available = update

    // Download a published update automatically as soon as it is detected.
    // Android still requires the user to approve installation in the system installer.
    LaunchedEffect(available?.versionName) {
        val pending = available
        if (pending != null && downloadedApk == null && !downloading) {
            downloading = true
            message = "Az új verzió automatikus letöltése folyamatban…"
            try {
                val file = withContext(Dispatchers.IO) {
                    val connection = (URL(pending.apkUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15000
                        readTimeout = 30000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "JUMARA-Android-Updater")
                    }
                    try {
                        if (connection.responseCode !in 200..299) {
                            throw IllegalStateException("A letöltés sikertelen (HTTP ${connection.responseCode}).")
                        }
                        val folder = File(context.cacheDir, "updates").apply { mkdirs() }
                        val apk = File(folder, "jumara-${pending.versionName}.apk")
                        connection.inputStream.use { input ->
                            apk.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (apk.length() < 1_000_000L) {
                            apk.delete()
                            throw IllegalStateException("A letöltött APK fájl hibás vagy hiányos.")
                        }
                        apk
                    } finally {
                        connection.disconnect()
                    }
                }
                downloadedApk = file
                message = "A letöltés kész. Az Android telepítő megnyitása…"
                requestInstallPermissionOrInstall(file)
            } catch (error: Exception) {
                message = error.localizedMessage ?: "Az automatikus letöltés nem sikerült."
            } finally {
                downloading = false
            }
        }
    }

    if (available != null) {
        AlertDialog(
            onDismissRequest = {
                preferences.edit().putString("dismissed_version", available.versionName).apply()
                update = null
            },
            title = { Text("Új JUMARA.ai verzió érhető el") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("Telepített verzió: ${context.packageManager.getPackageInfo(context.packageName, 0).versionName}\nÚj verzió: ${available.versionName}")
                    if (available.notes.isNotBlank()) {
                        Text("\nKiadási megjegyzések:\n${available.notes}")
                    }
                    message?.let { Text("\n$it") }
                    if (downloading) Text("\nFrissítés letöltése folyamatban…")
                    if (downloadedApk != null) Text("\nA letöltés kész. Indítható a telepítés.")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = {
                        val existing = downloadedApk
                        if (existing != null && existing.exists()) {
                            requestInstallPermissionOrInstall(existing)
                        } else {
                            downloading = true
                            message = null
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        val connection = (URL(available.apkUrl).openConnection() as HttpURLConnection).apply {
                                            connectTimeout = 15000
                                            readTimeout = 30000
                                            instanceFollowRedirects = true
                                            setRequestProperty("User-Agent", "JUMARA-Android-Updater")
                                        }
                                        try {
                                            if (connection.responseCode !in 200..299) throw IllegalStateException("A letöltés sikertelen (HTTP ${connection.responseCode}).")
                                            val folder = File(context.cacheDir, "updates").apply { mkdirs() }
                                            val apk = File(folder, "jumara-${available.versionName}.apk")
                                            connection.inputStream.use { input ->
                                                apk.outputStream().use { output -> input.copyTo(output) }
                                            }
                                            if (apk.length() < 1_000_000L) {
                                                apk.delete()
                                                throw IllegalStateException("A letöltött APK fájl hibás vagy hiányos.")
                                            }
                                            apk
                                        } finally {
                                            connection.disconnect()
                                        }
                                    }
                                }.onSuccess { file ->
                                    downloadedApk = file
                                    message = null
                                }.onFailure { error ->
                                    message = error.localizedMessage ?: "A letöltés nem sikerült."
                                }
                                downloading = false
                            }
                        }
                    }
                ) {
                    Text(if (downloadedApk != null) "Telepítés" else "Letöltés és telepítés")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    preferences.edit().putString("dismissed_version", available.versionName).apply()
                    update = null
                }) { Text("Később") }
            }
        )
    }
}
