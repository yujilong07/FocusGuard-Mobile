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

enum class Screen {
    MAIN_PAGER,
    RULES,
    DELAY,
    BLOCK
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
                val recentApps by viewModel.recentApps.collectAsStateWithLifecycle()
                val restrictedPackages = remember(rules) { rules.map { it.packageName }.toSet() }
                var appForRuleConfig by remember { mutableStateOf<AppInfo?>(null)}
                val currentRuleForApp = rules.find { it.packageName == appForRuleConfig?.packageName}
                var showAppPicker by remember { mutableStateOf(false) }
                var currentScreen by remember { mutableStateOf(Screen.MAIN_PAGER) }
                var interceptedApp by remember { mutableStateOf<AppInfo?>(null) }
                var activeRule by remember { mutableStateOf<RuleEntity?>(null) }

                BackHandler(enabled = currentScreen != Screen.MAIN_PAGER) {
                    currentScreen = Screen.MAIN_PAGER
                }

                // state: what app is opened for actions
                var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when (currentScreen) {
                        Screen.MAIN_PAGER -> {
                            MainPagerScreen(
                                apps = apps,
                                pinnedApps = pinnedApps,
                                recentApps = recentApps,
                                restrictedPackages = restrictedPackages,
                                onAppCLick = { app ->
                                    val rule = rules.find { it.packageName == app.packageName }
                                    if (rule == null) {
                                        launchApp(app.packageName)
                                    } else {
                                        interceptedApp = app
                                        activeRule = rule
                                        when (rule.mode) {
                                            RuleMode.DELAY -> currentScreen = Screen.DELAY
                                            RuleMode.BLOCKED -> currentScreen = Screen.BLOCK
                                            //skipped for now
                                            RuleMode.REMINDER -> launchApp(app.packageName)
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
                            interceptedApp?.let { targetApp ->
                                DelayScreen(
                                    app = targetApp,
                                    totalSeconds = activeRule?.delaySeconds ?: 60,
                                    onTimerFinished = {
                                        currentScreen = Screen.MAIN_PAGER
                                        launchApp(targetApp.packageName)
                                    },
                                    onCancel = {
                                        currentScreen = Screen.MAIN_PAGER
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
                                        currentScreen = Screen.MAIN_PAGER
                                        launchApp(repApp.packageName)
                                    },
                                    onBackHome = {currentScreen = Screen.MAIN_PAGER},
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }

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
}