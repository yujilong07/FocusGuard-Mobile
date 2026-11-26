package com.example.focusguardmobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.model.AppInfo.AppInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleConfigBottomSheet(
    app: AppInfo,
    existingRule: RuleEntity?,
    onDismiss: () -> Unit,
    onSaveRule: (RuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    var selectedMode by remember { mutableStateOf(existingRule?.mode ?: RuleMode.DELAY) }
    var selectedSeconds by remember { mutableStateOf(existingRule?.delaySeconds ?: 60) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            //name of app
            Text(
                text = "Правило: ${app.label}",
                fontSize = 20.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            //choice of mode
            Text(text = "Режим обмеження:", fontSize = 14.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            )
            {
                FilterChip(
                    selected = selectedMode == RuleMode.DELAY,
                    onClick = { selectedMode = RuleMode.DELAY },
                    label = { Text("очікування", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = selectedMode == RuleMode.BLOCKED,
                    onClick = { selectedMode = RuleMode.BLOCKED },
                    label = { Text("блок", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = selectedMode == RuleMode.REMINDER,
                    onClick = { selectedMode = RuleMode.REMINDER },
                    label = { Text("нагадати", maxLines = 1, softWrap = false) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedMode == RuleMode.DELAY) {
                Text(text = "Час очікування:", fontSize = 14.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(60, 120, 200).forEach { seconds ->
                        FilterChip(
                            selected = selectedSeconds == seconds,
                            onClick = { selectedSeconds = seconds },
                            label = { Text("$seconds с") }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            //save button

            Button(onClick = {
                val newRule = RuleEntity(
                    packageName = app.packageName,
                    mode = selectedMode,
                    delaySeconds = selectedSeconds
                )
                onSaveRule(newRule)
                onDismiss()
            }, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Зберегти правило")
            }

            if (existingRule != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onDeleteRule(app.packageName)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Видалити правило", color = Color.Red)
                }
            }
        }
    }
}