package com.example.focusguardmobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo

@Composable
fun AppItem(
    app: AppInfo,
    onClick: () -> Unit
) {
    Text(
        text = app.label,
        fontSize = 18.sp,
        modifier = Modifier.fillMaxWidth().
        clickable() { onClick()}.
        padding(horizontal = 24.dp, vertical = 14.dp)
    )
}