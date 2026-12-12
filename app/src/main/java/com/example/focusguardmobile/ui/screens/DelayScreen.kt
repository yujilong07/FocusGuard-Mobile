package com.example.focusguardmobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DelayScreen(
    appLabel: String,
    totalSeconds: Int,
    onTimerFinished: () -> Unit,
    elapsedMillis: () -> Long,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Системний жест "Назад" = відмова
    BackHandler { onCancel() }

    // Екран зник (Home, інший застосунок, вимкнення екрана) = відмова.
    // Поворот відсікається в MainActivity через isChangingConfigurations.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        onCancel()
    }

    var secondsLeft  by remember { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(Unit) {
        val totalMillis = totalSeconds * 1000L

        while (true) {
            val leftMillis = totalMillis - elapsedMillis()
            secondsLeft = ((leftMillis + 999) / 1000).toInt().coerceAtLeast(0)

            if (secondsLeft == 0) break
            delay(250L)
        }
        onTimerFinished()
    }

    val minutes = secondsLeft / 60
    val seconds = secondsLeft % 60
    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    val targetProgress = (totalSeconds - secondsLeft).toFloat() / totalSeconds.coerceAtLeast(1)

    // The value jumps once per second; animating it makes the ring move smoothly in between
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
        label = "delayProgress"
    )

    // On enter the grey track "draws itself" around the timer once
    val trackSweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        trackSweep.animateTo(360f, tween(durationMillis = 800, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top: app name
        Text(
            text = appLabel,
            fontSize = 20.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(top = 24.dp)
                .appear(index = 0)
        )

        Spacer(modifier = Modifier.weight(1f))

        // 2. Centre: progress ring with the remaining time inside
        Box(
            modifier = Modifier
                .size(260.dp)
                .appear(index = 1),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 3.dp.toPx()
                val inset = strokePx / 2
                val arcSize = Size(size.width - strokePx, size.height - strokePx)

                // track
                drawArc(
                    color = OutlineDark,
                    startAngle = -90f,
                    sweepAngle = trackSweep.value,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
                // progress, starting at 12 o'clock
                drawArc(
                    color = AccentGreen,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            Text(
                text = formattedTime,
                // "tnum" = equal-width digits, so the time doesn't jiggle every second
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 60.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // 3. Bottom: quiet "Повернутись" button
        OutlinedButton(
            onClick = {onCancel()},
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, OutlineDark),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .appear(index = 3)
        ) {
            Text(
                text = "Повернутись",
                fontSize = 16.sp,
                color = TextSecondary
            )
        }
    }
}
