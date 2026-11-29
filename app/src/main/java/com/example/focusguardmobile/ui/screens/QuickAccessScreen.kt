package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppItem
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.theme.TextSecondary

@Composable
fun QuickAccessScreen(
    pinnedApps: List<AppInfo>,
    recentApps: List<AppInfo>,
    restrictedPackages: Set<String>,
    onAppCLick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(56.dp))

        SectionHeader("закріплені")
        if (pinnedApps.isEmpty()) {
            EmptyHint("Утримуйте застосунок у списку, щоб закріпити його тут")
        } else {
            pinnedApps.forEachIndexed { i, app ->
                AppItem(
                    app = app,
                    isRestricted = app.packageName in restrictedPackages,
                    onClick = { onAppCLick(app) },
                    onLongClick = { onAppLongClick(app) },
                    modifier = Modifier.appear(index = i)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        SectionHeader("нещодавні")
        if (recentApps.isEmpty()) {
            EmptyHint("Тут з'являться застосунки, які ви відкривали")
        } else {
            recentApps.forEachIndexed { i, app ->
                AppItem(
                    app = app,
                    isRestricted = app.packageName in restrictedPackages,
                    onClick = { onAppCLick(app) },
                    onLongClick = { onAppLongClick(app) },
                    // continue the stagger after the pinned section
                    modifier = Modifier.appear(index = pinnedApps.size + i)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
        color = TextSecondary,
        modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        fontSize = 15.sp,
        color = TextSecondary,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
    )
}
