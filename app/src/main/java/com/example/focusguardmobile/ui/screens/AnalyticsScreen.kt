package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.WeeklyReport
import com.example.focusguardmobile.ui.components.ChartBarData
import com.example.focusguardmobile.ui.components.UsageBarChart
import com.example.focusguardmobile.ui.components.formatDurationShort
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OledBlack
import com.example.focusguardmobile.ui.theme.SurfaceDark
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary

@Composable
fun AnalyticsScreen(
    report: WeeklyReport?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dayLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
    val days = report?.days ?: emptyList()
    val chartBars = days.mapIndexed { index, day ->
        ChartBarData(
            label = dayLabels.getOrElse(index) { "" },
            value = day.screenTimeMillis.toFloat() / (1000 * 60),
            displayValue = formatDurationShort(day.screenTimeMillis)
        )
    }

    val totalScreenTime = days.sumOf { it.screenTimeMillis }
    val totalAttempts = report?.counts?.attempts ?: 0
    val totalRefusals = report?.counts?.declinedOnDelay ?: 0
    val successRate = if (totalAttempts > 0) (totalRefusals * 100) / totalAttempts else 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = TextPrimary
                )
            }
            Text(
                text = "Детальна аналітика",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Екранний час за тиждень",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "Загалом: ${formatDurationShort(totalScreenTime)}",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                UsageBarChart(bars = chartBars, barColor = AccentGreen)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Спроб відкриття", fontSize = 12.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = totalAttempts.toString(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Успішність відмов", fontSize = 12.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$successRate%",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentGreen
                    )
                }
            }
        }
    }
}
