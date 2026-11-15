package com.example.focusguardmobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsBottomSheet(
    app: AppInfo,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenRules: () -> Unit,
    onHideApp: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // Назва додатку вгорі шторки
            Text(
                text = app.label,
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )

            HorizontalDivider()

            // 1. pin/unpin
            MenuActionItem(
                text = if (isPinned) "Відкріпити з головного" else "Закріпити на головному",
                onClick = {
                    onTogglePin()
                    onDismiss()
                }
            )

            // 2. rules
            MenuActionItem(
                text = "Правила та обмеження",
                onClick = {
                    onOpenRules()
                    onDismiss()
                }
            )

            // 3. hide
            MenuActionItem(
                text = "Сховати додаток",
                onClick = {
                    onHideApp()
                    onDismiss()
                }
            )

            // 4. info + settings
            MenuActionItem(
                text = "Інформація про додаток",
                onClick = {
                    onOpenAppInfo()
                    onDismiss()
                }
            )

            // 5. delete
            MenuActionItem(
                text = "Видалити з пристрою",
                onClick = {
                    onUninstall()
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun MenuActionItem(
    text: String,
    onClick: () -> Unit
) {
    Text(
        text = text,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    )
}
