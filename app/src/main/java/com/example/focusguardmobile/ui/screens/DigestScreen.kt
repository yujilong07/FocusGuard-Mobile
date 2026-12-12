package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.local.entity.DigestNotification
import com.example.focusguardmobile.digest.DigestScheduler
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppPickerBottomSheet
import com.example.focusguardmobile.ui.components.ScreenHeader
import com.example.focusguardmobile.ui.components.SectionLabel
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OledBlack
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.SurfaceRaised
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val HOUR_CHOICES = listOf(7, 9, 11, 13, 15, 17, 19, 21)

/** Screen 7 of the spec: which apps are collected, delivery hours, what is waiting. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigestScreen(
    hasNotificationAccess: Boolean,
    allApps: List<AppInfo>,
    digestPackages: Set<String>,
    hours: Set<Int>,
    pending: List<DigestNotification>,
    lastDigest: List<DigestNotification>,
    onAddApp: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onToggleHour: (Int) -> Unit,
    onDeliverNow: () -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var picking by remember { mutableStateOf(false) }
    val labels = remember(allApps) { allApps.associate { it.packageName to it.label } }
    fun labelOf(pkg: String) = labels[pkg] ?: pkg

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "Дайджест", onBack = onBack)
        Text(
            text = "Сповіщення від вибраних застосунків не відволікають щохвилини, а приходять однією пачкою у вибрані години.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )

        if (!hasNotificationAccess) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OutlineDark, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text("Потрібен доступ до сповіщень", fontSize = 15.sp, color = TextPrimary)
                Text(
                    "Без нього FocusGuard не може збирати сповіщення.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                TextButton(onClick = onOpenNotificationAccess) { Text("Надати доступ", color = AccentGreen) }
            }
        }

        // ---- Apps ----
        Spacer(modifier = Modifier.height(20.dp))
        SectionLabel("від яких застосунків")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            digestPackages.sortedBy { labelOf(it).lowercase() }.forEach { pkg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineDark, RoundedCornerShape(16.dp))
                        .padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labelOf(pkg),
                        fontSize = 16.sp,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = { onRemoveApp(pkg) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Прибрати", tint = TextSecondary)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { picking = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Додати застосунок", fontSize = 16.sp, color = AccentGreen)
            }
        }

        // ---- Hours ----
        Spacer(modifier = Modifier.height(20.dp))
        SectionLabel("години доставки")
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (HOUR_CHOICES + hours.filter { it !in HOUR_CHOICES }).sorted().forEach { hour ->
                HourChip(hour = hour, selected = hour in hours, onClick = { onToggleHour(hour) })
            }
        }
        val next = DigestScheduler.nextDelivery(hours)
        if (next != null && digestPackages.isNotEmpty()) {
            Text(
                text = "Наступний дайджест: " + next.format(DateTimeFormatter.ofPattern("HH:mm")) +
                    if (next.toLocalDate() != java.time.LocalDate.now()) " завтра" else "",
                fontSize = 13.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            )
        }

        // ---- Waiting ----
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("чекає · ${pending.size}", modifier = Modifier.weight(1f))
            if (pending.isNotEmpty()) {
                TextButton(onClick = onDeliverNow) { Text("Доставити зараз", color = AccentGreen, fontSize = 14.sp) }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (pending.isEmpty()) {
            Text(
                "Поки що нічого не зібрано.",
                fontSize = 14.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        } else {
            NotificationList(pending, ::labelOf, onOpenApp)
        }

        // ---- Last delivered ----
        if (lastDigest.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            SectionLabel("доставлено за добу")
            Spacer(modifier = Modifier.height(6.dp))
            NotificationList(lastDigest, ::labelOf, onOpenApp)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (picking) {
        AppPickerBottomSheet(
            apps = allApps.filter { it.packageName !in digestPackages },
            title = "Збирати сповіщення від",
            onDismiss = { picking = false },
            onAppSelected = { app ->
                app?.let { onAddApp(it.packageName) }
                picking = false
            }
        )
    }
}

@Composable
private fun HourChip(hour: Int, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) AccentGreen else Color.Transparent)
            .border(1.dp, if (selected) AccentGreen else OutlineDark, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = String.format(Locale.ROOT, "%02d:00", hour),
            fontSize = 14.sp,
            color = if (selected) OledBlack else TextPrimary
        )
    }
}

/** Grouped by app; tapping a row opens the app (through the rules, like any other launch). */
@Composable
private fun NotificationList(
    items: List<DigestNotification>,
    labelOf: (String) -> String,
    onOpenApp: (String) -> Unit
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.groupBy { it.packageName }.forEach { (pkg, group) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceRaised)
                    .clickable { onOpenApp(pkg) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "${labelOf(pkg)} · ${group.size}",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                group.take(4).forEach { n ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Row {
                        Text(
                            text = listOf(n.title, n.text).filter { it.isNotBlank() }.joinToString(": "),
                            fontSize = 15.sp,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = timeFormat.format(Date(n.postedAt)), fontSize = 12.sp, color = TextSecondary)
                    }
                }
                if (group.size > 4) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("і ще ${group.size - 4}", fontSize = 13.sp, color = TextSecondary)
                }
            }
        }
    }
}
