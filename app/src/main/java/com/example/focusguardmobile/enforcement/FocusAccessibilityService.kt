package com.example.focusguardmobile.enforcement

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.example.focusguardmobile.MainActivity
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.domain.AccessDecision
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Stage 3 of the spec: notices that a restricted app came to the foreground, no matter how it
 * was opened (launcher, notification, recents, another app) and sends the user to our
 * waiting / block screen.
 *
 * Why AccessibilityService and not UsageStats polling: it is told about every window change
 * immediately, with no polling loop -> instant reaction and no battery spent while idle.
 * It reads only the package and class name of the new window, never the screen content
 * (canRetrieveWindowContent = false in accessibility_service_config.xml).
 */
class FocusAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: AccessController
    private lateinit var repository: AppRepository

    /** Rules cached in memory: the event handler must not touch the database for every window. */
    private var rulesByPackage: Map<String, RuleEntity> = emptyMap()
    private var foregroundPackage: String? = null
    private var ignoredPackages: Set<String> = emptySet()
    private val activityCache = HashMap<ComponentName, Boolean>()

    private var checkJob: Job? = null
    private var limitJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        controller = AccessController(this)
        repository = AppRepository(this)

        // keyboards and the status bar draw windows on top of apps; they must not end a session
        val imm = getSystemService(InputMethodManager::class.java)
        ignoredPackages = setOf("com.android.systemui", "android") +
            imm.enabledInputMethodList.map { it.packageName }

        scope.launch {
            repository.getAllRules().collect { rules ->
                rulesByPackage = rules.associateBy { it.packageName }
            }
        }
        scope.launch(Dispatchers.IO) { repository.applyDuePendingChanges() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignoredPackages) return
        // dialogs, toasts and popups also send this event: only a real Activity is "an app opened"
        if (!isActivity(pkg, event.className?.toString())) return
        if (pkg == foregroundPackage) return
        onForegroundChanged(pkg)
    }

    private fun onForegroundChanged(pkg: String) {
        foregroundPackage = pkg
        checkJob?.cancel()
        limitJob?.cancel()

        // the user left the app they had access to -> next time they wait again
        if (!AccessSessions.isGranted(pkg)) AccessSessions.revoke()
        if (pkg == packageName) return

        val rule = rulesByPackage[pkg] ?: return
        if (AccessSessions.isGranted(pkg)) {
            watchLimit(pkg, rule)
            return
        }

        checkJob = scope.launch {
            val evaluation = controller.evaluate(pkg)
            if (foregroundPackage != pkg) return@launch // user already switched away
            val currentRule = evaluation.rule ?: return@launch
            when (val decision = evaluation.decision) {
                AccessDecision.NoRule -> Unit
                is AccessDecision.Open -> {
                    controller.log(pkg, currentRule, AccessState.ATTEMPTED)
                    controller.log(pkg, currentRule, AccessState.OPENED)
                    AccessSessions.grant(pkg)
                    if (decision.limitExceeded) controller.notifyLimitOnce(pkg, currentRule)
                    watchLimit(pkg, currentRule)
                }
                // the launcher logs ATTEMPTED and shows the right screen
                is AccessDecision.Delay, is AccessDecision.Block -> interceptInLauncher(pkg)
            }
        }
    }

    /**
     * While an app with a daily limit is open, re-check every 30 s. Runs only in that case,
     * so there is no background loop the rest of the time.
     */
    private fun watchLimit(pkg: String, rule: RuleEntity) {
        if (rule.dailyLimitMinutes == null) return
        limitJob = scope.launch {
            while (isActive) {
                delay(LIMIT_CHECK_MILLIS)
                if (foregroundPackage != pkg) break
                val evaluation = controller.evaluate(pkg)
                val currentRule = evaluation.rule ?: break
                when (val decision = evaluation.decision) {
                    is AccessDecision.Open ->
                        if (decision.limitExceeded) controller.notifyLimitOnce(pkg, currentRule)
                    is AccessDecision.Block -> {
                        AccessSessions.revoke()
                        interceptInLauncher(pkg)
                        break
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun interceptInLauncher(pkg: String) {
        val intent = Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_INTERCEPT_PACKAGE, pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    private fun isActivity(pkg: String, className: String?): Boolean {
        if (className == null) return false
        val component = ComponentName(pkg, className)
        return activityCache.getOrPut(component) {
            try {
                packageManager.getActivityInfo(component, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val LIMIT_CHECK_MILLIS = 30_000L
    }
}
