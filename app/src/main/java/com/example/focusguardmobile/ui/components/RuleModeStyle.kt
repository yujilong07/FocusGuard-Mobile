package com.example.focusguardmobile.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.WarningRed

// Visual identity of each rule mode, shared by the rules list and the rule sheet,
// so the same mode always has the same icon, colour and wording.

fun RuleMode.modeIcon(): ImageVector = when (this) {
    RuleMode.DELAY -> Icons.Outlined.HourglassEmpty
    RuleMode.BLOCKED -> Icons.Outlined.Block
    RuleMode.REMINDER -> Icons.Outlined.NotificationsNone
}

fun RuleMode.modeColor(): Color = when (this) {
    RuleMode.DELAY -> AccentGreen
    RuleMode.BLOCKED -> WarningRed
    RuleMode.REMINDER -> TextPrimary
}

fun RuleMode.modeTitle(): String = when (this) {
    RuleMode.DELAY -> "Очікування"
    RuleMode.BLOCKED -> "Блокування"
    RuleMode.REMINDER -> "Нагадування"
}

fun RuleMode.modeDescription(): String = when (this) {
    RuleMode.DELAY -> "Пауза з таймером перед відкриттям"
    RuleMode.BLOCKED -> "Недоступний, пропонується заміна"
    RuleMode.REMINDER -> "Лише сповіщення про перевищення ліміту"
}

// 60 -> "1 хв", 200 -> "3 хв 20 с"
fun formatDelay(seconds: Int): String {
    val min = seconds / 60
    val sec = seconds % 60
    return when {
        min == 0 -> "$sec с"
        sec == 0 -> "$min хв"
        else -> "$min хв $sec с"
    }
}
