package com.example.focusguardmobile.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.theme.AccentGreen
import com.example.focusguardmobile.ui.theme.TextSecondary

/** The letter an app is filed under: first letter of its name, "#" for digits and symbols. */
fun indexLetter(label: String): Char {
    val first = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
    return if (first.isLetter()) first else '#'
}

/** Letter -> position of the first app with it, in list order. */
fun buildLetterIndex(apps: List<AppInfo>): List<Pair<Char, Int>> {
    val result = mutableListOf<Pair<Char, Int>>()
    val seen = mutableSetOf<Char>()
    apps.forEachIndexed { i, app ->
        val letter = indexLetter(app.label)
        if (seen.add(letter)) result += letter to i
    }
    return result
}

/**
 * Vertical strip of letters on the right edge. Touch or slide over it: [onLetterSelected]
 * fires every time the finger reaches another letter, [onRelease] when it lifts.
 */
@Composable
fun LetterIndexBar(
    letters: List<Char>,
    activeLetter: Char?,
    onLetterSelected: (Int) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(28.dp)
            .padding(vertical = 8.dp)
            .pointerInput(letters) {
                awaitEachGesture {
                    var current = -1
                    fun select(y: Float) {
                        val i = (y / size.height * letters.size).toInt().coerceIn(0, letters.lastIndex)
                        if (i != current) {
                            current = i
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLetterSelected(i)
                        }
                    }
                    val down = awaitFirstDown()
                    down.consume()
                    select(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        change.consume()
                        select(change.position.y)
                    }
                    onRelease()
                }
            }
    ) {
        letters.forEach { letter ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter.toString(),
                    fontSize = 11.sp,
                    color = if (letter == activeLetter) AccentGreen else TextSecondary
                )
            }
        }
    }
}
