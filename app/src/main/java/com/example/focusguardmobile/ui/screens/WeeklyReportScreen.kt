package com.example.focusguardmobile.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.DayUsage
import com.example.focusguardmobile.data.WeeklyReport
import com.example.focusguardmobile.ui.components.ScreenHeader
import com.example.focusguardmobile.ui.components.SectionLabel
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.components.formatDuration
import com.example.focusguardmobile.ui.components.pluralUk
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DayTextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val Ukrainian: Locale = Locale.forLanguageTag("uk")
private val BarColor = Color(0xFF48484A) // a step above the outline: visible, but quieter than the selection

/**
 * Screen 8 of the spec: screen time for 7 days, change against last week, refusals.
 * Numbers without moralising: no "great job" / "too much", the user draws the conclusions.
 */
@Composable
fun WeeklyReportScreen(
    report: WeeklyReport?,
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "Тиждень", onBack = onBack)
        Spacer(modifier = Modifier.height(20.dp))

        if (report == null) {
            Text("Рахуємо…", color = TextSecondary, modifier = Modifier.padding(8.dp))
            return@Column
        }

        // ---- Screen time ----
        SectionLabel("екранний час")
        Spacer(modifier = Modifier.height(8.dp))
        val days = report.days
        if (days == null) {
            NoUsageAccess(onOpenPermissions)
        } else {
            Text(
                text = formatDuration(report.thisWeekMillis ?: 0L),
                fontSize = 36.sp,
                fontWeight = FontWeight.Light,
                color = TextPrimary,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .appear(index = 0)
            )
            Text(
                text = weekComparison(report.thisWeekMillis ?: 0L, report.lastWeekMillis ?: 0L),
                fontSize = 14.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            DayBarChart(days = days, modifier = Modifier.appear(index = 1))
        }

        // ---- Attempts and refusals ----
        Spacer(modifier = Modifier.height(28.dp))
        SectionLabel("спроби й відмови")
        Spacer(modifier = Modifier.height(10.dp))
        val c = report.counts
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.appear(index = 2)) {
            CountTile(c.attempts, pluralUk(c.attempts, "спроба", "спроби", "спроб"), Modifier.weight(1f))
            CountTile(c.declinedOnDelay, pluralUk(c.declinedOnDelay, "відмова", "відмови", "відмов"), Modifier.weight(1f), AccentGreen)
            CountTile(c.replacements, pluralUk(c.replacements, "заміна", "заміни", "замін"), Modifier.weight(1f))
            CountTile(c.opened, pluralUk(c.opened, "відкриття", "відкриття", "відкриттів"), Modifier.weight(1f))
        }
        c.declineShare?.let { share ->
            Spacer(modifier = Modifier.height(16.dp))
            ShareBar(share = share)
        }

        // ---- Per app ----
        if (report.apps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))
            SectionLabel("за застосунками")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.apps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OutlineDark, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                fontSize = 16.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val a = app.counts
                            Text(
                                text = "${a.attempts} ${pluralUk(a.attempts, "спроба", "спроби", "спроб")} · " +
                                    "${a.declinedOnDelay} ${pluralUk(a.declinedOnDelay, "відмова", "відмови", "відмов")}",
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                        app.screenTimeMillis?.let {
                            Text(text = formatDuration(it), fontSize = 14.sp, color = TextPrimary)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun weekComparison(thisWeek: Long, lastWeek: Long): String {
    if (lastWeek <= 0L) return "за минулий тиждень даних немає"
    val percent = ((thisWeek - lastWeek) * 100.0 / lastWeek).roundToInt()
    return when {
        percent == 0 -> "стільки ж, як минулого тижня"
        percent < 0 -> "на ${abs(percent)}% менше, ніж минулого тижня"
        else -> "на $percent% більше, ніж минулого тижня"
    }
}

/**
 * One bar per day. Single series -> no legend, the section title names it.
 * Tap a bar to read its exact value (shown above the chart); today is selected at first.
 */
@Composable
private fun DayBarChart(days: List<DayUsage>, modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableIntStateOf(days.lastIndex) }
    val maxValue = (days.maxOfOrNull { it.screenTimeMillis } ?: 0L).coerceAtLeast(60_000L)

    // bars grow from the baseline once, when the report opens
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }

    Column(modifier = modifier.fillMaxWidth()) {
        val day = days.getOrNull(selected)
        if (day != null) {
            Text(
                text = day.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Ukrainian)) +
                    " · " + formatDuration(day.screenTimeMillis),
                fontSize = 14.sp,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp) // the gap between neighbouring bars
        ) {
            days.forEachIndexed { index, d ->
                val fraction = d.screenTimeMillis.toFloat() / maxValue
                val isSelected = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // the hit target is the whole column, much bigger than a short bar
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { selected = index }
                        .semantics {
                            contentDescription = "${d.date.dayOfWeek.getDisplayName(DayTextStyle.FULL, Ukrainian)}: ${formatDuration(d.screenTimeMillis)}"
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawBar(
                            fraction = fraction * grow.value,
                            color = if (isSelected) AccentGreen else BarColor
                        )
                    }
                }
            }
        }
        // recessive baseline
        Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
            drawRect(color = OutlineDark)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEachIndexed { index, d ->
                Text(
                    text = d.date.dayOfWeek.getDisplayName(DayTextStyle.SHORT, Ukrainian),
                    fontSize = 12.sp,
                    color = if (index == selected) TextPrimary else TextSecondary,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                )
            }
        }
    }
}

/** A bar anchored to the bottom, rounded (4 dp) only at its free top end. */
private fun DrawScope.drawBar(fraction: Float, color: Color) {
    val barWidth = size.width * 0.6f
    val left = (size.width - barWidth) / 2
    // even an empty day gets a 2 dp stub, so "zero" is visibly different from "no data"
    val height = (size.height * fraction).coerceAtLeast(2.dp.toPx())
    val top = size.height - height
    val radius = 4.dp.toPx().coerceAtMost(height / 2)
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                left = left,
                top = top,
                right = left + barWidth,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(radius),
                topRightCornerRadius = CornerRadius(radius),
                bottomLeftCornerRadius = CornerRadius.Zero,
                bottomRightCornerRadius = CornerRadius.Zero
            )
        )
    }
    drawPath(path, color)
}

@Composable
private fun CountTile(value: Int, caption: String, modifier: Modifier = Modifier, valueColor: Color = TextPrimary) {
    Column(
        modifier = modifier
            .border(1.dp, OutlineDark, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 20.sp,
            color = valueColor
        )
        Text(text = caption, fontSize = 11.sp, color = TextSecondary, maxLines = 1)
    }
}

/** "How often a waiting screen ended in a refusal" as a thin meter with the number beside it. */
@Composable
private fun ShareBar(share: Float) {
    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Частка відмов на екрані очікування",
                fontSize = 14.sp,
                color = TextSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(text = "${(share * 100).roundToInt()}%", fontSize = 14.sp, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(color = OutlineDark, cornerRadius = r)
            drawRoundRect(
                color = AccentGreen,
                size = Size(size.width * share.coerceIn(0f, 1f), size.height),
                topLeft = Offset.Zero,
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun NoUsageAccess(onOpenPermissions: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OutlineDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text("Немає доступу до статистики використання", fontSize = 15.sp, color = TextPrimary)
        Text(
            "Без нього FocusGuard не бачить екранного часу. Спроби й відмови нижче рахуються все одно.",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = TextSecondary
        )
        TextButton(onClick = onOpenPermissions) { Text("Надати доступ", color = AccentGreen) }
    }
}
