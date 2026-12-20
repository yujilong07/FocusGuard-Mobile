package com.example.focusguardmobile

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusguardmobile.domain.AccessDecision
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppActionsBottomSheet
import com.example.focusguardmobile.ui.components.AppPickerBottomSheet
import com.example.focusguardmobile.ui.components.RuleConfigBottomSheet
import com.example.focusguardmobile.ui.screens.BlockScreen
import com.example.focusguardmobile.ui.screens.DelayScreen
import com.example.focusguardmobile.ui.screens.DigestScreen
import com.example.focusguardmobile.ui.screens.HiddenAppsScreen
import com.example.focusguardmobile.ui.screens.MainPagerScreen
import com.example.focusguardmobile.ui.screens.PermissionActions
import com.example.focusguardmobile.ui.screens.PermissionsScreen
import com.example.focusguardmobile.ui.screens.RulesScreen
import com.example.focusguardmobile.ui.screens.SettingsScreen
import com.example.focusguardmobile.ui.screens.WeeklyReportScreen
import com.example.focusguardmobile.ui.theme.FocusGuardMobileTheme
import com.example.focusguardmobile.ui.viewmodel.Interception
import com.example.focusguardmobile.ui.viewmodel.LauncherViewModel
import androidx.lifecycle.lifecycleScope
import com.example.focusguardmobile.data.backup.BackupRepository
import com.example.focusguardmobile.data.sync.AccessSyncWorker
import com.example.focusguardmobile.ui.components.UpdateDialog
import com.example.focusguardmobile.ui.screens.AnalyticsScreen
import com.example.focusguardmobile.update.AppUpdateManager
import com.example.focusguardmobile.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** What AnimatedContent shows: a normal screen, or the waiting/block screen over everything. */
private sealed interface Destination {
    data class Page(val screen: Screen) : Destination
    data class Intercepted(val interception: Interception) : Destination
}

private fun Destination.contentKey(): String = when (this) {
    is Destination.Page -> screen.name
    is Destination.Intercepted -> "intercept:${interception.packageName}:${interception.delayStartedAt}"
}

/** How deep a screen is: going deeper slides in from the right, going back slides out. */
private fun Screen.depth(): Int = when (this) {
    Screen.MAIN_PAGER -> 0
    Screen.SETTINGS -> 1
    else -> 2
}

// How the app moves between screens:
// - deeper screens slide in from the right like settings pages and slide back out;
// - Delay/Block "rise" out of the launcher (fade + slight zoom), as a pause before the app;
// - returning from them softly zooms the old screen away.
private fun AnimatedContentTransitionScope<Destination>.screenTransition(): ContentTransform {
    val from = initialState
    val to = targetState
    return when {
        to is Destination.Intercepted ->
            (fadeIn(tween(400)) + scaleIn(tween(400), initialScale = 0.92f)) togetherWith fadeOut(tween(200))

        from is Destination.Intercepted ->
            fadeIn(tween(350)) togetherWith (fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 1.05f))

        from is Destination.Page && to is Destination.Page && to.screen.depth() > from.screen.depth() ->
            (slideInHorizontally(tween(350)) { it / 3 } + fadeIn(tween(350))) togetherWith fadeOut(tween(200))

        else ->
            fadeIn(tween(300)) togetherWith (slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(250)))
    }
}

