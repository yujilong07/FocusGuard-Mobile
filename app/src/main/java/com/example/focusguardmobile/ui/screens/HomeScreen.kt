package com.example.focusguardmobile.ui.screens

import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    onCameraClick: () -> Unit,
    onDialerClick: () -> Unit,
    isDefaultLauncher: Boolean = true,
    onSetDefaultLauncherClick: () -> Unit = {},
    modifier: Modifier = Modifier)
{
    val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    val currentDate = SimpleDateFormat("EEEE, d MMMM", Locale("uk")).format(Date())

    Column(
        modifier = modifier.fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))
        //date and time
        Text(text = currentTime, fontSize = 56.sp)
        Text(text = currentDate, fontSize = 16.sp)

        Spacer(modifier = Modifier.weight(1f))

        //metrics of widgets
        Text(text = "Екранний час: ${null}")
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Спроб і відмов: ${null}")
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Серія без соцмереж: ${null}")

        Spacer(modifier = Modifier.weight(1f))

        if(!isDefaultLauncher){
            TextButton(onClick = (onSetDefaultLauncherClick)) {
                Text(text = "⚠\uFE0F Встановити FocusGuard за замовчуванням")
            }
        }
        //lower buttons: call and camera

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ){
            TextButton(onClick = onCameraClick ) {
                Text(text = "Камера")
            }
            TextButton(onClick = onDialerClick) {
                Text(text = "Дзвінки")
            }
        }
    }
}