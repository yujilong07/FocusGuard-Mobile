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
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.ui.screens.MainPagerScreen
import com.example.focusguardmobile.ui.theme.FocusGuardMobileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = AppRepository(this)
        val apps = repository.getInstalledApps()


        setContent {
            FocusGuardMobileTheme {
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
                        modifier = Modifier.padding(innerPadding)

                    )
                }
            }
        }
    }
}