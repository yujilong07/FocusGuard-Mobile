package com.example.focusguardmobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.model.AppInfo.AppInfo

@Composable
fun BlockScreen(
    app: AppInfo,
    rule: RuleEntity,
    replacementApp: AppInfo?,
    onOpenReplacement: (AppInfo) -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Жест "Назад" повертає на головний екран
    BackHandler { onBackHome() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Назва додатку вгорі
        Text(
            text = app.label,
            fontSize = 17.sp,
            color = Color(0xFFAAAAAA),
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        // 2. Великий мінімалістичний заголовок
        Text(
            text = "Заблоковано\nправилом",
            fontSize = 36.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
            lineHeight = 44.sp,
            color = Color.White
        )

        // 3. Інформація про години доступу
        if (rule.windowStart != null && rule.windowEnd != null) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Доступ відкриється о ${rule.windowStart}",
                fontSize = 15.sp,
                color = Color(0xFFAAAAAA)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "вікно: ${rule.windowStart} до ${rule.windowEnd}",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // 4. Кнопка заміни (зелена окантовка, як на макеті)
        if (replacementApp != null) {
            OutlinedButton(
                onClick = { onOpenReplacement(replacementApp) },
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFF2EE6A6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Замість цього: ${replacementApp.label}",
                    fontSize = 16.sp,
                    color = Color(0xFF2EE6A6)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 5. Кнопка "Повернутись на головний"
        OutlinedButton(
            onClick = onBackHome,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFF333333)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "Повернутись на головний",
                fontSize = 16.sp,
                color = Color(0xFFCCCCCC)
            )
        }
    }
}
