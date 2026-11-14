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

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FocusGuardMobileTheme {
                val apps by viewModel.apps.collectAsStateWithLifecycle()
                val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainPagerScreen(
                        apps = apps,
                        pinnedApps = emptyList(),
                        recentApps = emptyList(),
                        onAppCLick = { app ->
                            packageManager.getLaunchIntentForPackage(app.packageName)?.let(::startActivity)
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
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkDefaultLauncher()
    }
}