// The back stack survives rotation and process death as a plain "MAIN_PAGER,SETTINGS,RULES" string
private val BackStackSaver = Saver<List<Screen>, String>(
    save = { stack -> stack.joinToString(",") { it.name } },
    restore = { saved -> saved.split(",").map { Screen.valueOf(it) } }
)

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    // false only until the first onStart of this Activity object (see LauncherViewModel.onLauncherStarted)
    private var startedBefore = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // launcher is always dark -> light status/navigation bar icons
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        // after rotation the same intent comes again: it was already handled
        if (savedInstanceState == null) handleIntent(intent, fromNewIntent = false)

        lifecycleScope.launch(Dispatchers.IO) {
            AccessSyncWorker.schedulePeriodicSync(this@MainActivity)
        }

        setContent {
            FocusGuardMobileTheme {
                LauncherRoot()
            }
        }
    }

    // singleTask: the accessibility service, the digest notification and the Home button
    // all reach the existing activity through here instead of creating a new one
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent, fromNewIntent = true)
    }

    private fun handleIntent(intent: Intent, fromNewIntent: Boolean) {
        val intercepted = intent.getStringExtra(EXTRA_INTERCEPT_PACKAGE)
        when {
            intercepted != null -> {
                intent.removeExtra(EXTRA_INTERCEPT_PACKAGE)
                viewModel.onAppRequested(intercepted)
            }
            intent.getBooleanExtra(EXTRA_OPEN_DIGEST, false) -> {
                intent.removeExtra(EXTRA_OPEN_DIGEST)
                viewModel.requestScreen(Screen.DIGEST)
            }
            // Home pressed while we are already the foreground home screen
            fromNewIntent && intent.hasCategory(Intent.CATEGORY_HOME) -> viewModel.onHomePressed()
        }
    }

    // Every return to the launcher (from an app, Home, unlocking the screen) lands on the clock.
    // onStart runs before the window is visible, so the user never sees the old screen.
    override fun onStart() {
        super.onStart()
        viewModel.onLauncherStarted(firstStartOfActivity = !startedBefore)
        startedBefore = true
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    @Composable
    private fun LauncherRoot() {
        val resetToken by viewModel.resetToken.collectAsStateWithLifecycle()

        val context = LocalContext.current
        LaunchedEffect(Unit) {
            viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
        }

        // A new key throws away the whole UI state below it: back stack, pager position, open sheets,
        // running animations. The screen is rebuilt clean on the clock page: stable on every return.
        key(resetToken) {
            LauncherContent()
        }
    }

    @Composable
    private fun LauncherContent() {
        val apps by viewModel.apps.collectAsStateWithLifecycle()
        val allApps by viewModel.allApps.collectAsStateWithLifecycle()
        val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
        val pinnedApps by viewModel.pinnedApps.collectAsStateWithLifecycle()
        val recentApps by viewModel.recentApps.collectAsStateWithLifecycle()
        val rules by viewModel.rules.collectAsStateWithLifecycle()
        val pendingChanges by viewModel.pendingChanges.collectAsStateWithLifecycle()
        val hiddenPackages by viewModel.hiddenPackages.collectAsStateWithLifecycle()
        val todayStats by viewModel.todayStats.collectAsStateWithLifecycle()
        val weeklyReport by viewModel.weeklyReport.collectAsStateWithLifecycle()
        val interception by viewModel.interception.collectAsStateWithLifecycle()
        val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
        val navigation by viewModel.navigation.collectAsStateWithLifecycle()
        val homeToken by viewModel.homeToken.collectAsStateWithLifecycle()
        val digestPackages by viewModel.digestPackages.collectAsStateWithLifecycle()
        val digestHours by viewModel.digestHours.collectAsStateWithLifecycle()
        val pendingDigest by viewModel.pendingDigest.collectAsStateWithLifecycle()
        val lastDigest by viewModel.lastDigest.collectAsStateWithLifecycle()

        val restrictedPackages = remember(rules) { rules.map { it.packageName }.toSet() }

        val startScreen = if (viewModel.onboardingDone) Screen.MAIN_PAGER else Screen.PERMISSIONS
        var backStack by rememberSaveable(stateSaver = BackStackSaver) { mutableStateOf(listOf(startScreen)) }
        val currentScreen = backStack.last()
        fun navigate(screen: Screen) {
            backStack = backStack + screen
        }
        fun goBack() {
            backStack = if (backStack.size > 1) backStack.dropLast(1) else listOf(Screen.MAIN_PAGER)
        }
        fun finishOnboardingIfNeeded() {
            if (!viewModel.onboardingDone) viewModel.completeOnboarding()
        }

        // requests from outside Compose (Home button, digest notification)
        LaunchedEffect(navigation) {
            val target = navigation ?: return@LaunchedEffect
            backStack = if (target == Screen.MAIN_PAGER) listOf(Screen.MAIN_PAGER) else listOf(Screen.MAIN_PAGER, target)
            viewModel.consumeNavigation()
        }

        // "save the key, derive the rest": only package names survive rotation, objects are looked up
        var menuPackage by rememberSaveable { mutableStateOf<String?>(null) }
        var ruleConfigPackage by rememberSaveable { mutableStateOf<String?>(null) }
        var showAppPicker by rememberSaveable { mutableStateOf(false) }
        var updateInfoState by remember { mutableStateOf<UpdateInfo?>(null) }

        // A launcher never closes itself. Without this, Back on the main screen "minimised" the app
        // with the system animation and Android immediately showed it again as the home screen.
        // (Waiting / block screens have their own BackHandler = refusal.)
        BackHandler(enabled = interception == null) {
            when (currentScreen) {
                Screen.MAIN_PAGER -> viewModel.onBackOnMainScreen()
                Screen.PERMISSIONS -> {
                    finishOnboardingIfNeeded()
                    goBack()
                }
                else -> goBack()
            }
        }

        val destination: Destination = interception?.let { Destination.Intercepted(it) }
            ?: Destination.Page(currentScreen)

        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            val padded = Modifier.padding(innerPadding)
            // AnimatedContent keeps the old screen alive for a moment and animates it out.
            // Inside, use `dest` (the screen being drawn), not the current state.
            AnimatedContent(
                targetState = destination,
                transitionSpec = { screenTransition() },
                contentKey = { it.contentKey() },
                label = "screens"
            ) { dest ->
                when (dest) {
                    is Destination.Intercepted -> InterceptionContent(dest.interception, padded)
                    is Destination.Page -> when (dest.screen) {
                        Screen.MAIN_PAGER -> MainPagerScreen(
                            apps = apps,
                            pinnedApps = pinnedApps,
                            recentApps = recentApps,
                            restrictedPackages = restrictedPackages,
                            onAppCLick = { app -> viewModel.onAppRequested(app.packageName) },
                            onAppLongClick = { app -> menuPackage = app.packageName },
                            onSettingsClick = { navigate(Screen.SETTINGS) },
                            onCameraClick = { startSafely(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) },
                            onDialerClick = { startSafely(Intent(Intent.ACTION_DIAL)) },
                            isDefaultLauncher = isDefaultLauncher,
                            onSetDefaultLauncherClick = {
                                viewModel.expectReturn()
                                viewModel.openSetDefaultLauncherSettings()
                            },
                            todayStats = todayStats,
                            onStatsClick = { navigate(Screen.REPORT) },
                            homeToken = homeToken,
                            modifier = padded
                        )

                        Screen.SETTINGS -> SettingsScreen(
                            rulesCount = rules.size,
                            hiddenCount = hiddenPackages.size,
                            digestAppsCount = digestPackages.size,
                            permissions = permissionState,
                            onBack = ::goBack,
                            onRules = { navigate(Screen.RULES) },
                            onReport = { navigate(Screen.REPORT) },
                            onAnalytics = { navigate(Screen.ANALYTICS) },
                            onDigest = { navigate(Screen.DIGEST) },
                            onHidden = { navigate(Screen.HIDDEN_APPS) },
                            onPermissions = { navigate(Screen.PERMISSIONS) },
                            onExportBackup = {
                                lifecycleScope.launch {
                                    val json = BackupRepository(this@MainActivity).exportBackupJson()
                                    Toast.makeText(this@MainActivity, "Експортовано ${json.length} символів", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onImportBackup = {
                                Toast.makeText(this@MainActivity, "Натисніть довго для вставки або вибору JSON", Toast.LENGTH_SHORT).show()
                            },
                            onCheckUpdates = {
                                lifecycleScope.launch {
                                    val info = AppUpdateManager(this@MainActivity).checkForUpdates()
                                    if (info.hasUpdate) {
                                        updateInfoState = info
                                    } else {
                                        Toast.makeText(this@MainActivity, "У вас встановлено найновішу версію", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = padded
                        )

                        Screen.RULES -> RulesScreen(
                            rules = rules,
                            pendingChanges = pendingChanges,
                            apps = allApps,
                            onBackClick = ::goBack,
                            onAddRuleClick = { showAppPicker = true },
                            onRuleClick = { rule -> ruleConfigPackage = rule.packageName },
                            modifier = padded
                        )

                        Screen.REPORT -> WeeklyReportScreen(
                            report = weeklyReport,
                            onBack = ::goBack,
                            onOpenPermissions = { navigate(Screen.PERMISSIONS) },
                            modifier = padded
                        )

                        Screen.ANALYTICS -> AnalyticsScreen(
                            report = weeklyReport,
                            onBack = ::goBack,
                            modifier = padded
                        )

                        Screen.DIGEST -> DigestScreen(
                            hasNotificationAccess = permissionState.notificationAccess,
                            allApps = allApps,
                            digestPackages = digestPackages,
                            hours = digestHours,
                            pending = pendingDigest,
                            lastDigest = lastDigest,
                            onAddApp = viewModel::addDigestApp,
                            onRemoveApp = viewModel::removeDigestApp,
                            onToggleHour = viewModel::toggleDigestHour,
                            onDeliverNow = viewModel::deliverDigestNow,
                            onOpenApp = viewModel::onAppRequested,
                            onOpenNotificationAccess = returning { viewModel.permissionActions.openNotificationAccessSettings() },
                            onBack = ::goBack,
                            modifier = padded
                        )

                        Screen.HIDDEN_APPS -> HiddenAppsScreen(
                            hiddenApps = allApps.filter { it.packageName in hiddenPackages },
                            onUnhide = viewModel::unhideApp,
                            onBack = ::goBack,
                            modifier = padded
                        )

                        Screen.PERMISSIONS -> {
                            val actions = viewModel.permissionActions
                            PermissionsScreen(
                                state = permissionState,
                                isOnboarding = !viewModel.onboardingDone,
                                // after granting, the user comes back to this list, not to the clock
                                actions = PermissionActions(
                                    openDefaultLauncher = returning(actions::openDefaultLauncherSettings),
                                    openAccessibility = returning(actions::openAccessibilitySettings),
                                    openUsageAccess = returning(actions::openUsageAccessSettings),
                                    openNotificationAccess = returning(actions::openNotificationAccessSettings),
                                    openAppDetails = returning(actions::openAppDetails),
                                    openBatteryOptimization = returning(actions::openBatteryOptimizationSettings)
                                ),
                                onRefresh = viewModel::refreshPermissions,
                                onDone = {
                                    finishOnboardingIfNeeded()
                                    goBack()
                                },
                                modifier = padded
                            )
                        }
                    }
                }
            }

            // long-press menu
            menuPackage?.let { pkg ->
                val app = allApps.find { it.packageName == pkg } ?: return@let
                val isPinned = pinnedApps.any { it.packageName == pkg }
                AppActionsBottomSheet(
                    app = app,
                    isPinned = isPinned,
                    onDismiss = { menuPackage = null },
                    onTogglePin = {
                        if (isPinned) viewModel.unpinApp(pkg) else viewModel.pinApp(pkg)
                    },
                    onOpenRules = { ruleConfigPackage = pkg },
                    onHideApp = { viewModel.hideApp(pkg) },
                    onOpenAppInfo = {
                        startSafely(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.fromParts("package", pkg, null)),
                            expectReturn = true
                        )
                    },
                    onUninstall = {
                        startSafely(
                            Intent(Intent.ACTION_DELETE).setData(Uri.fromParts("package", pkg, null)),
                            expectReturn = true
                        )
                    }
                )
            }

            // rule settings sheet
            ruleConfigPackage?.let { pkg ->
                val app = allApps.find { it.packageName == pkg } ?: AppInfo(label = pkg, packageName = pkg)
                key(pkg) {
                    RuleConfigBottomSheet(
                        app = app,
                        existingRule = rules.find { it.packageName == pkg },
                        pendingChange = pendingChanges.find { it.packageName == pkg },
                        // a replacement that is itself restricted would just be blocked again
                        replacementCandidates = allApps.filter { it.packageName != pkg && it.packageName !in restrictedPackages },
                        onDismiss = { ruleConfigPackage = null },
                        onSaveRule = viewModel::saveRule,
                        onDeleteRule = viewModel::deleteRule,
                        onCancelPending = { viewModel.cancelPendingChange(pkg) }
                    )
                }
            }

            // "add app" picker on the rules screen
            if (showAppPicker) {
                AppPickerBottomSheet(
                    apps = allApps,
                    onDismiss = { showAppPicker = false },
                    onAppSelected = { selectedApp ->
                        showAppPicker = false
                        ruleConfigPackage = selectedApp?.packageName
                    }
                )
            }

            // In-app update dialog
            updateInfoState?.let { updateInfo ->
                UpdateDialog(
                    updateInfo = updateInfo,
                    onDismiss = { updateInfoState = null }
                )
            }
        }
    }

    @Composable
    private fun InterceptionContent(interception: Interception, modifier: Modifier) {
        when (val decision = interception.decision) {
            is AccessDecision.Delay -> DelayScreen(
                appLabel = interception.appLabel,
                totalSeconds = decision.seconds,
                onTimerFinished = viewModel::onDelayFinished,
                // computed from this snapshot, so the ring doesn't jump while the screen animates out
                elapsedMillis = {
                    val start = interception.delayStartedAt ?: SystemClock.elapsedRealtime()
                    SystemClock.elapsedRealtime() - start
                },
                // ON_STOP also comes on rotation: that is not a refusal
                onCancel = { if (!isChangingConfigurations) viewModel.onDelayCancelled() },
                modifier = modifier
            )
            is AccessDecision.Block -> BlockScreen(
                appLabel = interception.appLabel,
                rule = interception.rule,
                reason = decision.reason,
                replacementApp = interception.replacement,
                onOpenReplacement = viewModel::onReplacementChosen,
                onBackHome = viewModel::onBlockDismissed,
                modifier = modifier
            )
            else -> Unit
        }
    }

    /** Wraps an action that opens a system screen the user should return from to the same place. */
    private fun returning(action: () -> Unit): () -> Unit = {
        viewModel.expectReturn()
        action()
    }

    private fun startSafely(intent: Intent, expectReturn: Boolean = false) {
        try {
            if (expectReturn) viewModel.expectReturn()
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Немає застосунку для цієї дії", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_INTERCEPT_PACKAGE = "com.example.focusguardmobile.INTERCEPT_PACKAGE"
        const val EXTRA_OPEN_DIGEST = "com.example.focusguardmobile.OPEN_DIGEST"
    }
}
