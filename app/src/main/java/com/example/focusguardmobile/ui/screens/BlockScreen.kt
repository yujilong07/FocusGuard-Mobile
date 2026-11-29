package com.example.focusguardmobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.example.focusguardmobile.ui.components.appear
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary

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

    // Lock "pops" in with a soft bounce, then gives a short shake: "closed"
    val lockScale = remember { Animatable(0.6f) }
    val lockRotation = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        lockScale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )
    }
    LaunchedEffect(Unit) {
        delay(300)
        lockRotation.animateTo(0f, keyframes {
            durationMillis = 500
            (-10f) at 80
            8f at 180
            (-5f) at 280
            3f at 380
        })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. App name at the top
        Text(
            text = app.label,
            fontSize = 20.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(top = 24.dp)
                .appear(index = 0)
        )

        Spacer(modifier = Modifier.weight(1f))

        // 2. Lock in a thin circle
        Box(
            modifier = Modifier
                .size(96.dp)
                .appear(index = 1)
                .border(1.dp, OutlineDark, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = lockScale.value
                        scaleY = lockScale.value
                        rotationZ = lockRotation.value
                    }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Заблоковано\nправилом",
            fontSize = 34.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
            lineHeight = 42.sp,
            color = TextPrimary,
            modifier = Modifier.appear(index = 2)
        )

        // 3. Access window, if the rule has one
        if (rule.windowStart != null && rule.windowEnd != null) {
            Spacer(modifier = Modifier.height(28.dp))
            Row(
                modifier = Modifier
                    .appear(index = 3)
                    .border(1.dp, OutlineDark, RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Відкриється о ${rule.windowStart}",
                        fontSize = 15.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "вікно доступу ${rule.windowStart} – ${rule.windowEnd}",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 4. Replacement: the main action on this screen
        if (replacementApp != null) {
            Text(
                text = "ЗАМІСТЬ ЦЬОГО",
                fontSize = 12.sp,
                letterSpacing = 1.5.sp,
                color = TextSecondary,
                modifier = Modifier.appear(index = 4)
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onOpenReplacement(replacementApp) },
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, AccentGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .appear(index = 4)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = replacementApp.label,
                        fontSize = 16.sp,
                        color = AccentGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 5. Quiet way back
        TextButton(
            onClick = onBackHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .appear(index = 5)
        ) {
            Text(
                text = "Повернутись на головний",
                fontSize = 16.sp,
                color = TextSecondary
            )
        }
    }
}
