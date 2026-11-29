package com.example.focusguardmobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppItem
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.SurfaceDark
import com.example.focusguardmobile.ui.theme.TextSecondary

@Composable
fun AppListScreen(
    apps: List<AppInfo>,
    restrictedPackages: Set<String>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // recalculated only when apps or the query change, not on every recomposition
    val filteredApps = remember(apps, searchQuery) {
        apps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Пошук застосунку", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Очистити", tint = TextSecondary)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = OutlineDark,
                focusedBorderColor = TextSecondary,
                unfocusedContainerColor = SurfaceDark,
                focusedContainerColor = SurfaceDark
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedVisibility(
            visible = filteredApps.isEmpty() && searchQuery.isNotBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = "Нічого не знайдено",
                fontSize = 15.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)
            )
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(
                items = filteredApps,
                key = { it.packageName }
            ) { app ->
                AppItem(
                    app = app,
                    isRestricted = app.packageName in restrictedPackages,
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app) },
                    // while searching, items fade out/in and the rest slide into place
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}
