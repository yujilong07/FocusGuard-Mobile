package com.example.focusguardmobile.enforcement

import android.content.Context
import com.example.focusguardmobile.data.AppPrefs
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.data.usage.UsageRepository
import com.example.focusguardmobile.domain.AccessDecision
import com.example.focusguardmobile.domain.RuleEvaluator
import com.example.focusguardmobile.notifications.Notifications
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalTime

/** Result of checking one app: its current rule and what to do. */
data class Evaluation(
    val packageName: String,
    val rule: RuleEntity?,
    val decision: AccessDecision
)

/**
 * Glue between Android and the pure RuleEvaluator. Used by both entry points:
 * a tap in the launcher (ViewModel) and an app opened any other way (accessibility service),
 * so both make exactly the same decision and write the same journal events.
 */
class AccessController(context: Context) {

    private val appContext = context.applicationContext
    private val repository = AppRepository(appContext)
    private val usage = UsageRepository(appContext)
    private val prefs = AppPrefs(appContext)

    suspend fun evaluate(packageName: String): Evaluation = withContext(Dispatchers.IO) {
        repository.applyDuePendingChanges()
        val rule = repository.getRuleForPackage(packageName)
        // usage is only needed (and only queried) when the rule has a daily limit
        val usedToday = if (rule?.dailyLimitMinutes != null) usage.usageTodayFor(packageName) else null
        val now = LocalTime.now()
        Evaluation(packageName, rule, RuleEvaluator.evaluate(rule, now.hour * 60 + now.minute, usedToday))
    }

    /** Writes one journal row. Mode and delay are a snapshot of the rule at this moment. */
    suspend fun log(
        packageName: String,
        rule: RuleEntity,
        state: AccessState,
        waitedSeconds: Int? = null,
        replacementPackage: String? = null
    ) = withContext(Dispatchers.IO) {
        repository.saveAccessEvent(
            packageName = packageName,
            typeOfState = state,
            ruleMode = rule.mode,
            // delay length only makes sense for DELAY rules; for others it stays null
            delaySeconds = if (rule.mode == RuleMode.DELAY) rule.delaySeconds else null,
            waitedSeconds = waitedSeconds,
            replacementPackage = replacementPackage
        )
    }

    /** REMINDER mode: "limit reached" notification, at most once per app per day. */
    suspend fun notifyLimitOnce(packageName: String, rule: RuleEntity) = withContext(Dispatchers.IO) {
        val today = UsageRepository.startOfToday()
        if (prefs.limitNotifiedDay(packageName) == today) return@withContext
        prefs.setLimitNotifiedDay(packageName, today)
        Notifications.showLimitReached(
            appContext,
            appLabel = repository.labelFor(packageName),
            limitMinutes = rule.dailyLimitMinutes ?: 0
        )
        log(packageName, rule, AccessState.LIMIT_REACHED)
    }
}
