package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.ui.components.ClockBatteryRing
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    isDefaultLauncher: Boolean = true,
    onSetDefaultLauncherClick: () -> Unit = {},
    declinesToday: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        ClockBatteryRing(modifier = Modifier.appear(index = 0))

        Text("Відмов сьогодні: ${declinesToday.toString()}")

        Spacer(modifier = Modifier.weight(1f))

        // Metrics — real values come in Stage 4 (AccessEvent journal)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // cards appear one after another, left to right
            MetricCard(value = "—", caption = "екранний\nчас", modifier = Modifier.weight(1f).appear(index = 2))
            MetricCard(value = "—", caption = "відмов\nсьогодні", valueColor = AccentGreen, modifier = Modifier.weight(1f).appear(index = 3))
            MetricCard(value = "—", caption = "днів\nбез соцмереж", modifier = Modifier.weight(1f).appear(index = 4))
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
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary
) {
    Column(
        modifier = modifier
            .border(1.dp, OutlineDark, RoundedCornerShape(16.dp))
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Medium, color = valueColor)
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
