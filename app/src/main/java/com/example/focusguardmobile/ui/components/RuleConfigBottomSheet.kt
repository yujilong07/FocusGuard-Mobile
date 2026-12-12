package com.example.focusguardmobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.local.entity.PendingRuleChange
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.domain.RuleStrictness
import com.example.focusguardmobile.domain.TimeWindow
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OledBlack
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.SurfaceDark
import com.example.focusguardmobile.ui.theme.SurfaceRaised
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary
import com.example.focusguardmobile.ui.theme.WarningRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleConfigBottomSheet(
    app: AppInfo,
    existingRule: RuleEntity?,
    pendingChange: PendingRuleChange?,
    replacementCandidates: List<AppInfo>,
    onDismiss: () -> Unit,
    onSaveRule: (RuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit,
    onCancelPending: () -> Unit
) {
    // open fully right away, the sheet is tall enough
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val existingWindow = TimeWindow.parse(existingRule?.windowStart, existingRule?.windowEnd)
    var selectedMode by remember { mutableStateOf(existingRule?.mode ?: RuleMode.DELAY) }
    var selectedSeconds by remember { mutableStateOf(existingRule?.delaySeconds ?: 60) }
    var windowEnabled by remember { mutableStateOf(existingWindow != null) }
    var windowStart by remember { mutableStateOf(existingWindow?.startMinute ?: (19 * 60)) }
    var windowEnd by remember { mutableStateOf(existingWindow?.endMinute ?: (20 * 60)) }
    var limitMinutes by remember { mutableStateOf(existingRule?.dailyLimitMinutes) }
    var replacementPackage by remember { mutableStateOf(existingRule?.replacementPackage) }

    var editingTime by remember { mutableStateOf<TimeField?>(null) }
    var pickingReplacement by remember { mutableStateOf(false) }

    val draft = RuleEntity(
        packageName = app.packageName,
        mode = selectedMode,
        delaySeconds = selectedSeconds,
        windowStart = if (windowEnabled) TimeWindow.formatMinute(windowStart) else null,
        windowEnd = if (windowEnabled) TimeWindow.formatMinute(windowEnd) else null,
        replacementPackage = replacementPackage,
        dailyLimitMinutes = limitMinutes
    )
    // shown live under the button, so the 24 h delay is never a surprise
    val isRelaxation = existingRule != null && draft != existingRule &&
        !RuleStrictness.isStricterOrEqual(existingRule, draft)
    // the block screen (where the replacement is offered) can appear only in these cases
    val canBlock = selectedMode == RuleMode.BLOCKED || windowEnabled ||
        (limitMinutes != null && selectedMode != RuleMode.REMINDER)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = OutlineDark) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            SheetLabel("правило")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.label,
                fontSize = 24.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // A relaxation is already waiting
            if (pendingChange != null) {
                Spacer(modifier = Modifier.height(16.dp))
                PendingNotice(pendingChange, onCancelPending)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Mode choice
            SheetLabel("режим")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(RuleMode.DELAY, RuleMode.BLOCKED, RuleMode.REMINDER).forEach { mode ->
                    ModeOption(
                        mode = mode,
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode }
                    )
                }
            }

            // Delay length (DELAY only), slides in/out
            AnimatedVisibility(visible = selectedMode == RuleMode.DELAY) {
                Column {
                    Spacer(modifier = Modifier.height(24.dp))
                    SheetLabel("час очікування")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(60, 120, 200).forEach { seconds ->
                            DurationOption(
                                text = formatDelay(seconds),
                                selected = selectedSeconds == seconds,
                                onClick = { selectedSeconds = seconds },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Access window
            Spacer(modifier = Modifier.height(24.dp))
            SheetLabel("вікно доступу")
            Spacer(modifier = Modifier.height(10.dp))
            ToggleRow(
                title = "Лише у певні години",
                subtitle = "Поза вікном застосунок заблоковано",
                checked = windowEnabled,
                onCheckedChange = { windowEnabled = it }
            )
            AnimatedVisibility(visible = windowEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeChip("з", windowStart, Modifier.weight(1f)) { editingTime = TimeField.START }
                    TimeChip("до", windowEnd, Modifier.weight(1f)) { editingTime = TimeField.END }
                }
            }

            // Daily limit
            Spacer(modifier = Modifier.height(24.dp))
            SheetLabel("денний ліміт")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf<Int?>(null, 15, 30, 60, 120).forEach { minutes ->
                    DurationOption(
                        text = minutes?.let { if (it < 60) "$it хв" else "${it / 60} год" } ?: "Без",
                        selected = limitMinutes == minutes,
                        onClick = { limitMinutes = minutes },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            AnimatedVisibility(visible = limitMinutes != null) {
                Hint(
                    if (selectedMode == RuleMode.REMINDER) "Коли ліміт вичерпано, прийде сповіщення."
                    else "Коли ліміт вичерпано, застосунок заблоковано до кінця дня. Потрібен доступ до статистики використання."
                )
            }

            // Replacement (only where the block screen can appear)
            AnimatedVisibility(visible = canBlock) {
                Column {
                    Spacer(modifier = Modifier.height(24.dp))
                    SheetLabel("заміна на екрані блокування")
                    Spacer(modifier = Modifier.height(10.dp))
                    val replacementLabel = replacementCandidates
                        .find { it.packageName == replacementPackage }?.label
                    ChoiceRow(
                        title = replacementLabel ?: "Без заміни",
                        subtitle = "Що відкрити замість цього застосунку",
                        onClick = { pickingReplacement = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Save
            Button(
                onClick = {
                    onSaveRule(draft)
                    onDismiss()
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentGreen,
                    contentColor = OledBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = if (existingRule != null) "Оновити правило" else "Зберегти правило",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            AnimatedVisibility(visible = isRelaxation) {
                Hint("Це послаблення: воно набуде чинності через 24 години. Посилення діє одразу.")
            }

            // Delete (only for an existing rule)
            if (existingRule != null) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = {
                        onDeleteRule(app.packageName)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(text = "Видалити правило (через 24 год)", fontSize = 15.sp, color = WarningRed)
                }
            }
        }
    }

    editingTime?.let { field ->
        TimePickerDialog(
            initialMinute = if (field == TimeField.START) windowStart else windowEnd,
            onDismiss = { editingTime = null },
            onConfirm = { minute ->
                if (field == TimeField.START) windowStart = minute else windowEnd = minute
                // a window of zero length makes no sense: push the end one hour further
                if (windowStart == windowEnd) windowEnd = (windowStart + 60) % TimeWindow.MINUTES_PER_DAY
                editingTime = null
            }
        )
    }

    if (pickingReplacement) {
        AppPickerBottomSheet(
            apps = replacementCandidates,
            title = "Що відкрити замість",
            noneOptionLabel = "Без заміни",
            onDismiss = { pickingReplacement = false },
            onAppSelected = { picked ->
                replacementPackage = picked?.packageName
                pickingReplacement = false
            }
        )
    }
}

private enum class TimeField { START, END }

@Composable
private fun SheetLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
        color = TextSecondary
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        color = TextSecondary,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
    )
}

@Composable
private fun PendingNotice(change: PendingRuleChange, onCancel: () -> Unit) {
    val whenText = remember(change.effectiveAt) {
        SimpleDateFormat("d MMMM 'о' HH:mm", Locale.forLanguageTag("uk")).format(Date(change.effectiveAt))
    }
    val what = if (change.deleteRule) "Видалення правила" else "Послаблення правила"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OutlineDark, RoundedCornerShape(16.dp))
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = what, fontSize = 15.sp, color = TextPrimary)
            Text(text = "набуде чинності $whenText", fontSize = 13.sp, color = TextSecondary)
        }
        TextButton(onClick = onCancel) {
            Text("Скасувати", color = AccentGreen, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, OutlineDark, shape)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 16.sp, color = TextPrimary)
            Text(text = subtitle, fontSize = 13.sp, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OledBlack,
                checkedTrackColor = AccentGreen,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceRaised,
                uncheckedBorderColor = OutlineDark
            )
        )
    }
}

