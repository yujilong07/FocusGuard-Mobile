package com.example.focusguardmobile.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary
import com.example.focusguardmobile.ui.theme.WarningRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BatteryState(val percent: Int, val isCharging: Boolean)

/**
 * Subscribes to the system battery broadcast while this composable is on screen.
 * DisposableEffect = "register on enter, unregister on leave" (no leaked receivers).
 */
@Composable
fun rememberBatteryState(): BatteryState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(BatteryState(percent = 0, isCharging = false)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                state = intent.toBatteryState()
            }
        }
        // ACTION_BATTERY_CHANGED is "sticky": registering immediately returns the last value.
        val sticky = ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        sticky?.let { state = it.toBatteryState() }

        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

private fun Intent.toBatteryState(): BatteryState {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val status = getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else 0
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryState(percent, charging)
}

/** Current time that re-emits exactly at the start of every minute. */
@Composable
fun rememberCurrentTime(): Date {
    val now by produceState(initialValue = Date()) {
        while (true) {
            val millisToNextMinute = 60_000 - System.currentTimeMillis() % 60_000
            delay(millisToNextMinute)
            value = Date()
        }
    }
    return now
}

@Composable
fun ClockBatteryRing(
    modifier: Modifier = Modifier,
    size: Dp = 260.dp,
    strokeWidth: Dp = 3.dp
) {
    val now = rememberCurrentTime()
    val battery = rememberBatteryState()

    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val date = remember(now) { SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("uk")).format(now) }

    val sweep by animateFloatAsState(
        targetValue = 360f * battery.percent / 100f,
        animationSpec = tween(durationMillis = 900),
        label = "batterySweep"
    )
    val arcColor by animateColorAsState(
        targetValue = when {
            battery.isCharging -> AccentGreen
            battery.percent <= 15 -> WarningRed
            else -> TextPrimary
        },
        label = "batteryColor"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            // background track
            drawArc(
                color = OutlineDark,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            // battery level, starting from 12 o'clock and going clockwise
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = time,
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                color = TextPrimary
            )
            Text(text = date, fontSize = 15.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (battery.isCharging) "⚡ ${battery.percent}%" else "${battery.percent}%",
                fontSize = 13.sp,
                color = if (battery.isCharging) AccentGreen else TextSecondary
            )
        }
    }
}
