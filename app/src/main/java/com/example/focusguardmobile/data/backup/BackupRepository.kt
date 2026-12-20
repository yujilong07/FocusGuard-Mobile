package com.example.focusguardmobile.data.backup

import android.content.Context
import com.example.focusguardmobile.data.AppPrefs
import com.example.focusguardmobile.data.local.AppDatabase
import com.example.focusguardmobile.data.local.entity.AccessEvent
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupRepository(private val context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val prefs = AppPrefs(context)

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()

        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        // Export Rules
        val rules = db.ruleDao().getRulesList()
        val rulesArray = JSONArray()
        for (r in rules) {
            val obj = JSONObject().apply {
                put("packageName", r.packageName)
                put("mode", r.mode.name)
                put("delaySeconds", r.delaySeconds)
                put("windowStart", r.windowStart ?: JSONObject.NULL)
                put("windowEnd", r.windowEnd ?: JSONObject.NULL)
                put("replacementPackage", r.replacementPackage ?: JSONObject.NULL)
                put("dailyLimitMinutes", r.dailyLimitMinutes ?: JSONObject.NULL)
            }
            rulesArray.put(obj)
        }
        root.put("rules", rulesArray)

        // Export Hidden Packages
        val hiddenArr = JSONArray()
        prefs.hiddenPackages.forEach { hiddenArr.put(it) }
        root.put("hiddenPackages", hiddenArr)

        // Export Access Events
        val events = db.accessEventDao().getAllEvents()
        val eventsArr = JSONArray()
        for (e in events) {
            val obj = JSONObject().apply {
                put("id", e.id)
                put("packageName", e.packageName)
                put("time", e.time)
                put("typeOfState", e.typeOfState.name)
                put("ruleMode", e.ruleMode.name)
                put("isSent", e.isSent)
                put("delaySeconds", e.delaySeconds ?: JSONObject.NULL)
                put("waitedSeconds", e.waitedSeconds ?: JSONObject.NULL)
                put("replacementPackage", e.replacementPackage ?: JSONObject.NULL)
            }
            eventsArr.put(obj)
        }
        root.put("accessEvents", eventsArr)

        root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonString)

            // Restore Rules
            val rulesArr = root.optJSONArray("rules")
            if (rulesArr != null) {
                val rulesList = mutableListOf<RuleEntity>()
                for (i in 0 until rulesArr.length()) {
                    val obj = rulesArr.getJSONObject(i)
                    val rule = RuleEntity(
                        packageName = obj.getString("packageName"),
                        mode = RuleMode.valueOf(obj.getString("mode")),
                        delaySeconds = obj.optInt("delaySeconds", 60),
                        windowStart = obj.optString("windowStart").takeIf { it.isNotEmpty() },
                        windowEnd = obj.optString("windowEnd").takeIf { it.isNotEmpty() },
                        replacementPackage = obj.optString("replacementPackage").takeIf { it.isNotEmpty() },
                        dailyLimitMinutes = if (obj.has("dailyLimitMinutes") && !obj.isNull("dailyLimitMinutes")) obj.getInt("dailyLimitMinutes") else null
                    )
                    rulesList.add(rule)
                }
                rulesList.forEach { db.ruleDao().upsertRule(it) }
            }

            // Restore Hidden Packages
            val hiddenArr = root.optJSONArray("hiddenPackages")
            if (hiddenArr != null) {
                val hiddenSet = mutableSetOf<String>()
                for (i in 0 until hiddenArr.length()) {
                    hiddenSet.add(hiddenArr.getString(i))
                }
                prefs.hiddenPackages = hiddenSet
            }

            // Restore Access Events
            val eventsArr = root.optJSONArray("accessEvents")
            if (eventsArr != null) {
                val eventsList = mutableListOf<AccessEvent>()
                for (i in 0 until eventsArr.length()) {
                    val obj = eventsArr.getJSONObject(i)
                    val event = AccessEvent(
                        id = obj.getString("id"),
                        packageName = obj.getString("packageName"),
                        time = obj.getLong("time"),
                        typeOfState = AccessState.valueOf(obj.getString("typeOfState")),
                        ruleMode = RuleMode.valueOf(obj.getString("ruleMode")),
                        isSent = obj.optBoolean("isSent", false),
                        delaySeconds = if (obj.has("delaySeconds") && !obj.isNull("delaySeconds")) obj.getInt("delaySeconds") else null,
                        waitedSeconds = if (obj.has("waitedSeconds") && !obj.isNull("waitedSeconds")) obj.getInt("waitedSeconds") else null,
                        replacementPackage = obj.optString("replacementPackage").takeIf { it.isNotEmpty() }
                    )
                    eventsList.add(event)
                }
                db.accessEventDao().insertEvents(eventsList)
            }

            true
        } catch (_: Exception) {
            false
        }
    }
}
