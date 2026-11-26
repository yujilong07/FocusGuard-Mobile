package com.example.focusguardmobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DelayScreen(
    app: AppInfo,
    totalSeconds: Int,
    onTimerFinished: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Системний жест "Назад" = відмова
    BackHandler { onCancel() }

    var secondsLeft by remember { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        onTimerFinished()
    }

    val minutes = secondsLeft / 60
    val seconds = secondsLeft % 60
    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    val progress = (totalSeconds - secondsLeft).toFloat() / totalSeconds.coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Верх: назва застосунку акуратно по центру
        Text(
            text = app.label,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFFAAAAAA),
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        // 2. Центр: великий мінімалістичний таймер і прогрес-бар
        Text(
            text = formattedTime,
            fontSize = 72.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 2.sp,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Акуратна смужка прогресу по центру з фіксованою шириною (як у макеті)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .width(200.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = Color(0xFF2EE6A6), // Приємний мінімалістичний зелений з макета
            trackColor = Color(0xFF222222)
        )

        Spacer(modifier = Modifier.weight(1f))

        // 3. Низ: акуратна кнопка "Повернутись" у рамці
        OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "Повернутись",
                fontSize = 16.sp,
                color = Color(0xFFCCCCCC)
            )
        }
    }
}
