package com.example.focusguardmobile.update

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val hasUpdate: Boolean,
    val latestVersionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

class AppUpdateManager(private val context: Context) {

    suspend fun checkForUpdates(endpointUrl: String = DEFAULT_UPDATE_URL): UpdateInfo = withContext(Dispatchers.IO) {
        try {
            val url = URL(endpointUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }

            if (connection.responseCode in 200..299) {
                val responseText = connection.inputStream.bufferedReader().use(BufferedReader::readText)
                val json = JSONObject(responseText)
                val latestVersion = json.optString("versionName", "1.1.0")
                val notes = json.optString("releaseNotes", "Покращено швидкодію, оновлено UI та додано фонову синхронізацію.")
                val download = json.optString("downloadUrl", "https://github.com")

                val currentVersion = getCurrentVersionName()
                val isNewer = compareVersions(latestVersion, currentVersion) > 0

                return@withContext UpdateInfo(
                    hasUpdate = isNewer,
                    latestVersionName = latestVersion,
                    releaseNotes = notes,
                    downloadUrl = download
                )
            }
        } catch (_: Exception) { }

        // Mock update info for demonstration if endpoint isn't reachable
        return@withContext UpdateInfo(
            hasUpdate = false,
            latestVersionName = getCurrentVersionName(),
            releaseNotes = "У вас встановлено найновішу версію.",
            downloadUrl = ""
        )
    }

    fun getCurrentVersionName(): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    private fun compareVersions(v1: String, v2: String): Int {
        val parts1 = v1.split(".").mapNotNull { it.toIntOrNull() }
        val parts2 = v2.split(".").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(parts1.size, parts2.size)
        for (i in 0 until maxLen) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1.compareTo(p2)
        }
        return 0
    }

    companion object {
        const val DEFAULT_UPDATE_URL = "http://10.0.2.2:8080/api/version"
    }
}
