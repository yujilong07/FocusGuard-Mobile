package com.example.focusguardmobile.ui.screens

import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color

@Composable
fun MainPagerScreen (
    apps: List<AppInfo>,
    pinnedApps: List<AppInfo>,
    recentApps: List<AppInfo>,
    onAppCLick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit = {},
    onSettingsClick: () -> Unit,
    onCameraClick: () -> Unit,
    onDialerClick: () -> Unit,
    isDefaultLauncher: Boolean,
    onSetDefaultLauncherClick: () -> Unit,
    modifier: Modifier = Modifier
){
    val pagerstate = rememberPagerState(
        initialPage = 0,
        pageCount = {3}
    )



    Column(
        modifier = modifier.fillMaxSize().
        padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        HorizontalPager(pagerstate,modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> HomeScreen(
                    onCameraClick = onCameraClick,
                    onDialerClick = onDialerClick,
                    isDefaultLauncher = isDefaultLauncher,
                    onSetDefaultLauncherClick = onSetDefaultLauncherClick,
                    modifier = modifier
                )
                1 -> QuickAccessScreen(
                    pinnedApps = pinnedApps,
                    recentApps = recentApps,
                    onAppCLick = onAppCLick,
                    onAppLongClick = onAppLongClick,
                    onSettingsClick = onSettingsClick,
                    modifier = modifier
                )
                2 -> AppListScreen(
                    apps = apps,
                    onAppClick = onAppCLick,
                    onAppLongClick = onAppLongClick,
                    modifier = modifier
                )
            }
        }

        //bottom 3 dots
        Row(horizontalArrangement = Arrangement.Center) {
            repeat(3) { index ->
                if (pagerstate.currentPage == index) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(color = Color.LightGray))
                } else {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(color = Color.DarkGray))
                }
            }
        }
    }
}
