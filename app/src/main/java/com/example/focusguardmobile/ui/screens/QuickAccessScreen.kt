package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusModifier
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
        Spacer(modifier.height(48.dp))

        //Pinned apps
        Text(text = "Закріплені повідомлення: ", fontSize = 14.sp)
        if (pinnedApps.isEmpty()){
            Text(
                text = "Не має закріплених додатків",
                fontSize = 16.sp,
                modifier= Modifier.padding(vertical = 12.dp)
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

        //recent apps
        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Нещодавні застосунки: ", fontSize = 14.sp)
        Spacer(modifier = Modifier.height(8.dp))

        if (recentApps.isEmpty()){
            Text(text = "Не має відкритих нещодавно додатків",
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 12.dp))
        } else {
            recentApps.forEach { app ->
                AppItem(
                    app = app,
                    onClick = { onAppCLick(app) },
                    onLongClick = { onAppLongClick(app) }
                )
            }
        }

        //spring - everything will be above and setiings lower:
        Spacer(modifier = Modifier.weight(1f))

        //settings button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End){
            TextButton(onClick = onSettingsClick) {
                Text(text = "Налаштування")
            }
        }

    }
}