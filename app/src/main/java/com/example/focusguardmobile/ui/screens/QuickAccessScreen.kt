package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppItem

@Composable
fun QuickAccessScreen (
    pinnedApps: List<AppInfo>,
    recentApps: List<AppInfo>,
    onAppCLick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit = {},
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
){
    Column(
        modifier = modifier.fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // Pinned apps
        Text(text = "Закріплені застосунки: ", fontSize = 14.sp)
        if (pinnedApps.isEmpty()){
            Text(
                text = "Немає закріплених додатків",
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            pinnedApps.forEach { app ->
                AppItem(
                    app = app,
                    onClick = { onAppCLick(app) },
                    onLongClick = { onAppLongClick(app) }
                )
            }
        }

        // Recent apps
        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Нещодавні застосунки: ", fontSize = 14.sp)
        Spacer(modifier = Modifier.height(8.dp))

        if (recentApps.isEmpty()){
            Text(
                text = "Немає відкритих нещодавно додатків",
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            recentApps.forEach { app ->
                AppItem(
                    app = app,
                    onClick = { onAppCLick(app) },
                    onLongClick = { onAppLongClick(app) }
                )
            }
        }

        // Пружина
        Spacer(modifier = Modifier.weight(1f))

        // Кнопка налаштувань (іконка шестірні праворуч)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Налаштування"
                )
            }
        }
    }
}
