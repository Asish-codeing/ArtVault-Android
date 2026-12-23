package com.artvault.android

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private data class ArtVaultUpdate(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val sha256: String
)

private fun readLatestArtVaultUpdate(): ArtVaultUpdate? {
    val connection = URL("https://api.github.com/repos/Asish-codeing/ArtVault-Android/releases/latest")
        .openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 15000
    connection.setRequestProperty("Accept", "application/vnd.github+json")
    connection.setRequestProperty("User-Agent", "ArtVault-Android-Updater")
    try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            error("Update server returned HTTP ${connection.responseCode}.")
        }
        val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val tag = release.optString("tag_name")
        val match = Regex("^v1\\.0\\.(\\d+)$").matchEntire(tag) ?: return null
        val releaseNumber = match.groupValues[1].toLongOrNull() ?: return null
        val assets = release.optJSONArray("assets") ?: return null
        var apkUrl = ""
        var digest = ""
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            if (asset.optString("name") == "app-debug.apk") {
                apkUrl = asset.optString("browser_download_url")
                digest = asset.optString("digest").removePrefix("sha256:")
                break
            }
        }
        if (!apkUrl.startsWith("https://github.com/Asish-codeing/ArtVault-Android/releases/download/")) return null
        if (!digest.matches(Regex("^[a-fA-F0-9]{64}$"))) return null
        return ArtVaultUpdate(10000L + releaseNumber, tag.removePrefix("v"), apkUrl, digest.lowercase())
    } finally {
        connection.disconnect()
    }
}

private fun downloadAndVerifyArtVaultApk(update: ArtVaultUpdate, destination: File): File {
    val connection = URL(update.apkUrl).openConnection() as HttpURLConnection
    connection.instanceFollowRedirects = true
    connection.connectTimeout = 20000
    connection.readTimeout = 60000
    connection.setRequestProperty("User-Agent", "ArtVault-Android-Updater")
    try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            error("APK download failed (HTTP ${connection.responseCode}).")
        }
        if (connection.contentLengthLong > 100L * 1024L * 1024L) error("The update file is unexpectedly large.")
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        connection.inputStream.use { input ->
            FileOutputStream(destination).use { output ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 100L * 1024L * 1024L) error("The update file is too large.")
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                }
                output.fd.sync()
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!actual.equals(update.sha256, ignoreCase = true)) {
            destination.delete()
            error("Security check failed: APK checksum does not match.")
        }
        if (total < 4L || destination.inputStream().use { it.read() } != 0x50) {
            destination.delete()
            error("Downloaded file is not a valid APK archive.")
        }
        return destination
    } finally {
        connection.disconnect()
    }
}

@Composable
internal fun ArtVaultUpdateChecker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<ArtVaultUpdate?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val latest = withContext(Dispatchers.IO) {
            try { readLatestArtVaultUpdate() } catch (_: Exception) { null }
        }
        val installedCode = if (Build.VERSION.SDK_INT >= 28) {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
        }
        update = latest?.takeIf { it.versionCode > installedCode }
        if (update != null) showDialog = true
    }

    if (showDialog && update != null) {
        AlertDialog(
            onDismissRequest = { if (!downloading) showDialog = false },
            title = { Text("ArtVault update available") },
            text = {
                Column {
                    Text("Version ${update!!.versionName} is ready. The APK will be downloaded from the official ArtVault GitHub release and checked before installation.")
                    if (message.isNotBlank()) Text(message)
                    if (downloading) CircularProgressIndicator()
                }
            },
            confirmButton = {
                Button(enabled = !downloading, onClick = {
                    val selected = update ?: return@Button
                    scope.launch {
                        downloading = true
                        message = "Downloading and verifying the official APK…"
                        try {
                            val apk = withContext(Dispatchers.IO) {
                                val file = File(context.cacheDir, "artvault-update-${selected.versionCode}.apk")
                                downloadAndVerifyArtVaultApk(selected, file)
                            }
                            if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                                message = "Allow ArtVault to install updates on the next screen. Return here and tap Download & install again."
                                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                            } else {
                                val apkUri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    apk
                                )
                                val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                                    data = apkUri
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(installIntent)
                                showDialog = false
                            }
                        } catch (error: Exception) {
                            message = error.message ?: "Could not download the update. Please try again."
                        } finally {
                            downloading = false
                        }
                    }
                }) {
                    Text(if (downloading) "DOWNLOADING…" else "DOWNLOAD & INSTALL")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("LATER") }
            }
        )
    }
}
