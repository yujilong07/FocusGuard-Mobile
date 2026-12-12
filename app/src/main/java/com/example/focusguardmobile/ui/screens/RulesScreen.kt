package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.local.entity.PendingRuleChange
import com.example.focusguardmobile.data.local.entity.RuleEntity
import androidx.compose.material.icons.outlined.Schedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.appear
import com.example.focusguardmobile.ui.components.formatDelay
import com.example.focusguardmobile.ui.components.pressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import com.example.focusguardmobile.ui.components.modeColor
import com.example.focusguardmobile.ui.components.modeIcon
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.SurfaceRaised
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary


@Composable
fun RulesScreen(
    rules: List<RuleEntity>,
    pendingChanges: List<PendingRuleChange>,
    apps: List<AppInfo>,
    onBackClick: () -> Unit,
    onAddRuleClick: () -> Unit,
    onRuleClick: (RuleEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    // for instant lookup of an app name by packageName
    val appMap = remember(apps) { apps.associateBy { it.packageName } }
    val pendingMap = remember(pendingChanges) { pendingChanges.associateBy { it.packageName } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Header: back + title
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Назад",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "Правила", fontSize = 26.sp, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = if (rules.isEmpty()) "ЗАСТОСУНКИ З ПРАВИЛАМИ" else "ЗАСТОСУНКИ З ПРАВИЛАМИ · ${rules.size}",
            fontSize = 12.sp,
            letterSpacing = 1.5.sp,
            color = TextSecondary,
            modifier = Modifier.padding(start = 8.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            if (rules.isEmpty()) {
                item {
                    Text(
                        text = "Поки що правил немає.\nОберіть застосунок, який хочете обмежити.",
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }
            }

            itemsIndexed(rules, key = { _, rule -> rule.packageName }) { index, rule ->
                RuleCard(
                    appName = appMap[rule.packageName]?.label ?: rule.packageName,
                    rule = rule,
                    pending = pendingMap[rule.packageName],
                    onClick = { onRuleClick(rule) },
                    // appear: staggered entrance; animateItem: smooth add/remove/reorder
                    modifier = Modifier
                        .animateItem()
                        .appear(index = index)
                )
            }

            item(key = "add") {
                AddRuleButton(
                    onClick = onAddRuleClick,
                    modifier = Modifier
                        .animateItem()
                        .appear(index = rules.size)
                )
            }
        }

        // Hint at the bottom: relaxation asymmetry
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Посилення діє одразу, послаблення через 24 години",
                fontSize = 13.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun RuleCard(
    appName: String,
    rule: RuleEntity,
    pending: PendingRuleChange?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .clip(shape)
            .border(1.dp, OutlineDark, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // mode badge
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = rule.mode.modeIcon(),
                contentDescription = null,
                tint = rule.mode.modeColor(),
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appName,
                fontSize = 17.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatRuleSubtitle(rule),
                fontSize = 13.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (pending != null) {
                val whenText = remember(pending.effectiveAt) {
                    SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("uk")).format(Date(pending.effectiveAt))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = (if (pending.deleteRule) "видалення " else "послаблення ") + whenText,
                        fontSize = 12.sp,
                        color = AccentGreen,
                        maxLines = 1
                    )
                }
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AddRuleButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .border(1.dp, AccentGreen, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = AccentGreen,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = "Додати застосунок", fontSize = 16.sp, color = AccentGreen)
    }
}

private fun formatRuleSubtitle(rule: RuleEntity): String {
    val modeText = when (rule.mode) {
        RuleMode.BLOCKED -> "заблоковано"
        RuleMode.DELAY -> "очікування ${formatDelay(rule.delaySeconds)}"
        RuleMode.REMINDER -> "нагадування"
    }
    val windowText = if (rule.windowStart != null && rule.windowEnd != null) {
        " · ${rule.windowStart}–${rule.windowEnd}"
    } else ""

    val limitText = if (rule.dailyLimitMinutes != null) {
        " · ${rule.dailyLimitMinutes} хв/день"
    } else ""

    return "$modeText$windowText$limitText"
}