@Composable
private fun TimeChip(prefix: String, minute: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(SurfaceRaised)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = prefix, fontSize = 14.sp, color = TextSecondary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = TimeWindow.formatMinute(minute), fontSize = 18.sp, color = TextPrimary)
    }
}

@Composable
private fun ChoiceRow(title: String, subtitle: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, OutlineDark, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 16.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, fontSize = 13.sp, color = TextSecondary)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(initialMinute: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initialMinute / 60,
        initialMinute = initialMinute % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("Готово", color = AccentGreen)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати", color = TextSecondary) }
        },
        text = { TimePicker(state = state) }
    )
}

// One selectable row: icon, title + description, radio dot on the right
@Composable
private fun ModeOption(
    mode: RuleMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val accent = mode.modeColor()
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else OutlineDark,
        label = "modeBorder"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .clip(shape)
            .background(if (selected) SurfaceRaised else Color.Transparent)
            .border(1.dp, borderColor, shape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = mode.modeIcon(),
            contentDescription = null,
            tint = if (selected) accent else TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = mode.modeTitle(), fontSize = 16.sp, color = TextPrimary)
            Text(
                text = mode.modeDescription(),
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        RadioDot(selected = selected, color = accent)
    }
}

@Composable
private fun RadioDot(selected: Boolean, color: Color) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .border(1.5.dp, if (selected) color else OutlineDark, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun DurationOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(46.dp)
            .pressScale(interactionSource, pressedScale = 0.94f)
            .clip(shape)
            .background(if (selected) SurfaceRaised else Color.Transparent)
            .border(1.dp, if (selected) AccentGreen else OutlineDark, shape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            color = if (selected) AccentGreen else TextPrimary,
            maxLines = 1
        )
    }
}
