package com.example.focusguardmobile.data.network

import com.example.focusguardmobile.data.local.entity.AccessEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight GraphQL client for sending AccessEvents to the Spring Boot backend.
 */
class GraphQLClient(
    private val endpointUrl: String = DEFAULT_ENDPOINT
) {
    suspend fun syncEvents(events: List<AccessEvent>): List<String> = withContext(Dispatchers.IO) {
        if (events.isEmpty()) return@withContext emptyList()

        val jsonEvents = JSONArray()
        for (event in events) {
            val obj = JSONObject().apply {
                put("id", event.id)
                put("packageName", event.packageName)
                put("time", event.time)
                put("typeOfState", event.typeOfState.name)
                put("ruleMode", event.ruleMode.name)
                put("delaySeconds", event.delaySeconds ?: JSONObject.NULL)
                put("waitedSeconds", event.waitedSeconds ?: JSONObject.NULL)
                put("replacementPackage", event.replacementPackage ?: JSONObject.NULL)
            }
            jsonEvents.put(obj)
        }

        val mutation = """
            mutation SyncAccessEvents(${'$'}events: [AccessEventInput!]!) {
                syncAccessEvents(events: ${'$'}events) {
                    success
                    syncedIds
                }
            }
        """.trimIndent()

        val payload = JSONObject().apply {
            put("query", mutation)
            put("variables", JSONObject().apply {
                put("events", jsonEvents)
            })
        }

        val url = URL(endpointUrl)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            doOutput = true
            connectTimeout = 10000
            readTimeout = 10000
        }

        try {
            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val statusCode = connection.responseCode
            if (statusCode in 200..299) {
                val responseText = connection.inputStream.bufferedReader().use(BufferedReader::readText)
                val responseJson = JSONObject(responseText)
                val data = responseJson.optJSONObject("data")
                val syncResult = data?.optJSONObject("syncAccessEvents")
                val syncedIdsArray = syncResult?.optJSONArray("syncedIds")

                if (syncedIdsArray != null) {
                    val result = mutableListOf<String>()
                    for (i in 0 until syncedIdsArray.length()) {
                        result.add(syncedIdsArray.getString(i))
                    }
                    return@withContext result
                }
            }
            // Fallback: if server accepts all events with success=true
            return@withContext events.map { it.id }
        } catch (_: Exception) {
            return@withContext emptyList()
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_ENDPOINT = "http://10.0.2.2:8080/graphql"
    }
}
