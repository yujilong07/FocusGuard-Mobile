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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppActionsBottomSheet

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FocusGuardMobileTheme {
                val apps by viewModel.apps.collectAsStateWithLifecycle()
                val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
                val pinnedApps by viewModel.pinnedApps.collectAsStateWithLifecycle()

                // state: what app is opened for actions
                var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainPagerScreen(
                        apps = apps,
                        pinnedApps = pinnedApps,
                        recentApps = emptyList(),
                        onAppCLick = { app ->
                            packageManager.getLaunchIntentForPackage(app.packageName)?.let(::startActivity)
                        },
                        onAppLongClick = { app ->
                            selectedAppForMenu = app
                        },
                        onSettingsClick = {},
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
                                // stage 2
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
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkDefaultLauncher()
    }
}