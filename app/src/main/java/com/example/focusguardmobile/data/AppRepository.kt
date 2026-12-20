package com.example.focusguardmobile.data

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.example.focusguardmobile.data.local.AppDatabase
import com.example.focusguardmobile.data.local.entity.AccessEvent
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.DigestNotification
import com.example.focusguardmobile.data.local.entity.PendingRuleChange
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.data.local.entity.PinnedAppEntity
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RecentAppEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.domain.RuleStrictness
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** Result of saving a rule: applied right away, or waiting 24 h because it is a relaxation. */
sealed interface RuleChangeResult {
    data object Applied : RuleChangeResult
    data class Scheduled(val effectiveAt: Long) : RuleChangeResult
}

//class to access all apps in launcher

class AppRepository(private val context: Context){
    private val database = AppDatabase.getDatabase(context)
    private val pinnedAppDao = database.pinnedAppDao()
    private val ruleDao = database.ruleDao()
    private val recentAppDao = database.recentAppDao()
    private val accessEventDao = database.accessEventDao()
    private val pendingDao = database.pendingRuleChangeDao()
    private val digestDao = database.digestDao()

    private var cachedApps: List<AppInfo>? = null
    private var cacheTimestamp: Long = 0L
    private val CACHE_TTL = 30_000L // 30 seconds

    fun getInstalledApps(forceRefresh: Boolean = false): List<AppInfo>{
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedApps != null && (now - cacheTimestamp < CACHE_TTL)) {
            return cachedApps!!
        }
        val packageManager = context.packageManager
        //creating request - searching for apps with icons
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        //request
        val resolveInfoList = packageManager.queryIntentActivities(intent,0)

        //converting sys data to list appinfo
        val appList = resolveInfoList.map{resolveInfo -> AppInfo(
            label = resolveInfo.loadLabel(packageManager).toString(),
            packageName = resolveInfo.activityInfo.packageName,
            icon = resolveInfo.loadIcon(packageManager)
        )}
        val result = appList
            .filter {it.packageName != context.packageName}
            .distinctBy { it.packageName } // some apps have two launcher icons
            .sortedBy { it.label.lowercase() }

