package com.example.focusguardmobile.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.TodayStats
import com.example.focusguardmobile.ui.components.ClockBatteryRing
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.components.formatDurationShort
import com.example.focusguardmobile.ui.components.pluralUk
import com.example.focusguardmobile.ui.components.pressScale
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    stats: TodayStats,
    onStatsClick: () -> Unit,
    isDefaultLauncher: Boolean = true,
    onSetDefaultLauncherClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        ClockBatteryRing(modifier = Modifier.appear(index = 0))

        Spacer(modifier = Modifier.weight(1f))

        // Three facts about today. No praise, no blame: just numbers (spec, screen 8 tone).
        // Tapping any card opens the weekly report.
        val attempts = stats.counts.attempts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // cards appear one after another, left to right
            MetricCard(
                value = stats.screenTimeMillis?.let { formatDurationShort(it) } ?: "—",
                caption = if (stats.screenTimeMillis != null) "екранний\nчас" else "екранний час\n(немає доступу)",
                onClick = onStatsClick,
                modifier = Modifier.weight(1f).appear(index = 2)
            )
            MetricCard(
                value = stats.counts.declinedOnDelay.toString(),
                caption = "відмов\nз $attempts ${pluralUk(attempts, "спроби", "спроб", "спроб")}",
                valueColor = AccentGreen,
                onClick = onStatsClick,
                modifier = Modifier.weight(1f).appear(index = 3)
            )
            MetricCard(
                value = stats.streakDays.toString(),
                caption = "${pluralUk(stats.streakDays, "день", "дні", "днів")} без\nвідкриттів",
                onClick = onStatsClick,
                modifier = Modifier.weight(1f).appear(index = 4)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (!isDefaultLauncher) {
            TextButton(onClick = onSetDefaultLauncherClick) {
                Text(
                    text = "Зробити FocusGuard головним екраном",
                    color = AccentGreen,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    value: String,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary
) {
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(interactionSource)
            .clip(shape)
            .border(1.dp, OutlineDark, shape)
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // the number rolls up/down when it changes (e.g. right after a refusal)
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
            },
            label = "metricValue"
        ) { shown ->
            Text(
                text = shown,
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = valueColor,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = caption,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
