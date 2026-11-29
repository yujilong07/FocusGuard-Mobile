package com.example.focusguardmobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OledBlack
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.SurfaceDark
import com.example.focusguardmobile.ui.theme.SurfaceRaised
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary
import com.example.focusguardmobile.ui.theme.WarningRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleConfigBottomSheet(
    app: AppInfo,
    existingRule: RuleEntity?,
    onDismiss: () -> Unit,
    onSaveRule: (RuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    // open fully right away, the sheet is tall enough
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMode by remember { mutableStateOf(existingRule?.mode ?: RuleMode.DELAY) }
    var selectedSeconds by remember { mutableStateOf(existingRule?.delaySeconds ?: 60) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = OutlineDark) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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

            Spacer(modifier = Modifier.height(32.dp))

            // Save
            Button(
                onClick = {
                    val newRule = RuleEntity(
                        packageName = app.packageName,
                        mode = selectedMode,
                        delaySeconds = selectedSeconds
                    )
                    onSaveRule(newRule)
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
                    Text(text = "Видалити правило", fontSize = 15.sp, color = WarningRed)
                }
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
        color = TextSecondary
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
            fontSize = 15.sp,
            color = if (selected) AccentGreen else TextPrimary,
            maxLines = 1
        )
    }
}
