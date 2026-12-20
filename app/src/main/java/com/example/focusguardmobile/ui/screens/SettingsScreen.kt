package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.focusguardmobile.permissions.PermissionState
import com.example.focusguardmobile.ui.components.ScreenHeader
import com.example.focusguardmobile.ui.components.SectionLabel
import com.example.focusguardmobile.ui.components.SettingsRow
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.components.pluralUk
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.WarningRed

@Composable
fun SettingsScreen(
    rulesCount: Int,
    hiddenCount: Int,
    digestAppsCount: Int,
    permissions: PermissionState,
    onBack: () -> Unit,
    onRules: () -> Unit,
    onReport: () -> Unit,
    onAnalytics: () -> Unit = {},
    onDigest: () -> Unit,
    onHidden: () -> Unit,
    onPermissions: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val missing = listOf(
        permissions.isDefaultLauncher,
        permissions.accessibility,
        permissions.usageAccess
    ).count { !it }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "Налаштування", onBack = onBack)
        Spacer(modifier = Modifier.height(20.dp))

        SectionLabel("обмеження")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsRow(
                icon = Icons.AutoMirrored.Outlined.Rule,
                title = "Правила",
                subtitle = if (rulesCount == 0) "Поки що немає" else "$rulesCount ${pluralUk(rulesCount, "застосунок", "застосунки", "застосунків")}",
                onClick = onRules,
                iconTint = AccentGreen,
                modifier = Modifier.appear(index = 0)
            )
            SettingsRow(
                icon = Icons.Outlined.Inbox,
                title = "Дайджест сповіщень",
                subtitle = if (digestAppsCount == 0) "Вимкнено" else "Збирає від $digestAppsCount ${pluralUk(digestAppsCount, "застосунку", "застосунків", "застосунків")}",
                onClick = onDigest,
                modifier = Modifier.appear(index = 1)
            )
            SettingsRow(
                icon = Icons.Outlined.VisibilityOff,
                title = "Приховані застосунки",
                subtitle = if (hiddenCount == 0) "Немає" else "$hiddenCount приховано",
                onClick = onHidden,
                modifier = Modifier.appear(index = 2)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        SectionLabel("статистика")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsRow(
                icon = Icons.Outlined.BarChart,
                title = "Тижневий звіт",
                subtitle = "Екранний час і відмови за 7 днів",
                onClick = onReport,
                modifier = Modifier.appear(index = 3)
            )
            SettingsRow(
                icon = Icons.Outlined.BarChart,
                title = "Детальна аналітика",
                subtitle = "Гістограми активності та показники відмов",
                onClick = onAnalytics,
                iconTint = AccentGreen,
                modifier = Modifier.appear(index = 4)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        SectionLabel("система та дані")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsRow(
                icon = if (missing == 0) Icons.Outlined.Shield else Icons.Outlined.Home,
                title = "Дозволи",
                subtitle = if (missing == 0) "Усе налаштовано" else "Бракує: $missing",
                iconTint = if (missing == 0) AccentGreen else WarningRed,
                onClick = onPermissions,
                modifier = Modifier.appear(index = 5)
            )
            SettingsRow(
                icon = Icons.Outlined.Shield,
                title = "Резервне копіювання (JSON)",
                subtitle = "Експорт та імпорт конфігурації",
                onClick = onExportBackup,
                modifier = Modifier.appear(index = 6)
            )
            SettingsRow(
                icon = Icons.Outlined.Home,
                title = "Перевірити оновлення",
                subtitle = "Перевірка наявності нової версії",
                onClick = onCheckUpdates,
                modifier = Modifier.appear(index = 7)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
