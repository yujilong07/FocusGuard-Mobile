package com.example.focusguardmobile.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import com.example.focusguardmobile.data.TodayStats
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.absoluteValue
import androidx.compose.ui.unit.dp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.TextPrimary

private const val PAGE_HOME = 0
private const val PAGE_COUNT = 3

@Composable
fun MainPagerScreen(
    apps: List<AppInfo>,
    pinnedApps: List<AppInfo>,
    recentApps: List<AppInfo>,
    restrictedPackages: Set<String>,
    onAppCLick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit = {},
    onSettingsClick: () -> Unit,
    onCameraClick: () -> Unit,
    onDialerClick: () -> Unit,
    isDefaultLauncher: Boolean,
    onSetDefaultLauncherClick: () -> Unit,
    todayStats: TodayStats,
    onStatsClick: () -> Unit,
    homeToken: Int,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = PAGE_HOME, pageCount = { PAGE_COUNT })

    // Home button pressed while the launcher is open -> glide back to the first page
    LaunchedEffect(homeToken) {
        if (homeToken > 0) pagerState.animateScrollToPage(PAGE_HOME)
    }

    // `modifier` (system bar insets) is applied ONCE here — children get a fresh Modifier,
    // otherwise the padding would be added twice.
    Column(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            val pageModifier = Modifier
                .graphicsLayer {
                    // 0 = page is centred, 1 = page is a full screen away.
                    // Read inside graphicsLayer -> runs every frame of the swipe without recomposition.
                    val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .absoluteValue
                        .coerceIn(0f, 1f)
                    // pages slightly shrink and dim as they slide away -> sense of depth
                    val scale = 1f - 0.08f * offset
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - 0.6f * offset
                }
                .padding(horizontal = 24.dp)
            when (page) {
                0 -> HomeScreen(
                    stats = todayStats,
                    onStatsClick = onStatsClick,
                    isDefaultLauncher = isDefaultLauncher,
                    onSetDefaultLauncherClick = onSetDefaultLauncherClick,
                    modifier = pageModifier
                )
                1 -> QuickAccessScreen(
                    pinnedApps = pinnedApps,
                    recentApps = recentApps,
                    restrictedPackages = restrictedPackages,
                    onAppCLick = onAppCLick,
                    onAppLongClick = onAppLongClick,
                    modifier = pageModifier
                )
                2 -> AppListScreen(
                    apps = apps,
                    restrictedPackages = restrictedPackages,
                    onAppClick = onAppCLick,
                    onAppLongClick = onAppLongClick,
                    modifier = pageModifier
                )
            }
        }

        BottomBar(
            pagerState = pagerState,
            onDialerClick = onDialerClick,
            onCameraClick = onCameraClick,
            onSettingsClick = onSettingsClick
        )
    }
}

/** [left action] ——— • • • ——— [right action], reachable with thumbs. */
@Composable
private fun BottomBar(
    pagerState: PagerState,
    onDialerClick: () -> Unit,
    onCameraClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val isHome = pagerState.currentPage == PAGE_HOME

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // weight(1f) on both sides keeps the dots exactly centred
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Crossfade(targetState = isHome, label = "leftAction") { home ->
                if (home) BarIcon(Icons.Outlined.Call, "Дзвінки", onDialerClick)
                else Box(Modifier.size(56.dp)) // empty slot keeps the height stable
            }
        }

        PageIndicator(pagerState)

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Crossfade(targetState = isHome, label = "rightAction") { home ->
                if (home) BarIcon(Icons.Outlined.CameraAlt, "Камера", onCameraClick)
                else BarIcon(Icons.Outlined.Settings, "Налаштування", onSettingsClick)
            }
        }
    }
}

@Composable
private fun BarIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextPrimary,
            modifier = Modifier.size(26.dp)
        )
    }
}

/** Active page is a short pill, others are small dots. */
@Composable
private fun PageIndicator(pagerState: PagerState) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pagerState.pageCount) { index ->
            val selected = pagerState.currentPage == index
            val width by animateDpAsState(if (selected) 18.dp else 6.dp, label = "dotWidth")
            val color by animateColorAsState(if (selected) TextPrimary else OutlineDark, label = "dotColor")
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
