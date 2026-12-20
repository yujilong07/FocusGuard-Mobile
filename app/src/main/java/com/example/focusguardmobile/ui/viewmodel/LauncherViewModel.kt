package com.example.focusguardmobile.ui.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusguardmobile.Screen
import com.example.focusguardmobile.data.AppPrefs
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.data.RuleChangeResult
import com.example.focusguardmobile.data.StatsRepository
import com.example.focusguardmobile.data.TodayStats
import com.example.focusguardmobile.data.WeeklyReport
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.DigestNotification
import com.example.focusguardmobile.data.local.entity.PendingRuleChange
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.digest.DigestScheduler
import com.example.focusguardmobile.domain.AccessDecision
import com.example.focusguardmobile.enforcement.AccessController
import com.example.focusguardmobile.enforcement.AccessSessions
import com.example.focusguardmobile.enforcement.AppLauncher
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.permissions.PermissionChecker
import com.example.focusguardmobile.permissions.PermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The waiting or block screen currently shown instead of an app.
 * Lives in the ViewModel -> survives rotation; [delayStartedAt] uses the monotonic clock
 * (SystemClock.elapsedRealtime), so changing the phone's time doesn't shorten the wait.
 */
data class Interception(
    val packageName: String,
    val appLabel: String,
    val rule: RuleEntity,
    val decision: AccessDecision,
    val replacement: AppInfo? = null,
    val delayStartedAt: Long? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application){
    private val repository = AppRepository(application)
    private val stats = StatsRepository(application)
    private val controller = AccessController(application)
    private val permissions = PermissionChecker(application)
    private val prefs = AppPrefs(application)

    private fun <T> Flow<T>.stateWhileVisible(initial: T): StateFlow<T> =
        //statein listens to db while screen is active, when not - it stops to save battery
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    // ---------- Apps ----------

    //private mutable thread
    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    /** Every launchable app, hidden ones included (rules and pickers need them). */
    val allApps: StateFlow<List<AppInfo>> = _allApps.asStateFlow()

    val hiddenPackages: StateFlow<Set<String>> = prefs.hiddenPackagesFlow().stateWhileVisible(emptySet())

    /** What the launcher lists show: everything except hidden apps. */
    val apps: StateFlow<List<AppInfo>> = combine(_allApps, hiddenPackages) { all, hidden ->
        all.filter { it.packageName !in hidden }
    }.stateWhileVisible(emptyList())

    val pinnedApps: StateFlow<List<AppInfo>> = combine(repository.getPinnedAppsFlow(), hiddenPackages) { pinned, hidden ->
        pinned.filter { it.packageName !in hidden }
    }.stateWhileVisible(emptyList())

    val recentApps: StateFlow<List<AppInfo>> = combine(repository.getRecentAppsFlow(), hiddenPackages) { recent, hidden ->
        recent.filter { it.packageName !in hidden }
    }.stateWhileVisible(emptyList())

    private val _isDefaultLauncher = MutableStateFlow(false)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    // ---------- Rules ----------

    val rules: StateFlow<List<RuleEntity>> = repository.getAllRules().stateWhileVisible(emptyList())
    val pendingChanges: StateFlow<List<PendingRuleChange>> = repository.getPendingChanges().stateWhileVisible(emptyList())

    // ---------- Statistics ----------

    // +1 every time the launcher comes back to the screen: screen time is re-read then
    private val resumeTicks = MutableStateFlow(0L)
    private val minuteTicks: Flow<Long> = flow {
        var i = 0L
        while (true) {
            emit(i++)
            delay(60_000)
        }
    }
    private val refresh: Flow<Long> = combine(resumeTicks, minuteTicks) { a, b -> a + b }

    val todayStats: StateFlow<TodayStats> = stats.todayStats(refresh).stateWhileVisible(TodayStats())
    val weeklyReport: StateFlow<WeeklyReport?> = stats.weeklyReport(refresh).stateWhileVisible(null)

    // ---------- Digest ----------

    val digestPackages: StateFlow<Set<String>> = prefs.digestPackagesFlow().stateWhileVisible(emptySet())
    val digestHours: StateFlow<Set<Int>> = prefs.digestHoursFlow().stateWhileVisible(AppPrefs.DEFAULT_DIGEST_HOURS)
    val pendingDigest: StateFlow<List<DigestNotification>> = repository.pendingDigest().stateWhileVisible(emptyList())
    val lastDigest: StateFlow<List<DigestNotification>> =
        repository.deliveredDigestSince(System.currentTimeMillis() - 24 * 60 * 60 * 1000L).stateWhileVisible(emptyList())

    // ---------- Permissions, navigation, messages ----------

    private val _permissionState = MutableStateFlow(PermissionState())
    val permissionState: StateFlow<PermissionState> = _permissionState.asStateFlow()

    val onboardingDone: Boolean get() = prefs.onboardingDone

    /** One-off navigation requests from outside Compose (Home button, digest notification). */
    private val _navigation = MutableStateFlow<Screen?>(null)
    val navigation: StateFlow<Screen?> = _navigation.asStateFlow()

    /** Changes every time Home / Back is pressed on the launcher: the pager glides to the clock page. */
    private val _homeToken = MutableStateFlow(0)
    val homeToken: StateFlow<Int> = _homeToken.asStateFlow()

    /**
     * Changes every time the launcher comes back to the screen: MainActivity rebuilds the whole UI
     * from scratch on the clock page. Nothing left half-animated or half-scrolled from before.
     */
    private val _resetToken = MutableStateFlow(0)
    val resetToken: StateFlow<Int> = _resetToken.asStateFlow()

    // true when WE sent the user to a system screen (permissions, app info) and expect them back
    // exactly where they were, e.g. on the permissions list
    private var expectingReturn = false
    // survives rotation together with the ViewModel: tells a rotation apart from a real return
    private var startedBefore = false

    /** Short texts shown as a Toast ("rule saved", "relaxation in 24 h"). */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // ---------- Interception (waiting / block screen) ----------

    private val _interception = MutableStateFlow<Interception?>(null)
    val interception: StateFlow<Interception?> = _interception.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            loadAppsInternal()
            checkDefaultLauncherInternal()
            refreshPermissionsInternal()
            DigestScheduler.scheduleNext(getApplication())
        }
    }

    fun onResume() {
        expectingReturn = false
        viewModelScope.launch(Dispatchers.IO) {
            checkDefaultLauncherInternal()
            refreshPermissionsInternal()
            loadAppsInternal()
        }
        resumeTicks.value++
    }

    private suspend fun loadAppsInternal() {
        val installed = repository.getInstalledApps()
        withContext(Dispatchers.Main) {
            _allApps.value = installed
        }
    }

    private suspend fun checkDefaultLauncherInternal() {
        val isDefault = repository.isDefaultLauncher()
        withContext(Dispatchers.Main) {
            _isDefaultLauncher.value = isDefault
        }
    }

    private suspend fun refreshPermissionsInternal() {
        val state = permissions.check()
        withContext(Dispatchers.Main) {
            _permissionState.value = state
        }
    }

    private fun loadApps() {
        viewModelScope.launch(Dispatchers.IO) { loadAppsInternal() }
    }

    fun checkDefaultLauncher() {
        viewModelScope.launch(Dispatchers.IO) { checkDefaultLauncherInternal() }
    }

    fun openSetDefaultLauncherSettings() {
        repository.openSetDefaultLauncherSettings()
    }

    fun refreshPermissions() {
        viewModelScope.launch(Dispatchers.IO) { refreshPermissionsInternal() }
    }

    val permissionActions: PermissionChecker get() = permissions

    /**
     * The single entry point for opening an app: a tap in any list, a digest item, or a
     * request from the accessibility service. Decides, logs and either opens the app or
     * shows the waiting / block screen.
     */
    fun onAppRequested(packageName: String) {
        viewModelScope.launch {
            val evaluation = controller.evaluate(packageName)
            val rule = evaluation.rule
            if (rule == null) {
                openApp(packageName)
                return@launch
            }
            when (val decision = evaluation.decision) {
                AccessDecision.NoRule -> openApp(packageName)
                is AccessDecision.Open -> {
                    controller.log(packageName, rule, AccessState.ATTEMPTED)
                    controller.log(packageName, rule, AccessState.OPENED)
                    openApp(packageName)
                    if (decision.limitExceeded) controller.notifyLimitOnce(packageName, rule)
                }
                is AccessDecision.Delay, is AccessDecision.Block -> {
                    controller.log(packageName, rule, AccessState.ATTEMPTED)
                    val label = withContext(Dispatchers.IO) { repository.labelFor(packageName) }
                    val replacement = rule.replacementPackage
                        ?.takeIf { decision is AccessDecision.Block }
                        ?.let { pkg -> AppInfo(label = withContext(Dispatchers.IO) { repository.labelFor(pkg) }, packageName = pkg) }
                    _interception.value = Interception(
                        packageName = packageName,
                        appLabel = label,
                        rule = rule,
                        decision = decision,
                        replacement = replacement,
                        delayStartedAt = if (decision is AccessDecision.Delay) SystemClock.elapsedRealtime() else null
                    )
                }
            }
        }
    }

    /** Opens an app the user is allowed into right now and starts its access session. */
    private fun openApp(packageName: String) {
        AccessSessions.grant(packageName)
        viewModelScope.launch(Dispatchers.IO) { repository.recordAppLaunch(packageName) }
        AppLauncher.launch(getApplication(), packageName)
    }

    // Each of these first takes the interception away, so a second call
    // (timer tick during the exit animation, ON_STOP after launching, double tap) does nothing.
    private fun takeInterception(predicate: (AccessDecision) -> Boolean): Interception? {
        val current = _interception.value ?: return null
        if (!predicate(current.decision)) return null
        _interception.value = null
        return current
    }

    private fun waitedSeconds(i: Interception): Int? =
        i.delayStartedAt?.let { ((SystemClock.elapsedRealtime() - it) / 1000).toInt() }

    fun onDelayFinished() {
        val i = takeInterception { it is AccessDecision.Delay } ?: return
        val waited = waitedSeconds(i)
        viewModelScope.launch { controller.log(i.packageName, i.rule, AccessState.OPENED, waitedSeconds = waited) }
        openApp(i.packageName)
    }

    fun onDelayCancelled() {
        val i = takeInterception { it is AccessDecision.Delay } ?: return
        val waited = waitedSeconds(i)
        viewModelScope.launch { controller.log(i.packageName, i.rule, AccessState.DECLINED_ON_DELAY, waitedSeconds = waited) }
    }

    fun onBlockDismissed() {
        val i = takeInterception { it is AccessDecision.Block } ?: return
        viewModelScope.launch { controller.log(i.packageName, i.rule, AccessState.DECLINED_ON_BLOCK) }
    }

    fun onReplacementChosen() {
        val current = _interception.value ?: return
        val replacement = current.replacement ?: return
        val i = takeInterception { it is AccessDecision.Block } ?: return
        viewModelScope.launch {
            controller.log(i.packageName, i.rule, AccessState.REPLACEMENT_OPENED, replacementPackage = replacement.packageName)
        }
        openApp(replacement.packageName)
    }

    /** Home button while the launcher is already open: refuse whatever was shown, go to page 1. */
    fun onHomePressed() {
        onDelayCancelled()
        onBlockDismissed()
        _navigation.value = Screen.MAIN_PAGER
        _homeToken.value++
    }

    /** Call right before opening a system settings page that should bring the user back here. */
    fun expectReturn() {
        expectingReturn = true
    }

    /**
     * MainActivity.onStart. [firstStartOfActivity] = this Activity object starts for the first time
     * (new launch, or re-created after rotation).
     */
    fun onLauncherStarted(firstStartOfActivity: Boolean) {
        val isRotation = firstStartOfActivity && startedBefore
        startedBefore = true
        if (isRotation) return
        if (expectingReturn) {
            expectingReturn = false
            return
        }
        _resetToken.value++
    }

    /** System Back on the launcher's main screen: never leave, just go to the clock page. */
    fun onBackOnMainScreen() {
        _homeToken.value++
    }

    fun requestScreen(screen: Screen) {
        _navigation.value = screen
    }

    fun consumeNavigation() {
        _navigation.value = null
    }

    fun completeOnboarding() {
        prefs.onboardingDone = true
    }

    // ---------- Rules ----------

    fun saveRule(rule: RuleEntity){
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.requestRuleChange(rule) }
            _messages.tryEmit(
                when (result) {
                    RuleChangeResult.Applied -> "Правило діє одразу"
                    is RuleChangeResult.Scheduled -> "Це послаблення. Воно набуде чинності ${formatMoment(result.effectiveAt)}"
                }
            )
        }
    }

    fun deleteRule(packageName: String){
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.requestRuleDeletion(packageName) }
            if (result is RuleChangeResult.Scheduled) {
                _messages.tryEmit("Правило буде видалено ${formatMoment(result.effectiveAt)}")
            }
        }
    }

    fun cancelPendingChange(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.cancelPendingChange(packageName) }
    }

    // ---------- Pinned / hidden ----------

    fun pinApp(packageName: String){
        viewModelScope.launch(Dispatchers.IO){repository.pinApp(packageName)}
    }

    fun unpinApp(packageName: String){
        viewModelScope.launch(Dispatchers.IO){
            repository.unpinApp(packageName)
        }
    }

    fun hideApp(packageName: String) {
        prefs.hiddenPackages = prefs.hiddenPackages + packageName
        _messages.tryEmit("Застосунок приховано. Повернути: Налаштування → Приховані")
    }

    fun unhideApp(packageName: String) {
        prefs.hiddenPackages = prefs.hiddenPackages - packageName
    }

    // ---------- Digest ----------

    fun addDigestApp(packageName: String) {
        prefs.digestPackages = prefs.digestPackages + packageName
        DigestScheduler.scheduleNext(getApplication())
    }

    fun removeDigestApp(packageName: String) {
        prefs.digestPackages = prefs.digestPackages - packageName
        DigestScheduler.scheduleNext(getApplication())
    }

    fun toggleDigestHour(hour: Int) {
        val hours = prefs.digestHours
        // at least one delivery hour must stay, otherwise notifications would be held forever
        val updated = if (hour in hours) hours - hour else hours + hour
        if (updated.isEmpty()) {
            _messages.tryEmit("Потрібна хоча б одна година доставки")
            return
        }
        prefs.digestHours = updated
        DigestScheduler.scheduleNext(getApplication())
    }

    fun deliverDigestNow() {
        viewModelScope.launch(Dispatchers.IO) { DigestScheduler.deliverNow(getApplication()) }
    }

    private fun formatMoment(millis: Long): String {
        val dateTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val time = dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        return when (dateTime.toLocalDate()) {
            LocalDate.now() -> "сьогодні о $time"
            LocalDate.now().plusDays(1) -> "завтра о $time"
            else -> dateTime.format(DateTimeFormatter.ofPattern("d MMMM 'о' HH:mm", Locale.forLanguageTag("uk")))
        }
    }
}
