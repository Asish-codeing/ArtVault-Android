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
    // Do not rely on GitHub's /releases/latest alias: concurrent CI runs can
    // publish releases out of order. Select the highest stable v1.0.N tag.
    val connection = URL("https://api.github.com/repos/Asish-codeing/ArtVault-Android/releases?per_page=30")
        .openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("Accept", "application/vnd.github+json")
    connection.setRequestProperty("User-Agent", "ArtVault-Android-Updater")
    try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            error("Update server returned HTTP ${connection.responseCode}.")
        }
        val releases = org.json.JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
        var best: ArtVaultUpdate? = null
        for (index in 0 until releases.length()) {
            val release = releases.optJSONObject(index) ?: continue
            if (release.optBoolean("draft", false) || release.optBoolean("prerelease", false)) continue
            val tag = release.optString("tag_name")
            val match = Regex("^v1\\.0\\.(\\d+)$").matchEntire(tag) ?: continue
            val releaseNumber = match.groupValues[1].toLongOrNull() ?: continue
            if (best != null && releaseNumber <= (best.versionCode - 10000L)) continue
            val assets = release.optJSONArray("assets") ?: continue
            var apkUrl = ""
            var digest = ""
            for (assetIndex in 0 until assets.length()) {
                val asset = assets.optJSONObject(assetIndex) ?: continue
                if (asset.optString("name") == "app-release.apk") {
                    apkUrl = asset.optString("browser_download_url")
                    digest = asset.optString("digest").removePrefix("sha256:")
                    break
                }
            }
            if (!apkUrl.startsWith("https://github.com/Asish-codeing/ArtVault-Android/releases/download/")) continue
            if (!digest.matches(Regex("^[a-fA-F0-9]{64}$"))) continue
            best = ArtVaultUpdate(10000L + releaseNumber, tag.removePrefix("v"), apkUrl, digest.lowercase())
        }
        return best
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

    var checkFailed by remember { mutableStateOf(false) }

    suspend fun checkForUpdate() {
        checkFailed = false
        message = "Checking for the latest ArtVault version…"
        try {
            val latest = withContext(Dispatchers.IO) { readLatestArtVaultUpdate() }
                ?: error("The latest release or its verified APK could not be found.")
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val installedCode = if (Build.VERSION.SDK_INT >= 28) packageInfo.longVersionCode
                else {
                    @Suppress("DEPRECATION")
                    packageInfo.versionCode.toLong()
                }
            val installedName = packageInfo.versionName.orEmpty().removePrefix("v")
            fun versionParts(value: String) = value.split(".").mapNotNull { it.toIntOrNull() }
            val latestParts = versionParts(latest.versionName)
            val installedParts = versionParts(installedName)
            val nameComparison = if (latestParts.isNotEmpty() && installedParts.isNotEmpty()) {
                val count = maxOf(latestParts.size, installedParts.size)
                (0 until count).firstNotNullOfOrNull { index ->
                    val difference = (latestParts.getOrElse(index) { 0 }).compareTo(installedParts.getOrElse(index) { 0 })
                    difference.takeIf { it != 0 }
                } ?: 0
            } else null
            val needsUpdate = nameComparison?.let { it > 0 } ?: (latest.versionCode > installedCode)
            update = latest.takeIf { needsUpdate }
            checkFailed = false
            message = if (needsUpdate) "" else "ArtVault is already up to date."
            showDialog = needsUpdate
        } catch (error: Exception) {
            update = null
            checkFailed = true
            message = error.message ?: "Could not contact the update server. Check your internet connection."
            showDialog = true
        }
    }

    LaunchedEffect(Unit) { checkForUpdate() }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(if (checkFailed) "UPDATE CHECK FAILED" else "APP UPDATE REQUIRED") },
            text = {
                Column {
                    if (checkFailed) {
                        Text(message)
                    } else {
                        Text("A newer ArtVault version (${update!!.versionName}) is required. Download the latest official version to continue using ArtVault.")
                        if (message.isNotBlank()) Text(message)
                    }
                    if (downloading) CircularProgressIndicator()
                }
            },
            confirmButton = {
                if (checkFailed) {
                    androidx.compose.foundation.layout.Row {
                        Button(onClick = { scope.launch { checkForUpdate() } }) { Text("RETRY") }
                        Button(onClick = { showDialog = false }) { Text("CONTINUE") }
                    }
                } else {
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
                                    val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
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
                    }) { Text(if (downloading) "DOWNLOADING…" else "DOWNLOAD & INSTALL") }
                }
            },
        )
    }
}
