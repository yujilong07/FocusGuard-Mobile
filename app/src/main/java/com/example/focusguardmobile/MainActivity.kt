package com.example.focusguardmobile

import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.focusguardmobile.ui.screens.MainPagerScreen
import com.example.focusguardmobile.ui.theme.FocusGuardMobileTheme
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusguardmobile.ui.viewmodel.LauncherViewModel

import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppActionsBottomSheet
import com.example.focusguardmobile.ui.components.AppPickerBottomSheet
import com.example.focusguardmobile.ui.components.RuleConfigBottomSheet
import com.example.focusguardmobile.ui.screens.BlockScreen
import com.example.focusguardmobile.ui.screens.DelayScreen
import com.example.focusguardmobile.ui.screens.RulesScreen
import androidx.activity.SystemBarStyle
import com.example.focusguardmobile.data.local.entity.AccessState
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
import androidx.compose.runtime.saveable.rememberSaveable

enum class Screen {
    MAIN_PAGER,
    RULES,
    DELAY,
    BLOCK
}

// How the app moves between screens:
// - Rules slide in from the right like a settings page and slide back out;
// - Delay/Block "rise" out of the launcher (fade + slight zoom), as a pause before the app;
// - returning to the launcher softly zooms the old screen away.
private fun AnimatedContentTransitionScope<Screen>.screenTransition(): ContentTransform = when {
    targetState == Screen.RULES ->
        (slideInHorizontally(tween(350)) { it / 3 } + fadeIn(tween(350))) togetherWith
            fadeOut(tween(200))

    initialState == Screen.RULES ->
        fadeIn(tween(300)) togetherWith
            (slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(250)))

    targetState == Screen.DELAY || targetState == Screen.BLOCK ->
        (fadeIn(tween(400)) + scaleIn(tween(400), initialScale = 0.92f)) togetherWith
            fadeOut(tween(200))

    else ->
        fadeIn(tween(350)) togetherWith
            (fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 1.05f))
}
class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // launcher is always dark -> light status/navigation bar icons
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            FocusGuardMobileTheme {
                val apps by viewModel.apps.collectAsStateWithLifecycle()
                val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
                val pinnedApps by viewModel.pinnedApps.collectAsStateWithLifecycle()
                val rules by viewModel.rules.collectAsStateWithLifecycle()
                val declines by viewModel.declines.collectAsStateWithLifecycle()
                val recentApps by viewModel.recentApps.collectAsStateWithLifecycle()
                val restrictedPackages = remember(rules) { rules.map { it.packageName }.toSet() }
                var appForRuleConfig by remember { mutableStateOf<AppInfo?>(null)}
                val currentRuleForApp = rules.find { it.packageName == appForRuleConfig?.packageName}
                var showAppPicker by rememberSaveable { mutableStateOf(false) }
                var currentScreen by rememberSaveable { mutableStateOf(Screen.MAIN_PAGER) }
                var interceptedPackage by rememberSaveable { mutableStateOf<String?>(null) }
                val interceptedApp = apps.find { it.packageName == interceptedPackage }
                val activeRule = rules.find { it.packageName == interceptedPackage }

                BackHandler(enabled = currentScreen != Screen.MAIN_PAGER) {
                    currentScreen = Screen.MAIN_PAGER
                }

                // state: what app is opened for actions
                var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // AnimatedContent keeps the old screen alive for a moment and animates it out.
                    // Inside, use `screen` (the screen being drawn), not `currentScreen`.
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = { screenTransition() },
                        label = "screens"
                    ) { screen ->
                    when (screen) {
                        Screen.MAIN_PAGER -> {
                            MainPagerScreen(
                                apps = apps,
                                pinnedApps = pinnedApps,
                                recentApps = recentApps,
                                restrictedPackages = restrictedPackages,
                                declinesToday = declines,
                                onAppCLick = { app ->
                                    val rule = rules.find { it.packageName == app.packageName }
                                    if (rule == null) {
                                        launchApp(app.packageName)
                                    } else {
                                        logEvent(app, rule, AccessState.ATTEMPTED)
                                        interceptedPackage = app.packageName
                                        when (rule.mode) {
                                            RuleMode.DELAY -> {
                                                viewModel.startDelayTime()
                                                currentScreen = Screen.DELAY
                                            }
                                            RuleMode.BLOCKED -> currentScreen = Screen.BLOCK
                                            //skipped for now
                                            RuleMode.REMINDER -> {
                                                logEvent(app, rule, AccessState.OPENED)
                                                launchApp(app.packageName)
                                            }

                                        }
                                    }
                                },
                                onAppLongClick = { app ->
                                    selectedAppForMenu = app
                                },
                                onSettingsClick = {
                                    currentScreen = Screen.RULES
                                },
                                onCameraClick = {
                                    startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                                },
                                onDialerClick = {
                                    startActivity(Intent(Intent.ACTION_DIAL))
                                },
                                isDefaultLauncher = isDefaultLauncher,
                                onSetDefaultLauncherClick = { viewModel.openSetDefaultLauncherSettings() },
                                modifier = Modifier.padding(innerPadding)
                            )

                            // if user pressed app - opens context menu
                            selectedAppForMenu?.let { app ->
                                val isPinned = pinnedApps.any { it.packageName == app.packageName }
                                AppActionsBottomSheet(
                                    app = app,
                                    isPinned = isPinned,
                                    onDismiss = { selectedAppForMenu = null },
                                    onTogglePin = {
                                        if (isPinned) {
                                            viewModel.unpinApp(app.packageName)
                                        } else {
                                            viewModel.pinApp(app.packageName)
                                        }
                                    },
                                    onOpenRules = {
                                        appForRuleConfig = app
                                    },
                                    onHideApp = {
                                        // stage 2
                                    },
                                    onOpenAppInfo = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", app.packageName, null)
                                        }
                                        startActivity(intent)
                                    },
                                    onUninstall = {
                                        val intent = Intent(Intent.ACTION_DELETE).apply {
                                            data = Uri.fromParts("package", app.packageName, null)
                                        }
                                        startActivity(intent)
                                    }
                                )
                            }
                        }

                        Screen.RULES -> {
                            RulesScreen(
                                rules = rules,
                                apps = apps,
                                onBackClick = { currentScreen = Screen.MAIN_PAGER },
                                onAddRuleClick = {
                                    showAppPicker = true
                                },
                                onRuleClick = { rule ->
                                    val targetApp = apps.find { it.packageName == rule.packageName }
                                    appForRuleConfig = targetApp ?: AppInfo(label = rule.packageName, packageName = rule.packageName)
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        Screen.DELAY -> {
                            // same null-check pattern as in Screen.BLOCK below
                            val targetApp = interceptedApp
                            val rule = activeRule
                            if (targetApp != null && rule != null) {
                                DelayScreen(
                                    app = targetApp,
                                    totalSeconds = rule.delaySeconds,
                                    // Guards: while the screen is animating out it is still alive,
                                    // so a second tap / back / timer tick must not log twice.
                                    onTimerFinished = {
                                        if (currentScreen == Screen.DELAY) {
                                            val timePassed = (viewModel.passedDelayTime() / 1000).toInt()
                                            logEvent(targetApp, rule, AccessState.OPENED, waitedSeconds = timePassed)
                                            viewModel.finishDelay()
                                            currentScreen = Screen.MAIN_PAGER
                                            launchApp(targetApp.packageName)
                                        }
                                    },
                                    onCancel = {
                                        if (currentScreen == Screen.DELAY && !isChangingConfigurations) {
                                            val timePassed = (viewModel.passedDelayTime() / 1000).toInt()
                                            logEvent(targetApp, rule, AccessState.DECLINED_ON_DELAY,waitedSeconds = timePassed)
                                            viewModel.finishDelay()
                                            currentScreen = Screen.MAIN_PAGER
                                        }
                                    },
                                    elapsedMillis = {
                                        viewModel.passedDelayTime()
                                    },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                        Screen.BLOCK -> {
                            val targetApp = interceptedApp
                            val rule = activeRule
                            if (targetApp != null && rule != null){
                                val replacementApp = apps.find {it.packageName == rule.replacementPackage}
                                BlockScreen(
                                    app = targetApp,
                                    rule = rule,
                                    replacementApp = replacementApp,
                                    onOpenReplacement = {repApp ->
                                        if (currentScreen == Screen.BLOCK) {
                                            logEvent(targetApp, rule, AccessState.REPLACEMENT_OPENED, replacementPackage = repApp.packageName)
                                            currentScreen = Screen.MAIN_PAGER
                                            launchApp(repApp.packageName)
                                        }
                                    },
                                    onBackHome = {
                                        if (currentScreen == Screen.BLOCK) {
                                            logEvent(targetApp, rule, AccessState.DECLINED_ON_BLOCK)
                                            currentScreen = Screen.MAIN_PAGER
                                        }
                                    },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }
                    } // AnimatedContent

                    // rules settings curtain
                    appForRuleConfig?.let { targetApp ->
                        RuleConfigBottomSheet(
                            app = targetApp,
                            existingRule = currentRuleForApp,
                            onDismiss = { appForRuleConfig = null },
                            onSaveRule = { rule ->
                                viewModel.saveRule(rule)
                            },
                            onDeleteRule = { packageName ->
                                viewModel.deleteRule(packageName)
                            }
                        )
                    }

                    // add app sticker
                    if (showAppPicker) {
                        AppPickerBottomSheet(
                            apps = apps,
                            onDismiss = { showAppPicker = false },
                            onAppSelected = { selectedApp ->
                                showAppPicker = false
                                appForRuleConfig = selectedApp
                            }
                        )
                    }
                }
            }
        }
    }

    // Single entry point for opening apps: records it in "recent" and starts it.
    private fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        viewModel.recordAppLaunch(packageName)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkDefaultLauncher()
    }

    // Writes one row to the access journal. Mode and delay are taken from the rule as a snapshot.
    private fun logEvent(
        app: AppInfo,
        rule: RuleEntity,
        state: AccessState,
        replacementPackage: String? = null,
        waitedSeconds: Int? = null
    ) {
        viewModel.writeEvent(
            packageName = app.packageName,
            typeOfState = state,
            ruleMode = rule.mode,
            // delay length only makes sense for DELAY rules; for others it stays null
            delaySeconds = if (rule.mode == RuleMode.DELAY) rule.delaySeconds else null,
            replacementPackage = replacementPackage,
            waitedSeconds = waitedSeconds
        )
    }
}