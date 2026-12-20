package com.example.focusguardmobile.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.focusguardmobile.permissions.PermissionState
import com.example.focusguardmobile.ui.components.ScreenHeader
import com.example.focusguardmobile.ui.components.SectionLabel
import com.example.focusguardmobile.ui.components.SettingsRow
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OledBlack
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary

/** What each permission row can do; MainActivity wires them to PermissionChecker. */
data class PermissionActions(
    val openDefaultLauncher: () -> Unit,
    val openAccessibility: () -> Unit,
    val openUsageAccess: () -> Unit,
    val openNotificationAccess: () -> Unit,
    val openAppDetails: () -> Unit,
    val openBatteryOptimization: () -> Unit = {}
)

/**
 * Screen 9 of the spec: first launch and Settings -> Permissions.
 * Special permissions are switched on by hand in system settings; when the user comes back
 * (ON_RESUME) the statuses are re-checked, so a granted row turns green on its own.
 */
@Composable
fun PermissionsScreen(
    state: PermissionState,
    isOnboarding: Boolean,
    actions: PermissionActions,
    onRefresh: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefresh() }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        if (isOnboarding) {
            Spacer(modifier = Modifier.height(48.dp))
            Text(
                text = "Налаштуймо\nFocusGuard",
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Light,
                color = TextPrimary,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .appear(index = 0)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Кожен дозвіл вмикається вручну в системних налаштуваннях. Потім повертайтесь сюди: статус оновиться сам.",
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = TextSecondary,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .appear(index = 1)
            )
        } else {
            ScreenHeader(title = "Дозволи", onBack = onDone)
        }

        Spacer(modifier = Modifier.height(24.dp))
        SectionLabel("основне")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PermissionRow(
                icon = Icons.Outlined.Home,
                title = "Головний екран",
                description = "FocusGuard замість звичайного лаунчера",
                granted = state.isDefaultLauncher,
                onClick = actions.openDefaultLauncher,
                index = 2
            )
            PermissionRow(
                icon = Icons.Outlined.TouchApp,
                title = "Виявлення запуску",
                description = "Спеціальні можливості → FocusGuard. Правила діють, навіть якщо застосунок відкрили не з лаунчера",
                granted = state.accessibility,
                onClick = actions.openAccessibility,
                index = 3
            )
            PermissionRow(
                icon = Icons.Outlined.BarChart,
                title = "Статистика використання",
                description = "Екранний час, денні ліміти, тижневий звіт",
                granted = state.usageAccess,
                onClick = actions.openUsageAccess,
                index = 4
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        SectionLabel("за бажанням")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PermissionRow(
                icon = Icons.Outlined.Inbox,
                title = "Доступ до сповіщень",
                description = "Для дайджесту: збирати сповіщення й доставляти пачкою",
                granted = state.notificationAccess,
                onClick = actions.openNotificationAccess,
                index = 5
            )
            PermissionRow(
                icon = Icons.Outlined.Notifications,
                title = "Показ сповіщень",
                description = "Нагадування про ліміт і сам дайджест",
                granted = state.postNotifications,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        actions.openAppDetails()
                    }
                },
                index = 6
            )
            PermissionRow(
                icon = Icons.Outlined.BarChart,
                title = "Оптимізація батареї",
                description = "Вимкнути обмеження акумулятора для надійної роботи фонових служб",
                granted = state.ignoringBatteryOptimizations,
                onClick = actions.openBatteryOptimization,
                index = 7
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Якщо перемикач сірий і не вмикається: Налаштування → Застосунки → FocusGuard → ⋮ → «Дозволити обмежені налаштування». Так Android захищає застосунки, встановлені не з Google Play.",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        if (isOnboarding) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = OledBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Готово", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                text = "Можна повернутись сюди пізніше: Налаштування → Дозволи",
                fontSize = 13.sp,
                color = TextSecondary,
                modifier = Modifier.padding(8.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onClick: () -> Unit,
    index: Int
) {
    val tint by animateColorAsState(if (granted) AccentGreen else TextSecondary, label = "permTint")
    SettingsRow(
        icon = icon,
        title = title,
        subtitle = description,
        iconTint = tint,
        onClick = onClick,
        modifier = Modifier.appear(index = index),
        trailing = {
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = if (granted) "Надано" else "Відкрити налаштування",
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    )
}