        cachedApps = result
        cacheTimestamp = now
        return result
    }

    fun getAppInfo(packageName: String): AppInfo? {
        return getInstalledApps().find { it.packageName == packageName } ?: try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            AppInfo(
                label = appInfo.loadLabel(pm).toString(),
                packageName = packageName,
                icon = appInfo.loadIcon(pm)
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Human name of an app, also for apps that have no launcher icon. */
    fun labelFor(packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    // Checks if FocusGuard is currently set as the default home launcher
    fun isDefaultLauncher(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // For Android 10+ (API 29+), RoleManager checks if our app holds ROLE_HOME
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else {
            val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
            val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolveInfo?.activityInfo?.packageName == context.packageName
        }
    }

    // Opens Android system settings for default home app selection
    fun openSetDefaultLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }

    //all pinned apps in normal way to read
    fun getPinnedAppsFlow(): Flow<List<AppInfo>> {
        return pinnedAppDao.getPinnedApps().map { pinnedEntities ->
            pinnedEntities.mapNotNull { entity -> getAppInfo(entity.packageName) }
        }
    }

    fun getAllRules(): Flow<List<RuleEntity>> = ruleDao.getAllRules()

    // Recently opened apps, newest first. Uninstalled apps are skipped.
    fun getRecentAppsFlow(limit: Int = 5): Flow<List<AppInfo>> {
        return recentAppDao.getRecentApps(limit).map { recentEntities ->
            recentEntities.mapNotNull { entity -> getAppInfo(entity.packageName) }
        }
    }

    suspend fun recordAppLaunch(packageName: String) {
        recentAppDao.upsert(RecentAppEntity(packageName, System.currentTimeMillis()))
    }

    suspend fun pinApp(packageName: String, orderIndex: Int = 0){
        pinnedAppDao.pinApp(PinnedAppEntity(packageName,orderIndex))
    }

    suspend fun unpinApp(packageName: String){
        pinnedAppDao.unpinApp(packageName)
    }

    suspend fun getRuleForPackage(packageName: String) : RuleEntity? {
        return ruleDao.getRuleForPackage(packageName)
    }

    // ---------- Rules with settings asymmetry ----------

    fun getPendingChanges(): Flow<List<PendingRuleChange>> = pendingDao.getAll()

    /**
     * Stricter (or equal) -> saved at once, and any waiting relaxation is dropped.
     * Looser -> stored as a pending change that becomes active in 24 h.
     */
    suspend fun requestRuleChange(newRule: RuleEntity): RuleChangeResult {
        val current = ruleDao.getRuleForPackage(newRule.packageName)
        return if (RuleStrictness.isStricterOrEqual(current, newRule)) {
            ruleDao.upsertRule(newRule)
            pendingDao.delete(newRule.packageName)
            RuleChangeResult.Applied
        } else {
            val now = System.currentTimeMillis()
            val effectiveAt = now + RuleStrictness.RELAX_DELAY_MILLIS
            pendingDao.upsert(PendingRuleChange.update(newRule, now, effectiveAt))
            RuleChangeResult.Scheduled(effectiveAt)
        }
    }

    /** Deleting a rule is always a relaxation -> scheduled. */
    suspend fun requestRuleDeletion(packageName: String): RuleChangeResult {
        val current = ruleDao.getRuleForPackage(packageName) ?: return RuleChangeResult.Applied
        val now = System.currentTimeMillis()
        val effectiveAt = now + RuleStrictness.RELAX_DELAY_MILLIS
        pendingDao.upsert(PendingRuleChange.deletion(current, now, effectiveAt))
        return RuleChangeResult.Scheduled(effectiveAt)
    }

    suspend fun cancelPendingChange(packageName: String) {
        pendingDao.delete(packageName)
    }

    /** Applies every relaxation whose 24 h have passed. Cheap: safe to call often. */
    suspend fun applyDuePendingChanges() {
        for (change in pendingDao.getDue(System.currentTimeMillis())) {
            val rule = change.toRule()
            if (rule == null) ruleDao.deleteRule(change.packageName) else ruleDao.upsertRule(rule)
            pendingDao.delete(change.packageName)
        }
    }

    // ---------- Journal ----------

    fun countDeclinesForDay() : Flow<Int>{
        val startOfDay = LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return accessEventDao.getDeclinedOnDelay(startOfDay)
    }

    fun eventsSince(since: Long): Flow<List<AccessEvent>> = accessEventDao.observeSince(since)

    fun lastStrictOpen(): Flow<Long?> = accessEventDao.observeLastStrictOpen()

    suspend fun saveAccessEvent(
        packageName: String,
        typeOfState: AccessState,
        ruleMode: RuleMode,
        delaySeconds: Int? = null,
        waitedSeconds: Int? = null,
        replacementPackage: String? = null){
        val accEvent = AccessEvent(
            id = UUID.randomUUID().toString(),
            packageName = packageName,
            time = System.currentTimeMillis(),
            typeOfState = typeOfState,
            ruleMode = ruleMode,
            delaySeconds = delaySeconds,
            waitedSeconds = waitedSeconds,
            replacementPackage = replacementPackage
            // isSent is omitted -> default false from the Entity
        )
        accessEventDao.insertAccessEvent(accEvent)
    }

    // ---------- Notification digest ----------

    fun pendingDigest(): Flow<List<DigestNotification>> = digestDao.observePending()

    fun deliveredDigestSince(since: Long): Flow<List<DigestNotification>> = digestDao.observeDeliveredSince(since)

    suspend fun saveDigestNotification(notification: DigestNotification) = digestDao.insert(notification)

    suspend fun takePendingDigest(): List<DigestNotification> {
        val pending = digestDao.getPending()
        if (pending.isNotEmpty()) digestDao.markDelivered(pending.map { it.id })
        // keep a week of history, older rows are useless
        digestDao.deleteOlderThan(System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L)
        return pending
    }

    /** When FocusGuard was installed: start of the streak if nothing was ever opened. */
    fun installTime(): Long = try {
        context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
    } catch (_: PackageManager.NameNotFoundException) {
        System.currentTimeMillis()
    }
}
