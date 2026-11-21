package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.model.AppInfo.AppInfo


@Composable
fun RulesScreen(
    rules: List<RuleEntity>,
    apps: List<AppInfo>,
    onBackClick: () -> Unit,
    onAddRuleClick: () -> Unit,
    onRuleClick: (RuleEntity) -> Unit,
    modifier: Modifier = Modifier
    ){
    //for instant search of name packageName
    val appMap = apps.associateBy { it.packageName }

    Column(modifier = modifier.
    fillMaxSize().
    padding(horizontal = 24.dp, vertical = 16.dp)) {
        Spacer(modifier= Modifier.height(24.dp))

        //back button
        Row(modifier= Modifier.fillMaxWidth()) {
            Text(
                text = "←",
                fontSize = 24.sp,
                modifier = Modifier.clickable{onBackClick()}.padding(end = 16.dp)

            )
            Text(
                text = "Правила",
                fontSize = 22.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        //list of rules

        LazyColumn( modifier= Modifier.weight(1f)) {
            items(rules, key = {it.packageName}) { rule ->
                val appName = appMap[rule.packageName]?.label ?: rule.packageName

                Column(modifier = Modifier.fillMaxWidth()
                    .clickable { onRuleClick(rule) }
                    .padding(vertical = 12.dp))
                {
                    Text(text = appName, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatRuleSubtitle(rule),
                        fontSize = 14.sp,
                        color = Color.Gray
                        )
                }
            }
            //button add app to rules
            item {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onAddRuleClick,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) { Text(
                    text = "+ Додати застосунок",
                    fontSize = 16.sp
                )}
            }
        }

        //hint in low part of screen
        Text(
            text = "Послаблення діє через 24 години",
            fontSize = 13.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 16.dp)
        )
    }
}

private fun formatRuleSubtitle(rule: RuleEntity) : String {
    val modeText = when (rule.mode){
        RuleMode.BLOCKED -> "заблоковано"
        RuleMode.DELAY -> "очікування ${rule.delaySeconds} с"
        RuleMode.REMINDER -> "нагадати"
    }
    val windowText = if (rule.windowStart != null && rule.windowEnd != null) {
        " · вікно ${rule.windowStart} до ${rule.windowEnd}"
    } else ""

    val limitText = if (rule.dailyLimitMinutes != null) {
        " · ${rule.dailyLimitMinutes} хв на день"
    } else ""

    return "$modeText$windowText$limitText"
}